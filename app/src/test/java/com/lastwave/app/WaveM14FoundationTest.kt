package com.lastwave.app

import com.lastwave.app.data.api.ExternalApiProvider
import com.lastwave.app.data.api.buildCompletionEndpointUrl
import com.lastwave.app.data.api.extractCompletionText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveM14FoundationTest {

    @Test
    fun testCompletionEndpointAndExtraction() {
        assertEquals("", buildCompletionEndpointUrl(ExternalApiProvider.NONE, "", ""))
        assertEquals("https://generativelanguage.googleapis.com/v1beta/models/gemini-4.0-pro:generateContent", buildCompletionEndpointUrl(ExternalApiProvider.GEMINI, "", ""))
        assertEquals("https://api.anthropic.com/v1/messages", buildCompletionEndpointUrl(ExternalApiProvider.CLAUDE, "", ""))
        assertEquals("https://api.openai.com/v1/chat/completions", buildCompletionEndpointUrl(ExternalApiProvider.OPENAI, "", ""))
        assertEquals("https://openrouter.ai/api/v1/chat/completions", buildCompletionEndpointUrl(ExternalApiProvider.OPENROUTER, "", ""))
        assertEquals("http://127.0.0.1:11434/v1/chat/completions", buildCompletionEndpointUrl(ExternalApiProvider.OLLAMA, "", ""))
        assertEquals("https://custom.api.com/v1/chat/completions", buildCompletionEndpointUrl(ExternalApiProvider.CUSTOM, "https://custom.api.com/v1/", ""))

        val geminiJson = """{"candidates":[{"content":{"parts":[{"text":"Hello World Gemini"}]}}]}"""
        assertEquals("Hello World Gemini", extractCompletionText(ExternalApiProvider.GEMINI, geminiJson))

        val claudeJson = """{"content":[{"text":"Hello World Claude"}]}"""
        assertEquals("Hello World Claude", extractCompletionText(ExternalApiProvider.CLAUDE, claudeJson))

        val openAiJson = """{"choices":[{"message":{"content":"Hello World OpenAI"}}]}"""
        assertEquals("Hello World OpenAI", extractCompletionText(ExternalApiProvider.OPENAI, openAiJson))

        assertNull(extractCompletionText(ExternalApiProvider.GEMINI, "invalid json"))
        assertNull(extractCompletionText(ExternalApiProvider.NONE, geminiJson))
    }

    @Test
    fun testWaveM14A_FoundationGuardrails() {
        val gitignoreFile = File("../.gitignore").let { if (it.exists()) it else File(".gitignore") }
        assertTrue(".gitignore must exist", gitignoreFile.exists())
        assertTrue(".gitignore must contain .kotlin/", gitignoreFile.readText().contains(".kotlin/"))

        val clientFile = File("src/main/java/com/lastwave/app/data/api/ExternalApiClient.kt")
        assertTrue("ExternalApiClient.kt must exist", clientFile.exists())
        val clientText = clientFile.readText()
        assertTrue("ExternalApiClient must define completePrompt", clientText.contains("completePrompt("))
        assertTrue("ExternalApiClient must close response via .execute().use {", clientText.contains(".execute().use {"))

        val downloadsFile = File("src/main/java/com/lastwave/app/ui/settings/DownloadsScreen.kt")
        assertTrue("DownloadsScreen.kt must exist", downloadsFile.exists())
        assertTrue("DownloadsScreen must read LocalPitchBlackOled.current", downloadsFile.readText().contains("LocalPitchBlackOled.current"))

        val discoverFile = File("src/main/java/com/lastwave/app/ui/discover/DiscoverScreen.kt")
        assertTrue("DiscoverScreen.kt must exist", discoverFile.exists())
        assertTrue("DiscoverScreen must read LocalPitchBlackOled.current", discoverFile.readText().contains("LocalPitchBlackOled.current"))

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
