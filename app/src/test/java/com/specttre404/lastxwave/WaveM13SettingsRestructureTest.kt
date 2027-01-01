package com.specttre404.lastxwave

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveM13SettingsRestructureTest {

    @Test
    fun testWaveM13D_SettingsRestructureAndGuardrails() {
        val settingsFile = File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt")
        assertTrue("SettingsScreen.kt must exist", settingsFile.exists())
        val settingsText = (File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAboutSection.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsIntegrationsSection.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsSystemDiagnosticsSection.kt").readText())
        assertTrue("SettingsScreen must contain showSeekbarStyleSheet state", settingsText.contains("showSeekbarStyleSheet"))
        assertTrue("SettingsScreen must render SeekbarStyleSheet", settingsText.contains("SeekbarStyleSheet("))
        assertFalse("SettingsScreen must contain zero Morphe clutter strings", settingsText.contains("Morphe"))
        assertFalse("SettingsScreen must contain zero Southstar21 clutter strings", settingsText.contains("Southstar21"))
        assertFalse("SettingsScreen must contain zero SettingsNowBriefIsland references", settingsText.contains("SettingsNowBriefIsland("))

        val transferCount = Regex("M3U8 & CSV Playlist Transfer").findAll(settingsText).count()
        assertEquals("SettingsScreen must contain exactly ONE M3U8 & CSV Playlist Transfer row", 1, transferCount)

        val vmFile = File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsViewModel.kt")
        assertTrue("SettingsViewModel.kt must exist", vmFile.exists())
        val vmText = vmFile.readText()
        assertTrue(
            "SettingsViewModel must declare _hasExternalApiKey before calling refreshExternalApiKeyStatus in init",
            vmText.indexOf("private val _hasExternalApiKey") < vmText.indexOf("refreshExternalApiKeyStatus()"),
        )

        val diagFile = File("src/main/java/com/specttre404/lastxwave/ui/settings/DiagnosticsScreen.kt")
        assertTrue("DiagnosticsScreen.kt must exist", diagFile.exists())
        val diagText = diagFile.readText()
        assertTrue("DiagnosticsScreen must read LocalPitchBlackOled.current", diagText.contains("LocalPitchBlackOled.current"))
        assertTrue("DiagnosticsScreen must use TabularNumericStyle for values", diagText.contains("TabularNumericStyle"))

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

