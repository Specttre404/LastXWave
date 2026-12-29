package com.lastwave.app

import androidx.compose.ui.graphics.Color
import com.lastwave.app.ui.theme.fusion.HarmoniousPrismMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveV24PrismOpticsTest {

    private fun findFile(path: String): File {
        val f1 = File(path)
        if (f1.exists()) return f1
        val f2 = File("../$path")
        if (f2.exists()) return f2
        return f1
    }

    @Test
    fun testRealHaze23BackdropBlurWired() {
        val engineText = findFile("src/main/java/com/lastwave/app/ui/theme/fusion/LiquidGlassEngine.kt").readText()
        assertFalse("isLiquidGlassBackdropSupported must NOT return hardcoded false", engineText.contains("fun isLiquidGlassBackdropSupported(): Boolean = false"))
        assertTrue("isLiquidGlassBackdropSupported must check API 31+ (VERSION_CODES.S)", engineText.contains("VERSION_CODES.S"))
        assertTrue("LiquidGlassEngine must wire real hazeSource", engineText.contains("hazeSource("))
        assertTrue("LiquidGlassEngine must apply hazeGlass blur inside liquidGlassChrome", engineText.contains("hazeGlass("))
        assertTrue("LiquidGlassEngine must short-circuit on LocalPitchBlackOled", engineText.contains("LocalPitchBlackOled.current"))
        assertTrue("LiquidGlassEngine must short-circuit on LocalBackdropFrozen", engineText.contains("LocalBackdropFrozen.current"))

        val mainText = findFile("src/main/java/com/lastwave/app/MainActivity.kt").readText()
        assertTrue("MainActivity must provide HazeState via LocalLiquidGlassBackdrop", mainText.contains("LocalLiquidGlassBackdrop provides"))
    }

    @Test
    fun testInteractiveHarmoniousPrismAndBokeh240Hz() {
        val prismFile = findFile("src/main/java/com/lastwave/app/ui/theme/fusion/HarmoniousPrismCanvas.kt")
        assertTrue("HarmoniousPrismCanvas.kt must exist", prismFile.exists())
        val prismText = prismFile.readText()

        assertTrue("HarmoniousPrismCanvas must be pointerInput interactive", prismText.contains("pointerInput("))
        assertTrue("HarmoniousPrismCanvas must drive 240Hz draw loop via withFrameNanos", prismText.contains("withFrameNanos"))
        assertTrue("HarmoniousPrismCanvas must integrate AGSL anti-banding dither", prismText.contains("RuntimeShader") || prismText.contains("AgslShaderEngine"))
        assertTrue("HarmoniousPrismCanvas must bypass cleanly on LocalPitchBlackOled", prismText.contains("LocalPitchBlackOled.current"))
        assertTrue("HarmoniousPrismCanvas must respect LocalReducedMotion and LocalBackdropFrozen", prismText.contains("LocalReducedMotion.current") && prismText.contains("LocalBackdropFrozen.current"))
        assertTrue("HarmoniousPrismCanvas must trigger ExpressiveHaptics.prismPulse", prismText.contains("ExpressiveHaptics.prismPulse"))

        // Runtime math verification: boostVividChroma clamps channels within [0f, 1f] and boosts muted chroma
        val muted = Color(0.45f, 0.50f, 0.56f, 1f)
        val boosted = HarmoniousPrismMath.boostVividChroma(muted, vibrance = 1.35f)
        assertTrue(boosted.red in 0f..1f && boosted.green in 0f..1f && boosted.blue in 0f..1f)
        val mutedSpread = maxOf(muted.red, muted.green, muted.blue) - minOf(muted.red, muted.green, muted.blue)
        val boostedSpread = maxOf(boosted.red, boosted.green, boosted.blue) - minOf(boosted.red, boosted.green, boosted.blue)
        assertTrue("boostVividChroma must elevate muted saturation", boostedSpread >= mutedSpread)

        // Pure gray and alpha stay valid
        val gray = HarmoniousPrismMath.boostVividChroma(Color(0.5f, 0.5f, 0.5f, 0.8f), 1.4f)
        assertEquals(0.8f, gray.alpha, 0.001f)
        assertTrue(gray.red.isFinite() && gray.green.isFinite() && gray.blue.isFinite())

        // Bokeh orbit coordinates must always be finite
        for (i in 0 until 10) {
            val (bx, by) = HarmoniousPrismMath.computeBokehOrbit(i, phaseRad = i * 0.73f, width = 1080f, height = 2400f)
            assertTrue("bx[$i] must be finite", bx.isFinite())
            assertTrue("by[$i] must be finite", by.isFinite())
        }

        val backdropText = findFile("src/main/java/com/lastwave/app/ui/player/PlayerBackgroundBackdrop.kt").readText()
        assertTrue("PlayerBackgroundBackdrop must wire HarmoniousPrismBackdrop", backdropText.contains("HarmoniousPrismBackdrop("))
    }

    @Test
    fun testTwelveBitColorDepthAndExtendedLuminancePipeline() {
        val displayText = findFile("src/main/java/com/lastwave/app/ui/theme/DisplayCapabilities.kt").readText()
        assertTrue("DisplayCapabilities must configure COLOR_MODE_HDR", displayText.contains("COLOR_MODE_HDR"))
        assertTrue("DisplayCapabilities must configure COLOR_MODE_WIDE_COLOR_GAMUT", displayText.contains("COLOR_MODE_WIDE_COLOR_GAMUT"))
        assertTrue("DisplayCapabilities must set desiredHdrHeadroom", displayText.contains("desiredHdrHeadroom"))
        assertTrue("DisplayCapabilities must apply 1.6f vivid headroom", displayText.contains("1.6f"))

        val appText = findFile("src/main/java/com/lastwave/app/LastWaveApplication.kt").readText()
        assertTrue("LastWaveApplication must enable RGBA_F16 on non-low-RAM devices", appText.contains("RGBA_F16") && appText.contains("!lowRamDevice"))

        val stringsText = findFile("src/main/res/values/strings.xml").readText()
        assertFalse("strings.xml must contain ZERO standalone HDR tokens", Regex("\\bHDR\\b").containsMatchIn(stringsText))
    }

    @Test
    fun testExpressiveMultiTierHapticsWired() {
        val hapticsText = findFile("src/main/java/com/lastwave/app/ui/common/ExpressiveHaptics.kt").readText()
        assertTrue("ExpressiveHaptics must use VibrationEffect.Composition", hapticsText.contains("VibrationEffect.Composition"))
        assertTrue("ExpressiveHaptics must support PRIMITIVE_CLICK", hapticsText.contains("PRIMITIVE_CLICK"))
        assertTrue("ExpressiveHaptics must support PRIMITIVE_TICK or PRIMITIVE_LOW_TICK", hapticsText.contains("PRIMITIVE_TICK") || hapticsText.contains("PRIMITIVE_LOW_TICK"))
        assertTrue("ExpressiveHaptics must support PRIMITIVE_THUD", hapticsText.contains("PRIMITIVE_THUD"))
        assertTrue("ExpressiveHaptics must use USAGE_TOUCH", hapticsText.contains("USAGE_TOUCH"))
        assertTrue("ExpressiveHaptics must expose prismPulse", hapticsText.contains("fun prismPulse("))

        val prismText = findFile("src/main/java/com/lastwave/app/ui/theme/fusion/HarmoniousPrismCanvas.kt").readText()
        assertTrue("HarmoniousPrismCanvas must invoke ExpressiveHaptics.prismPulse", prismText.contains("ExpressiveHaptics.prismPulse("))
    }

    @Test
    fun testSymbioteNoOpBitmapLeakAndWindowLocationFix() {
        val transitionText = findFile("src/main/java/com/lastwave/app/ui/theme/SymbioteThemeTransition.kt").readText()
        assertTrue("SymbioteThemeTransition must call getLocationInWindow for PixelCopy rect", transitionText.contains("getLocationInWindow"))
        assertTrue("SymbioteThemeTransition must clear orphaned snapshot on no-op polarity tap", transitionText.contains("clearStaleSnapshotIfUnchanged") || transitionText.contains("capturedSnapshot = null"))
        assertTrue("SymbioteThemeTransition must guard stale snapshot timeout when not animating", transitionText.contains("delay(400L)"))
    }

    @Test
    fun testCanaryBumpsAndDeadStubCleanup() {
        val tomlText = findFile("gradle/libs.versions.toml").readText()
        assertTrue("libs.versions.toml must pin agp = 9.7.0-alpha02", tomlText.contains("agp = \"9.7.0-alpha02\""))
        assertTrue("libs.versions.toml must pin haze = 2.3.0", tomlText.contains("haze = \"2.3.0\""))

        val cmakeText = findFile("src/main/cpp/CMakeLists.txt").readText()
        assertTrue("CMakeLists.txt must upgrade FLAC to 1.5.0", cmakeText.contains("refs/tags/1.5.0.tar.gz"))
        val shaCount = Regex("URL_HASH\\s+SHA256=[0-9a-f]{64}").findAll(cmakeText).count()
        assertTrue("CMakeLists.txt must pin URL_HASH SHA256 for soxr, utfcpp, taglib, and flac (found $shaCount)", shaCount >= 4)
        assertTrue("CMakeLists.txt must preserve 16 KB ELF alignment", cmakeText.contains("max-page-size=16384"))

        val stringsText = findFile("src/main/res/values/strings.xml").readText()
        assertFalse("strings.xml must contain ZERO ArchiveTune Nightly dead widget strings", stringsText.contains("ArchiveTune Nightly"))
        assertFalse("strings.xml must contain ZERO legacy LastWave stops syncing", stringsText.contains("LastWave stops syncing"))

        val themeRepoText = findFile("src/main/java/com/lastwave/app/data/repository/ThemeRepository.kt").readText()
        assertFalse("ThemeRepository must contain ZERO pre-API-29 O_MR1 checks", themeRepoText.contains("O_MR1"))

        val settingsText = findFile("src/main/java/com/lastwave/app/ui/settings/SettingsScreen.kt").readText()
        assertTrue("SettingsScreen must use epsilon abs( comparison for UI Density Scale", settingsText.contains("abs(misc.uiScaleFactor"))
    }
}
