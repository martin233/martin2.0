package com.martin.fitness

import androidx.compose.ui.text.font.FontWeight
import com.martin.fitness.data.update.GitHubReleaseParser
import com.martin.fitness.data.update.VersionComparator
import com.martin.fitness.ui.components.formatReleaseNotesMarkdown
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionComparatorTest {

    @Test
    fun semVerComparison_handlesRequestedEdgeCasesAccurately() {
        // v1.1.0 vs 1.0.0 -> newer
        assertTrue(VersionComparator.isUpdateAvailable("v1.1.0", "1.0.0"))
        assertTrue(VersionComparator.compare("v1.1.0", "1.0.0") > 0)

        // v1.10.0 vs v1.2.0 -> newer (numeric 10 > 2, not lexicographical)
        assertTrue(VersionComparator.isUpdateAvailable("v1.10.0", "v1.2.0"))
        assertTrue(VersionComparator.compare("v1.10.0", "v1.2.0") > 0)

        // v1.1.0 vs 1.1.0 -> equal (not an update)
        assertFalse(VersionComparator.isUpdateAvailable("v1.1.0", "1.1.0"))
        assertEquals(0, VersionComparator.compare("v1.1.0", "1.1.0"))

        // v2.0.0 vs v1.10 / v1.11 / v1.11.1 -> newer (Heracles rebrand upgrade)
        assertTrue(VersionComparator.isUpdateAvailable("v2.0.0", "1.10"))
        assertTrue(VersionComparator.isUpdateAvailable("v2.0.0", "1.11"))
        assertTrue(VersionComparator.isUpdateAvailable("v2.0.0", "1.11.1"))

        // v2.0 vs v1.9.9 -> newer (2-segment vs 3-segment)
        assertTrue(VersionComparator.isUpdateAvailable("v2.0", "v1.9.9"))
        assertTrue(VersionComparator.compare("v2.0", "v1.9.9") > 0)

        // Trailing zero equivalence: v2.0 == 2.0.0
        assertFalse(VersionComparator.isUpdateAvailable("v2.0", "2.0.0"))
        assertEquals(0, VersionComparator.compare("v2.0", "2.0.0"))

        // Older remote version -> false
        assertFalse(VersionComparator.isUpdateAvailable("v1.9.9", "2.0.0"))
        assertTrue(VersionComparator.compare("v1.9.9", "2.0.0") < 0)

        // Pre-release / build metadata suffix stripping
        assertTrue(VersionComparator.isUpdateAvailable("v2.1.0-rc1", "2.0.0"))
    }

    @Test
    fun gitHubReleaseParser_extractsApkAssetAndReleaseMetadata() {
        val sampleJson = """
            {
              "tag_name": "v2.1.0",
              "name": "Martin 2.0 — ColorOS 17 Living Flow",
              "body": "- Real-time Haze glass blur\n- Global Floating Island\n- GitHub Auto-Updater",
              "draft": false,
              "assets": [
                {
                  "id": 99001,
                  "name": "checksums.sha256",
                  "size": 128,
                  "browser_download_url": "https://github.com/martin233/martin2.0/releases/download/v2.1.0/checksums.sha256"
                },
                {
                  "id": 99002,
                  "name": "app-release.apk",
                  "size": 1738793,
                  "browser_download_url": "https://github.com/martin233/martin2.0/releases/download/v2.1.0/app-release.apk"
                }
              ]
            }
        """.trimIndent()

        val parsed = GitHubReleaseParser.parseLatestApkRelease(sampleJson)
        assertNotNull(parsed)
        assertEquals("v2.1.0", parsed!!.tagName)
        assertEquals("Martin 2.0 — ColorOS 17 Living Flow", parsed.title)
        assertTrue(parsed.changelog.contains("Global Floating Island"))
        assertEquals(99002L, parsed.assetId)
        assertEquals("app-release.apk", parsed.assetName)
        assertEquals(1738793L, parsed.assetSizeBytes)
        assertEquals(
            "https://github.com/martin233/martin2.0/releases/download/v2.1.0/app-release.apk",
            parsed.browserDownloadUrl
        )
    }

    @Test
    fun gitHubReleaseParser_returnsNullWhenReleaseHasNoApkAsset() {
        val noApkJson = """
            {
              "tag_name": "v2.1.0",
              "name": "Source Only",
              "body": "Notes",
              "assets": [
                {
                  "id": 1001,
                  "name": "notes.txt",
                  "size": 42,
                  "browser_download_url": "https://example.com/notes.txt"
                }
              ]
            }
        """.trimIndent()

        assertNull(GitHubReleaseParser.parseLatestApkRelease(noApkJson))
    }

    @Test
    fun releaseNotesMarkdown_formatsHeadingsBulletsBoldAndStripsBackticks() {
        val md = """
            ## What's New
            ### ColorOS Polish
            - Fixed **collapsing header** gap in `TodayScreen`
            - Updated [README.md](https://github.com/martin233/martin2.0)
        """.trimIndent()

        val formatted = formatReleaseNotesMarkdown(md)
        val plain = formatted.text

        assertTrue(plain.contains("What's New"))
        assertTrue(plain.contains("ColorOS Polish"))
        assertTrue(plain.contains("•  Fixed collapsing header gap in TodayScreen"))
        assertTrue(plain.contains("•  Updated README.md"))
        assertFalse(plain.contains("##"))
        assertFalse(plain.contains("###"))
        assertFalse(plain.contains("**"))
        assertFalse(plain.contains("`"))
        assertFalse(plain.contains("https://github.com"))
        assertTrue(formatted.spanStyles.any { it.item.fontWeight == FontWeight.Bold })
    }
}
