package com.specttre404.lastxwave

import com.specttre404.lastxwave.data.api.ExternalApiProvider
import com.specttre404.lastxwave.data.api.buildCompletionEndpointUrl
import com.specttre404.lastxwave.data.api.extractCompletionText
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

        val clientFile = File("src/main/java/com/specttre404/lastxwave/data/api/ExternalApiClient.kt")
        assertTrue("ExternalApiClient.kt must exist", clientFile.exists())
        val clientText = clientFile.readText()
        assertTrue("ExternalApiClient must define completePrompt", clientText.contains("completePrompt("))
        assertTrue("ExternalApiClient must close response via .execute().use {", clientText.contains(".execute().use {"))

        val downloadsFile = File("src/main/java/com/specttre404/lastxwave/ui/settings/DownloadsScreen.kt")
        assertTrue("DownloadsScreen.kt must exist", downloadsFile.exists())
        assertTrue("DownloadsScreen must read LocalPitchBlackOled.current", downloadsFile.readText().contains("LocalPitchBlackOled.current"))

        val discoverFile = File("src/main/java/com/specttre404/lastxwave/ui/discover/DiscoverScreen.kt")
        assertTrue("DiscoverScreen.kt must exist", discoverFile.exists())
        assertTrue("DiscoverScreen must read LocalPitchBlackOled.current", discoverFile.readText().contains("LocalPitchBlackOled.current"))

        val themeFile = File("src/main/java/com/specttre404/lastxwave/ui/theme/Theme.kt")
        assertTrue("Theme.kt must exist", themeFile.exists())
        val themeText = themeFile.readText()
        val engineText = File("src/main/java/com/specttre404/lastxwave/ui/theme/fusion/PrismThemeEngine.kt").readText()
        assertTrue("PrismThemeEngine must convert colors to ColorSpaces.Srgb", engineText.contains("ColorSpaces.Srgb"))
        assertFalse("Theme.kt must not mix primaryColor with Color.Transparent in Brush.radialGradient", themeText.contains("primaryColor.copy(alpha = alpha), androidx.compose.ui.graphics.Color.Transparent"))

        val fgIconFile = File("src/main/res/drawable/ic_launcher_foreground.xml")
        assertTrue("ic_launcher_foreground.xml must exist", fgIconFile.exists())
        val fgText = fgIconFile.readText()
        assertFalse("ic_launcher_foreground.xml must not contain old inner-box M32,24h44", fgText.contains("M32,24h44"))
        assertFalse("ic_launcher_foreground.xml must not contain old straight sticks M 32,62 V 46", fgText.contains("M 32,62 V 46"))
        assertFalse("ic_launcher_foreground.xml must not contain circular medallion A 28,28", fgText.contains("A 28,28"))
        assertFalse("ic_launcher_foreground.xml must not contain V-wave 49,72", fgText.contains("49,72"))
        assertTrue("ic_launcher_foreground.xml must contain Q wave arcs", fgText.contains("Q"))
        val fgPathCount = Regex("<path").findAll(fgText).count()
        assertTrue("ic_launcher_foreground.xml must define at least 5 paths", fgPathCount >= 5)

        val monoIconFile = File("src/main/res/drawable/ic_launcher_monochrome.xml")
        assertTrue("ic_launcher_monochrome.xml must exist", monoIconFile.exists())
        val monoText = monoIconFile.readText()
        assertFalse("ic_launcher_monochrome.xml must not contain old inner-box M32,24h44", monoText.contains("M32,24h44"))
        assertFalse("ic_launcher_monochrome.xml must not contain old straight sticks M 32,62 V 46", monoText.contains("M 32,62 V 46"))
        assertFalse("ic_launcher_monochrome.xml must not contain circular medallion A 28,28", monoText.contains("A 28,28"))
        assertTrue("ic_launcher_monochrome.xml must contain Q wave arcs", monoText.contains("Q"))
        val monoPathCount = Regex("<path").findAll(monoText).count()
        assertTrue("ic_launcher_monochrome.xml must define at least 4 paths", monoPathCount >= 4)

        val colorsFile = File("src/main/res/values/colors.xml")
        assertTrue("colors.xml must exist", colorsFile.exists())
        assertTrue("colors.xml must set light splash_background to #F5F6FA", colorsFile.readText().contains("#F5F6FA"))
        val nightColorsFile = File("src/main/res/values-night/colors.xml")
        assertTrue("values-night/colors.xml must exist", nightColorsFile.exists())
        assertTrue("values-night/colors.xml must set dark splash_background to #0B0D12", nightColorsFile.readText().contains("#0B0D12"))

        val crashLoggerFile = File("src/main/java/com/specttre404/lastxwave/util/LocalCrashDiagnostics.kt")
        assertTrue("LocalCrashDiagnostics.kt must exist", crashLoggerFile.exists())

        val appFile = File("src/main/java/com/specttre404/lastxwave/LastWaveApplication.kt")
        assertTrue("LastWaveApplication.kt must exist", appFile.exists())
        val appText = appFile.readText()
        assertTrue("LastWaveApplication must install LocalCrashDiagnostics", appText.contains("LocalCrashDiagnostics.install(this)"))
        assertTrue("LastWaveApplication must preserve MemorySnapshot.capture()", appText.contains("MemorySnapshot.capture()"))
        assertTrue("LastWaveApplication must preserve memoryCacheMaxSizePercentWhileInBackground", appText.contains("memoryCacheMaxSizePercentWhileInBackground(0.25)"))

        val launchAnimFile = File("src/main/java/com/specttre404/lastxwave/ui/common/LaunchBrandAnimation.kt")
        assertTrue("LaunchBrandAnimation.kt must exist", launchAnimFile.exists())
        val animText = launchAnimFile.readText()
        assertTrue("LaunchBrandAnimation must defer startup transition to MainActivity SplashScreen", animText.contains("SplashScreen"))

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
