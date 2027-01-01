package com.specttre404.lastxwave

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveM13ScreensPolishTest {

    @Test
    fun testWaveM13E_ScreensPolishAndGuardrails() {
        val playlistFile = File("src/main/java/com/specttre404/lastxwave/ui/playlist/PlaylistScreen.kt")
        assertTrue("PlaylistScreen.kt must exist", playlistFile.exists())
        val playlistText = playlistFile.readText()
        assertFalse("PlaylistScreen must not use FontFamily.Monospace in count badges", playlistText.contains("FontFamily.Monospace"))
        assertTrue("PlaylistScreen must preserve effectivePitchBlack", playlistText.contains("effectivePitchBlack = pitchBlackMonochrome && isDark"))

        val downloadsFile = File("src/main/java/com/specttre404/lastxwave/ui/settings/DownloadsScreen.kt")
        assertTrue("DownloadsScreen.kt must exist", downloadsFile.exists())
        val downloadsText = downloadsFile.readText()
        assertFalse("DownloadsScreen must not use FontFamily.Monospace", downloadsText.contains("FontFamily.Monospace"))
        assertTrue("DownloadsScreen must read LocalPitchBlackOled.current", downloadsText.contains("LocalPitchBlackOled.current"))

        val settingsFile = File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt")
        assertTrue("SettingsScreen.kt must exist", settingsFile.exists())
        val settingsText = settingsFile.readText()
        assertTrue("SettingsScreen must stack OLED Black with TextOverflow.Ellipsis", settingsText.contains("TextOverflow.Ellipsis"))
        assertFalse("SettingsScreen must not contain SettingsNowBriefIsland", settingsText.contains("SettingsNowBriefIsland("))

        val seekbarFile = File("src/main/java/com/specttre404/lastxwave/ui/player/WavySeekBar.kt")
        assertTrue("WavySeekBar.kt must exist", seekbarFile.exists())
        val seekbarText = seekbarFile.readText()
        assertFalse("WavySeekBar must not contain duplicate drawCircle calls in NUVIA_WAVEFORM", seekbarText.contains("radius = 7.dp.toPx(),\n                                center = Offset(thumbX, centerY),"))

        val miniPlayerFile = File("src/main/java/com/specttre404/lastxwave/ui/player/ExpressiveMiniPlayer.kt")
        assertTrue("ExpressiveMiniPlayer.kt must exist", miniPlayerFile.exists())
        val miniText = miniPlayerFile.readText()
        assertTrue("ExpressiveMiniPlayer must preserve OLED pitch black state", miniText.contains("val isOled = pitchBlackMonochrome || palette.isOled"))

        val shellFile = File("src/main/java/com/specttre404/lastxwave/ui/shell/MainShell.kt")
        assertTrue("MainShell.kt must exist", shellFile.exists())
        val shellText = shellFile.readText()
        assertTrue("MainShell must preserve effectivePitchBlack = pitchBlackMonochrome && isDark", shellText.contains("effectivePitchBlack = pitchBlackMonochrome && isDark"))

        val uiDir = File("src/main/java/com/specttre404/lastxwave/ui")
        val uiFiles = uiDir.walk().filter { it.isFile && it.extension == "kt" }
        for (file in uiFiles) {
            val content = file.readText()
            assertFalse(
                "SettingsNowBriefIsland found in ${file.path}",
                content.contains("SettingsNowBriefIsland(") || content.contains("Now Brief ·"),
            )
            val matches = Regex("""(?<!fun\s)PlayingWaveBars\s*\(([^)]*)\)""").findAll(content)
            for (match in matches) {
                val args = match.groupValues[1]
                assertTrue("PlayingWaveBars call in ${file.path} must pass isPlaying", args.contains("isPlaying ="))
            }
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
