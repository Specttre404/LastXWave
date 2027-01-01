package com.specttre404.lastxwave

import com.specttre404.lastxwave.data.api.ExternalApiProvider
import com.specttre404.lastxwave.data.api.buildModelsProbeUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveM12ExternalApiTest {

    @Test
    fun testExternalApiProvider_ModelAndProbeUrlBuilding() {
        val geminiModels = ExternalApiProvider.GEMINI.suggestedModels
        assertTrue("Gemini models must contain gemini-4.0-pro", geminiModels.contains("gemini-4.0-pro"))
        assertTrue("Gemini models must contain gemini-4.0-flash", geminiModels.contains("gemini-4.0-flash"))

        assertEquals("", buildModelsProbeUrl(ExternalApiProvider.NONE, ""))
        assertEquals("https://generativelanguage.googleapis.com/v1beta/models", buildModelsProbeUrl(ExternalApiProvider.GEMINI, ""))
        assertEquals("https://api.openai.com/v1/models", buildModelsProbeUrl(ExternalApiProvider.OPENAI, ""))
        assertEquals("https://api.anthropic.com/v1/models", buildModelsProbeUrl(ExternalApiProvider.CLAUDE, ""))
        assertEquals("https://openrouter.ai/api/v1/models", buildModelsProbeUrl(ExternalApiProvider.OPENROUTER, ""))
        assertEquals("http://127.0.0.1:11434/v1/models", buildModelsProbeUrl(ExternalApiProvider.OLLAMA, ""))
        assertEquals("https://my-custom-endpoint.com/v1/models", buildModelsProbeUrl(ExternalApiProvider.CUSTOM, "https://my-custom-endpoint.com/v1/"))
    }

    @Test
    fun testWaveM12C_ExternalApiAndMotionGuardrails() {
        val motionFile = File("src/main/java/com/specttre404/lastxwave/ui/theme/fusion/ExpressiveMotionAndShapes.kt")
        assertTrue("ExpressiveMotionAndShapes.kt must exist", motionFile.exists())
        val motionText = motionFile.readText()
        assertTrue("ExpressiveMotion must reset isScreenOn.value = true on ON_RESUME", motionText.contains("VisualizerStateHolder.isScreenOn.value = true"))

        val settingsFile = File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt")
        assertTrue("SettingsScreen.kt must exist", settingsFile.exists())
        val settingsText = (File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAboutSection.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsIntegrationsSection.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsSystemDiagnosticsSection.kt").readText())
        assertTrue("SettingsScreen must render ExternalApiProvidersCard", settingsText.contains("ExternalApiProvidersCard("))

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
    fun testWaveM12CFix_SystemTabAndClientClosureGuardrails() {
        val settingsFile = File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt")
        val settingsText = (File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAboutSection.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsIntegrationsSection.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsSystemDiagnosticsSection.kt").readText())
        assertTrue("SettingsScreen System tab must contain sub-tabs switcher API & System and Diagnostics", settingsText.contains("API & System") && settingsText.contains("Diagnostics"))

        val clientFile = File("src/main/java/com/specttre404/lastxwave/data/api/ExternalApiClient.kt")
        val clientText = clientFile.readText()
        assertTrue("ExternalApiClient must close responses via .execute().use {", clientText.contains(".execute().use {"))

        val viewModelFile = File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsViewModel.kt")
        val vmText = viewModelFile.readText()
        assertTrue("SettingsViewModel must use _hasExternalApiKey", vmText.contains("_hasExternalApiKey"))
    }
}

