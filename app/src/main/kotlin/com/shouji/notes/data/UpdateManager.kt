package com.shouji.notes.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.shouji.notes.core.UpdateParseException
import com.shouji.notes.core.UpdateRelease
import com.shouji.notes.core.UpdateReleases
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.Proxy
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.security.MessageDigest
import javax.net.ssl.SSLException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class UpdateException(message: String) : Exception(message)

/**
 * In-app updates backed by the project GitHub Releases:
 *  1. GET the latest release and compare numeric versions;
 *  2. download the APK over HTTPS with progress and optional SHA-256 verification;
 *  3. verify package name, versionCode and signing certificate before installing;
 *  4. hand the verified file to the system installer through FileProvider.
 */
class UpdateManager(context: Context) {
    private val appContext = context.applicationContext
    private val pm = appContext.packageManager
    private val prefs = appContext.getSharedPreferences("shouji_updates", Context.MODE_PRIVATE)

    val currentVersionName: String
        get() = runCatching { pm.getPackageInfo(appContext.packageName, 0).versionName }
            .getOrNull().orEmpty().ifBlank { "0" }

    val currentVersionCode: Long
        get() = runCatching { pm.getPackageInfo(appContext.packageName, 0).longVersionCode }.getOrDefault(0L)

    fun canInstallPackages(): Boolean = runCatching { pm.canRequestPackageInstalls() }.getOrDefault(false)

    /** System page that lets the author allow "install unknown apps" for this package. */
    fun installPermissionIntent(): Intent =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${appContext.packageName}"))

    /** Automatic checks are throttled; a manual tap always asks GitHub again. */
    fun shouldAutoCheck(now: Long = System.currentTimeMillis()): Boolean =
        now - prefs.getLong(KEY_LAST_CHECK, 0L) >= AUTO_CHECK_INTERVAL_MS

    suspend fun fetchLatest(currentVersion: String): UpdateRelease? = withContext(Dispatchers.IO) {
        val connection = try {
            (URL(LATEST_RELEASE_API).openConnection(Proxy.NO_PROXY) as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                setRequestProperty("User-Agent", "Marble-Android/$currentVersion")
            }
        } catch (_: Throwable) {
            throw UpdateException("检查更新失败，请检查网络后再试")
        }
        try {
            val code = connection.responseCode
            when {
                code == 404 -> throw UpdateException("发布页暂时没有可用的版本信息")
                code == 403 || code == 429 -> {
                    val remaining = connection.getHeaderField("X-RateLimit-Remaining")
                    throw UpdateException(
                        if (remaining == "0") "检查得太频繁了，请过一会儿再试"
                        else "更新服务暂时不可用，请稍后再试",
                    )
                }
                code !in 200..299 -> throw UpdateException("检查更新失败（$code），请稍后再试")
            }
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val release = UpdateReleases.parseLatest(body, currentVersion)
            prefs.edit().putLong(KEY_LAST_CHECK, System.currentTimeMillis()).apply()
            release
        } catch (e: UpdateException) {
            throw e
        } catch (_: UpdateParseException) {
            throw UpdateException("发布页的信息格式不对，请稍后再试")
        } catch (_: SocketTimeoutException) {
            throw UpdateException("连接超时，请检查网络后再试")
        } catch (_: UnknownHostException) {
            throw UpdateException("网络不可用，请检查网络后再试")
        } catch (_: SSLException) {
            throw UpdateException("网络连接已中断，请稍后再试")
        } catch (_: Throwable) {
            throw UpdateException("检查更新失败，请检查网络后再试")
        } finally {
            connection.disconnect()
        }
    }

