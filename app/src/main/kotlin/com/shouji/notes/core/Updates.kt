package com.shouji.notes.core

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class UpdateParseException(message: String) : Exception(message)

/** A GitHub release that is newer than the installed app. */
@Serializable
data class UpdateRelease(
    val versionName: String,
    val tagName: String = "",
    val title: String = "",
    val notes: String = "",
    val publishedAt: String = "",
    val htmlUrl: String = "",
    val apkName: String? = null,
    val apkUrl: String? = null,
    val apkSize: Long = 0L,
    val apkSha256: String? = null,
)

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val release: UpdateRelease) : UpdateState
    data class Downloading(val release: UpdateRelease, val downloaded: Long, val total: Long) : UpdateState
    data class ReadyToInstall(val release: UpdateRelease, val apkPath: String) : UpdateState
    data class Failed(val message: String, val release: UpdateRelease? = null) : UpdateState
}

/** Parsing and version rules for GitHub Releases; pure JVM so they can be unit-tested. */
object UpdateReleases {
    private const val MAX_NOTES_LENGTH = 1500
    private const val MAX_APK_BYTES = 200L * 1024 * 1024
    // GitHub may send "body": null (or "name": null) for an empty release description.
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = false
        coerceInputValues = true
    }

    @Serializable
    private data class Asset(
        val name: String = "",
        @SerialName("browser_download_url") val downloadUrl: String = "",
        val size: Long = 0L,
        val digest: String? = null,
    )

    @Serializable
    private data class Release(
        @SerialName("tag_name") val tagName: String = "",
        val name: String = "",
        val body: String = "",
        val draft: Boolean = false,
        val prerelease: Boolean = false,
        @SerialName("published_at") val publishedAt: String? = null,
        @SerialName("html_url") val htmlUrl: String = "",
        val assets: List<Asset> = emptyList(),
    )

    /**
     * Returns null when the latest release is a draft / prerelease or is not newer than
     * [currentVersionName]. Throws [UpdateParseException] when the payload is unusable.
     */
    fun parseLatest(jsonText: String, currentVersionName: String): UpdateRelease? {
        val release = try {
            json.decodeFromString<Release>(jsonText)
        } catch (_: Throwable) {
            throw UpdateParseException("更新信息格式不对，请稍后再试")
        }
        if (release.draft || release.prerelease) return null
        val version = normalizedVersion(release.tagName)
            ?: throw UpdateParseException("发布页的版本号无法识别")
        if (!isNewerVersion(version, currentVersionName)) return null

        val apk = release.assets
            .filter {
                it.name.endsWith(".apk", ignoreCase = true) &&
                    isAllowedDownloadUrl(it.downloadUrl) &&
                    it.size in 0..MAX_APK_BYTES
            }
            .sortedWith(
                compareByDescending<Asset> { it.name.contains("shouji", ignoreCase = true) }
                    .thenByDescending { it.name.contains(version, ignoreCase = true) }
                    .thenByDescending { it.size > 0 },
            )
            .firstOrNull()
        val tag = release.tagName.trim()
        return UpdateRelease(
            versionName = version,
            tagName = tag,
            title = release.name.trim().ifEmpty { tag },
            notes = release.body.trim().take(MAX_NOTES_LENGTH),
            publishedAt = release.publishedAt?.trim().orEmpty(),
            htmlUrl = release.htmlUrl.trim().takeIf { it.startsWith("https://") } ?: "",
            apkName = apk?.name,
            apkUrl = apk?.downloadUrl,
            apkSize = apk?.size ?: 0L,
            apkSha256 = parseSha256Digest(apk?.digest),
        )
    }

    private fun parseSha256Digest(digest: String?): String? {
        val value = digest?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val lower = value.lowercase()
        if (!lower.startsWith("sha256:")) return null
        val hex = lower.removePrefix("sha256:").trim()
        return hex.takeIf { it.length == 64 && it.all { ch -> ch in "0123456789abcdef" } }
    }

    private fun isAllowedDownloadUrl(raw: String): Boolean {
        val url = runCatching { java.net.URI(raw) }.getOrNull() ?: return false
        if (!url.scheme.equals("https", ignoreCase = true)) return false
        val host = url.host?.lowercase() ?: return false
        return host == "github.com" || host.endsWith(".githubusercontent.com")
    }

    /** "v1.2.0", "1.2.0-rc1" or "1.2" → [1, 2, 0]. */
    fun parseVersion(raw: String): List<Int>? {
        val match = Regex("""^[vV]?(\d+(?:\.\d+){0,3})(?=[-+\s]|$)(?:[-+].*)?$""")
            .matchEntire(raw.trim()) ?: return null
        return match.groupValues[1].split('.').map { it.toIntOrNull() ?: return null }
    }

    fun normalizedVersion(raw: String): String? = parseVersion(raw)?.joinToString(".")

    /** Numeric segment comparison: 1.0.10 is newer than 1.0.9; missing segments count as 0. */
    fun isNewerVersion(candidate: String, current: String): Boolean {
        val a = parseVersion(candidate) ?: return false
        val b = parseVersion(current) ?: return false
        val size = maxOf(a.size, b.size)
        for (index in 0 until size) {
            val left = a.getOrElse(index) { 0 }
            val right = b.getOrElse(index) { 0 }
            if (left != right) return left > right
        }
        return false
    }
}
