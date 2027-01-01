package com.specttre404.lastxwave

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveM17PolishAndPurgeTest {

    @Test
    fun testWaveM17_WidgetPurgeAndPlayerPolish() {
        assertFalse("LastWaveGlanceWidgets.kt must be purged", File("src/main/java/com/specttre404/lastxwave/ui/widget/LastWaveGlanceWidgets.kt").exists())
        assertFalse("WidgetStateBridge.kt must be purged", File("src/main/java/com/specttre404/lastxwave/ui/widget/WidgetStateBridge.kt").exists())
        assertFalse("compact_player_widget_info.xml must be purged", File("src/main/res/xml/compact_player_widget_info.xml").exists())
        assertFalse("widget_player_preview.xml must be purged", File("src/main/res/layout/widget_player_preview.xml").exists())

        val manifestText = File("src/main/AndroidManifest.xml").readText()
        assertFalse("AndroidManifest must not reference CompactPlayerWidgetReceiver", manifestText.contains("CompactPlayerWidgetReceiver"))

        val serviceText = File("src/main/java/com/specttre404/lastxwave/playback/MusicPlaybackService.kt").readText()
        assertFalse("MusicPlaybackService must not reference WidgetStateBridge", serviceText.contains("WidgetStateBridge"))

        val playerHostText = (File("src/main/java/com/specttre404/lastxwave/ui/player/PlayerHost.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/player/FullPlayerControlsAndDock.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/player/FullPlayerTopAndArtworkStage.kt").readText())
        assertFalse("PlayerHost Listening Brief must not contain 12-bit display telemetry badge", playerHostText.contains("targetBitDepth}-bit"))
        assertTrue("PlayerHost must wire var showQuickEqSheet", playerHostText.contains("var showQuickEqSheet"))
        assertTrue("PlayerHost must define QuickPlayerEqualizerSheet", playerHostText.contains("QuickPlayerEqualizerSheet("))
        assertTrue("PlayerHost must wire Speed in PlayerUtilityControls", playerHostText.contains("Icons.Rounded.Speed"))
        assertTrue("PlayerHost must wire Sleep Timer in PlayerUtilityControls", playerHostText.contains("Icons.Rounded.Bedtime"))
        assertTrue("PlayerHost must wire Add to Playlist in PlayerUtilityControls", playerHostText.contains("PlaylistAdd"))
        assertTrue("PlayerHost must wire Share in PlayerUtilityControls", playerHostText.contains("Icons.Rounded.Share"))

        val trackSheetText = File("src/main/java/com/specttre404/lastxwave/ui/common/TrackContextMenuSheet.kt").readText()
        assertTrue("TrackContextMenuSheet must use statusBarsPadding()", trackSheetText.contains("statusBarsPadding()"))
        assertTrue("TrackContextMenuSheet must wire Share Track", trackSheetText.contains("Icons.Rounded.Share"))
        assertTrue("TrackContextMenuSheet must wire Live Signal Telemetry", trackSheetText.contains("Icons.Rounded.QueryStats"))
        assertTrue("TrackContextMenuSheet must wire Studio Tag & Metadata Editor", trackSheetText.contains("Icons.Rounded.EditNote"))

        val musicPlayerText = File("src/main/java/com/specttre404/lastxwave/playback/MusicPlayer.kt").readText()
        assertTrue("MusicPlayer must set MODULE_RESOLVE_TIMEOUT_MS = 12_000L", musicPlayerText.contains("MODULE_RESOLVE_TIMEOUT_MS = 12_000L"))

        val feedText = File("src/main/java/com/specttre404/lastxwave/ui/feed/FeedScreen.kt").readText()
        assertTrue("FeedScreen must compute high-contrast badgeFg", feedText.contains("val badgeFg ="))

        val settingsCompText = File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsRedesignComponents.kt").readText()
        assertFalse("SettingsRedesignComponents must not gate optics preview on isLiquidGlassBackdropSupported", settingsCompText.contains("com.specttre404.lastxwave.ui.theme.isLiquidGlassBackdropSupported()"))

        val themeText = File("src/main/java/com/specttre404/lastxwave/ui/theme/Theme.kt").readText()
        assertFalse("Theme.kt must contain ZERO drawCircle calls", themeText.contains("drawCircle("))

        val backdropText = File("src/main/java/com/specttre404/lastxwave/ui/player/PlayerBackgroundBackdrop.kt").readText()
        assertTrue("PlayerBackgroundBackdrop must cross-fade static ambient prism backdrop on track/seed change", backdropText.contains("animateColorAsState"))
        assertFalse("PlayerBackgroundBackdrop must not run continuous infinite loops", backdropText.contains("rememberInfiniteTransition") || backdropText.contains("withFrameNanos"))
        assertFalse("PlayerBackgroundBackdrop must not contain targetValue = 1000f", backdropText.contains("targetValue = 1000f"))
        assertFalse("PlayerBackgroundBackdrop must not contain * 0.003f", backdropText.contains("* 0.003f"))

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

