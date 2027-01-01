package com.specttre404.lastxwave

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveM16OverhaulFixTest {

    // Wave M16 layout and backdrop tests

    @Test
    fun testWaveM16_LayoutAndBackdropFixes() {
        val playerHostFile = File("src/main/java/com/specttre404/lastxwave/ui/player/PlayerHost.kt")
        assertTrue("PlayerHost.kt must exist", playerHostFile.exists())
        val hostText = (File("src/main/java/com/specttre404/lastxwave/ui/player/PlayerHost.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/player/FullPlayerControlsAndDock.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/player/FullPlayerTopAndArtworkStage.kt").readText())

        val nowPlayingText = hostText.substringAfter("FullPlayerTab.NOW_PLAYING -> {")
        val metadataIdx = nowPlayingText.indexOf("PlayerTrackMetadataRow(")
        val seekbarIdx = nowPlayingText.indexOf("SeekBar(")
        val mainControlsIdx = nowPlayingText.indexOf("MainControls(")
        assertTrue("PlayerHost must place PlayerTrackMetadataRow before SeekBar in NOW_PLAYING", metadataIdx in 1..<seekbarIdx)
        assertTrue("PlayerHost must place SeekBar before MainControls in NOW_PLAYING", seekbarIdx in 1..<mainControlsIdx)
        assertFalse("NOW_PLAYING must call MainControls, not ExpressiveTransportDeck", nowPlayingText.substringBefore("PlayerUtilityControls(").contains("ExpressiveTransportDeck("))
        assertTrue("MainControls must wire toggleShuffle", hostText.contains("player.toggleShuffle()"))
        assertTrue("MainControls must wire cycleRepeatMode", hostText.contains("player.cycleRepeatMode()"))
        assertFalse("NOW_PLAYING must have purged legacy PlayerBackgroundStyle.DYNAMIC_MONET", nowPlayingText.contains("PlayerBackgroundStyle"))
        assertTrue("NOW_PLAYING must pass isTranslucent = false to single Harmonious Prism MainControls", nowPlayingText.contains("isTranslucent = false"))

        assertTrue("PlayerHost must evaluate effectivePitchBlack", hostText.contains("val effectivePitchBlack = pitchBlackMonochrome"))
        assertFalse("PlayerHost must not contain FontFamily.Serif in spatial/tweak sheets", hostText.contains("FontFamily.Serif"))
        assertFalse("PlayerHost must not contain hardcoded 0xFF00F0FF", hostText.contains("0xFF00F0FF"))

        val feedFile = File("src/main/java/com/specttre404/lastxwave/ui/feed/FeedScreen.kt")
        assertTrue("FeedScreen.kt must exist", feedFile.exists())
        val feedText = feedFile.readText()
        val heroRadioCount = Regex("""InfiniteRadioHero\s*\(""").findAll(feedText).count()
        assertEquals("FeedScreen must only render InfiniteRadioHero under RADIO filter", 2, heroRadioCount)

        val settingsComponentsFile = File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsRedesignComponents.kt")
        assertTrue("SettingsRedesignComponents.kt must exist", settingsComponentsFile.exists())
        val settingsCompText = settingsComponentsFile.readText()
        assertFalse("LiquidGlassOpticsCard must not contain hardcoded 0xFF00E5FF rainbow background", settingsCompText.contains("listOf(Color(0xFF7F52FF), Color(0xFF00E5FF), Color(0xFFFF2E93))"))
        assertFalse("LiquidGlassOpticsCard must not contain drawCircle", settingsCompText.contains("drawCircle("))

        val settingsScreenFile = File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt")
        assertTrue("SettingsScreen.kt must exist", settingsScreenFile.exists())
        val settingsScreenText = (File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAboutSection.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsIntegrationsSection.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsSystemDiagnosticsSection.kt").readText())
        val appearanceTopText = settingsScreenText.substringAfter("if (page == 2) {").substringBefore("SectionLabel")
        assertFalse("SettingsScreen Appearance top bento must not render duplicate AMOLED card", appearanceTopText.contains("Text(\"AMOLED\""))

        val hapticsFile = File("src/main/java/com/specttre404/lastxwave/ui/common/ExpressiveHaptics.kt")
        assertTrue("ExpressiveHaptics.kt must exist", hapticsFile.exists())
        assertTrue("PrismSeekbar must wire ExpressiveHaptics", File("src/main/java/com/specttre404/lastxwave/ui/player/PrismSeekbar.kt").readText().contains("ExpressiveHaptics"))
        assertTrue("MainShell must wire ExpressiveHaptics", File("src/main/java/com/specttre404/lastxwave/ui/shell/MainShell.kt").readText().contains("ExpressiveHaptics"))

        assertFalse("LastWaveGlanceWidgets.kt must be purged", File("src/main/java/com/specttre404/lastxwave/ui/widget/LastWaveGlanceWidgets.kt").exists())
        assertFalse("WidgetStateBridge.kt must be purged", File("src/main/java/com/specttre404/lastxwave/ui/widget/WidgetStateBridge.kt").exists())
        assertFalse("widget_player_preview.xml must be purged", File("src/main/res/layout/widget_player_preview.xml").exists())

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

