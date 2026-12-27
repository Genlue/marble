package com.shouji.notes

import com.shouji.notes.core.UpdateParseException
import com.shouji.notes.core.UpdateReleases
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UpdateLogicTest {
    private fun releaseJson(
        tag: String = "v1.2.0",
        prerelease: Boolean = false,
        draft: Boolean = false,
        assetName: String = "shouji-v1.2.0.apk",
        assetUrl: String = "https://github.com/Genlue/shouji/releases/download/v1.2.0/shouji-v1.2.0.apk",
        size: Long = 2_800_000L,
        digest: String? = "sha256:" + "a".repeat(64),
        body: String = "更新内容",
        assets: String? = null,
    ): String {
        val digestField = digest?.let { ",\"digest\":\"$it\"" } ?: ""
        val assetsJson = assets ?: """[{"name":"$assetName","browser_download_url":"$assetUrl","size":$size$digestField}]"""
        return """
            {
              "tag_name": "$tag",
              "name": "手记 $tag",
              "body": "$body",
              "draft": $draft,
              "prerelease": $prerelease,
              "published_at": "2026-12-27T10:00:00Z",
              "html_url": "https://github.com/Genlue/shouji/releases/tag/$tag",
              "assets": $assetsJson
            }
        """.trimIndent()
    }

    @Test
    fun `newer release is parsed with apk metadata`() {
        val release = UpdateReleases.parseLatest(releaseJson(), "1.0.1")
        assertNotNull(release)
        assertEquals("1.2.0", release.versionName)
        assertEquals("v1.2.0", release.tagName)
        assertEquals("更新内容", release.notes)
        assertEquals("shouji-v1.2.0.apk", release.apkName)
        assertEquals(2_800_000L, release.apkSize)
        assertEquals("a".repeat(64), release.apkSha256)
        assertTrue(release.apkUrl!!.startsWith("https://github.com/"))
        assertTrue(release.htmlUrl.contains("/releases/tag/v1.2.0"))
    }

    @Test
    fun `same older and suffixed installed versions are not updates`() {
        assertNull(UpdateReleases.parseLatest(releaseJson(), "1.2.0"))
        assertNull(UpdateReleases.parseLatest(releaseJson(), "1.3.0"))
        assertNull(UpdateReleases.parseLatest(releaseJson(), "1.2.0-debug"))
        assertNull(UpdateReleases.parseLatest(releaseJson(tag = "v1.2"), "1.2.0"))
    }

    @Test
    fun `version comparison is numeric rather than lexical`() {
        assertTrue(UpdateReleases.isNewerVersion("1.0.10", "1.0.9"))
        assertTrue(UpdateReleases.isNewerVersion("v1.2", "1.1.9"))
        assertTrue(UpdateReleases.isNewerVersion("2.0.0-beta1", "1.9.9"))
        assertFalse(UpdateReleases.isNewerVersion("1.0.0", "1.0"))
        assertFalse(UpdateReleases.isNewerVersion("abc", "1.0"))
        assertEquals("1.2.0", UpdateReleases.normalizedVersion("v1.2.0-rc1"))
        assertNull(UpdateReleases.parseVersion("release-1.2.0"))
    }

    @Test
    fun `prerelease and draft releases are ignored`() {
        assertNull(UpdateReleases.parseLatest(releaseJson(prerelease = true), "1.0.1"))
        assertNull(UpdateReleases.parseLatest(releaseJson(draft = true), "1.0.1"))
    }

    @Test
    fun `broken payloads and tags fail loudly`() {
        assertFailsWith<UpdateParseException> { UpdateReleases.parseLatest("not json", "1.0.1") }
        assertFailsWith<UpdateParseException> { UpdateReleases.parseLatest(releaseJson(tag = "latest"), "1.0.1") }
    }

    @Test
    fun `unsafe or missing apk assets still leave the release page`() {
        val insecure = UpdateReleases.parseLatest(releaseJson(assetUrl = "http://example.com/shouji.apk"), "1.0.1")
        assertNotNull(insecure)
        assertNull(insecure.apkUrl)
        assertNull(insecure.apkName)

        val foreign = UpdateReleases.parseLatest(releaseJson(assetUrl = "https://evil.example/shouji.apk"), "1.0.1")
        assertNotNull(foreign)
        assertNull(foreign.apkUrl)

        val none = UpdateReleases.parseLatest(releaseJson(assets = "[]"), "1.0.1")
        assertNotNull(none)
        assertNull(none.apkUrl)
        assertNull(none.apkSha256)
        assertTrue(none.htmlUrl.isNotBlank())
    }

    @Test
    fun `apk is picked from multiple assets and notes are capped`() {
        val assets = """[
            {"name":"SHA256SUMS.txt","browser_download_url":"https://github.com/Genlue/shouji/releases/download/v1.2.0/SHA256SUMS.txt","size":128},
            {"name":"shouji-demo-backup.zip","browser_download_url":"https://github.com/Genlue/shouji/releases/download/v1.2.0/shouji-demo-backup.zip","size":900000},
            {"name":"shouji-v1.2.0.apk","browser_download_url":"https://github.com/Genlue/shouji/releases/download/v1.2.0/shouji-v1.2.0.apk","size":2800000},
            {"name":"other.apk","browser_download_url":"https://github.com/Genlue/shouji/releases/download/v1.2.0/other.apk","size":1000}
        ]"""
        val release = UpdateReleases.parseLatest(releaseJson(body = "长".repeat(3000), assets = assets), "1.0.1")
        assertNotNull(release)
        assertEquals("shouji-v1.2.0.apk", release.apkName)
        assertEquals(1500, release.notes.length)
        assertNull(release.apkSha256)
    }

    @Test
    fun `null release notes and names do not break parsing`() {
        val payload = """
            {
              "tag_name": "v1.3.0",
              "name": null,
              "body": null,
              "draft": false,
              "prerelease": false,
              "published_at": null,
              "html_url": "https://github.com/Genlue/shouji/releases/tag/v1.3.0",
              "assets": null
            }
        """.trimIndent()
        val release = UpdateReleases.parseLatest(payload, "1.0.1")
        assertNotNull(release)
        assertEquals("1.3.0", release.versionName)
        assertEquals("v1.3.0", release.title)
        assertEquals("", release.notes)
        assertEquals("", release.publishedAt)
        assertNull(release.apkUrl)
    }
}
