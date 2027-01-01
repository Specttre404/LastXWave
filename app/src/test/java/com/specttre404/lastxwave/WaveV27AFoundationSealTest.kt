package com.specttre404.lastxwave

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveV27AFoundationSealTest {

    private fun findFile(relativePath: String): File {
        val fromModule = File(relativePath)
        if (fromModule.exists()) return fromModule
        val fromRoot = File("app/$relativePath")
        if (fromRoot.exists()) return fromRoot
        return File(relativePath)
    }

    @Test
    fun testStrictAlgoSpeakOnlyPolicyNoEnglishToggle() {
        assertFalse(
            "AlgoSpeakCopy.kt must be deleted permanently",
            findFile("src/main/java/com/specttre404/lastxwave/ui/common/AlgoSpeakCopy.kt").exists(),
        )
        val mainActivity = findFile("src/main/java/com/specttre404/lastxwave/MainActivity.kt").readText()
        assertFalse("MainActivity must not provide LocalAlgoSpeakEnabled", mainActivity.contains("LocalAlgoSpeakEnabled"))

        val prefs = findFile("src/main/java/com/specttre404/lastxwave/data/local/SettingsPreferences.kt").readText()
        val keys = findFile("src/main/java/com/specttre404/lastxwave/data/local/SettingsPreferencesKeys.kt").readText()
        val vm = findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsViewModel.kt").readText()
        assertFalse("SettingsPreferences must not persist useAlgoSpeak", prefs.contains("useAlgoSpeak"))
        assertFalse("SettingsPreferencesKeys must not define USE_ALGO_SPEAK", keys.contains("USE_ALGO_SPEAK"))
        assertFalse("SettingsViewModel must not define setUseAlgoSpeak", vm.contains("setUseAlgoSpeak"))

        val settingsDir = findFile("src/main/java/com/specttre404/lastxwave/ui/settings")
        settingsDir.walk().filter { it.isFile && it.extension == "kt" }.forEach { f ->
            val text = f.readText()
            assertFalse("${f.name} must not expose Standard English copy toggle", text.contains("Copy Vibe (AlgoSpeak / Standard English)"))
            assertFalse("${f.name} must not reference AlgoSpeakCopy", text.contains("AlgoSpeakCopy"))
        }
    }

    @Test
    fun testAllSevenSkippedScreensAndTypographyPolishedWithZeroForbiddenTokens() {
        val screens = listOf(
            "src/main/java/com/specttre404/lastxwave/ui/feed/FeedScreen.kt",
            "src/main/java/com/specttre404/lastxwave/ui/search/SearchScreen.kt",
            "src/main/java/com/specttre404/lastxwave/ui/playlist/PlaylistScreen.kt",
            "src/main/java/com/specttre404/lastxwave/ui/settings/DownloadsScreen.kt",
            "src/main/java/com/specttre404/lastxwave/ui/album/AlbumDetailScreen.kt",
            "src/main/java/com/specttre404/lastxwave/ui/playlist/PlaylistDetailScreen.kt",
            "src/main/java/com/specttre404/lastxwave/ui/artist/ArtistDetailScreen.kt",
        )
        screens.forEach { path ->
            val file = findFile(path)
            assertTrue("$path must exist", file.exists())
            val text = file.readText()
            assertTrue("$path must retain opaque/translucent .background( floor", text.contains(".background("))
            assertFalse("$path must contain ZERO AIGC", text.contains("AIGC"))
            assertFalse("$path must contain ZERO Generative AI", text.contains("Generative AI"))
            assertFalse("$path must contain ZERO standalone HDR", Regex("\\bHDR\\b").containsMatchIn(text))
        }

        val typeText = findFile("src/main/java/com/specttre404/lastxwave/ui/theme/Type.kt").readText()
        assertTrue("Type.kt must keep LineHeightStyle.Mode.PerLine", typeText.contains("LineHeightStyle.Mode.PerLine"))
        assertTrue("Type.kt must give PlayerTitleStyle 30.sp lineHeight for 1.15x density safety", typeText.contains("lineHeight = 30.sp"))
        assertTrue("Type.kt must match Inter opticalSize across body/label tiers", typeText.contains("opticalSize = 16f") && typeText.contains("opticalSize = 13f"))

        val feedText = findFile("src/main/java/com/specttre404/lastxwave/ui/feed/FeedScreen.kt").readText()
        assertTrue("FeedScreen must use crisp AlgoSpeak empty state", feedText.contains("Scout your next obsession"))
        val playlistText = findFile("src/main/java/com/specttre404/lastxwave/ui/playlist/PlaylistScreen.kt").readText()
        assertTrue("PlaylistScreen must use Crates AlgoSpeak title", playlistText.contains("title = \"Crates\""))
        val albumText = findFile("src/main/java/com/specttre404/lastxwave/ui/album/AlbumDetailScreen.kt").readText()
        assertTrue("AlbumDetailScreen must use OLED-safe ambient artwork shadow", albumText.contains("if (isPitchBlackAlbum) Color.Black"))
    }

    @Test
    fun testThreeMonolithModularizationCompleteAndUnderLineBudgets() {
        val extracted = listOf(
            "src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAboutSection.kt",
            "src/main/java/com/specttre404/lastxwave/ui/settings/SettingsIntegrationsSection.kt",
            "src/main/java/com/specttre404/lastxwave/ui/settings/SettingsSystemDiagnosticsSection.kt",
            "src/main/java/com/specttre404/lastxwave/ui/player/FullPlayerControlsAndDock.kt",
            "src/main/java/com/specttre404/lastxwave/ui/player/FullPlayerTopAndArtworkStage.kt",
            "src/main/java/com/specttre404/lastxwave/playback/MusicPlayerSleepAndSponsorOps.kt",
            "src/main/java/com/specttre404/lastxwave/playback/MusicPlayerAutomixDelegate.kt",
            "src/main/java/com/specttre404/lastxwave/playback/MusicPlayerStreamResolver.kt",
        )
        extracted.forEach { path ->
            val f = findFile(path)
            assertTrue("Extracted sibling file must exist: $path", f.exists())
            assertTrue("Extracted sibling file must be non-trivial: $path", f.readLines().size > 200)
        }

        val settingsLines = findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt").readLines().size
        val playerHostLines = findFile("src/main/java/com/specttre404/lastxwave/ui/player/PlayerHost.kt").readLines().size
        val musicPlayerLines = findFile("src/main/java/com/specttre404/lastxwave/playback/MusicPlayer.kt").readLines().size

        assertTrue("SettingsScreen.kt must be < 2000 lines (was $settingsLines)", settingsLines < 2000)
        assertTrue("PlayerHost.kt must be < 2000 lines (was $playerHostLines)", playerHostLines < 2000)
        assertTrue("MusicPlayer.kt must be < 3200 lines (was $musicPlayerLines)", musicPlayerLines < 3200)

        val aboutText = findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAboutSection.kt").readText()
        assertFalse("SettingsAboutSection appVersionName fallback must not be stale 1.2.1", aboutText.contains("\"1.2.1\""))
        assertTrue("SettingsAboutSection appVersionName fallback must be 2.8", aboutText.contains("\"2.8\""))
    }
}
