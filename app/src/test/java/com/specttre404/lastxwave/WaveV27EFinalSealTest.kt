package com.specttre404.lastxwave

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveV27EFinalSealTest {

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
    fun testVersion27AndPlatformPins() {
        val gradle = projectFile("app/build.gradle.kts").readText()
        assertTrue(gradle.contains("versionCode = 28"))
        assertTrue(gradle.contains("versionName = \"2.8\""))
        assertTrue(gradle.contains("minSdk = 35"))
    }

    @Test
    fun testNotificationStopRenameAndDeadWrapperPurge() {
        assertFalse(projectFile("src/main/res/drawable/ic_widget_stop.xml").exists())
        assertTrue(projectFile("src/main/res/drawable/ic_notification_stop.xml").exists())
        val service = projectFile("src/main/java/com/specttre404/lastxwave/playback/MusicPlaybackService.kt").readText()
        assertTrue(service.contains("R.drawable.ic_notification_stop"))
        assertFalse(service.contains("R.drawable.ic_widget_stop"))

        assertFalse(projectFile("src/main/java/com/specttre404/lastxwave/ui/common/AlgoSpeakCopy.kt").exists())
        val hearPrint = projectFile("src/main/java/com/specttre404/lastxwave/data/audio/HearPrintEqEngine.kt").readText()
        assertFalse(hearPrint.contains("fun computeCompensated15BandEq("))
        val symbiote = projectFile("src/main/java/com/specttre404/lastxwave/ui/theme/SymbioteField.kt").readText()
        assertFalse(symbiote.contains("fun buildBoundaryPath("))
        assertFalse(symbiote.contains("fun drawSymbiote("))
    }

    @Test
    fun testOfflineWebsiteParityNoBomAndContentLocks() {
        val docsBytes = projectFile("docs/index.html").readBytes()
        val websiteBytes = projectFile("website/index.html").readBytes()
        assertTrue("docs/index.html and website/index.html must be byte-identical", docsBytes.contentEquals(websiteBytes))
        assertFalse("docs/index.html must not start with UTF-8 BOM", docsBytes.size >= 3 && docsBytes[0] == 0xEF.toByte() && docsBytes[1] == 0xBB.toByte() && docsBytes[2] == 0xBF.toByte())

        val html = docsBytes.toString(Charsets.UTF_8)
        assertTrue(html.startsWith("<!DOCTYPE html>"))
        listOf("v2.8", "Android 15", "Android 18", "Canary", "SHA-256", "Feature Matrix", "Changelog", "Vishal Kaithoju").forEach { token ->
            assertTrue("Website missing required token: $token", html.contains(token))
        }
        val hdrRegex = Regex("""\bHDR\b""")
        listOf("API 29", "Android 10", "AIGC", "Generative AI", "google-analytics").forEach { forbidden ->
            assertFalse("Website contains forbidden token: $forbidden", html.contains(forbidden))
        }
        assertFalse("Website contains standalone HDR", hdrRegex.containsMatchIn(html))
        // Keep historical changelog clean of v2.4 release-header drift check
        assertFalse("Website must NOT advertise v2.4 as active release", html.contains("LastWave-v2.4"))
    }

    @Test
    fun testDocsAndAppVersionSyncAndSponsorBlockLiveWiring() {
        val hdrRegex = Regex("""\bHDR\b""")
        val files = listOf(
            "README.md",
            "SECURITY.md",
            "CONTRIBUTING.md",
            "src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAboutSection.kt",
            "src/main/java/com/specttre404/lastxwave/ui/common/ChangelogSheet.kt",
        )
        files.forEach { rel ->
            val text = projectFile(rel).readText()
            assertTrue("$rel must mention Android 15", text.contains("Android 15"))
            assertTrue("$rel must mention Android 18", text.contains("Android 18"))
            assertFalse("$rel contains forbidden API 29", text.contains("API 29"))
            assertFalse("$rel contains forbidden Android 10", text.contains("Android 10"))
            assertFalse("$rel contains forbidden AIGC", text.contains("AIGC"))
            assertFalse("$rel contains forbidden Generative AI", text.contains("Generative AI"))
            assertFalse("$rel contains standalone HDR", hdrRegex.containsMatchIn(text))
        }
        assertTrue(projectFile("README.md").readText().contains("v2.8"))
        assertTrue(projectFile("SECURITY.md").readText().contains("v2.8.x"))
        assertEquals(true, projectFile("src/main/java/com/specttre404/lastxwave/ui/common/ChangelogSheet.kt").readText().contains("CURRENT_VERSION_TAG = \"2.8\""))

        val musicPlayer = projectFile("src/main/java/com/specttre404/lastxwave/playback/MusicPlayer.kt").readText()
        assertTrue(musicPlayer.contains("SponsorBlockCategory.filterEnabledSegments"))
        assertTrue(musicPlayer.contains("addSponsorBlockTimeSavedMs("))
        val sbRepo = projectFile("src/main/java/com/specttre404/lastxwave/data/sponsorblock/SponsorBlockRepository.kt").readText()
        assertTrue(sbRepo.contains("interaction"))
    }
}
