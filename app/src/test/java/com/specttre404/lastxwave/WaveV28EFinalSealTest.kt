package com.specttre404.lastxwave

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveV28EFinalSealTest {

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
    fun testVersion28AndPlatformPins() {
        val gradle = projectFile("app/build.gradle.kts").readText()
        assertTrue(gradle.contains("versionCode = 28"))
        assertTrue(gradle.contains("versionName = \"2.8\""))
        assertTrue(gradle.contains("minSdk = 35"))
    }

    @Test
    fun testV28DLiveWiringClosure() {
        val playerHost = projectFile("src/main/java/com/specttre404/lastxwave/ui/player/PlayerHost.kt").readText()
        assertTrue(
            "PlayerHost.kt must wire AdaptiveLayoutSpec.shouldUseTwoPanePlayer",
            playerHost.contains("shouldUseTwoPanePlayer"),
        )

        val downloadMgr = projectFile("src/main/java/com/specttre404/lastxwave/data/download/TrackDownloadManager.kt").readText()
        assertTrue("TrackDownloadManager must call DownloadQueuePolicy.canStartDownloadNow", downloadMgr.contains("canStartDownloadNow"))
        assertTrue("TrackDownloadManager must call DownloadQueuePolicy.moveQueueItem", downloadMgr.contains("moveQueueItem"))
        assertTrue("TrackDownloadManager must check SovereignOfflineSwitch", downloadMgr.contains("SovereignOfflineSwitch"))

        val playlistDetail = projectFile("src/main/java/com/specttre404/lastxwave/ui/playlist/PlaylistDetailScreen.kt").readText()
        assertTrue("PlaylistDetailScreen must wire UniversalPlaylistExporter", playlistDetail.contains("UniversalPlaylistExporter"))
        assertTrue("PlaylistDetailScreen must offer .m3u8/.xspf/.csv SAF export", playlistDetail.contains("Drop Crate File"))

        val sleepSheet = projectFile("src/main/java/com/specttre404/lastxwave/ui/player/PlayerSleepTimerSheet.kt").readText()
        val audioSheet = projectFile("src/main/java/com/specttre404/lastxwave/ui/player/PlayerAudioControlsSheet.kt").readText()
        val dspSection = projectFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAudioDspSection.kt").readText()
        assertTrue("Sleep timer sheet must mount PrismWheelPicker", sleepSheet.contains("PrismWheelPicker"))
        assertTrue("Audio controls sheet must mount PrismWheelPicker for pitch", audioSheet.contains("PrismWheelPicker"))
        assertTrue("DSP section must mount PrismWheelPicker for pre-delay", dspSection.contains("PrismWheelPicker"))
    }

    @Test
    fun testStrictAntigravityRebrandNoNeon() {
        val neonRegex = Regex("""\bneon\b""", RegexOption.IGNORE_CASE)
        val targets = listOf(
            "docs/index.html",
            "website/index.html",
            "README.md",
            "SECURITY.md",
            "CONTRIBUTING.md",
            ".github/assets/hero-dark.svg",
            ".github/assets/hero-light.svg",
            "src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAboutSection.kt",
            "src/main/java/com/specttre404/lastxwave/ui/common/ChangelogSheet.kt",
            "src/main/res/values/strings.xml",
        )
        targets.forEach { rel ->
            val text = projectFile(rel).readText()
            assertFalse("$rel must contain ZERO Gemini Neon", text.contains("Gemini Neon", ignoreCase = true))
            assertFalse("$rel must contain ZERO standalone Neon", neonRegex.containsMatchIn(text))
        }
        listOf(
            "docs/index.html",
            "website/index.html",
            "README.md",
            ".github/assets/hero-dark.svg",
            ".github/assets/hero-light.svg",
            "src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAboutSection.kt",
            "src/main/java/com/specttre404/lastxwave/ui/common/ChangelogSheet.kt",
        ).forEach { rel ->
            assertTrue("$rel must credit Antigravity", projectFile(rel).readText().contains("Antigravity"))
        }
    }

    @Test
    fun testWebsiteParityNoExternalCdnsAntiSlopAndDailyDrivers() {
        val docsBytes = projectFile("docs/index.html").readBytes()
        val websiteBytes = projectFile("website/index.html").readBytes()
        assertTrue("docs/index.html and website/index.html must be byte-for-byte identical", docsBytes.contentEquals(websiteBytes))
        assertFalse(
            "docs/index.html must have zero UTF-8 BOM",
            docsBytes.size >= 3 && docsBytes[0] == 0xEF.toByte() && docsBytes[1] == 0xBB.toByte() && docsBytes[2] == 0xBF.toByte(),
        )

        val html = docsBytes.toString(Charsets.UTF_8)
        assertTrue(html.startsWith("<!DOCTYPE html>"))
        val readme = projectFile("README.md").readText()

        listOf("fonts.googleapis.com", "cdn.jsdelivr.net", "unpkg.com", "googletagmanager", "google-analytics").forEach { cdn ->
            assertFalse("Website must NOT call external host: $cdn", html.contains(cdn, ignoreCase = true))
        }
        val hdrRegex = Regex("""\bHDR\b""")
        listOf("AIGC", "Generative AI", "Elevate your", "Unlock the future", "Experience seamless", "Revolutionize your").forEach { banned ->
            assertFalse("Website contains banned token: $banned", html.contains(banned, ignoreCase = true))
        }
        assertFalse("Website contains standalone HDR", hdrRegex.containsMatchIn(html))

        val requiredInBoth = listOf(
            "v2.8", "Antigravity", "Harmonious Prism", "AlgoSpeak",
            "Canary", "Nightly", "Dev",
            "Curated Android Daily Drivers", "Recommended by Ishan",
            "Vishal Kaithoju", "Parametric EQ", "AES-256-GCM",
            "Sovereign Offline", "16 KB", "SHA-256",
        )
        requiredInBoth.forEach { token ->
            assertTrue("docs/index.html missing required token: $token", html.contains(token))
            assertTrue("README.md missing required token: $token", readme.contains(token))
        }

        // Preserve all 12 curated daily drivers verbatim
        listOf(
            "1DM+", "Brave Nightly", "BetaScout", "Expressive Clock",
            "Morphe Patches", "MeeTube", "mpvRx", "RecorderX",
            "SD Maid 2/SE", "TidyLink", "XFiles", "URLCheck",
        ).forEach { app ->
            assertTrue("Website missing daily driver: $app", html.contains(app))
            assertTrue("README.md missing daily driver: $app", readme.contains(app))
        }
    }

    @Test
    fun testDocsAndAppSyncedToV28Canary() {
        listOf(
            "SECURITY.md",
            "CONTRIBUTING.md",
            "src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAboutSection.kt",
            "src/main/java/com/specttre404/lastxwave/ui/common/ChangelogSheet.kt",
        ).forEach { rel ->
            val text = projectFile(rel).readText()
            assertTrue("$rel must mention Android 15", text.contains("Android 15"))
            assertTrue("$rel must mention Android 18", text.contains("Android 18"))
            assertTrue("$rel must mention Canary", text.contains("Canary"))
        }
        assertTrue(projectFile("SECURITY.md").readText().contains("v2.8.x"))
        assertTrue(projectFile("src/main/java/com/specttre404/lastxwave/ui/common/ChangelogSheet.kt").readText().contains("CURRENT_VERSION_TAG = \"2.8\""))
        assertTrue(projectFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAboutSection.kt").readText().contains("\"2.8\""))
    }
}
