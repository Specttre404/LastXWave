package com.specttre404.lastxwave.ui.theme

import com.specttre404.lastxwave.ui.theme.fusion.SmartLightSensing
import com.specttre404.lastxwave.ui.theme.fusion.SyncreticThemeTokens
import com.specttre404.lastxwave.ui.theme.fusion.TranslucentMaterialStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveM9SyncreticThemeTest {

    @Test
    fun testSyncreticThemeTokens_NinePillarsSumTo100Percent() {
        val pillars = SyncreticThemeTokens.OsPillars
        assertEquals(9, pillars.size)

        val totalWeight = SyncreticThemeTokens.totalWeightSum()
        assertEquals(100.00f, totalWeight, 0.001f)

        assertEquals("Harmonic Glass", SyncreticThemeTokens.DESIGN_LANGUAGE_NAME)
        assertEquals(240, SyncreticThemeTokens.TARGET_FRAME_RATE_HZ)
        assertEquals(4.16f, SyncreticThemeTokens.FRAME_BUDGET_MS, 0.001f)
    }

    @Test
    fun testTranslucentMaterialStyle_ProducesDistinctOpticsProfiles() {
        assertEquals(3, TranslucentMaterialStyle.entries.size)

        val realistic = TranslucentMaterialStyle.REALISTIC.opticsProfile(clarity = 0.5f, tintBalance = 0.5f)
        val natural = TranslucentMaterialStyle.NATURAL.opticsProfile(clarity = 0.5f, tintBalance = 0.5f)
        val soft = TranslucentMaterialStyle.SOFT.opticsProfile(clarity = 0.5f, tintBalance = 0.5f)

        assertNotNull(realistic)
        assertNotNull(natural)
        assertNotNull(soft)

        assertTrue(realistic.refractionStrength > natural.refractionStrength)
        assertTrue(natural.refractionStrength > soft.refractionStrength)
        assertTrue(soft.blurRadiusDp > natural.blurRadiusDp)
    }

    @Test
    fun testGlassTintBalance_Clamping() {
        val min = (-0.5f).coerceIn(0.0f, 1.0f)
        val max = (1.5f).coerceIn(0.0f, 1.0f)
        val mid = (0.35f).coerceIn(0.0f, 1.0f)

        assertEquals(0.0f, min, 0.001f)
        assertEquals(1.0f, max, 0.001f)
        assertEquals(0.35f, mid, 0.001f)
    }

    @Test
    fun testSmartLightSensing_AdaptsContrastAcrossSurfaces() {
        val pitchBlack = SmartLightSensing.compute(0.5f, isDark = true, isPitchBlack = true)
        assertEquals(0.0f, pitchBlack.specularCatchlightAlpha, 0.001f)
        assertEquals(0.90f, pitchBlack.borderContrastAlpha, 0.001f)

        val darkSurface = SmartLightSensing.compute(0.2f, isDark = true, isPitchBlack = false)
        assertTrue(darkSurface.specularCatchlightAlpha > 0.0f)

        val brightSurface = SmartLightSensing.compute(0.9f, isDark = false, isPitchBlack = false)
        assertTrue(brightSurface.specularCatchlightAlpha > 0.0f)
    }

    @Test
    fun testZeroAigcOrAiSdkStringsInSourceCode() {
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
    fun testCallSitesWireOpticsAndSettingsFixes() {
        val playerHostFile = File("src/main/java/com/specttre404/lastxwave/ui/player/PlayerHost.kt")
        assertTrue(playerHostFile.exists())
        val playerHostText = playerHostFile.readText()
        assertTrue("PlayerHost must call SmartLightSensing.compute", playerHostText.contains("SmartLightSensing.compute("))
        assertTrue("PlayerHost must render Listening Brief", playerHostText.contains("ambientBriefEnabled"))
        assertTrue("PlayerHost must check pitchBlackMonochrome", playerHostText.contains("pitchBlackMonochrome"))

        val miniPlayerFile = File("src/main/java/com/specttre404/lastxwave/ui/player/ExpressiveMiniPlayer.kt")
        assertTrue(miniPlayerFile.exists())
        val miniPlayerText = miniPlayerFile.readText()
        assertTrue("ExpressiveMiniPlayer must honor LocalPrismSurfacePalette.current", miniPlayerText.contains("LocalPrismSurfacePalette.current"))
        assertTrue("ExpressiveMiniPlayer must check pitchBlackMonochrome", miniPlayerText.contains("pitchBlackMonochrome"))

        val settingsScreenFile = File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt")
        assertTrue(settingsScreenFile.exists())
        val settingsText = (File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAboutSection.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsIntegrationsSection.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsSystemDiagnosticsSection.kt").readText())
        assertTrue("SettingsScreen must wire pitchBlackMonochrome", settingsText.contains("pitchBlackMonochrome"))
        assertTrue("SettingsScreen must wire compactFourColumnGrid", settingsText.contains("compactFourColumnGrid"))
        assertTrue("SettingsScreen must wire ambientBriefEnabled", settingsText.contains("ambientBriefEnabled"))
        assertTrue("SettingsScreen must render LiquidGlassOpticsCard", settingsText.contains("LiquidGlassOpticsCard("))
        assertTrue("SettingsScreen must use 6 else 3 for ytRowCount", settingsText.contains("if (ytConnected) 6 else 3"))

        val redesignCompFile = File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsRedesignComponents.kt")
        assertTrue(redesignCompFile.exists())
        val redesignText = redesignCompFile.readText()
        assertTrue("SettingsRedesignComponents default NATURAL", redesignText.contains("TranslucentMaterialStyle.NATURAL"))
        assertTrue("SettingsRedesignComponents default 0.35f", redesignText.contains("0.35f"))
        assertFalse("SettingsRedesignComponents must contain zero DEPRECATION suppressions", redesignText.contains("@Suppress(\"DEPRECATION\")"))
    }
}

