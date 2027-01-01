package com.specttre404.lastxwave

import com.specttre404.lastxwave.data.local.LyricsAnimation
import com.specttre404.lastxwave.data.local.SeekbarStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveM15PlayerOverhaulTest {

    @Test
    fun testWaveM15A_EnumCountsAndPurgedSheets() {
        assertEquals(9, SeekbarStyle.entries.size)
        assertEquals(6, LyricsAnimation.entries.size)

        val feedFile = File("src/main/java/com/specttre404/lastxwave/ui/feed/FeedScreen.kt")
        assertTrue("FeedScreen.kt must exist", feedFile.exists())
        val feedText = feedFile.readText()
        assertTrue("FeedScreen must read LocalPitchBlackOled.current", feedText.contains("LocalPitchBlackOled.current"))
        assertTrue("FeedScreen must use EEE, MMM d pattern", feedText.contains("EEE, MMM d"))
        assertFalse("FeedScreen must not contain bullet formattedDate in subtitle", feedText.contains("• \$formattedDate"))
        assertFalse("FeedScreen must not contain 0xFF00E5FF in Instant Radio hero", feedText.contains("0xFF00E5FF"))

        val searchFile = File("src/main/java/com/specttre404/lastxwave/ui/search/SearchScreen.kt")
        assertTrue("SearchScreen.kt must exist", searchFile.exists())
        assertTrue("SearchScreen must contain softWrap = false in SearchFilterPills", searchFile.readText().contains("softWrap = false"))

        val genreFile = File("src/main/java/com/specttre404/lastxwave/ui/search/GenreMoodSection.kt")
        assertTrue("GenreMoodSection.kt must exist", genreFile.exists())
        val genreText = genreFile.readText()
        assertEquals("GenreMoodSection must define 12 items in GENRE_ITEMS", 12, com.specttre404.lastxwave.ui.search.GENRE_ITEMS.size)
        assertTrue("GenreMoodSection must read LocalPitchBlackOled.current", genreText.contains("LocalPitchBlackOled.current"))

        val hostText = (
            File("src/main/java/com/specttre404/lastxwave/ui/player/PlayerHost.kt").readText() +
                File("src/main/java/com/specttre404/lastxwave/ui/player/FullPlayerControlsAndDock.kt").readText() +
                File("src/main/java/com/specttre404/lastxwave/ui/player/FullPlayerTopAndArtworkStage.kt").readText()
            )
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

        val settingsText = (
            File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt").readText() +
                File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAboutSection.kt").readText() +
                File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsIntegrationsSection.kt").readText() +
                File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsSystemDiagnosticsSection.kt").readText() +
                File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsPrivacyBlockerSection.kt").readText() +
                File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAudioDspSection.kt").readText()
            )
        val cardCount = Regex("""ExternalApiProvidersCard\s*\(""").findAll(settingsText).count()
        assertTrue("SettingsScreen must contain ExternalApiProvidersCard(", cardCount >= 2)
        assertTrue("SettingsScreen must contain Configure Gemini Key", settingsText.contains("Configure Gemini Key"))
        assertFalse("SettingsScreen must not contain dead MetroEInkTypographyStudioCard", settingsText.contains("MetroEInkTypographyStudioCard"))
        assertFalse("SettingsScreen must not contain MIXER_BEHAVIOR_BIT_PERFECT", settingsText.contains("MIXER_BEHAVIOR_BIT_PERFECT"))
        assertFalse("SettingsScreen must not contain AudioFlinger", settingsText.contains("AudioFlinger"))

        val backdropText = File("src/main/java/com/specttre404/lastxwave/ui/player/PlayerBackgroundBackdrop.kt").readText()
        assertFalse("PlayerBackgroundBackdrop must not contain heavy .blur(90.dp)", backdropText.contains(".blur(90.dp)"))
        assertFalse("PlayerBackgroundBackdrop must not contain unused pulseScale", backdropText.contains("val pulseScale"))

        val serviceText = File("src/main/java/com/specttre404/lastxwave/playback/MusicPlaybackService.kt").readText()
        assertTrue("MusicPlaybackService must publish notification state", serviceText.contains("publishNotification(state"))

        val miniText = File("src/main/java/com/specttre404/lastxwave/ui/player/ExpressiveMiniPlayer.kt").readText()
        assertFalse("ExpressiveMiniPlayer must contain ZERO 0xFF00E5FF", miniText.contains("0xFF00E5FF"))
        assertFalse("ExpressiveMiniPlayer must not contain unused isShimmerActive", miniText.contains("val isShimmerActive"))

        val seekbarText = File("src/main/java/com/specttre404/lastxwave/ui/player/PrismSeekbar.kt").readText()
        assertTrue("PrismSeekbar must accept activeColor:", seekbarText.contains("activeColor:"))
        assertFalse("PrismSeekbar must contain ZERO 0xFF00E5FF", seekbarText.contains("0xFF00E5FF"))

        val lyricsText = File("src/main/java/com/specttre404/lastxwave/ui/player/LyricsView.kt").readText()
        assertTrue("LyricsView must contain LyricsSafety", lyricsText.contains("LyricsSafety"))
        assertTrue("LyricsView must contain translationX", lyricsText.contains("translationX"))
        assertTrue("LyricsView must contain WordByWordLyricLine", lyricsText.contains("WordByWordLyricLine"))
    }
}
