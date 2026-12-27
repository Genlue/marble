package com.shouji.notes.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import java.net.HttpURLConnection
import java.net.Proxy
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.coroutines.resume
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class LocationException(message: String) : Exception(message)

data class ResolvedLocation(
    val name: String,
    val latitude: Double,
    val longitude: Double,
)

/**
 * Location capture built on Android's system location service.
 *
 * Only a human-readable city name is ever stored for display. Coordinates stay on the
 * device and are sent over HTTPS only for reverse geocoding, through a direct proxy-free
 * connection. When every lookup fails the note simply stays without a location label:
 * raw "北纬 … · 东经 …" coordinates are never used as a fallback.
 */
class LocationResolver(context: Context) {
    private val appContext = context.applicationContext
    private val locationManager: LocationManager =
        appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val cache = appContext.getSharedPreferences("shouji_location_cache", Context.MODE_PRIVATE)

    fun hasPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun isLocationEnabled(): Boolean {
        return runCatching { LocationManagerCompat.isLocationEnabled(locationManager) }.getOrDefault(true)
    }

    @SuppressLint("MissingPermission")
    suspend fun locate(): ResolvedLocation = withContext(Dispatchers.IO) {
        if (!hasPermission()) throw LocationException("还没有定位权限，请允许 Marble 获取位置")
        if (!isLocationEnabled()) throw LocationException("请先打开系统的定位服务，再试一次")

        val enabled = runCatching { locationManager.getProviders(true) }.getOrDefault(emptyList())
        val now = System.currentTimeMillis()
        if (enabled.isEmpty()) throw LocationException("设备暂时没有可用的定位服务")

        // Start from a cached fix if it is very fresh, then try to refresh from the network
        // provider (usually quick) and GPS. Real devices normally return in under a second.
        val last = runCatching {
            enabled.mapNotNull { provider -> locationManager.getLastKnownLocation(provider) }
                .filter { now - it.time in 0..(24 * 60 * 60 * 1000L) }
                .maxByOrNull { it.time }
        }.getOrNull()
        if (last != null && now - last.time <= 45_000L) {
            return@withContext finish(last)
        }

        var fresh: Location? = null
        val networkTimeout = if (last != null) 2_500L else 4_500L
        val gpsTimeout = if (last != null) 2_000L else 3_500L
        if (enabled.contains(LocationManager.NETWORK_PROVIDER)) {
            fresh = requestFresh(LocationManager.NETWORK_PROVIDER, networkTimeout)
        }
        if (fresh == null && enabled.contains(LocationManager.GPS_PROVIDER)) {
            fresh = requestFresh(LocationManager.GPS_PROVIDER, gpsTimeout)
        }
        val best = listOfNotNull(fresh, last).maxByOrNull { it.time }
            ?: throw LocationException("暂时没有拿到位置信号，请到开阔处或稍后再试")
        finish(best)
    }

    private suspend fun finish(location: Location): ResolvedLocation {
        val lat = location.latitude
        val lon = location.longitude
        val name = readCachedName(lat, lon)
            ?: CityReverseGeocoder.lookup(appContext, lat, lon)?.also { writeCachedName(lat, lon, it) }
            ?: throw LocationException("没能解析出城市名，请检查网络后再试")
        return ResolvedLocation(name = name, latitude = lat, longitude = lon)
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestFresh(provider: String, timeoutMs: Long): Location? {
        val result = withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine<Location?> { continuation ->
                val cancellation = android.os.CancellationSignal()
                continuation.invokeOnCancellation { cancellation.cancel() }
                try {
                    locationManager.getCurrentLocation(provider, cancellation, appContext.mainExecutor) { loc ->
                        if (continuation.isActive) continuation.resume(loc)
                    }
                } catch (_: SecurityException) {
                    if (continuation.isActive) continuation.resume(null)
                } catch (_: Throwable) {
                    if (continuation.isActive) continuation.resume(null)
                }
            }
        }
        return result
    }

    // City-level labels are stable across a neighbourhood, so round the cache key to ~10 km.
    private fun cacheKey(latitude: Double, longitude: Double): String =
        String.format(Locale.US, "loc_%.1f_%.1f", latitude, longitude)

    private fun readCachedName(latitude: Double, longitude: Double): String? {
        val raw = cache.getString(cacheKey(latitude, longitude), null) ?: return null
        val separator = raw.indexOf('|')
        if (separator <= 0) return null
        val savedAt = raw.substring(0, separator).toLongOrNull() ?: return null
        if (System.currentTimeMillis() - savedAt !in 0..CACHE_TTL_MS) return null
        return raw.substring(separator + 1).trim().takeIf { it.isNotEmpty() }
    }

    private fun writeCachedName(latitude: Double, longitude: Double, name: String) {
        cache.edit()
            .putString(cacheKey(latitude, longitude), "${System.currentTimeMillis()}|$name")
            .apply()
    }

    companion object {
        private const val CACHE_TTL_MS = 30L * 24 * 60 * 60 * 1000
    }
}

/**
 * City-name lookup with three independent sources. The system geocoder comes first
 * (no extra request), then two HTTPS services are tried directly. Results are pure
 * place names; callers never see coordinates.
 */
internal object CityReverseGeocoder {
    private const val BIG_DATA_CLOUD = "https://api.bigdatacloud.net/data/reverse-geocode-client"
    private const val NOMINATIM = "https://nominatim.openstreetmap.org/reverse"
    private const val MAX_NAME_LENGTH = 36

