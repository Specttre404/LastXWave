package com.specttre404.lastxwave

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveM13FoundationTest {

    @Test
    fun testWaveM13A_LaunchAnimationAndIconGuardrails() {
        val launchAnimFile = File("src/main/java/com/specttre404/lastxwave/ui/common/LaunchBrandAnimation.kt")
        assertTrue("LaunchBrandAnimation.kt must exist", launchAnimFile.exists())
        val launchAnimText = launchAnimFile.readText()
        assertTrue("LaunchBrandAnimation must define LaunchBrandAnimationOverlay", launchAnimText.contains("LaunchBrandAnimationOverlay"))

        val mainActivityFile = File("src/main/java/com/specttre404/lastxwave/MainActivity.kt")
        assertTrue("MainActivity.kt must exist", mainActivityFile.exists())
        val mainText = mainActivityFile.readText()
        assertTrue("MainActivity must wire LaunchBrandAnimationOverlay()", mainText.contains("LaunchBrandAnimationOverlay()"))

        val bgXml = File("src/main/res/drawable/ic_launcher_background.xml")
        val fgXml = File("src/main/res/drawable/ic_launcher_foreground.xml")
        val monoXml = File("src/main/res/drawable/ic_launcher_monochrome.xml")
        assertTrue("ic_launcher_background.xml must exist", bgXml.exists())
        assertTrue("ic_launcher_foreground.xml must exist", fgXml.exists())
        assertTrue("ic_launcher_monochrome.xml must exist", monoXml.exists())

        val uiDir = File("src/main/java/com/specttre404/lastxwave/ui")
        val uiFiles = uiDir.walk().filter { it.isFile && it.extension == "kt" }
        for (file in uiFiles) {
            val content = file.readText()
            assertFalse(
                "Now Brief UI showcase call found in ${file.path}",
                content.contains("SettingsNowBriefIsland(") || content.contains("Now Brief ·"),
            )
        }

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
