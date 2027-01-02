package com.specttre404.lastxwave

import com.specttre404.lastxwave.data.local.LyricsAnimation
import com.specttre404.lastxwave.data.lyrics.LocalLyricsParserAndEditor
import com.specttre404.lastxwave.data.lyrics.LyricsEnhancements
import com.specttre404.lastxwave.ui.player.PrismSeekbarMath
import com.specttre404.lastxwave.ui.player.PrismSeekbarStyle
import com.specttre404.lastxwave.ui.theme.AppIconManager
import com.specttre404.lastxwave.ui.theme.AppIconStyle
import com.specttre404.lastxwave.ui.theme.ContrastUtils
import com.specttre404.lastxwave.ui.theme.fusion.EyeComfortMode
import com.specttre404.lastxwave.ui.theme.fusion.HarmoniousPrismBlendRegistry
import com.specttre404.lastxwave.ui.theme.fusion.PrismMaterialPreset
import com.specttre404.lastxwave.ui.theme.fusion.PrismSurfaceTone
import com.specttre404.lastxwave.ui.theme.fusion.PrismThemeEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class HarmoniousPrism2027OverhaulTest {

    private fun projectFile(relativePath: String): File {
        val stripped = relativePath.removePrefix("app/")
        val candidates = listOf(
            File(relativePath),
            File("../$relativePath"),
            File(stripped),
            File("app/$relativePath"),
        )
        return candidates.firstOrNull { it.exists() } ?: File(relativePath)
    }

    @Test
    fun packageContractUsesCleanLastxwaveIdentity() {
        val gradle = projectFile("app/build.gradle.kts").readText()
        assertTrue(gradle.contains("""namespace = "com.specttre404.lastxwave""""))
        assertTrue(gradle.contains("""applicationId = "com.specttre404.lastxwave""""))
        assertTrue(gradle.contains("isDebuggable = false"))
        assertTrue(gradle.contains("useLegacyPackaging = false"))

        val manifest = projectFile("app/src/main/AndroidManifest.xml").readText()
        assertTrue(manifest.contains("""android:allowBackup="false""""))
        assertTrue(manifest.contains("""android:authorities="${'$'}{applicationId}.fileprovider""""))
        assertTrue(manifest.contains("""android:theme="@style/Theme.LastXWave.Starting""""))
        assertFalse(manifest.contains("com.lastwave.app"))
        assertFalse(manifest.contains("com.specttre404.lastwavex"))

        val shortcuts = projectFile("app/src/main/res/xml/shortcuts.xml").readText()
        assertTrue(shortcuts.contains("""android:targetPackage="com.specttre404.lastxwave""""))
        assertFalse(shortcuts.contains("com.lastwave.app"))

        val proguard = projectFile("app/proguard-rules.pro").readText()
        assertTrue(proguard.contains("com.specttre404.lastxwave.playback.NativeAudioEngine"))
        assertFalse(proguard.contains("com.lastwave.app"))
    }

    @Test
    fun harmoniousPrism2027TrioAndFiveStateContrastContract() {
        assertEquals(100, HarmoniousPrismBlendRegistry.totalTrioPercent())
        assertEquals(45, HarmoniousPrismBlendRegistry.TRIO_PRECISION_PERCENT)
        assertEquals(30, HarmoniousPrismBlendRegistry.TRIO_OPTICAL_PERCENT)
        assertEquals(25, HarmoniousPrismBlendRegistry.TRIO_MOTION_PERCENT)
        assertEquals(100, HarmoniousPrismBlendRegistry.totalBlendPercent())
        assertEquals(
            listOf(21, 13, 11, 17, 9, 4, 14, 7, 4),
            HarmoniousPrismBlendRegistry.pillars.map { it.weightPercent },
        )

        // Bright yellow (60°), lime (100°), cyan (185°), violet (275°)
        val testHues = listOf(60f, 100f, 185f, 275f)
        assertEquals(2, PrismSurfaceTone.entries.size)
        for (tone in PrismSurfaceTone.entries) {
            for (hue in testHues) {
                for (mono in listOf(false, true)) {
                    for (comfort in EyeComfortMode.entries) {
                        val pal = PrismThemeEngine.buildPalette(
                            tone = tone,
                            systemIsDark = tone == PrismSurfaceTone.PRISM_DARK,
                            seedHueDeg = hue,
                            tintChroma = 0.85f,
                            monochrome = mono,
                            eyeComfortMode = comfort,
                            dotMatrixEnabled = true,
                            hourOfDay = 22,
                        )
                        val fillRatio = ContrastUtils.contrastRatio(pal.onAccent, pal.accentFill)
                        assertTrue(
                            "onAccent contrast failed ($fillRatio) on tone=$tone hue=$hue mono=$mono",
                            fillRatio >= 4.5f,
                        )
                        val inkRatio = ContrastUtils.contrastRatio(pal.accentInk, pal.bg)
                        assertTrue(
                            "accentInk contrast failed ($inkRatio) on tone=$tone hue=$hue mono=$mono",
                            inkRatio >= 4.5f,
                        )
                        if (tone == PrismSurfaceTone.PRISM_DARK && mono) {
                            assertEquals(
                                "OLED-safe mono Prism Dark bg must remain pure #000000 even with Eye-Comfort",
                                androidx.compose.ui.graphics.Color.Black,
                                pal.bg,
                            )
                        }
                    }
                }
            }
        }
        assertEquals(PrismMaterialPreset.SOLID, PrismMaterialPreset.fromTintSlider(0.95f))
        assertEquals(PrismMaterialPreset.REALISTIC, PrismMaterialPreset.fromTintSlider(0.15f))
    }

    @Test
    fun legacyPlayerLayoutAndBackgroundCanvasArePurged() {
        val prefs = projectFile("app/src/main/java/com/specttre404/lastxwave/data/local/SettingsPreferences.kt").readText()
        assertFalse(prefs.contains("enum class PlayerStyle"))
        assertFalse(prefs.contains("enum class PlayerBackgroundStyle"))

        val settingsScreen = projectFile("app/src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt").readText()
        assertFalse(settingsScreen.contains("Player Layout Architecture"))
        assertFalse(settingsScreen.contains("Player Background Canvas"))

        val diag = projectFile("app/src/main/java/com/specttre404/lastxwave/ui/settings/SettingsSystemDiagnosticsSection.kt").readText()
        assertFalse(diag.contains("fun SettingsPlayerStyleSheet"))
        assertFalse(diag.contains("fun SettingsPlayerBgStyleSheet"))
    }

    @Test
    fun allSixLyricsOptionsParsingOffsetAndVisibilityLock() {
        assertEquals(6, LyricsAnimation.entries.size)

        val enhancedLrc = """
            [offset:500]
            [00:10.00][00:30.25]<00:10.00>Hello <00:10.50>prism world
            [00:40.125]
        """.trimIndent()
        assertEquals(500L, LyricsEnhancements.extractLrcOffsetMs(enhancedLrc))
        val parsed = LocalLyricsParserAndEditor.parseLrc(enhancedLrc)
        assertEquals(3, parsed.size)
        assertEquals(10_500L, parsed[0].timestampMs)
        assertEquals("Hello prism world", parsed[0].text)
        assertEquals(30_750L, parsed[1].timestampMs)
        assertEquals("♪", parsed[2].text)

        val tokens = LyricsEnhancements.parseWordKaraokeTokens("<00:10.00>Hello <00:10.50>world")
        assertEquals(2, tokens.size)
        assertEquals("Hello", tokens[0].text)
        assertEquals(10_500L, tokens[1].timestampMs)

        assertEquals(9_500L, LyricsEnhancements.computeSeekPositionWithOffset(10_000L, 500L, 60_000L))
        assertEquals(0L, LyricsEnhancements.computeSeekPositionWithOffset(100L, 500L, 60_000L))

        val constellations = projectFile("app/src/main/java/com/specttre404/lastxwave/ui/player/ConstellationsLyricsView.kt").readText()
        val inkPath = projectFile("app/src/main/java/com/specttre404/lastxwave/ui/player/InkPathLyricsView.kt").readText()
        assertFalse(constellations.contains(".background(Color.Black)"))
        assertFalse(inkPath.contains(".background(Color.Black)"))
        assertTrue(constellations.contains("LocalPrismSurfacePalette"))
        assertTrue(inkPath.contains("LocalPrismSurfacePalette"))

        val lyricsView = projectFile("app/src/main/java/com/specttre404/lastxwave/ui/player/LyricsView.kt").readText()
        assertTrue(lyricsView.contains("delay(3_500L)"))
    }

    @Test
    fun allNineOsSeekbarStylesClampingAndTenPercentHaptics() {
        assertEquals(9, PrismSeekbarStyle.entries.size)
        assertEquals(0f, PrismSeekbarMath.clampProgress(-0.5f), 0.0001f)
        assertEquals(1f, PrismSeekbarMath.clampProgress(1.8f), 0.0001f)
        assertEquals(0f, PrismSeekbarMath.clampProgress(Float.NaN), 0.0001f)
        assertEquals(0f, PrismSeekbarMath.clampProgress(Float.POSITIVE_INFINITY), 0.0001f)
        assertEquals(0.5f, PrismSeekbarMath.progressFraction(50_000L, 100_000L), 0.0001f)
        assertEquals(0f, PrismSeekbarMath.progressFraction(50_000L, 0L), 0.0001f)

        assertEquals(0, PrismSeekbarMath.hapticBucketForFraction(0.05f))
        assertEquals(1, PrismSeekbarMath.hapticBucketForFraction(0.10f))
        assertEquals(10, PrismSeekbarMath.hapticBucketForFraction(1.0f))
        assertFalse(PrismSeekbarMath.shouldFireTenPercentDetent(2, 0.25f))
        assertTrue(PrismSeekbarMath.shouldFireTenPercentDetent(2, 0.30f))
    }

    @Test
    fun launcherAliasOrderingEnablesTargetBeforeDisablingOthers() {
        assertEquals(4, AppIconStyle.entries.size)
        AppIconStyle.entries.forEach { target ->
            val steps = AppIconManager.buildOrderedToggleSteps(target)
            assertEquals(4, steps.size)
            assertEquals(target.aliasClassName to true, steps.first())
            assertEquals(1, steps.count { it.second })
            assertEquals(3, steps.drop(1).count { !it.second })
            assertTrue(steps.all { it.first.startsWith("com.specttre404.lastxwave.") })
        }
    }

    @Test
    fun settingsFourHubsHaveCleanStructureAndNoDuplicates() {
        val settings = projectFile("app/src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt").readText()
        assertTrue(settings.contains("""listOf("General", "Audio", "Appearance", "System")"""))
        assertTrue("Audio hub must surface Live DSP Telemetry launch card", settings.contains("""title = "Live DSP Telemetry""""))
        assertTrue("Appearance hub must render single unified ThemeModeSelectorCard", settings.contains("ThemeModeSelectorCard("))
        assertFalse("Duplicate Dynamic Color bento card must be removed", settings.contains("""Text("Dynamic Color""""))
        assertFalse("Duplicate OLED Black bento card must be removed", settings.contains("""Text("OLED Black""""))
    }

    @Test
    fun nonXLauncherIconsHaveOneToOneDripParity() {
        val fgFiles = listOf(
            "app/src/main/res/drawable/ic_launcher_foreground.xml",
            "app/src/main/res/drawable/ic_launcher_fg_charcoal.xml",
            "app/src/main/res/drawable/ic_launcher_fg_obsidian.xml",
            "app/src/main/res/drawable/ic_launcher_fg_mono.xml",
            "app/src/main/res/drawable/ic_launcher_monochrome.xml",
            "app/src/main/res/drawable/ic_splash_icon.xml",
        )
        fgFiles.forEach { path ->
            val xml = projectFile(path).readText()
            assertFalse("Old X-Prism diagonal path must not exist in $path", xml.contains("M29,31L46,54L29,77"))
            assertFalse("Zero X-Prism comment allowed in $path", xml.contains("X-Prism"))
        }
        val appearance = projectFile("app/src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAppearanceSection.kt").readText()
        assertTrue("App Icon Drip must render exact backgroundRes", appearance.contains("iconStyle.backgroundRes"))
        assertTrue("App Icon Drip must render exact foregroundRes", appearance.contains("iconStyle.foregroundRes"))
        assertEquals(4, AppIconStyle.entries.map { it.foregroundRes }.toSet().size)
        assertEquals(4, AppIconStyle.entries.map { it.backgroundRes }.toSet().size)
    }

    @Test
    fun prismShadersCalibrationAndLiveDspTelemetryFormatter() {
        assertEquals(0.38f, com.specttre404.lastxwave.ui.theme.fusion.PrismShaders.reflectionPeakAlpha(isDark = false, isOled = false), 0.001f)
        assertEquals(0.14f, com.specttre404.lastxwave.ui.theme.fusion.PrismShaders.reflectionPeakAlpha(isDark = true, isOled = false), 0.001f)
        assertEquals(0.18f, com.specttre404.lastxwave.ui.theme.fusion.PrismShaders.reflectionPeakAlpha(isDark = true, isOled = true), 0.001f)

        val bufPct = com.specttre404.lastxwave.ui.settings.LiveDspTelemetryFormatter.formatBufferPercent(
            positionMs = 10_000L,
            bufferedMs = 25_000L,
            durationMs = 180_000L,
        )
        assertEquals(50, bufPct)
        val snap = com.specttre404.lastxwave.ui.settings.LiveDspTelemetryFormatter.formatSnapshot(
            codec = "FLAC",
            bitrateKbps = 1411,
            sampleRateKhz = 96.0,
            bitDepth = 24,
            channels = "2.0 Stereo",
            bufferPct = 50,
            underruns = 0L,
            sessionId = 42,
            route = "USB-DAC Direct",
            bitPerfect = true,
            dspBypassed = false,
        )
        assertTrue(snap.contains("com.specttre404.lastxwave"))
        assertTrue(snap.contains("FLAC | 1411 kbps | 96.0 kHz | 24-bit"))
        assertTrue(snap.contains("BIT-PERFECT"))
    }

    @Test
    fun venomRestoredFluidNoTapTrapAndZeroSlop() {
        val mainActivity = projectFile("app/src/main/java/com/specttre404/lastxwave/MainActivity.kt").readText()
        assertFalse("Root PointerEventPass.Initial tap trap must be gone", mainActivity.contains("PointerEventPass.Initial"))
        assertFalse("Legacy SymbioteThemeTransition must stay purged", mainActivity.contains("SymbioteThemeTransition"))
        assertTrue("MainActivity must wire repaired VenomThemeTransition", mainActivity.contains("VenomThemeTransition("))

        val venomFile = projectFile("app/src/main/java/com/specttre404/lastxwave/ui/theme/VenomThemeTransition.kt").readText()
        assertFalse("Venom overlay must never intercept screen taps", venomFile.contains(".pointerInput("))
        assertTrue("Venom must sync WindowCompat polarity on frame 0", venomFile.contains("isAppearanceLightStatusBars"))

        val appearance = projectFile("app/src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAppearanceSection.kt").readText()
        assertTrue("Appearance must expose Venom Fluid Flip toggle", appearance.contains("Venom Fluid Flip"))

        val canvas = projectFile("app/src/main/java/com/specttre404/lastxwave/ui/theme/fusion/HarmoniousPrismCanvas.kt").readText()
        assertFalse("Fallback PointerEventPass.Initial trap must be gone", canvas.contains("PointerEventPass.Initial"))
        assertFalse("Blank-screen haptic pulse must be gone", canvas.contains("ExpressiveHaptics.prismPulse"))

        val feed = projectFile("app/src/main/java/com/specttre404/lastxwave/ui/feed/FeedScreen.kt").readText()
        assertFalse(feed.contains("Crafted with passion"))
        assertTrue(feed.contains("Engineered locally by Ishan"))
    }

    @Test
    fun venomFlipMathAndDoubleTapCancel() {
        assertTrue(com.specttre404.lastxwave.ui.theme.VenomFlipMath.FLIP_DURATION_MS <= 480)
        assertTrue(com.specttre404.lastxwave.ui.theme.VenomFlipMath.computeMaxRadius(1080f, 2400f, 540f, 1200f) > 1300f)
        assertTrue(com.specttre404.lastxwave.ui.theme.VenomFlipMath.shouldInstantCut(enabled = false, reducedMotion = false))
        assertTrue(com.specttre404.lastxwave.ui.theme.VenomFlipMath.shouldInstantCut(enabled = true, reducedMotion = true))
        assertFalse(com.specttre404.lastxwave.ui.theme.VenomFlipMath.shouldInstantCut(enabled = true, reducedMotion = false))
        assertEquals(2, com.specttre404.lastxwave.ui.theme.VenomFlipMath.resolveNextGeneration(1))
    }

    @Test
    fun opticsWiredZeroHazeJargonAndNoDoubleSplash() {
        val blurRealistic = com.specttre404.lastxwave.ui.theme.fusion.PrismOpticsConfig.trinityBlurDp(
            com.specttre404.lastxwave.ui.theme.fusion.PrismMaterialPreset.REALISTIC,
            0.35f,
            20f,
        )
        val blurSolid = com.specttre404.lastxwave.ui.theme.fusion.PrismOpticsConfig.trinityBlurDp(
            com.specttre404.lastxwave.ui.theme.fusion.PrismMaterialPreset.SOLID,
            0.35f,
            20f,
        )
        assertTrue("Trinity blur must produce non-zero blur for REALISTIC preset", blurRealistic > 0f)
        assertEquals(0f, blurSolid, 0.001f)
        val glass = projectFile("app/src/main/java/com/specttre404/lastxwave/ui/theme/fusion/LiquidGlassEngine.kt").readText()
        assertTrue("LiquidGlassEngine must invoke PrismOpticsConfig.trinityBlurDp", glass.contains("PrismOpticsConfig.trinityBlurDp"))

        val splash = projectFile("app/src/main/java/com/specttre404/lastxwave/ui/splash/SplashScreen.kt").readText()
        assertFalse("Double-splash 'Preparing your music' must be removed", splash.contains("Preparing your music", ignoreCase = true))

        val uiDir = projectFile("app/src/main/java/com/specttre404/lastxwave/ui")
        val hazeHits = uiDir.walkTopDown().filter { it.isFile && it.extension == "kt" }
            .filter { it.readText().contains("Haze 2.3", ignoreCase = true) }
            .map { it.name }.toList()
        assertTrue("Zero user-facing Haze 2.3 jargon allowed: $hazeHits", hazeHits.isEmpty())
    }

    @Test
    fun hindiSchwaDeletionAndPrecomputeBatch() {
        val roman = com.specttre404.lastxwave.data.lyrics.OfflineRomanizer::transliterateHindiWithSchwaDeletion
        assertEquals("kar", roman("कर"))
        assertEquals("zid", roman("ज़िद"))
        assertEquals("chaand", roman("चाँद"))
        assertEquals("main", roman("मैं"))
        assertEquals("dil", roman("दिल"))
        assertEquals("farq", roman("फ़र्क़"))
        assertEquals("har", roman("हर"))
        val batch = com.specttre404.lastxwave.data.lyrics.OfflineRomanizer.precomputeBatch(listOf("दिल", "चाँद", "Hello"))
        assertEquals("dil", batch["दिल"])
        assertEquals("chaand", batch["चाँद"])
        assertFalse(batch.containsKey("Hello"))
    }

    @Test
    fun eyeComfortPreservesOledTrueBlackWhileWarmingInk() {
        val cool = PrismThemeEngine.buildPalette(
            tone = PrismSurfaceTone.PRISM_DARK,
            systemIsDark = true,
            seedHueDeg = 195f,
            monochrome = true,
            eyeComfortMode = EyeComfortMode.OFF,
        )
        val warm = PrismThemeEngine.buildPalette(
            tone = PrismSurfaceTone.PRISM_DARK,
            systemIsDark = true,
            seedHueDeg = 195f,
            monochrome = true,
            eyeComfortMode = EyeComfortMode.WARM,
        )
        assertEquals(androidx.compose.ui.graphics.Color.Black, warm.bg)
        assertTrue("Warm OLED foreground ink should lower blue channel", warm.ink.blue < cool.ink.blue)
    }

    @Test
    fun twoThemePrismResolvesBinaryPolarityAndMigratesLegacyValues() {
        assertFalse(PrismThemeEngine.resolveEffectiveIsDark(PrismSurfaceTone.PRISM_LIGHT, systemIsDark = true))
        assertTrue(PrismThemeEngine.resolveEffectiveIsDark(PrismSurfaceTone.PRISM_DARK, systemIsDark = false))
        assertEquals(PrismSurfaceTone.PRISM_LIGHT, PrismSurfaceTone.fromStorage("tinted_light"))
        assertEquals(PrismSurfaceTone.PRISM_LIGHT, PrismSurfaceTone.fromStorage("light"))
        assertEquals(PrismSurfaceTone.PRISM_DARK, PrismSurfaceTone.fromStorage("system"))
        assertEquals(PrismSurfaceTone.PRISM_DARK, PrismSurfaceTone.fromStorage("solar_schedule"))
        assertEquals(PrismSurfaceTone.PRISM_DARK, PrismSurfaceTone.fromStorage("tinted_charcoal"))
        assertEquals(PrismSurfaceTone.PRISM_DARK, PrismSurfaceTone.fromStorage("obsidian_oled"))
        assertEquals(PrismSurfaceTone.PRISM_DARK, PrismSurfaceTone.fromStorage("theme_park"))
    }

    @Test
    fun appIconManagerFromIdMigratesLegacyValuesSafely() {
        assertEquals(AppIconStyle.TINTED_CHARCOAL, AppIconStyle.fromId("stealth_mono"))
        assertEquals(AppIconStyle.OBSIDIAN_OLED, AppIconStyle.fromId("cyber_cyan"))
        assertEquals(AppIconStyle.MONOCHROME_MATRIX, AppIconStyle.fromId("mono_matrix"))
        assertEquals(AppIconStyle.PRISM_DEFAULT, AppIconStyle.fromId("legacy_removed_id"))
    }

    @Test
    fun liveDspTelemetryResolvesAllAudioOutputRoutes() {
        assertEquals("USB-DAC Direct", com.specttre404.lastxwave.ui.settings.LiveDspTelemetryFormatter.resolveRouteLabel(android.media.AudioDeviceInfo.TYPE_USB_DEVICE))
        assertEquals("Wired Analog", com.specttre404.lastxwave.ui.settings.LiveDspTelemetryFormatter.resolveRouteLabel(android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES))
        assertEquals("Bluetooth / LE Audio", com.specttre404.lastxwave.ui.settings.LiveDspTelemetryFormatter.resolveRouteLabel(android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP))
        assertEquals("Internal Speaker", com.specttre404.lastxwave.ui.settings.LiveDspTelemetryFormatter.resolveRouteLabel(android.media.AudioDeviceInfo.TYPE_BUILTIN_SPEAKER))
        assertEquals("System Audio Route", com.specttre404.lastxwave.ui.settings.LiveDspTelemetryFormatter.resolveRouteLabel(null))
    }
}
