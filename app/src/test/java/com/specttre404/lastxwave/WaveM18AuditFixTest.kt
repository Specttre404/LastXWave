package com.specttre404.lastxwave

import com.specttre404.lastxwave.ui.common.ChangelogRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveM18AuditFixTest {

    @Test
    fun testCleanDisplayVersionLogic() {
        assertEquals("2.0", ChangelogRegistry.cleanDisplayVersion("2.0"))
        assertEquals("2.0", ChangelogRegistry.cleanDisplayVersion("v2.0+build.42"))
        assertEquals("2.0", ChangelogRegistry.cleanDisplayVersion("2.0-HDR"))
    }

    @Test
    fun testCirclePurgeInThemeAndSettings() {
        val themeText = File("src/main/java/com/specttre404/lastxwave/ui/theme/Theme.kt").readText()
        assertFalse("Theme.kt must contain ZERO drawCircle calls", themeText.contains("drawCircle("))

        val settingsCompText = File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsRedesignComponents.kt").readText()
        assertFalse("SettingsRedesignComponents.kt must contain ZERO drawCircle calls", settingsCompText.contains("drawCircle("))
    }

    @Test
    fun testHapticsAndManifestPermissions() {
        val manifestText = File("src/main/AndroidManifest.xml").readText()
        assertTrue("AndroidManifest must declare VIBRATE permission", manifestText.contains("android.permission.VIBRATE"))

        val hapticsText = File("src/main/java/com/specttre404/lastxwave/ui/common/ExpressiveHaptics.kt").readText()
        assertTrue("ExpressiveHaptics must use VibrationEffect", hapticsText.contains("VibrationEffect"))
        assertTrue("ExpressiveHaptics must use Vibrator", hapticsText.contains("Vibrator"))
    }

    @Test
    fun testLiquidGlassEngineDarkAndLightMode() {
        val engineText = File("src/main/java/com/specttre404/lastxwave/ui/theme/fusion/LiquidGlassEngine.kt").readText()
        assertTrue("LiquidGlassEngine must check LocalIsDarkTheme", engineText.contains("LocalIsDarkTheme"))
        assertTrue("LiquidGlassEngine must check LocalPitchBlackOled", engineText.contains("LocalPitchBlackOled"))
        assertTrue("LiquidGlassEngine must use smoked dark glass tint 0xFF141926", engineText.contains("0xFF141926"))
        assertTrue("LiquidGlassEngine must use vertical gradient topSheen", engineText.contains("safeVerticalGradient("))
    }

    @Test
    fun testPlayerHostAndTrackSheetFixes() {
        val hostText = (File("src/main/java/com/specttre404/lastxwave/ui/player/PlayerHost.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/player/FullPlayerControlsAndDock.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/player/FullPlayerTopAndArtworkStage.kt").readText())
        val topPillText = hostText.substringAfter("ambientBriefEnabled").substringBefore("PlayerUtilityControls")
        assertFalse("Listening Brief top pill must not contain duplicate value = codecLabel", topPillText.contains("value = codecLabel"))
        assertTrue("PlayerHost must pass iconOnly = false to PlayerUtilityControls", hostText.contains("iconOnly = false"))
        assertFalse("PlayerHost must not use Icons.Rounded.Nightlight for Slowed+Reverb", hostText.contains("Icon(Icons.Rounded.Nightlight, contentDescription = \"Slowed + Reverb\""))
        assertTrue("PlayerHost must explicitly set white title on Key Lock dialog", hostText.contains("text = \"Key Lock & Pitch Tuning\""))
        assertFalse("PlayerHost must not contain steps = 47 in pitch Slider", hostText.contains("steps = 47"))

        val trackSheetText = File("src/main/java/com/specttre404/lastxwave/ui/common/TrackContextMenuSheet.kt").readText()
        assertTrue("TrackContextMenuSheet must check LocalPitchBlackOled", trackSheetText.contains("LocalPitchBlackOled.current"))
        assertFalse("TrackContextMenuSheet must not contain Insert after latest row", trackSheetText.contains("MenuActionRow(Icons.Filled.QueuePlayNext, \"Insert after latest\""))
        assertTrue("TrackContextMenuSheet must wire ExpressiveHaptics.tick", trackSheetText.contains("ExpressiveHaptics.tick(view)"))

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

