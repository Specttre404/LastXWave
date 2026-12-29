package com.lastwave.app

import com.lastwave.app.data.local.LyricsAnimation
import com.lastwave.app.data.local.PlayerBackgroundStyle
import com.lastwave.app.data.local.PlayerStyle
import com.lastwave.app.data.local.SeekbarStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveM15PlayerOverhaulTest {

    @Test
    fun testWaveM15A_EnumCountsAndPurgedSheets() {
        assertEquals(4, SeekbarStyle.entries.size)
        assertEquals(4, PlayerStyle.entries.size)
        assertEquals(3, PlayerBackgroundStyle.entries.size)
        assertTrue(LyricsAnimation.entries.size >= 4)

        val feedFile = File("src/main/java/com/lastwave/app/ui/feed/FeedScreen.kt")
        assertTrue("FeedScreen.kt must exist", feedFile.exists())
        val feedText = feedFile.readText()
        assertTrue("FeedScreen must read LocalPitchBlackOled.current", feedText.contains("LocalPitchBlackOled.current"))
        assertTrue("FeedScreen must use EEE, MMM d pattern", feedText.contains("EEE, MMM d"))
        assertFalse("FeedScreen must not contain bullet formattedDate in subtitle", feedText.contains("• \$formattedDate"))
        assertFalse("FeedScreen must not contain 0xFF00E5FF in Instant Radio hero", feedText.contains("0xFF00E5FF"))

        val searchFile = File("src/main/java/com/lastwave/app/ui/search/SearchScreen.kt")
        assertTrue("SearchScreen.kt must exist", searchFile.exists())
        assertTrue("SearchScreen must contain softWrap = false in SearchFilterPills", searchFile.readText().contains("softWrap = false"))

        val genreFile = File("src/main/java/com/lastwave/app/ui/search/GenreMoodSection.kt")
        assertTrue("GenreMoodSection.kt must exist", genreFile.exists())
        val genreText = genreFile.readText()
        assertEquals("GenreMoodSection must define 12 items in GENRE_ITEMS", 12, com.lastwave.app.ui.search.GENRE_ITEMS.size)
        assertTrue("GenreMoodSection must read LocalPitchBlackOled.current", genreText.contains("LocalPitchBlackOled.current"))

        val playerHostFile = File("src/main/java/com/lastwave/app/ui/player/PlayerHost.kt")
        assertTrue("PlayerHost.kt must exist", playerHostFile.exists())
        val hostText = (File("src/main/java/com/lastwave/app/ui/player/PlayerHost.kt").readText() + File("src/main/java/com/lastwave/app/ui/player/FullPlayerControlsAndDock.kt").readText() + File("src/main/java/com/lastwave/app/ui/player/FullPlayerTopAndArtworkStage.kt").readText())

        assertFalse("PlayerHost must not contain OreoTunes", hostText.contains("OreoTunes"))
        assertFalse("PlayerHost must not contain Cassette Deck", hostText.contains("Cassette Deck"))
        assertFalse("PlayerHost must not contain Orb Visualizer", hostText.contains("Orb Visualizer"))
        assertFalse("PlayerHost must not contain Vectorscope", hostText.contains("Vectorscope"))
        assertFalse("PlayerHost must not contain Camelot Wheel", hostText.contains("Camelot Wheel"))
        assertFalse("PlayerHost must not contain Key & BPM", hostText.contains("Key & BPM"))
        assertFalse("PlayerHost must not contain FLAC 24/192 hardcode", hostText.contains("FLAC 24/192"))
        assertFalse("PlayerHost must not contain .nowPlayingPulseRing(", hostText.contains(".nowPlayingPulseRing("))
        assertTrue("PlayerHost must pass activeColor = ambientColor to SeekBar", hostText.contains("activeColor = ambientColor"))
        assertTrue("PlayerHost must use wrapContentWidth() on quality pill", hostText.contains("wrapContentWidth()"))

        val settingsFile = File("src/main/java/com/lastwave/app/ui/settings/SettingsScreen.kt")
        assertTrue("SettingsScreen.kt must exist", settingsFile.exists())
        val settingsText = (File("src/main/java/com/lastwave/app/ui/settings/SettingsScreen.kt").readText() + File("src/main/java/com/lastwave/app/ui/settings/SettingsAboutSection.kt").readText() + File("src/main/java/com/lastwave/app/ui/settings/SettingsIntegrationsSection.kt").readText() + File("src/main/java/com/lastwave/app/ui/settings/SettingsSystemDiagnosticsSection.kt").readText()) +
            File("src/main/java/com/lastwave/app/ui/settings/SettingsPrivacyBlockerSection.kt").readText() +
            File("src/main/java/com/lastwave/app/ui/settings/SettingsAudioDspSection.kt").readText()
        val cardCount = Regex("""ExternalApiProvidersCard\s*\(""").findAll(settingsText).count()
        assertTrue("SettingsScreen must contain at least 2 occurrences of ExternalApiProvidersCard( (definition + live call site)", cardCount >= 2)
        assertTrue("SettingsScreen must contain Configure Gemini Key", settingsText.contains("Configure Gemini Key"))
        assertFalse("SettingsScreen must not contain dead MetroEInkTypographyStudioCard", settingsText.contains("MetroEInkTypographyStudioCard"))
        assertFalse("SettingsScreen must not gate API key field on currentProvider.requiresKey", settingsText.contains("if (currentProvider.requiresKey)"))
        assertTrue("SettingsScreen must use FlowRow for MBC presets", settingsText.contains("FlowRow"))
        assertTrue("SettingsScreen must contain Night Mode in MBC presets", settingsText.contains("\"Night Mode\""))
        assertFalse("SettingsScreen must not contain NIGHT MODE (8:1)", settingsText.contains("NIGHT MODE (8:1)"))
        assertFalse("SettingsScreen must not contain MIXER_BEHAVIOR_BIT_PERFECT", settingsText.contains("MIXER_BEHAVIOR_BIT_PERFECT"))
        assertFalse("SettingsScreen must not contain AudioFlinger", settingsText.contains("AudioFlinger"))

        val backdropFile = File("src/main/java/com/lastwave/app/ui/player/PlayerBackgroundBackdrop.kt")
        assertTrue("PlayerBackgroundBackdrop.kt must exist", backdropFile.exists())
        val backdropText = backdropFile.readText()
        assertFalse("PlayerBackgroundBackdrop must not contain heavy .blur(90.dp) in FLUID_GRADIENT", backdropText.contains(".blur(90.dp)"))
        assertFalse("PlayerBackgroundBackdrop must not contain unused pulseScale", backdropText.contains("val pulseScale"))
        assertTrue("PlayerBackgroundBackdrop must read phaseState.value inside draw block", backdropText.contains("phaseState.value"))

        val launchAnimFile = File("src/main/java/com/lastwave/app/ui/common/LaunchBrandAnimation.kt")
        assertTrue("LaunchBrandAnimation.kt must exist", launchAnimFile.exists())
        val animText = launchAnimFile.readText()
        assertTrue("LaunchBrandAnimation must guard minDim <= 1f", animText.contains("minDim <= 1f"))
        assertTrue("LaunchBrandAnimation must use PathMeasure", animText.contains("PathMeasure"))
        assertFalse("LaunchBrandAnimation must not read val p = progress.value in composition scope", animText.contains("val p = progress.value"))

        val prefsFile = File("src/main/java/com/lastwave/app/data/local/SettingsPreferences.kt")
        assertTrue("SettingsPreferences.kt must exist", prefsFile.exists())
        val prefsText = prefsFile.readText()
        assertFalse("SettingsPreferences must not contain MIXER_BEHAVIOR_BIT_PERFECT", prefsText.contains("MIXER_BEHAVIOR_BIT_PERFECT"))
        assertFalse("SettingsPreferences must not contain AudioFlinger", prefsText.contains("AudioFlinger"))

        val serviceFile = File("src/main/java/com/lastwave/app/playback/MusicPlaybackService.kt")
        assertTrue("MusicPlaybackService.kt must exist", serviceFile.exists())
        assertTrue("MusicPlaybackService must publish notification state", serviceFile.readText().contains("publishNotification(state"))

        val miniFile = File("src/main/java/com/lastwave/app/ui/player/ExpressiveMiniPlayer.kt")
        assertTrue("ExpressiveMiniPlayer.kt must exist", miniFile.exists())
        val miniText = miniFile.readText()
        assertTrue("ExpressiveMiniPlayer must branch when (seekbarStyle)", miniText.contains("when (seekbarStyle)"))
        assertFalse("ExpressiveMiniPlayer must contain ZERO 0xFF00E5FF", miniText.contains("0xFF00E5FF"))
        assertFalse("ExpressiveMiniPlayer must not contain unused isShimmerActive", miniText.contains("val isShimmerActive"))

        val seekbarFile = File("src/main/java/com/lastwave/app/ui/player/WavySeekBar.kt")
        assertTrue("WavySeekBar.kt must exist", seekbarFile.exists())
        val seekbarText = seekbarFile.readText()
        assertTrue("WavySeekBar must accept activeColor:", seekbarText.contains("activeColor:"))
        assertFalse("WavySeekBar must contain ZERO 0xFF00E5FF", seekbarText.contains("0xFF00E5FF"))

        val lyricsFile = File("src/main/java/com/lastwave/app/ui/player/LyricsView.kt")
        assertTrue("LyricsView.kt must exist", lyricsFile.exists())
        val lyricsText = lyricsFile.readText()
        assertTrue("LyricsView must contain LyricsSafety", lyricsText.contains("LyricsSafety"))
        assertTrue("LyricsView must contain translationX", lyricsText.contains("translationX"))
        assertTrue("LyricsView must contain WordByWordLyricLine", lyricsText.contains("WordByWordLyricLine"))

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
}

