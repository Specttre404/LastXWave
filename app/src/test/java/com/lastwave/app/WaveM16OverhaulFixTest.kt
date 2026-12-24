package com.lastwave.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveM16OverhaulFixTest {

    // Wave M16 layout, backdrop, and widget tests

    @Test
    fun testWaveM16_LayoutAndBackdropFixes() {
        val playerHostFile = File("src/main/java/com/lastwave/app/ui/player/PlayerHost.kt")
        assertTrue("PlayerHost.kt must exist", playerHostFile.exists())
        val hostText = playerHostFile.readText()

        val nowPlayingText = hostText.substringAfter("FullPlayerTab.NOW_PLAYING -> {")
        val metadataIdx = nowPlayingText.indexOf("PlayerTrackMetadataRow(")
        val seekbarIdx = nowPlayingText.indexOf("SeekBar(")
        val mainControlsIdx = nowPlayingText.indexOf("MainControls(")
        assertTrue("PlayerHost must place PlayerTrackMetadataRow before SeekBar in NOW_PLAYING", metadataIdx in 1..<seekbarIdx)
        assertTrue("PlayerHost must place SeekBar before MainControls in NOW_PLAYING", seekbarIdx in 1..<mainControlsIdx)
        assertFalse("NOW_PLAYING must call MainControls, not ExpressiveTransportDeck", nowPlayingText.substringBefore("PlayerUtilityControls(").contains("ExpressiveTransportDeck("))
        assertTrue("MainControls must wire toggleShuffle", hostText.contains("player.toggleShuffle()"))
        assertTrue("MainControls must wire cycleRepeatMode", hostText.contains("player.cycleRepeatMode()"))
        assertTrue("NOW_PLAYING must pass DYNAMIC_MONET check to MainControls", nowPlayingText.contains("isTranslucent = (playerBackgroundStyle != com.lastwave.app.data.local.PlayerBackgroundStyle.DYNAMIC_MONET)"))

        assertTrue("PlayerHost must gate pitchBlackMonochrome on AMOLED_BLACK", hostText.contains("val effectivePitchBlack = pitchBlackMonochrome && playerBackgroundStyle == com.lastwave.app.data.local.PlayerBackgroundStyle.AMOLED_BLACK"))
        assertFalse("PlayerHost must not contain FontFamily.Serif in spatial/tweak sheets", hostText.contains("FontFamily.Serif"))
        assertFalse("PlayerHost must not contain hardcoded 0xFF00F0FF", hostText.contains("0xFF00F0FF"))

        val feedFile = File("src/main/java/com/lastwave/app/ui/feed/FeedScreen.kt")
        assertTrue("FeedScreen.kt must exist", feedFile.exists())
        val feedText = feedFile.readText()
        val heroRadioCount = Regex("""InfiniteRadioHero\s*\(""").findAll(feedText).count()
        assertEquals("FeedScreen must only render InfiniteRadioHero under RADIO filter", 2, heroRadioCount)

        val settingsComponentsFile = File("src/main/java/com/lastwave/app/ui/settings/SettingsRedesignComponents.kt")
        assertTrue("SettingsRedesignComponents.kt must exist", settingsComponentsFile.exists())
        val settingsCompText = settingsComponentsFile.readText()
        assertFalse("LiquidGlassOpticsCard must not contain hardcoded 0xFF00E5FF rainbow background", settingsCompText.contains("listOf(Color(0xFF7F52FF), Color(0xFF00E5FF), Color(0xFFFF2E93))"))
        assertTrue("LiquidGlassOpticsCard must read orbScaleState.value inside draw scope", settingsCompText.contains("orbScaleState.value"))
        assertFalse("LiquidGlassOpticsCard must not delegate val orbScale by in composition scope", settingsCompText.contains("val orbScale by"))

        val settingsScreenFile = File("src/main/java/com/lastwave/app/ui/settings/SettingsScreen.kt")
        assertTrue("SettingsScreen.kt must exist", settingsScreenFile.exists())
        val settingsScreenText = settingsScreenFile.readText()
        val appearanceTopText = settingsScreenText.substringAfter("if (page == 2) {").substringBefore("SectionLabel")
        assertFalse("SettingsScreen Appearance top bento must not render duplicate AMOLED card", appearanceTopText.contains("Text(\"AMOLED\""))

        val hapticsFile = File("src/main/java/com/lastwave/app/ui/common/ExpressiveHaptics.kt")
        assertTrue("ExpressiveHaptics.kt must exist", hapticsFile.exists())
        assertTrue("WavySeekBar must wire ExpressiveHaptics", File("src/main/java/com/lastwave/app/ui/player/WavySeekBar.kt").readText().contains("ExpressiveHaptics"))
        assertTrue("MainShell must wire ExpressiveHaptics", File("src/main/java/com/lastwave/app/ui/shell/MainShell.kt").readText().contains("ExpressiveHaptics"))

        val widgetFile = File("src/main/java/com/lastwave/app/ui/widget/LastWaveGlanceWidgets.kt")
        assertTrue("LastWaveGlanceWidgets.kt must exist", widgetFile.exists())
        val widgetText = widgetFile.readText()
        assertTrue("Glance widget must define PreferencesGlanceStateDefinition", widgetText.contains("PreferencesGlanceStateDefinition"))
        assertTrue("WidgetMediaActionCallback must call handleWidgetCommand", widgetText.contains("MusicPlaybackService.handleWidgetCommand"))
        assertFalse("WidgetMediaActionCallback must not contain bare startForegroundService", widgetText.contains("startForegroundService("))

        val previewLayoutFile = File("src/main/res/layout/widget_player_preview.xml")
        assertTrue("widget_player_preview.xml must exist", previewLayoutFile.exists())
        assertTrue("widget_player_preview.xml must use widget_obsidian_card_bg", previewLayoutFile.readText().contains("widget_obsidian_card_bg"))

        val bridgeFile = File("src/main/java/com/lastwave/app/ui/widget/WidgetStateBridge.kt")
        assertTrue("WidgetStateBridge.kt must exist", bridgeFile.exists())
        assertTrue("WidgetStateBridge must call updateAppWidgetState", bridgeFile.readText().contains("updateAppWidgetState("))

        val serviceFile = File("src/main/java/com/lastwave/app/playback/MusicPlaybackService.kt")
        assertTrue("MusicPlaybackService.kt must exist", serviceFile.exists())
        val serviceText = serviceFile.readText()
        assertTrue("MusicPlaybackService must define handleWidgetCommand", serviceText.contains("fun handleWidgetCommand("))
        assertTrue("handleWidgetCommand must dispatch on main looper", serviceText.contains("Looper.getMainLooper()"))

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