    suspend fun lookup(context: Context, latitude: Double, longitude: Double): String? {
        fromSystemGeocoder(context, latitude, longitude)?.let { return it }
        withContext(Dispatchers.IO) {
            getFromUrl(bigDataCloudUrl(latitude, longitude))?.let(::parseBigDataCloud)
        }?.let { return it }
        withContext(Dispatchers.IO) {
            getFromUrl(nominatimUrl(latitude, longitude))?.let(::parseNominatim)
        }?.let { return it }
        return null
    }

    private suspend fun fromSystemGeocoder(context: Context, latitude: Double, longitude: Double): String? {
        return withContext(Dispatchers.IO) {
            runCatching {
                val geocoder = Geocoder(context, Locale.SIMPLIFIED_CHINESE)
                val result = CompletableDeferred<Address?>()
                geocoder.getFromLocation(
                    latitude,
                    longitude,
                    1,
                    object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) {
                            result.complete(addresses.firstOrNull())
                        }

                        override fun onError(errorMessage: String?) {
                            result.complete(null)
                        }
                    },
                )
                withTimeoutOrNull(3_500L) { result.await() }
            }.getOrNull()?.let { address ->
                val city = address.locality?.takeIf { it.isNotBlank() }
                    ?: address.subAdminArea?.takeIf { it.isNotBlank() }
                val district = if (!address.locality.isNullOrBlank()) address.subAdminArea else null
                composeCityName(address.adminArea, city, district, address.countryName)
            }
        }
    }

    private fun bigDataCloudUrl(latitude: Double, longitude: Double): URL {
        val lat = URLEncoder.encode(String.format(Locale.US, "%.5f", latitude), "UTF-8")
        val lon = URLEncoder.encode(String.format(Locale.US, "%.5f", longitude), "UTF-8")
        return URL("$BIG_DATA_CLOUD?latitude=$lat&longitude=$lon&localityLanguage=zh-Hans")
    }

    private fun nominatimUrl(latitude: Double, longitude: Double): URL {
        val lat = URLEncoder.encode(String.format(Locale.US, "%.5f", latitude), "UTF-8")
        val lon = URLEncoder.encode(String.format(Locale.US, "%.5f", longitude), "UTF-8")
        return URL("$NOMINATIM?format=jsonv2&lat=$lat&lon=$lon&zoom=10&addressdetails=1&accept-language=zh-CN")
    }

    private fun getFromUrl(url: URL): String? {
        var connection: HttpURLConnection? = null
        return try {
            // Explicit Proxy.NO_PROXY bypasses the system HTTP proxy for this lookup.
            connection = (url.openConnection(Proxy.NO_PROXY) as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 3_500
                readTimeout = 3_500
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9")
                setRequestProperty("User-Agent", "Shouji/1.0 (Android; local journal)")
            }
            if (connection.responseCode !in 200..299) return null
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (_: Throwable) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    /** BigDataCloud's reverse-geocode-client payload. */
    internal fun parseBigDataCloud(body: String): String? = runCatching {
        val root = Json.parseToJsonElement(body).jsonObject
        fun field(name: String): String? = root[name]?.jsonPrimitive?.contentOrNull?.trim()
            ?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
        val province = field("principalSubdivision")
        val city = field("city") ?: field("municipality")
        val locality = field("locality")
        val county = field("county")
        val district = when {
            city != null -> if (locality != null && locality != city) locality else county
            else -> county ?: locality
        }
        composeCityName(province, city, district, field("countryName"))
    }.getOrNull()

    /** Nominatim's jsonv2 payload. */
    internal fun parseNominatim(body: String): String? = runCatching {
        val root = Json.parseToJsonElement(body).jsonObject
        val address = root["address"]?.jsonObject ?: return@runCatching null
        fun field(name: String): String? = address[name]?.jsonPrimitive?.contentOrNull?.trim()
            ?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
        val province = field("state") ?: field("region")
        val city = field("city") ?: field("town") ?: field("municipality") ?: field("county")
        val district = field("city_district") ?: field("district") ?: field("county")?.takeIf { it != city }
        composeCityName(province, city, district, field("country"))
    }.getOrNull()
}

/**
 * Builds the short label shown on a note, preferring city + district. Pure so the
 * reverse-geocoder variants stay unit-testable on the JVM.
 */
internal fun composeCityName(province: String?, city: String?, district: String?, country: String?): String? {
    fun clean(value: String?): String {
        val v = value?.trim().orEmpty()
        return if (v.isEmpty() || v.equals("null", ignoreCase = true)) "" else v
    }
    val p = clean(province)
    val c = clean(city)
    val d = clean(district)
    val n = clean(country)
    val name = when {
        c.isNotEmpty() && d.isNotEmpty() && c != d && !d.contains(c) && !c.contains(d) -> "$c · $d"
        c.isNotEmpty() -> c
        d.isNotEmpty() && p.isNotEmpty() && d != p && !d.contains(p) && !p.contains(d) -> "$p · $d"
        d.isNotEmpty() -> d
        p.isNotEmpty() -> p
        n.isNotEmpty() -> n
        else -> ""
    }
    val trimmed = name.take(36).trim()
    return trimmed.takeIf { it.isNotEmpty() && it.any { ch -> ch.isLetter() } }
}
