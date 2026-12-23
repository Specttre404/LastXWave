package com.lastwave.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveM13PlayerShowcaseTest {

    @Test
    fun testWaveM13C_PlayerShowcaseAndGuardrails() {
        val modernLyricsFile = File("src/main/java/com/lastwave/app/ui/player/ModernLyricsView.kt")
        assertTrue("ModernLyricsView.kt must exist", modernLyricsFile.exists())
        val modernText = modernLyricsFile.readText()
        assertTrue("ModernLyricsView must handle APPLE_FLUID", modernText.contains("APPLE_FLUID"))
        assertTrue("ModernLyricsView must handle KARAOKE_PULSE", modernText.contains("KARAOKE_PULSE"))
        assertTrue("ModernLyricsView must handle KINETIC_SLIDE", modernText.contains("KINETIC_SLIDE"))
        assertTrue("ModernLyricsView must handle CINEMATIC_BLUR", modernText.contains("CINEMATIC_BLUR"))
        assertTrue("ModernLyricsView must handle LOSSLESS_GLOW", modernText.contains("LOSSLESS_GLOW"))
        assertTrue("ModernLyricsView must handle CARD_POP", modernText.contains("CARD_POP"))
        assertTrue("ModernLyricsView must handle APPLE_ZOOM", modernText.contains("APPLE_ZOOM"))
        assertTrue("ModernLyricsView must handle MINIMAL_WAVE", modernText.contains("MINIMAL_WAVE"))

        val seekbarFile = File("src/main/java/com/lastwave/app/ui/player/WavySeekBar.kt")
        assertTrue("WavySeekBar.kt must exist", seekbarFile.exists())
        val seekbarText = seekbarFile.readText()
        assertTrue("WavySeekBar must handle WAVY_FLUID", seekbarText.contains("WAVY_FLUID"))
        assertTrue("WavySeekBar must handle CAPSULE_PILL", seekbarText.contains("CAPSULE_PILL"))
        assertTrue("WavySeekBar must handle STUDIO_CONSOLE", seekbarText.contains("STUDIO_CONSOLE"))
        assertTrue("WavySeekBar must handle SEGMENTED_DASH", seekbarText.contains("SEGMENTED_DASH"))
        assertTrue("WavySeekBar must handle MINIMAL_PILL", seekbarText.contains("MINIMAL_PILL"))
        assertTrue("WavySeekBar must handle PRISM_SPECTRUM", seekbarText.contains("PRISM_SPECTRUM"))
        assertTrue("WavySeekBar must handle NUVIA_WAVEFORM", seekbarText.contains("NUVIA_WAVEFORM"))
        assertTrue("WavySeekBar must read phaseState.value inside Canvas", seekbarText.contains("phaseState.value"))

        val backdropFile = File("src/main/java/com/lastwave/app/ui/player/PlayerBackgroundBackdrop.kt")
        assertTrue("PlayerBackgroundBackdrop.kt must exist", backdropFile.exists())
        val backdropText = backdropFile.readText()
        assertTrue("PlayerBackgroundBackdrop must preserve pitchBlackMonochrome short-circuit", backdropText.contains("if (pitchBlackMonochrome)"))
        assertTrue("PlayerBackgroundBackdrop must handle AMOLED_BLACK", backdropText.contains("AMOLED_BLACK"))
        assertTrue("PlayerBackgroundBackdrop must handle BLURRED_GLASS", backdropText.contains("BLURRED_GLASS"))
        assertTrue("PlayerBackgroundBackdrop must handle HDR_VIVID", backdropText.contains("HDR_VIVID"))
        assertTrue("PlayerBackgroundBackdrop must handle FLUID_GRADIENT", backdropText.contains("FLUID_GRADIENT"))
        assertTrue("PlayerBackgroundBackdrop must handle AMBIENT_GLOW", backdropText.contains("AMBIENT_GLOW"))
        assertTrue("PlayerBackgroundBackdrop must handle DYNAMIC_HARMONY", backdropText.contains("DYNAMIC_HARMONY"))
        assertTrue("PlayerBackgroundBackdrop must handle DYNAMIC_MONET", backdropText.contains("DYNAMIC_MONET"))
        assertTrue("PlayerBackgroundBackdrop must handle PRISM_SPECTRUM", backdropText.contains("PRISM_SPECTRUM"))

        val playerHostFile = File("src/main/java/com/lastwave/app/ui/player/PlayerHost.kt")
        assertTrue("PlayerHost.kt must exist", playerHostFile.exists())
        val hostText = playerHostFile.readText()
        val spatialCount = Regex("""Text\("3D Spatial"""").findAll(hostText).count()
        assertEquals("PlayerHost must contain exactly ONE Text(\"3D Spatial\")", 1, spatialCount)
        assertTrue("PlayerHost must handle iconOnly on Surround Virtualizer", hostText.contains("contentDescription = \"Surround Virtualizer\""))
        assertTrue("PlayerHost must handle iconOnly on Lo-Fi", hostText.contains("contentDescription = \"Lo-Fi\""))
        assertTrue("PlayerHost must handle iconOnly on Slowed + Reverb", hostText.contains("contentDescription = \"Slowed + Reverb\""))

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
