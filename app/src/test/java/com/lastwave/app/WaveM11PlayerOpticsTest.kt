package com.lastwave.app

import com.lastwave.app.ui.theme.DisplayCapabilities
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveM11PlayerOpticsTest {

    @Test
    fun testDisplayCapabilities_ResolveTargetBitDepthFromHdrTypes() {
        // Dolby Vision (1) -> 12-bit
        val dolbyDepth = DisplayCapabilities.resolveTargetBitDepthFromHdrTypes(intArrayOf(1, 2), supportsWideColor = true, sdkInt = 34)
        assertEquals(12, dolbyDepth)

        // HDR10+ (4) on API 34+ -> 12-bit
        val hdr10Plus34 = DisplayCapabilities.resolveTargetBitDepthFromHdrTypes(intArrayOf(4), supportsWideColor = true, sdkInt = 34)
        assertEquals(12, hdr10Plus34)

        // HDR10 (2) or HLG (3) -> 10-bit
        val hdr10Depth = DisplayCapabilities.resolveTargetBitDepthFromHdrTypes(intArrayOf(2), supportsWideColor = true, sdkInt = 33)
        assertEquals(10, hdr10Depth)

        // Wide Color only -> 10-bit
        val wideColorDepth = DisplayCapabilities.resolveTargetBitDepthFromHdrTypes(intArrayOf(), supportsWideColor = true, sdkInt = 34)
        assertEquals(10, wideColorDepth)

        // SDR -> 8-bit
        val sdrDepth = DisplayCapabilities.resolveTargetBitDepthFromHdrTypes(intArrayOf(), supportsWideColor = false, sdkInt = 34)
        assertEquals(8, sdrDepth)
    }

    @Test
    fun testWaveM11A_SourceGuardrails() {
        val themeFile = File("src/main/java/com/lastwave/app/ui/theme/Theme.kt")
        assertTrue("Theme.kt must exist", themeFile.exists())
        val themeText = themeFile.readText()
        assertTrue("Theme.kt must call boostAccentForWideGamut", themeText.contains("boostAccentForWideGamut("))

        val playerHostFile = File("src/main/java/com/lastwave/app/ui/player/PlayerHost.kt")
        assertTrue("PlayerHost.kt must exist", playerHostFile.exists())
        val playerHostText = playerHostFile.readText()
        assertTrue("PlayerHost must pass lyricsAnimation to ModernLyricsPanel", playerHostText.contains("lyricsAnimation = lyricsAnimation"))
        assertFalse("PlayerHost must not have duplicate PlayerModeButton shuffle row in PlayerUtilityControls", playerHostText.contains("description = if (state.shuffleEnabled)"))

        val miniPlayerFile = File("src/main/java/com/lastwave/app/ui/player/ExpressiveMiniPlayer.kt")
        assertTrue("ExpressiveMiniPlayer.kt must exist", miniPlayerFile.exists())
        val miniText = miniPlayerFile.readText()
        assertTrue("ExpressiveMiniPlayer must render PlayingWaveBars", miniText.contains("PlayingWaveBars("))
        assertTrue("ExpressiveMiniPlayer must drive drag offset via animatedOffsetX.value", miniText.contains("animatedOffsetX.value"))

        val typeFile = File("src/main/java/com/lastwave/app/ui/theme/Type.kt")
        assertTrue("Type.kt must exist", typeFile.exists())
        val typeText = typeFile.readText()
        assertTrue("Type.kt must preserve LineHeightStyle.Mode.PerLine", typeText.contains("LineHeightStyle.Mode.PerLine"))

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