    suspend fun download(release: UpdateRelease, onProgress: (Long, Long) -> Unit): File = withContext(Dispatchers.IO) {
        val apkUrl = release.apkUrl?.takeIf { it.isNotBlank() } ?: throw UpdateException("这个版本没有提供安装包")
        val dir = File(appContext.cacheDir, "updates").apply { mkdirs() }
        val safeVersion = release.versionName.replace(Regex("[^0-9A-Za-z._-]"), "_")
        val target = File(dir, "marble-$safeVersion.apk")
        val temp = File(dir, "marble-$safeVersion.apk.part")
        var connection: HttpURLConnection? = null
        try {
            // Only keep the package for the version we are about to install.
            dir.listFiles()?.forEach { if (it.name != target.name && it.name != temp.name) it.delete() }
            connection = openWithRedirects(URL(apkUrl))
            val declared = release.apkSize.takeIf { it > 0 }
                ?: connection.contentLengthLong.takeIf { it > 0 }
                ?: -1L
            if (declared > MAX_APK_BYTES) throw UpdateException("安装包体积异常，已停止下载")
            val digest = MessageDigest.getInstance("SHA-256")
            var downloaded = 0L
            FileOutputStream(temp).use { output ->
                connection.inputStream.use { input ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        downloaded += read
                        if (downloaded > MAX_APK_BYTES) throw UpdateException("安装包体积异常，已停止下载")
                        output.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                        onProgress(downloaded, declared)
                    }
                }
                output.flush()
                output.fd.sync()
            }
            if (declared > 0 && downloaded != declared) throw UpdateException("下载不完整，请重试")
            release.apkSha256?.let { expected ->
                val actual = digest.digest().joinToString("") { byte -> "%02x".format(byte) }
                if (!actual.equals(expected, ignoreCase = true)) throw UpdateException("安装包校验失败，请重试")
            }
            if (target.exists()) target.delete()
            if (!temp.renameTo(target)) throw UpdateException("保存安装包失败，请重试")
            target
        } catch (e: UpdateException) {
            temp.delete()
            throw e
        } catch (_: SocketTimeoutException) {
            temp.delete()
            throw UpdateException("下载超时，请检查网络后再试")
        } catch (_: UnknownHostException) {
            temp.delete()
            throw UpdateException("网络不可用，请检查网络后再试")
        } catch (_: Throwable) {
            temp.delete()
            throw UpdateException("下载失败，请检查网络后再试")
        } finally {
            connection?.disconnect()
        }
    }

    private fun openWithRedirects(start: URL): HttpURLConnection {
        var current = start
        var redirects = 0
        while (true) {
            validateDownloadUrl(current)
            val connection = (current.openConnection(Proxy.NO_PROXY) as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 20_000
                instanceFollowRedirects = false
                setRequestProperty("Accept", "application/octet-stream")
                setRequestProperty("User-Agent", "Marble-Android")
            }
            val code = try {
                connection.responseCode
            } catch (t: Throwable) {
                connection.disconnect()
                throw t
            }
            if (code in 300..399) {
                val location = connection.getHeaderField("Location")
                connection.disconnect()
                if (location.isNullOrBlank()) throw UpdateException("下载地址无效")
                if (++redirects > 5) throw UpdateException("下载跳转过多，请稍后再试")
                current = URL(current, location)
                continue
            }
            if (code !in 200..299) {
                connection.disconnect()
                throw UpdateException("下载更新失败（$code），请稍后再试")
            }
            return connection
        }
    }

    private fun validateDownloadUrl(url: URL) {
        if (!url.protocol.equals("https", ignoreCase = true)) throw UpdateException("更新下载地址不安全，已停止")
        val host = url.host?.lowercase().orEmpty()
        val allowed = host == "github.com" || host.endsWith(".githubusercontent.com")
        if (!allowed) throw UpdateException("更新下载地址异常，已停止")
    }

    /** Returns null when the file is safe to hand to the installer, otherwise a user-facing reason. */
    fun verifyDownloadedApk(file: File, release: UpdateRelease): String? {
        if (!file.exists() || file.length() <= 0) return "安装包还没有下载完成"
        if (file.length() > MAX_APK_BYTES) return "安装包体积异常"
        if (release.apkSize > 0 && file.length() != release.apkSize) return "安装包大小不一致，请重新下载"
        val flags = PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
        val archive = runCatching { pm.getPackageArchiveInfo(file.absolutePath, flags) }.getOrNull()
            ?: return "下载的文件不是有效的安装包"
        if (archive.packageName != appContext.packageName) {
            return if (appContext.packageName.endsWith(".debug")) {
                "当前是测试版，不能直接覆盖成正式版。请打开发布页查看。"
            } else {
                "安装包与当前应用不匹配，已停止安装"
            }
        }
        val archiveCode = archive.longVersionCode
        if (archiveCode <= currentVersionCode) return "这个安装包不比当前版本新"
        val archiveVersion = UpdateReleases.normalizedVersion(archive.versionName ?: "")
        if (archiveVersion != null && release.versionName.isNotBlank() && archiveVersion != release.versionName) {
            return "安装包版本与发布信息不一致，已停止安装"
        }
        if (!sameSigner(archive)) return "安装包签名与当前应用不一致，无法覆盖安装"
        return null
    }

    private fun sameSigner(archive: PackageInfo): Boolean {
        val flags = PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
        val installed = runCatching { pm.getPackageInfo(appContext.packageName, flags) }.getOrNull() ?: return false
        val expected = signingDigests(installed)
        val actual = signingDigests(archive)
        return expected.isNotEmpty() && actual.isNotEmpty() && expected == actual
    }

    private fun signingDigests(info: PackageInfo): Set<String> {
        val signing = info.signingInfo ?: return emptySet()
        val signatures = signing.apkContentsSigners.ifEmpty { signing.signingCertificateHistory }
        return signatures.orEmpty().mapNotNull { signature ->
            runCatching {
                MessageDigest.getInstance("SHA-256").digest(signature.toByteArray())
                    .joinToString("") { byte -> "%02x".format(byte) }
            }.getOrNull()
        }.toSet()
    }

    fun installIntent(file: File): Intent {
        val uri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun openReleasePage(url: String): Boolean {
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        if (uri.scheme != "https") return false
        return runCatching {
            appContext.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.isSuccess
    }

    companion object {
        const val LATEST_RELEASE_API = "https://api.github.com/repos/Genlue/marble/releases/latest"
        const val RELEASES_PAGE = "https://github.com/Genlue/marble/releases/latest"
        private const val KEY_LAST_CHECK = "last_check_ms"
        private const val AUTO_CHECK_INTERVAL_MS = 6L * 60 * 60 * 1000
        private const val MAX_APK_BYTES = 200L * 1024 * 1024
    }
}
