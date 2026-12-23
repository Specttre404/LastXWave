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
        assertTrue("PlayerHost must call .nowPlayingPulseRing(", hostText.contains(".nowPlayingPulseRing("))

        val widgetFile = File("src/main/java/com/lastwave/app/ui/widget/LastWaveGlanceWidgets.kt")
        assertTrue("LastWaveGlanceWidgets.kt must exist", widgetFile.exists())
        val widgetText = widgetFile.readText()
        assertTrue("Glance widget must use SizeMode.Responsive", widgetText.contains("SizeMode.Responsive"))
        assertFalse("Glance widget must not contain static PAUSED · Direct DAC hardcode", widgetText.contains("PAUSED · Direct DAC"))

        val widgetInfoFile = File("src/main/res/xml/compact_player_widget_info.xml")
        assertTrue("compact_player_widget_info.xml must exist", widgetInfoFile.exists())
        assertTrue("Widget info XML must wire previewLayout", widgetInfoFile.readText().contains("previewLayout=\"@layout/widget_player_preview\""))

        val backdropFile = File("src/main/java/com/lastwave/app/ui/player/PlayerBackgroundBackdrop.kt")
        assertTrue("PlayerBackgroundBackdrop.kt must exist", backdropFile.exists())
        assertFalse("PlayerBackgroundBackdrop must not contain heavy .blur(90.dp) in FLUID_GRADIENT", backdropFile.readText().contains(".blur(90.dp)"))

        val launchAnimFile = File("src/main/java/com/lastwave/app/ui/common/LaunchBrandAnimation.kt")
        assertTrue("LaunchBrandAnimation.kt must exist", launchAnimFile.exists())
        val animText = launchAnimFile.readText()
        assertTrue("LaunchBrandAnimation must guard minDim <= 1f", animText.contains("minDim <= 1f"))
        assertTrue("LaunchBrandAnimation must use PathMeasure", animText.contains("PathMeasure"))

        val lyricsFile = File("src/main/java/com/lastwave/app/ui/player/ModernLyricsView.kt")
        assertTrue("ModernLyricsView.kt must exist", lyricsFile.exists())
        val lyricsText = lyricsFile.readText()
        assertTrue("ModernLyricsView must contain APPLE_FLUID", lyricsText.contains("APPLE_FLUID"))
        assertTrue("ModernLyricsView must contain CINEMATIC_BLUR", lyricsText.contains("CINEMATIC_BLUR"))
        assertTrue("ModernLyricsView must contain KINETIC_SLIDE", lyricsText.contains("KINETIC_SLIDE"))
        assertTrue("ModernLyricsView must contain CARD_POP", lyricsText.contains("CARD_POP"))

        val seekbarFile = File("src/main/java/com/lastwave/app/ui/player/WavySeekBar.kt")
        assertTrue("WavySeekBar.kt must exist", seekbarFile.exists())
        assertTrue("WavySeekBar must reuse wavePath = remember { Path() }", seekbarFile.readText().contains("wavePath = remember { Path() }"))

        val shellFile = File("src/main/java/com/lastwave/app/ui/shell/MainShell.kt")
        assertTrue("MainShell.kt must exist", shellFile.exists())
        assertTrue("MainShell must pass seekbarStyle to ExpressiveMiniPlayer", shellTextPass(shellFile.readText()))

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

    private fun shellTextPass(text: String): Boolean = text.contains("seekbarStyle = misc.seekbarStyle")
}
