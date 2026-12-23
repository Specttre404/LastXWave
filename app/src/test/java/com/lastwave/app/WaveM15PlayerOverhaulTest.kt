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
        assertFalse("PlayerHost must not contain Linguistics & Romaji", hostText.contains("Linguistics & Romaji"))

        val surroundMatches = Regex("""Text\("Surround Virtualizer"\)""").findAll(hostText).count()
        assertEquals("PlayerHost must contain ZERO Text(\"Surround Virtualizer\") labels", 0, surroundMatches)

        val lyricsFile = File("src/main/java/com/lastwave/app/ui/player/ModernLyricsView.kt")
        assertTrue("ModernLyricsView.kt must exist", lyricsFile.exists())
        val lyricsText = lyricsFile.readText()
        assertTrue("ModernLyricsView must contain APPLE_FLUID", lyricsText.contains("APPLE_FLUID"))
        assertTrue("ModernLyricsView must contain CINEMATIC_BLUR", lyricsText.contains("CINEMATIC_BLUR"))
        assertTrue("ModernLyricsView must contain KINETIC_SLIDE", lyricsText.contains("KINETIC_SLIDE"))
        assertTrue("ModernLyricsView must contain CARD_POP", lyricsText.contains("CARD_POP"))

        val miniFile = File("src/main/java/com/lastwave/app/ui/player/ExpressiveMiniPlayer.kt")
        assertTrue("ExpressiveMiniPlayer.kt must exist", miniFile.exists())
        val miniText = miniFile.readText()
        assertTrue("ExpressiveMiniPlayer must read seekbarStyle", miniText.contains("seekbarStyle"))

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
