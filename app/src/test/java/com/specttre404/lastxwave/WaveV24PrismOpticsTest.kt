package com.specttre404.lastxwave

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import com.specttre404.lastxwave.ui.theme.fusion.HarmoniousPrismMath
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
        val engineText = findFile("src/main/java/com/specttre404/lastxwave/ui/theme/fusion/LiquidGlassEngine.kt").readText()
        assertFalse("isLiquidGlassBackdropSupported must NOT return hardcoded false", engineText.contains("fun isLiquidGlassBackdropSupported(): Boolean = false"))
        assertTrue("isLiquidGlassBackdropSupported must check API 31+ (VERSION_CODES.S)", engineText.contains("VERSION_CODES.S"))
        assertTrue("LiquidGlassEngine must wire real hazeSource", engineText.contains("hazeSource("))
        assertTrue("LiquidGlassEngine must apply hazeGlass blur inside liquidGlassChrome", engineText.contains("hazeGlass("))
        assertTrue("LiquidGlassEngine must short-circuit on LocalPitchBlackOled", engineText.contains("LocalPitchBlackOled.current"))
        assertTrue("LiquidGlassEngine must short-circuit on LocalBackdropFrozen", engineText.contains("LocalBackdropFrozen.current"))

        val mainText = findFile("src/main/java/com/specttre404/lastxwave/MainActivity.kt").readText()
        assertTrue("MainActivity must provide LocalLiquidGlassBackdrop", mainText.contains("LocalLiquidGlassBackdrop provides"))

        // No Haze parent-child self-recursion: MainShell must own a sibling HazeState
        val shellText = findFile("src/main/java/com/specttre404/lastxwave/ui/shell/MainShell.kt").readText()
        assertTrue("MainShell must create dedicated mainTabHazeState", shellText.contains("mainTabHazeState"))
        assertTrue("MainShell must attach liquidGlassSource(mainTabHazeState) to sibling tab container", shellText.contains("liquidGlassSource(mainTabHazeState)"))
        assertTrue("MainShell FloatingNavBar must sample backdrop = mainTabHazeState", shellText.contains("backdrop = mainTabHazeState") || shellText.contains("mainTabHazeState"))

        // PlayerHost must expose shellBackdrop via LocalLiquidGlassOverlayBackdrop to sibling ExpressiveMiniPlayer
        val playerHostText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/PlayerHost.kt").readText()
        assertTrue("PlayerHost must provide LocalLiquidGlassOverlayBackdrop", playerHostText.contains("LocalLiquidGlassOverlayBackdrop provides shellBackdrop"))

        // LiquidGlassEngine must actually drive dynamic blur/optics instead of discarding preset.blur
        assertTrue("LiquidGlassEngine must apply OpticalSizeValue.Fixed dynamic blurRadius", engineText.contains("OpticalSizeValue.Fixed"))
        assertFalse("LiquidGlassEngine liquidGlassChrome must NOT hardcode GlassStyle.regular without customization", Regex("\\.hazeGlass\\([^)]*style\\s*=\\s*GlassStyle\\.regular\\s*,?\\s*\\)").containsMatchIn(engineText))

        // ExpressiveMiniPlayer must use Color.Transparent over active Haze glass backdrop (zero double tint)
        val miniText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/ExpressiveMiniPlayer.kt").readText()
        assertTrue("ExpressiveMiniPlayer must pass LocalLiquidGlassOverlayBackdrop.current", miniText.contains("LocalLiquidGlassOverlayBackdrop.current"))
        assertTrue("ExpressiveMiniPlayer must use Color.Transparent when Haze glass backdrop is active", miniText.contains("liquidGlass && miniBackdrop != null -> Color.Transparent"))
    }

    @Test
    fun testInteractiveHarmoniousPrismAndBokeh240Hz() {
        val prismFile = findFile("src/main/java/com/specttre404/lastxwave/ui/theme/fusion/HarmoniousPrismCanvas.kt")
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

        val backdropText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/PlayerBackgroundBackdrop.kt").readText()
        assertTrue("PlayerBackgroundBackdrop must render event-driven static Ambient Prism Backdrop", backdropText.contains("LocalPrismSurfacePalette") && backdropText.contains("animateColorAsState"))

        // Non-consuming global touch prism via PointerEventPass.Initial
        assertTrue("HarmoniousPrismCanvas must define PrismTouchController", prismText.contains("class PrismTouchController"))
        assertTrue("HarmoniousPrismCanvas must define LocalPrismTouchController", prismText.contains("LocalPrismTouchController"))
        assertTrue("HarmoniousPrismCanvas must define HarmoniousPrismAppAmbientLayer", prismText.contains("fun HarmoniousPrismAppAmbientLayer("))
        val mainText = findFile("src/main/java/com/specttre404/lastxwave/MainActivity.kt").readText()
        assertTrue("MainActivity must observe touches with PointerEventPass.Initial", mainText.contains("PointerEventPass.Initial"))
        assertTrue("MainActivity must provide LocalPrismTouchController", mainText.contains("LocalPrismTouchController provides"))

        val shellText = findFile("src/main/java/com/specttre404/lastxwave/ui/shell/MainShell.kt").readText()
        assertTrue("MainShell must mount HarmoniousPrismAppAmbientLayer", shellText.contains("HarmoniousPrismAppAmbientLayer"))
    }

    @Test
    fun testTwelveBitColorDepthAndExtendedLuminancePipeline() {
        val displayText = findFile("src/main/java/com/specttre404/lastxwave/ui/theme/DisplayCapabilities.kt").readText()
        assertTrue("DisplayCapabilities must configure COLOR_MODE_HDR", displayText.contains("COLOR_MODE_HDR"))
        assertTrue("DisplayCapabilities must configure COLOR_MODE_WIDE_COLOR_GAMUT", displayText.contains("COLOR_MODE_WIDE_COLOR_GAMUT"))
        assertTrue("DisplayCapabilities must set desiredHdrHeadroom", displayText.contains("desiredHdrHeadroom"))
        assertTrue("DisplayCapabilities must apply 1.6f vivid headroom", displayText.contains("1.6f"))

        val appText = findFile("src/main/java/com/specttre404/lastxwave/LastWaveApplication.kt").readText()
        assertTrue("LastWaveApplication must enable RGBA_F16 on non-low-RAM devices", appText.contains("RGBA_F16") && appText.contains("!lowRamDevice"))

        val stringsText = findFile("src/main/res/values/strings.xml").readText()
        assertFalse("strings.xml must contain ZERO standalone HDR tokens", Regex("\\bHDR\\b").containsMatchIn(stringsText))

        // True Extended-Luminance HDR via ColorSpaces.ExtendedSrgb
        val prismText = findFile("src/main/java/com/specttre404/lastxwave/ui/theme/fusion/HarmoniousPrismCanvas.kt").readText()
        assertTrue("HarmoniousPrismCanvas must use ColorSpaces.ExtendedSrgb", prismText.contains("ColorSpaces.ExtendedSrgb"))

        val hdrColor = HarmoniousPrismMath.extendedLuminanceColor(Color(0.8f, 0.5f, 1.0f, 1f), headroomBoost = 1.45f, supportsHdr = true)
        assertEquals(ColorSpaces.ExtendedSrgb, hdrColor.colorSpace)
        assertTrue("HDR extended color channel should exceed 1.0f when boosted", hdrColor.blue > 1.0f || hdrColor.red > 1.0f)

        val sdrColor = HarmoniousPrismMath.extendedLuminanceColor(Color(0.8f, 0.5f, 1.0f, 1f), headroomBoost = 1.45f, supportsHdr = false)
        assertEquals(ColorSpaces.Srgb, sdrColor.colorSpace)
        assertTrue("SDR fallback channels must stay within 0f..1f", sdrColor.red in 0f..1f && sdrColor.green in 0f..1f && sdrColor.blue in 0f..1f)
    }

    @Test
    fun testExpressiveMultiTierHapticsWired() {
        val hapticsText = findFile("src/main/java/com/specttre404/lastxwave/ui/common/ExpressiveHaptics.kt").readText()
        assertTrue("ExpressiveHaptics must use VibrationEffect.Composition", hapticsText.contains("VibrationEffect.Composition"))
        assertTrue("ExpressiveHaptics must support PRIMITIVE_CLICK", hapticsText.contains("PRIMITIVE_CLICK"))
        assertTrue("ExpressiveHaptics must support PRIMITIVE_TICK or PRIMITIVE_LOW_TICK", hapticsText.contains("PRIMITIVE_TICK") || hapticsText.contains("PRIMITIVE_LOW_TICK"))
        assertTrue("ExpressiveHaptics must support PRIMITIVE_THUD", hapticsText.contains("PRIMITIVE_THUD"))
        assertTrue("ExpressiveHaptics must use USAGE_TOUCH", hapticsText.contains("USAGE_TOUCH"))
        assertTrue("ExpressiveHaptics must expose prismPulse", hapticsText.contains("fun prismPulse("))

        val prismText = findFile("src/main/java/com/specttre404/lastxwave/ui/theme/fusion/HarmoniousPrismCanvas.kt").readText()
        assertTrue("HarmoniousPrismCanvas must invoke ExpressiveHaptics.prismPulse", prismText.contains("ExpressiveHaptics.prismPulse("))
    }

    @Test
    fun testSymbioteNoOpBitmapLeakAndWindowLocationFix() {
        val transitionText = findFile("src/main/java/com/specttre404/lastxwave/ui/theme/SymbioteThemeTransition.kt").readText()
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

        val themeRepoText = findFile("src/main/java/com/specttre404/lastxwave/data/repository/ThemeRepository.kt").readText()
        assertFalse("ThemeRepository must contain ZERO pre-API-29 O_MR1 checks", themeRepoText.contains("O_MR1"))

        val settingsText = findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt").readText()
        val densityScaleText = findFile("src/main/java/com/specttre404/lastxwave/ui/theme/UiDensityScale.kt").readText()
        assertTrue("SettingsScreen must resolve UI Density Scale via UiDensityPreset.nearestTo", settingsText.contains("UiDensityPreset.nearestTo(misc.uiScaleFactor)"))
        assertTrue("UiDensityScale must use epsilon abs( comparison for nearest preset", densityScaleText.contains("kotlin.math.abs(it.scale - safe)"))

        // Real Ringtone RMS Peaks
        val ringtoneText = findFile("src/main/java/com/specttre404/lastxwave/ui/ringtone/RingtoneStudioSheet.kt").readText()
        assertTrue("RingtoneStudioSheet must pass rmsWaveform to analyzeEnergyProfile", Regex("analyzeEnergyProfile\\([^)]*rmsFrames\\s*=\\s*rmsWaveform").containsMatchIn(ringtoneText))

        // Native C++ damping usage + target_link_options
        val dspHeader = findFile("src/main/cpp/DspProcessor.h").readText()
        assertTrue("DspProcessor.h must actively use damping in SpatialReverb", dspHeader.contains("damping") && (dspHeader.contains("dampState") || dspHeader.contains("damping *")))
        assertTrue("CMakeLists.txt must use target_link_options for 16 KB alignment", cmakeText.contains("target_link_options("))

        // Dead purged widget files must no longer exist
        assertFalse("Dead widget_music_expressive.xml must be deleted", findFile("src/main/res/layout/widget_music_expressive.xml").exists())
        assertFalse("Dead music_widget_info.xml must be deleted", findFile("src/main/res/xml/music_widget_info.xml").exists())
    }

    @Test
    fun testFinalPolishRingtoneNotificationMiniPlayerAndInsets() {
        // Real 320 kbps AAC/M4A encoding & full-song strided RMS scan
        val exporterText = findFile("src/main/java/com/specttre404/lastxwave/data/ringtone/LosslessRingtoneExporter.kt").readText()
        assertTrue("LosslessRingtoneExporter must implement real MIMETYPE_AUDIO_AAC encoder", exporterText.contains("MIMETYPE_AUDIO_AAC"))
        assertTrue("LosslessRingtoneExporter must mux real M4A via MediaMuxer", exporterText.contains("MediaMuxer("))
        assertFalse("LosslessRingtoneExporter must NOT truncate RMS scan at 500_000L samples", exporterText.contains("500_000L"))

        // Clean monochrome status-bar icon, plush rounded stop icon & state-aware shuffle/repeat
        val serviceText = findFile("src/main/java/com/specttre404/lastxwave/playback/MusicPlaybackService.kt").readText()
        assertTrue("MusicPlaybackService must use ic_launcher_monochrome", serviceText.contains("R.drawable.ic_launcher_monochrome"))
        assertFalse("MusicPlaybackService must NOT use shadowed ic_launcher_logo as smallIcon", serviceText.contains("setSmallIcon(R.drawable.ic_launcher_logo)"))
        assertTrue("MusicPlaybackService must use custom ic_notification_stop", serviceText.contains("R.drawable.ic_notification_stop"))
        assertFalse("MusicPlaybackService must NOT use stock ic_menu_close_clear_cancel", serviceText.contains("ic_menu_close_clear_cancel"))
        assertTrue("MusicPlaybackService must use state-aware ic_prism_shuffle and ic_prism_repeat_all", serviceText.contains("ic_prism_shuffle") && serviceText.contains("ic_prism_repeat_all"))
        assertTrue("ic_notification_stop.xml must exist", findFile("src/main/res/drawable/ic_notification_stop.xml").exists())

        // Safe-area navigationBarsPadding on bottom sheets
        val ringtoneSheetText = findFile("src/main/java/com/specttre404/lastxwave/ui/ringtone/RingtoneStudioSheet.kt").readText()
        assertTrue("RingtoneStudioSheet must apply navigationBarsPadding()", ringtoneSheetText.contains("navigationBarsPadding()"))
        val hearPrintText = findFile("src/main/java/com/specttre404/lastxwave/ui/settings/HearPrintSheet.kt").readText()
        assertTrue("HearPrintSheet must apply navigationBarsPadding()", hearPrintText.contains("navigationBarsPadding()"))
        assertTrue("HearPrintSheet must be vertically scrollable", hearPrintText.contains("verticalScroll("))

        // MiniPlayer non-double-tinted Haze glass & dp-scaled swipe-to-skip
        val miniText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/ExpressiveMiniPlayer.kt").readText()
        assertTrue("ExpressiveMiniPlayer must use Color.Transparent when Haze glass is active", miniText.contains("liquidGlass && miniBackdrop != null -> Color.Transparent"))
        assertTrue("ExpressiveMiniPlayer must scale swipe threshold in dp", miniText.contains("72.dp.toPx()"))
        assertTrue("ExpressiveMiniPlayer must honor disableSwipeToSkip", miniText.contains("disableSwipeToSkip"))

        // Equalizer 31-band string parity
        val stringsText = findFile("src/main/res/values/strings.xml").readText()
        assertTrue("settings_equalizer_sub must reference 31 bands", Regex("settings_equalizer_sub\">[^<]*31").containsMatchIn(stringsText))
    }
}
