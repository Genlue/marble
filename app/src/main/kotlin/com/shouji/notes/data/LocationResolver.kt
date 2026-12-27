package com.shouji.notes.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import java.net.HttpURLConnection
import java.net.Proxy
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

class LocationException(message: String) : Exception(message)

data class ResolvedLocation(
    val name: String,
    val latitude: Double,
    val longitude: Double,
)

/**
 * Location capture built on Android's system location service.
 *
 * Coordinates never leave the device until we optionally ask a direct HTTPS
 * reverse-geocoder for a human-readable place name. That request uses
 * [Proxy.NO_PROXY], so it deliberately ignores any system/Wi-Fi HTTP proxy.
 * If the lookup is offline or slow, a readable coordinate label is used and
 * the note still gets its location.
 */
class LocationResolver(context: Context) {
    private val appContext = context.applicationContext
    private val locationManager: LocationManager =
        appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager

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
        if (!hasPermission()) throw LocationException("还没有定位权限，请允许手记获取位置")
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
        val name = DirectReverseGeocoder.lookupName(lat, lon) ?: coordinateLabel(lat, lon)
        return ResolvedLocation(name = name, latitude = lat, longitude = lon)
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestFresh(provider: String, timeoutMs: Long): Location? {
        val result = withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine<Location?> { continuation ->
                val cancellation = CancellationSignal()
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

    companion object {
        fun coordinateLabel(latitude: Double, longitude: Double): String {
            val latDir = if (latitude >= 0) "北纬" else "南纬"
            val lonDir = if (longitude >= 0) "东经" else "西经"
            return String.format(Locale.US, "%s %.4f° · %s %.4f°", latDir, abs(latitude), lonDir, abs(longitude))
        }
    }
}

/** HTTPS reverse-geocoding over a direct, proxy-free connection. */
object DirectReverseGeocoder {
    private const val ENDPOINT = "https://api.bigdatacloud.net/data/reverse-geocode-client"

    fun lookupName(latitude: Double, longitude: Double): String? {
        var connection: HttpURLConnection? = null
        return try {
            val lat = URLEncoder.encode(String.format(Locale.US, "%.5f", latitude), "UTF-8")
            val lon = URLEncoder.encode(String.format(Locale.US, "%.5f", longitude), "UTF-8")
            // zh-Hans keeps the returned place names in Simplified Chinese.
            val url = URL("$ENDPOINT?latitude=$lat&longitude=$lon&localityLanguage=zh-Hans")
            // Explicit Proxy.NO_PROXY bypasses the system HTTP proxy for this lookup.
            connection = (url.openConnection(Proxy.NO_PROXY) as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 3_500
                readTimeout = 3_500
                instanceFollowRedirects = false
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "Shouji/1.0 (Android; local journal)")
            }
            if (connection.responseCode !in 200..299) return null
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            parseName(JSONObject(body))
        } catch (_: Throwable) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    internal fun parseName(json: JSONObject): String? {
        val subdivision = json.optString("principalSubdivision").trim()
        val city = json.optString("city").trim().ifEmpty { json.optString("county").trim() }
        val locality = json.optString("locality").trim()
        val country = json.optString("countryName").trim()
        val parts = listOf(subdivision, city, locality).filter { it.isNotEmpty() }.distinct()
        val name = when {
            parts.size >= 2 -> parts.takeLast(2).joinToString(" · ")
            parts.size == 1 -> parts[0]
            country.isNotEmpty() -> country
            else -> null
        }
        return name?.take(36)?.takeIf { it.isNotBlank() }
    }
}
