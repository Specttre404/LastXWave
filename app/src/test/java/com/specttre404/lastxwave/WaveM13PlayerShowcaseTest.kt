package com.specttre404.lastxwave

import com.specttre404.lastxwave.data.local.LyricsAnimation
import com.specttre404.lastxwave.data.local.SeekbarStyle
import com.specttre404.lastxwave.ui.player.PrismSeekbarStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveM13PlayerShowcaseTest {

    @Test
    fun testWaveM13C_PlayerShowcaseAndGuardrails() {
        val modernLyricsFile = File("src/main/java/com/specttre404/lastxwave/ui/player/LyricsView.kt")
        assertTrue("LyricsView.kt must exist", modernLyricsFile.exists())
        val modernText = modernLyricsFile.readText()
        assertTrue("ModernLyricsView must handle APPLE_FLUID", modernText.contains("APPLE_FLUID"))
        assertTrue("ModernLyricsView must handle KINETIC_SLIDE", modernText.contains("KINETIC_SLIDE"))
        assertTrue("ModernLyricsView must handle CINEMATIC_BLUR", modernText.contains("CINEMATIC_BLUR"))
        assertTrue("ModernLyricsView must handle CARD_POP", modernText.contains("CARD_POP"))

        val seekbarFile = File("src/main/java/com/specttre404/lastxwave/ui/player/PrismSeekbar.kt")
        assertTrue("PrismSeekbar.kt must exist", seekbarFile.exists())
        val seekbarText = seekbarFile.readText()
        PrismSeekbarStyle.entries.forEach { st ->
            assertTrue("PrismSeekbar must handle ${st.name}", seekbarText.contains(st.name))
        }
        assertTrue("PrismSeekbar must read phaseState.value inside Canvas", seekbarText.contains("phaseState.value"))

        val backdropFile = File("src/main/java/com/specttre404/lastxwave/ui/player/PlayerBackgroundBackdrop.kt")
        assertTrue("PlayerBackgroundBackdrop.kt must exist", backdropFile.exists())
        val backdropText = backdropFile.readText()
        assertTrue("PlayerBackgroundBackdrop must preserve OLED short-circuit", backdropText.contains("isOled"))
        assertFalse("PlayerBackgroundBackdrop must purge legacy AMOLED_BLACK", backdropText.contains("AMOLED_BLACK"))
        assertFalse("PlayerBackgroundBackdrop must purge legacy PlayerBackgroundStyle", backdropText.contains("PlayerBackgroundStyle"))

        val hostText = (
            File("src/main/java/com/specttre404/lastxwave/ui/player/PlayerHost.kt").readText() +
                File("src/main/java/com/specttre404/lastxwave/ui/player/FullPlayerControlsAndDock.kt").readText() +
                File("src/main/java/com/specttre404/lastxwave/ui/player/FullPlayerTopAndArtworkStage.kt").readText()
            )
        val spatialCount = Regex("""Text\("3D Spatial"""").findAll(hostText).count()
        assertEquals("PlayerHost must contain exactly ONE Text(\"3D Spatial\")", 1, spatialCount)
        assertTrue("PlayerHost must handle iconOnly on Surround Virtualizer", hostText.contains("contentDescription = \"Surround Virtualizer\""))
        assertTrue("PlayerHost must handle iconOnly on Lo-Fi", hostText.contains("contentDescription = \"Lo-Fi\""))
        assertTrue("PlayerHost must handle iconOnly on Slowed + Reverb", hostText.contains("contentDescription = \"Slowed + Reverb\""))

        assertEquals(SeekbarStyle.ANDROID_18_M3E, SeekbarStyle.fromId("legacy_capsule"))
        assertEquals(LyricsAnimation.APPLE_FLUID, LyricsAnimation.fromId("legacy_pulse"))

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
