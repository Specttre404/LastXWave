package com.specttre404.lastxwave

import com.specttre404.lastxwave.data.local.computeAutoPreampDb
import com.specttre404.lastxwave.data.local.snapBandGainDb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveM13EqualizerTest {

    @Test
    fun testEqMath_AutoPreampAndSnapBandGain() {
        assertEquals(-6.0f, computeAutoPreampDb(listOf(-2f, 0f, 6f, 3.5f)), 0.001f)
        assertEquals(0.0f, computeAutoPreampDb(listOf(-5f, -2f, 0f)), 0.001f)
        assertEquals(-15.0f, computeAutoPreampDb(listOf(20f, 18f)), 0.001f)

        assertEquals(0.0f, snapBandGainDb(0.2f, 0.3f), 0.001f)
        assertEquals(0.0f, snapBandGainDb(-0.25f, 0.3f), 0.001f)
        assertEquals(0.5f, snapBandGainDb(0.5f, 0.3f), 0.001f)
        assertEquals(-1.2f, snapBandGainDb(-1.2f, 0.3f), 0.001f)
    }

    @Test
    fun testWaveM13B_EqualizerSheetAndMonochromeIconGuardrails() {
        val settingsFile = File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt")
        assertTrue("SettingsScreen.kt must exist", settingsFile.exists())
        val settingsText = (File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAboutSection.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsIntegrationsSection.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsSystemDiagnosticsSection.kt").readText()) +
            File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsEqualizerSheet.kt").readText()
        assertTrue("SettingsScreen must contain Bit-Perfect active banner", settingsText.contains("Bit-Perfect active"))
        assertTrue("SettingsScreen must contain Auto Preamp button", settingsText.contains("Auto Preamp"))
        assertTrue("SettingsScreen must contain TabularNumericStyle inside EqualizerSheet", settingsText.contains("TabularNumericStyle"))
        assertTrue("SettingsScreen must call snapBandGainDb in EqNativeSlider", settingsText.contains("snapBandGainDb("))
        assertTrue("SettingsScreen must contain detectTapGestures onDoubleTap in EqNativeSlider", settingsText.contains("onDoubleTap"))
        assertTrue("SettingsScreen must contain valueRange = -15f..10f for Preamp", settingsText.contains("valueRange = -15f..10f"))
        assertTrue("SettingsScreen must contain Apply Curve in showAutoEqSheet", settingsText.contains("Apply Curve"))
        assertTrue("SettingsScreen must contain Bypass in EqualizerSheet", settingsText.contains("Bypass"))

        val autoEqImporterCount = Regex("AutoEQ / Wavelet / EqualizerAPO Importer").findAll(settingsText).count()
        assertTrue("AutoEQ importer must not be duplicated in SettingsScreen (count <= 1)", autoEqImporterCount <= 1)

        val monoXmlFile = File("src/main/res/drawable/ic_launcher_monochrome.xml")
        assertTrue("ic_launcher_monochrome.xml must exist", monoXmlFile.exists())
        val monoXmlText = monoXmlFile.readText()
        val pathCount = Regex("<path").findAll(monoXmlText).count()
        assertTrue("ic_launcher_monochrome.xml must define at least 4 vector paths", pathCount >= 4)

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

