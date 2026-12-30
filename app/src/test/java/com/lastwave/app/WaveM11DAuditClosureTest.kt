package com.lastwave.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveM11DAuditClosureTest {

    @Test
    fun testWaveM11D_AuditClosureGuardrails() {
        val backdropFile = File("src/main/java/com/lastwave/app/ui/player/PlayerBackgroundBackdrop.kt")
        assertTrue("PlayerBackgroundBackdrop.kt must exist", backdropFile.exists())
        val backdropText = backdropFile.readText()
        assertTrue("PlayerBackgroundBackdrop must contains pitchBlackMonochrome short-circuit", backdropText.contains("if (pitchBlackMonochrome)"))

        val playerHostFile = File("src/main/java/com/lastwave/app/ui/player/PlayerHost.kt")
        assertTrue("PlayerHost.kt must exist", playerHostFile.exists())
        val playerHostText = (File("src/main/java/com/lastwave/app/ui/player/PlayerHost.kt").readText() + File("src/main/java/com/lastwave/app/ui/player/FullPlayerControlsAndDock.kt").readText() + File("src/main/java/com/lastwave/app/ui/player/FullPlayerTopAndArtworkStage.kt").readText())
        assertTrue("PlayerHost must guard vertical scrim with !pitchBlackMonochrome", playerHostText.contains("if (!pitchBlackMonochrome)"))
        assertTrue("PlayerHost must compute dynamic artworkCorner", playerHostText.contains("artworkCorner"))

        val seekbarFile = File("src/main/java/com/lastwave/app/ui/player/WavySeekBar.kt")
        assertTrue("WavySeekBar.kt must exist", seekbarFile.exists())
        val seekbarText = seekbarFile.readText()
        assertTrue("WavySeekBar must read LocalReducedMotion.current", seekbarText.contains("LocalReducedMotion.current"))
        assertTrue("WavySeekBar must read rememberIsScreenOn()", seekbarText.contains("rememberIsScreenOn()"))

        val typeFile = File("src/main/java/com/lastwave/app/ui/theme/Type.kt")
        assertTrue("Type.kt must exist", typeFile.exists())
        val typeText = typeFile.readText()
        assertTrue("Type.kt must set includeFontPadding = false", typeText.contains("includeFontPadding = false"))
        assertTrue("Type.kt must preserve LineHeightStyle.Mode.PerLine", typeText.contains("LineHeightStyle.Mode.PerLine"))
        assertTrue("Type.kt must define SystemTypography with FontFamily.Default", typeText.contains("FontFamily.Default"))

        val themeFile = File("src/main/java/com/lastwave/app/ui/theme/Theme.kt")
        assertTrue("Theme.kt must exist", themeFile.exists())
        val themeText = themeFile.readText()
        assertTrue("Theme.kt must gate boostAccentForWideGamut on !themeState.pitchBlackMonochrome", themeText.contains("!themeState.pitchBlackMonochrome"))
        assertTrue("Theme.kt must select typography using useCustomFont", themeText.contains("if (!themeState.useCustomFont) SystemTypography") && themeText.contains("buildAppTypography(themeState.selectedFontFamily)"))

        val settingsComponentsFile = File("src/main/java/com/lastwave/app/ui/settings/SettingsRedesignComponents.kt")
        assertTrue("SettingsRedesignComponents.kt must exist", settingsComponentsFile.exists())
        val settingsText = settingsComponentsFile.readText()
        assertTrue("SettingsRedesignComponents must apply rimSpecularAlpha and sliderIntensity", settingsText.contains("opticsProfile.rimSpecularAlpha") && settingsText.contains("sliderIntensity"))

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

