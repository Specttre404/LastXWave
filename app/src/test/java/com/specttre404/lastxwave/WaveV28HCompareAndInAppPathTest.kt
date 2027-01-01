package com.specttre404.lastxwave

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveV28HCompareAndInAppPathTest {

    private fun projectFile(relativePath: String): File {
        val stripped = relativePath.removePrefix("app/")
        val candidates = listOf(
            File(relativePath),
            File("../$relativePath"),
            File(stripped),
            File("app/$relativePath"),
        )
        return candidates.firstOrNull { it.exists() } ?: File(relativePath)
    }

    @Test
    fun testThreeColumnGenerationalCompareAndTweaksFlex() {
        val readme = projectFile("README.md").readText()
        val html = projectFile("docs/index.html").readText()
        val required = listOf(
            "v2.8", "v2.0", "v1.7.0",
            "Tap Caustic Ripples",
            "UI Density Scale",
            "2 AM Night Rig",
            "AES-256-GCM",
            "Sovereign Offline",
            "AutoEQ",
            "Tube Warmth",
            "Vinyl Varispeed Lock",
            "Foldable Two-Pane Split",
            "Ghosted Snoops",
            "Slop Quarantine",
        )
        required.forEach { token ->
            assertTrue("README.md missing $token", readme.contains(token))
            assertTrue("docs/index.html missing $token", html.contains(token))
        }
    }

    @Test
    fun testInAppAboutAndChangelogHaveZeroV170Comparisons() {
        val aboutText = projectFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAboutSection.kt").readText()
        val changelogText = projectFile("src/main/java/com/specttre404/lastxwave/ui/common/ChangelogSheet.kt").readText()
        assertFalse("SettingsAboutSection.kt must NOT compare against 1.7.0", aboutText.contains("1.7.0"))
        assertFalse("ChangelogSheet.kt must NOT compare against 1.7.0", changelogText.contains("1.7.0"))
        assertFalse("ChangelogSheet.kt must NOT keep UPGRADES_SINCE_V1_7_0 symbol", changelogText.contains("V1_7_0"))
        assertTrue("SettingsAboutSection.kt must showcase latest v2.8 path", aboutText.contains("Latest v2.8"))
        assertTrue("ChangelogSheet.kt must showcase Updated Path & Drop Log", changelogText.contains("Updated Path & Drop Log"))
    }

    @Test
    fun testWebsiteByteParityNoBomNoNeonNoExternalCdns() {
        val docsBytes = projectFile("docs/index.html").readBytes()
        val websiteBytes = projectFile("website/index.html").readBytes()
        assertTrue("docs/index.html and website/index.html must be byte-for-byte identical", docsBytes.contentEquals(websiteBytes))
        assertFalse(
            "docs/index.html must have zero UTF-8 BOM",
            docsBytes.size >= 3 && docsBytes[0] == 0xEF.toByte() && docsBytes[1] == 0xBB.toByte() && docsBytes[2] == 0xBF.toByte(),
        )
        val html = docsBytes.toString(Charsets.UTF_8)
        val readme = projectFile("README.md").readText()
        val neonRegex = Regex("""\bneon\b""", RegexOption.IGNORE_CASE)
        assertFalse("docs/index.html contains Neon", neonRegex.containsMatchIn(html))
        assertFalse("README.md contains Neon", neonRegex.containsMatchIn(readme))
        listOf("fonts.googleapis.com", "cdn.jsdelivr.net", "unpkg.com", "google-analytics").forEach { cdn ->
            assertFalse("Website must NOT call external host $cdn", html.contains(cdn, ignoreCase = true))
        }
    }
}
