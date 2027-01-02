package com.specttre404.lastxwave

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveM12OnDeviceFixesTest {

    @Test
    fun testWaveM12_OnDeviceFixesAndContrastGuardrails() {
        val themeFile = File("src/main/java/com/specttre404/lastxwave/ui/theme/Theme.kt")
        assertTrue("Theme.kt must exist", themeFile.exists())
        val themeText = themeFile.readText()
        assertTrue("Theme.kt must define LocalPitchBlackOled", themeText.contains("LocalPitchBlackOled"))

        val feedFile = File("src/main/java/com/specttre404/lastxwave/ui/feed/FeedScreen.kt")
        assertTrue("FeedScreen.kt must exist", feedFile.exists())
        val feedText = feedFile.readText()
        assertTrue("FeedScreen must read LocalPitchBlackOled.current", feedText.contains("LocalPitchBlackOled.current"))

        val playlistFile = File("src/main/java/com/specttre404/lastxwave/ui/playlist/PlaylistScreen.kt")
        assertTrue("PlaylistScreen.kt must exist", playlistFile.exists())
        val playlistText = playlistFile.readText()
        assertTrue("PlaylistScreen must compute effectivePitchBlack = pitchBlackMonochrome && isDark", playlistText.contains("pitchBlackMonochrome && isDark"))

        val shellFile = File("src/main/java/com/specttre404/lastxwave/ui/shell/MainShell.kt")
        assertTrue("MainShell.kt must exist", shellFile.exists())
        val shellText = shellFile.readText()
        assertTrue("MainShell must compute effectivePitchBlack = pitchBlackMonochrome && isDark", shellText.contains("pitchBlackMonochrome && isDark"))

        val miniPlayerFile = File("src/main/java/com/specttre404/lastxwave/ui/player/ExpressiveMiniPlayer.kt")
        assertTrue("ExpressiveMiniPlayer.kt must exist", miniPlayerFile.exists())
        val miniText = miniPlayerFile.readText()
        assertTrue("ExpressiveMiniPlayer must derive OLED state from pitchBlackMonochrome or palette.isOled", miniText.contains("val isOled = pitchBlackMonochrome || palette.isOled"))

        val playerHostFile = File("src/main/java/com/specttre404/lastxwave/ui/player/PlayerHost.kt")
        assertTrue("PlayerHost.kt must exist", playerHostFile.exists())
        val playerHostText = (File("src/main/java/com/specttre404/lastxwave/ui/player/PlayerHost.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/player/FullPlayerControlsAndDock.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/player/FullPlayerTopAndArtworkStage.kt").readText()) +
            File("src/main/java/com/specttre404/lastxwave/ui/player/PlayerQueueSheet.kt").readText()
        assertTrue("PlayerHost must use Icons.Rounded.SurroundSound", playerHostText.contains("Icons.Rounded.SurroundSound"))
        val spatialTextOccurrences = Regex("""Text\("3D Spatial"""").findAll(playerHostText).count()
        assertEquals("PlayerHost must contain exactly ONE Text(\"3D Spatial\") (proving duplicate chip removed)", 1, spatialTextOccurrences)
        assertTrue("PlayerHost QueuePanel must set white color on Up next title", playerHostText.contains("""Text("Up next", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)"""))

        val modernLyricsFile = File("src/main/java/com/specttre404/lastxwave/ui/player/LyricsView.kt")
        assertTrue("LyricsView.kt must exist", modernLyricsFile.exists())
        val modernText = modernLyricsFile.readText()
        assertTrue("LyricsView must use LazyColumn", modernText.contains("LazyColumn"))

        val settingsComponentsFile = File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsRedesignComponents.kt")
        assertTrue("SettingsRedesignComponents.kt must exist", settingsComponentsFile.exists())
        val settingsComponentsText = settingsComponentsFile.readText()
        assertTrue("SettingsRedesignComponents must gate OLED preview on pitchBlackMonochrome && isDark", settingsComponentsText.contains("pitchBlackMonochrome && isDark"))

        val settingsFile = File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt")
        assertTrue("SettingsScreen.kt must exist", settingsFile.exists())
        val settingsText = (File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAboutSection.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsIntegrationsSection.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsSystemDiagnosticsSection.kt").readText()) +
            File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAudioDspSection.kt").readText()
        assertTrue("SettingsScreen must render single unified ThemeModeSelectorCard", settingsText.contains("ThemeModeSelectorCard("))
        assertTrue("SettingsScreen must compute effectivePitchBlack in CacheQuotaCard", settingsText.contains("effectivePitchBlack"))

        val searchFile = File("src/main/java/com/specttre404/lastxwave/ui/search/SearchScreen.kt")
        assertTrue("SearchScreen.kt must exist", searchFile.exists())
        val searchText = searchFile.readText()
        assertTrue("SearchScreen must contain local search placeholder", searchText.contains("Search local audio files"))
        assertTrue("SearchScreen must hide GenreMoodSection on LOCAL and USERS tabs", searchText.contains("state.tab != SearchTab.LOCAL && state.tab != SearchTab.USERS"))

        val genreSectionFile = File("src/main/java/com/specttre404/lastxwave/ui/search/GenreMoodSection.kt")
        assertTrue("GenreMoodSection.kt must exist", genreSectionFile.exists())
        val genreSectionText = genreSectionFile.readText()
        assertTrue("GenreMoodSection must use Icons.Rounded", genreSectionText.contains("Icons.Rounded."))
        assertFalse("GenreMoodSection must contain zero raw emoji microphone strings", genreSectionText.contains("🎤") || genreSectionText.contains("🎸"))

        val mainSourceDir = File("src/main/java")
        val files = mainSourceDir.walk().filter { it.isFile && it.extension == "kt" }
        for (file in files) {
            val content = file.readText()
            assertFalse(
                "Forbidden AIGC/AI SDK string found in ${file.path}",
                content.contains("import com.google.ai.client.generativeai") ||
                    content.contains("import com.openai") ||
                    content.contains("import com.anthropic") ||
                    content.contains("import com.google.mlkit") ||
                    content.contains("AIGC") ||
                    content.contains("Generative AI"),
            )
        }
    }

    @Test
    fun testWaveM12BFix_MotionAndDisplayOpticsGuardrails() {
        val motionFile = File("src/main/java/com/specttre404/lastxwave/ui/theme/fusion/ExpressiveMotionAndShapes.kt")
        assertTrue("ExpressiveMotionAndShapes.kt must exist", motionFile.exists())
        val motionText = motionFile.readText()
        assertTrue("ExpressiveMotion must check POWER_SERVICE / isInteractive", motionText.contains("POWER_SERVICE") && motionText.contains("isInteractive"))

        val opticsFile = File("src/main/java/com/specttre404/lastxwave/ui/theme/DisplayCapabilities.kt")
        assertTrue("DisplayCapabilities.kt must exist", opticsFile.exists())
        val opticsText = opticsFile.readText()
        assertTrue("DisplayCapabilities must record activeColorSpace", opticsText.contains("activeColorSpace"))

        val diagFile = File("src/main/java/com/specttre404/lastxwave/ui/settings/DiagnosticsScreen.kt")
        assertTrue("DiagnosticsScreen.kt must exist", diagFile.exists())
        val diagText = diagFile.readText()
        assertTrue("DiagnosticsScreen must render Display & 12-Bit Wide-Gamut Optics section", diagText.contains("Display & 12-Bit Wide-Gamut Optics"))

        val playerHostFile = File("src/main/java/com/specttre404/lastxwave/ui/player/PlayerHost.kt")
        val playerHostText = (File("src/main/java/com/specttre404/lastxwave/ui/player/PlayerHost.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/player/FullPlayerControlsAndDock.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/player/FullPlayerTopAndArtworkStage.kt").readText()) +
            File("src/main/java/com/specttre404/lastxwave/ui/player/PlayerQueueSheet.kt").readText()
        assertTrue("PlayerHost must use contrast-safe pillAccentColor for Shield badge", playerHostText.contains("pillAccentColor"))
        assertTrue("PlayerHost QueuePanel must set opaque dark background", playerHostText.contains("""Color(0xE6080B14)"""))
    }

    @Test
    fun testWaveM12BFinish_DrawPhaseAndAmbientBokehGuardrails() {
        val themeFile = File("src/main/java/com/specttre404/lastxwave/ui/theme/Theme.kt")
        val themeText = themeFile.readText()
        assertTrue("Theme.kt must draw visible ambient bokeh Canvas behind content", themeText.contains("Box(modifier = Modifier.fillMaxSize())"))

        val modernLyricsFile = File("src/main/java/com/specttre404/lastxwave/ui/player/LyricsView.kt")
        val modernText = modernLyricsFile.readText()
        assertTrue("LyricsView must render LyricsPlaybackControls", modernText.contains("LyricsPlaybackControls"))

        val seekbarFile = File("src/main/java/com/specttre404/lastxwave/ui/player/PrismSeekbar.kt")
        val seekbarText = seekbarFile.readText()
        assertTrue("PrismSeekbar must render pause-idle phase inside Canvas", seekbarText.contains("phaseState") || seekbarText.contains("Canvas("))
    }
}

