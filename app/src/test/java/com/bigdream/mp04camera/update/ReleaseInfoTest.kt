package com.bigdream.mp04camera.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReleaseInfoTest {

    private val full = """
        {
          "tag_name": "v0.3.0",
          "html_url": "https://github.com/BigDreamSmallDih/0.4MP-Camera/releases/tag/v0.3.0",
          "body": "Share button and update check",
          "assets": [
            {"name": "notes.txt", "browser_download_url": "https://example.test/notes.txt"},
            {"name": "0.4MP-Camera-v0.3.0.apk", "browser_download_url": "https://example.test/app.apk"}
          ]
        }
    """.trimIndent()

    @Test
    fun readsVersionNotesAndApkAsset() {
        val release = parseRelease(full)!!
        assertEquals("0.3.0", release.version)
        assertEquals("Share button and update check", release.notes)
        assertEquals("https://example.test/app.apk", release.apkUrl)
        assertEquals("https://github.com/BigDreamSmallDih/0.4MP-Camera/releases/tag/v0.3.0", release.pageUrl)
    }

    @Test
    fun releaseWithoutApkStillParses() {
        val release = parseRelease("""{"tag_name": "v1.0.0", "assets": []}""")!!
        assertEquals("1.0.0", release.version)
        assertNull(release.apkUrl)
    }

    @Test
    fun notAReleaseReturnsNull() {
        assertNull(parseRelease("""{"message": "Not Found"}"""))
        assertNull(parseRelease("not json"))
    }
}
