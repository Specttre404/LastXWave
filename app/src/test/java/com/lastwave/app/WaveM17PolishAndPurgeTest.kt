package com.lastwave.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveM17PolishAndPurgeTest {

    @Test
    fun testWaveM17_WidgetPurgeAndPlayerPolish() {
        assertFalse("LastWaveGlanceWidgets.kt must be purged", File("src/main/java/com/lastwave/app/ui/widget/LastWaveGlanceWidgets.kt").exists())
        assertFalse("WidgetStateBridge.kt must be purged", File("src/main/java/com/lastwave/app/ui/widget/WidgetStateBridge.kt").exists())
        assertFalse("compact_player_widget_info.xml must be purged", File("src/main/res/xml/compact_player_widget_info.xml").exists())
        assertFalse("widget_player_preview.xml must be purged", File("src/main/res/layout/widget_player_preview.xml").exists())

        val manifestText = File("src/main/AndroidManifest.xml").readText()
        assertFalse("AndroidManifest must not reference CompactPlayerWidgetReceiver", manifestText.contains("CompactPlayerWidgetReceiver"))

        val serviceText = File("src/main/java/com/lastwave/app/playback/MusicPlaybackService.kt").readText()
        assertFalse("MusicPlaybackService must not reference WidgetStateBridge", serviceText.contains("WidgetStateBridge"))

        val playerHostText = File("src/main/java/com/lastwave/app/ui/player/PlayerHost.kt").readText()
        assertFalse("PlayerHost Listening Brief must not contain maxSupportedRefreshRateHz display string", playerHostText.contains("maxSupportedRefreshRateHz"))
        assertTrue("PlayerHost must wire Equalizer in PlayerUtilityControls", playerHostText.contains("Icons.Rounded.Equalizer"))
        assertTrue("PlayerHost must wire Speed in PlayerUtilityControls", playerHostText.contains("Icons.Rounded.Speed"))
        assertTrue("PlayerHost must wire Sleep Timer in PlayerUtilityControls", playerHostText.contains("Icons.Rounded.Bedtime"))
        assertTrue("PlayerHost must wire Add to Playlist in PlayerUtilityControls", playerHostText.contains("PlaylistAdd"))
        assertTrue("PlayerHost must wire Share in PlayerUtilityControls", playerHostText.contains("Icons.Rounded.Share"))

        val feedText = File("src/main/java/com/lastwave/app/ui/feed/FeedScreen.kt").readText()
        assertTrue("FeedScreen must compute high-contrast badgeFg", feedText.contains("val badgeFg ="))

        val settingsCompText = File("src/main/java/com/lastwave/app/ui/settings/SettingsRedesignComponents.kt").readText()
        assertFalse("SettingsRedesignComponents must not gate optics preview on isLiquidGlassBackdropSupported", settingsCompText.contains("com.lastwave.app.ui.theme.isLiquidGlassBackdropSupported()"))

        val themeText = File("src/main/java/com/lastwave/app/ui/theme/Theme.kt").readText()
        assertTrue("Theme.kt must animate ambientPhaseState inside Canvas", themeText.contains("ambientPhaseState.value"))

        val backdropText = File("src/main/java/com/lastwave/app/ui/player/PlayerBackgroundBackdrop.kt").readText()
        assertTrue("PlayerBackgroundBackdrop must read phaseState.value inside draw scope", backdropText.contains("phaseState.value"))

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
