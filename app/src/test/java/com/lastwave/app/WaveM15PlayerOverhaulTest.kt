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
        assertEquals(4, PlayerBackgroundStyle.entries.size)
        assertEquals(4, LyricsAnimation.entries.size)

        val playerHostFile = File("src/main/java/com/lastwave/app/ui/player/PlayerHost.kt")
        assertTrue("PlayerHost.kt must exist", playerHostFile.exists())
        val hostText = playerHostFile.readText()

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
        val settingsText = settingsFile.readText()
        val cardCount = Regex("""ExternalApiProvidersCard\s*\(""").findAll(settingsText).count()
        assertTrue("SettingsScreen must contain at least 2 occurrences of ExternalApiProvidersCard( (definition + live call site)", cardCount >= 2)
        assertTrue("SettingsScreen must contain Configure Gemini Key", settingsText.contains("Configure Gemini Key"))
        assertFalse("SettingsScreen must not contain dead MetroEInkTypographyStudioCard", settingsText.contains("MetroEInkTypographyStudioCard"))
        assertFalse("SettingsScreen must not gate API key field on currentProvider.requiresKey", settingsText.contains("if (currentProvider.requiresKey)"))
        assertTrue("SettingsScreen must use FlowRow for MBC presets", settingsText.contains("FlowRow"))
        assertFalse("SettingsScreen must not contain MIXER_BEHAVIOR_BIT_PERFECT", settingsText.contains("MIXER_BEHAVIOR_BIT_PERFECT"))
        assertFalse("SettingsScreen must not contain AudioFlinger", settingsText.contains("AudioFlinger"))

        val prefsFile = File("src/main/java/com/lastwave/app/data/local/SettingsPreferences.kt")
        assertTrue("SettingsPreferences.kt must exist", prefsFile.exists())
        val prefsText = prefsFile.readText()
        assertFalse("SettingsPreferences must not contain MIXER_BEHAVIOR_BIT_PERFECT", prefsText.contains("MIXER_BEHAVIOR_BIT_PERFECT"))
        assertFalse("SettingsPreferences must not contain AudioFlinger", prefsText.contains("AudioFlinger"))

        val serviceFile = File("src/main/java/com/lastwave/app/playback/MusicPlaybackService.kt")
        assertTrue("MusicPlaybackService.kt must exist", serviceFile.exists())
        assertTrue("MusicPlaybackService must pass artworkBitmap = artworkBitmap to updateState", serviceFile.readText().contains("artworkBitmap = artworkBitmap"))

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

        val lyricsFile = File("src/main/java/com/lastwave/app/ui/player/ModernLyricsView.kt")
        assertTrue("ModernLyricsView.kt must exist", lyricsFile.exists())
        val lyricsText = lyricsFile.readText()
        assertTrue("ModernLyricsView must contain Modifier.blur", lyricsText.contains("Modifier.blur"))
        assertTrue("ModernLyricsView must contain translationX", lyricsText.contains("translationX"))
        assertTrue("ModernLyricsView must contain RoundedCornerShape(18.dp)", lyricsText.contains("RoundedCornerShape(18.dp)"))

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
