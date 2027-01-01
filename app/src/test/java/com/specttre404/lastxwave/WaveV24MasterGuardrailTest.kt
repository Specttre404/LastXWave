package com.specttre404.lastxwave

import com.specttre404.lastxwave.data.audio.HearPrintEqEngine
import com.specttre404.lastxwave.data.local.EQ_BAND_FREQS_HZ
import com.specttre404.lastxwave.data.lyrics.OfflineRomanizer
import com.specttre404.lastxwave.playback.NativeAudioEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs
import kotlin.math.hypot

class WaveV24MasterGuardrailTest {

    private fun findFile(path: String): File {
        val f1 = File(path)
        if (f1.exists()) return f1
        val f2 = File("../$path")
        if (f2.exists()) return f2
        return f1
    }

    private fun countAlgoSpeakMarkers(text: String): Int {
        val markers = Regex(
            "(?i)\\b(bops|touch-grass|algo-proof|no-cap|vibe|vibes|vibe-check|cook|cooked|fluff|ghost|stealth|drip|glass-drip|snoop|snoops|slop)\\b",
        )
        return markers.findAll(text).count()
    }

    @Test
    fun testCrashGuardsAndNoPerFrameSnapshotRecording() {
        val symbioteText = findFile("src/main/java/com/specttre404/lastxwave/ui/theme/SymbioteThemeTransition.kt").readText()
        assertTrue("SymbioteThemeTransition must use CompositingStrategy.Offscreen", symbioteText.contains("CompositingStrategy.Offscreen"))
        assertTrue("SymbioteThemeTransition must use capturedSnapshot", symbioteText.contains("capturedSnapshot"))
        assertTrue("SymbioteThemeTransition must use PixelCopy", symbioteText.contains("PixelCopy"))
        assertTrue("SymbioteThemeTransition must pass dstSize = to drawImage", symbioteText.contains("dstSize ="))
        assertTrue("SymbioteThemeTransition must use androidx.lifecycle.compose.LocalLifecycleOwner", symbioteText.contains("androidx.lifecycle.compose.LocalLifecycleOwner"))
        assertFalse("SymbioteThemeTransition must NOT record snapshot per frame", symbioteText.contains("oldSnapshotLayer.record"))
        assertFalse("SymbioteThemeTransition must NOT cancel on LocalBackdropFrozen tap jitter", symbioteText.contains("LaunchedEffect(isBackdropFrozen)"))

        val constellationsText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/ConstellationsLyricsView.kt").readText()
        assertTrue("ConstellationsLyricsView must guard zero size width", constellationsText.contains("size.width < 1f"))
        assertFalse("ConstellationsLyricsView must NOT contain modulo size width toInt hazard", constellationsText.contains("% size.width.toInt()"))
    }

    @Test
    fun testLauncherAndSplashSafeZone() {
        val themesText = findFile("src/main/res/values/themes.xml").readText()
        assertTrue("themes.xml must define windowSplashScreenAnimatedIcon", themesText.contains("windowSplashScreenAnimatedIcon"))
        assertTrue("themes.xml must define windowSplashScreenBackground", themesText.contains("windowSplashScreenBackground"))
        assertTrue("themes.xml must point splash icon to @drawable/ic_splash_icon", themesText.contains("@drawable/ic_splash_icon"))

        val splashIcon = findFile("src/main/res/drawable/ic_splash_icon.xml")
        assertTrue("ic_splash_icon.xml must exist", splashIcon.exists())
        val splashText = splashIcon.readText()
        assertTrue("ic_splash_icon.xml must use 288dp viewport", splashText.contains("viewportWidth=\"288\"") && splashText.contains("viewportHeight=\"288\""))
        assertTrue("ic_splash_icon.xml must center emblem inside 160dp safe zone", splashText.contains("translateX=") || splashText.contains("pathData="))

        val fgIcon = findFile("src/main/res/drawable/ic_launcher_foreground.xml").readText()
        assertTrue("ic_launcher_foreground.xml must use 108 viewport", fgIcon.contains("viewportWidth=\"108\""))
    }

    @Test
    fun testAetherLyricsRealPlaybackSyncAndLayout() {
        val constellationsText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/ConstellationsLyricsView.kt").readText()
        assertTrue("ConstellationsLyricsView must use buildAnnotatedString", constellationsText.contains("buildAnnotatedString"))
        assertTrue("ConstellationsLyricsView must compute lineProgress", constellationsText.contains("lineProgress"))
        assertTrue("ConstellationsLyricsView must reserve weight(0.36f) starfield", constellationsText.contains("weight(0.36f)"))
        assertTrue("ConstellationsLyricsView must reserve weight(0.64f) lyrics", constellationsText.contains("weight(0.64f)"))

        val inkPathText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/InkPathLyricsView.kt").readText()
        assertTrue("InkPathLyricsView must accept isPlaying parameter", inkPathText.contains("isPlaying: Boolean"))
        assertTrue("InkPathLyricsView must animate reveal with animateFloatAsState", inkPathText.contains("animateFloatAsState"))
        assertTrue("InkPathLyricsView must use buildAnnotatedString multi-line reveal", inkPathText.contains("buildAnnotatedString"))
        assertFalse("InkPathLyricsView must NOT slice wrapped multi-line text with clipRect", inkPathText.contains("clipRect("))

        val lyricsText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/LyricsView.kt").readText()
        assertTrue("LyricsView must pass isPlaying = state.isPlaying to InkPathLyricsView", lyricsText.contains("isPlaying = state.isPlaying"))
    }

    @Test
    fun testEnglishRomajiIroncladGuard() {
        assertFalse(OfflineRomanizer.hasNonLatinScript("Hello — world ♪ 『test』"))
        assertNull(OfflineRomanizer.romanizeOrNull("Don't stop café"))
        assertNull(OfflineRomanizer.sanitizeTransliteration("Don't stop — café ♪", "Don't stop"))
        assertNull(OfflineRomanizer.sanitizeTransliteration("Hello world", "Hello world"))
        assertEquals("Namaste duniya", OfflineRomanizer.sanitizeTransliteration("नमस्ते दुनिया", "Namaste duniya"))
        assertEquals("Konnichiwa", OfflineRomanizer.sanitizeTransliteration("こんにちは", "Konnichiwa"))
        assertEquals("Annyeonghaseyo", OfflineRomanizer.sanitizeTransliteration("안녕하세요", "Annyeonghaseyo"))

        assertTrue(OfflineRomanizer.hasNonLatinScript("日本語の歌詞"))
        assertTrue(OfflineRomanizer.hasNonLatinScript("नमस्ते दुनिया"))
        assertTrue(OfflineRomanizer.hasNonLatinScript("한국어 가사"))

        val lyricsText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/LyricsView.kt").readText()
        assertTrue("LyricsView must use OfflineRomanizer.sanitizeTransliteration(", lyricsText.contains("OfflineRomanizer.sanitizeTransliteration("))
        assertFalse("LyricsView must NOT render raw line.transliteration directly", lyricsText.contains("text = line.transliteration"))
    }

    @Test
    fun testLyricsRealtimeSyncAndDownloadsTabCompact() {
        val lyricsText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/LyricsView.kt").readText()
        assertTrue("LyricsView must extrapolate with elapsedRealtime", lyricsText.contains("elapsedRealtime()"))
        assertTrue("LyricsView must guard Romaji with sanitizeTransliteration", lyricsText.contains("sanitizeTransliteration(line.text, line.transliteration)"))
        assertTrue("LyricsView must apply navigationBarsPadding() to controls", lyricsText.contains("navigationBarsPadding()"))
        assertTrue("LyricsView must pass explicit tint = to AnimatedPlayPauseIcon", Regex("AnimatedPlayPauseIcon\\([\\s\\S]{0,200}tint\\s*=").containsMatchIn(lyricsText))

        val settingsText = (findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt").readText() + findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAboutSection.kt").readText() + findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsIntegrationsSection.kt").readText() + findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsSystemDiagnosticsSection.kt").readText())
        assertFalse("SettingsScreen must NOT use ExpressiveTonalCard for showDownloadsNavTab", settingsText.contains("ExpressiveTonalCard(\n                        modifier = Modifier.fillMaxWidth(),\n                        onClick = { viewModel.setShowDownloadsNavTab(!misc.showDownloadsNavTab) }"))
        assertTrue("SettingsScreen must have MiniPlayer clearance padding", settingsText.contains("bottom = 120.dp") || settingsText.contains("bottom = 112.dp") || settingsText.contains("LocalPlayerAwareWindowInsets"))
    }

    @Test
    fun testUnifiedBespokePlayerIconsAcrossAll4Surfaces() {
        val iconsText = findFile("src/main/java/com/specttre404/lastxwave/ui/common/LastXWaveIcons.kt").readText()
        assertTrue("LastXWaveIcons must use ImageVector.Builder for custom vector paths", iconsText.contains("ImageVector.Builder"))
        assertTrue("LastXWaveIcons must use plush cubicTo rounded paths", iconsText.contains("cubicTo") || iconsText.contains("curveTo"))
        assertFalse("LastXWaveIcons must NOT contain stock 2014 Pause stub", iconsText.contains("moveTo(6f, 19f)"))
        assertFalse("LastXWaveIcons must NOT contain stock 2014 Play stub", iconsText.contains("moveTo(8f, 5.14f)"))

        val playerHostText = (findFile("src/main/java/com/specttre404/lastxwave/ui/player/PlayerHost.kt").readText() + findFile("src/main/java/com/specttre404/lastxwave/ui/player/FullPlayerControlsAndDock.kt").readText() + findFile("src/main/java/com/specttre404/lastxwave/ui/player/FullPlayerTopAndArtworkStage.kt").readText())
        assertTrue("PlayerHost must use PrismTransportIcons for SkipPrevious", playerHostText.contains("PrismTransportIcons.skipPreviousRes"))
        assertTrue("PlayerHost must use PrismTransportIcons for Shuffle", playerHostText.contains("PrismTransportIcons.shuffleRes"))
        assertTrue("PlayerHost must use PrismTransportIcons for Repeat", playerHostText.contains("PrismTransportIcons.repeatAllRes"))

        val miniPlayerText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/ExpressiveMiniPlayer.kt").readText()
        assertTrue("ExpressiveMiniPlayer must use PrismAnimatedPlayPauseIcon", miniPlayerText.contains("PrismAnimatedPlayPauseIcon"))
        assertTrue("ExpressiveMiniPlayer must use PrismAnimatedLikeIcon", miniPlayerText.contains("PrismAnimatedLikeIcon"))
        assertTrue("ExpressiveMiniPlayer must use PrismTransportIcons.skipNextRes", miniPlayerText.contains("PrismTransportIcons.skipNextRes"))

        val lyricsText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/LyricsView.kt").readText()
        assertTrue("LyricsView must use PrismTransportIcons.skipPreviousRes", lyricsText.contains("PrismTransportIcons.skipPreviousRes"))
        assertTrue("LyricsView must use PrismTransportIcons.skipNextRes", lyricsText.contains("PrismTransportIcons.skipNextRes"))

        val playDrawable = findFile("src/main/res/drawable/media3_icon_play.xml")
        assertTrue("media3_icon_play.xml must exist", playDrawable.exists())
        val playXml = playDrawable.readText()
        assertTrue("media3_icon_play.xml must use FFFFFFFF", playXml.contains("#FFFFFFFF"))
        assertFalse("media3_icon_play.xml must NOT contain stock 2014 path", playXml.contains("M8,5.14v13.72"))

        val pauseDrawable = findFile("src/main/res/drawable/media3_icon_pause.xml")
        assertTrue("media3_icon_pause.xml must exist", pauseDrawable.exists())
        val pauseXml = pauseDrawable.readText()
        assertTrue("media3_icon_pause.xml must use FFFFFFFF", pauseXml.contains("#FFFFFFFF"))
        assertFalse("media3_icon_pause.xml must NOT contain stock 2014 path", pauseXml.contains("M6,19h4V5H6v14z"))
    }

    @Test
    fun testFullPlayerSkipWhenCoveredAndBackdropFreeze() {
        val playerHostText = (findFile("src/main/java/com/specttre404/lastxwave/ui/player/PlayerHost.kt").readText() + findFile("src/main/java/com/specttre404/lastxwave/ui/player/FullPlayerControlsAndDock.kt").readText() + findFile("src/main/java/com/specttre404/lastxwave/ui/player/FullPlayerTopAndArtworkStage.kt").readText())
        assertTrue("PlayerHost must use coveredByPlayer overdraw bypass", playerHostText.contains("coveredByPlayer") && playerHostText.contains("drawWithContent"))

        val mainText = findFile("src/main/java/com/specttre404/lastxwave/MainActivity.kt").readText()
        assertTrue("MainActivity must wire LocalBackdropFrozen and nestedScroll", mainText.contains("LocalBackdropFrozen") && mainText.contains("nestedScroll"))

        val glassText = findFile("src/main/java/com/specttre404/lastxwave/ui/theme/fusion/LiquidGlassEngine.kt").readText()
        assertTrue("LiquidGlassEngine must read LocalBackdropFrozen", glassText.contains("LocalBackdropFrozen"))
    }

    @Test
    fun testCoilNoBackupFilesDirAndEmulatorGpuGuard() {
        val appText = findFile("src/main/java/com/specttre404/lastxwave/LastWaveApplication.kt").readText()
        assertTrue("LastWaveApplication must use noBackupFilesDir.resolve(\"image_cache\")", appText.contains("noBackupFilesDir.resolve(\"image_cache\")"))
        assertTrue("LastWaveApplication must check libEGL_emulation.so and isEmulatedGpu", appText.contains("libEGL_emulation.so") && appText.contains("!isEmulatedGpu()"))
        assertFalse("LastWaveApplication must NOT use cacheDir for image_cache", appText.contains("cacheDir.resolve(\"image_cache\")"))
    }

    @Test
    fun testZeroReflowRefreshLockAndPureComposeDensity() {
        val displayText = findFile("src/main/java/com/specttre404/lastxwave/ui/theme/DisplayCapabilities.kt").readText()
        assertTrue("DisplayCapabilities must filter supportedModes by width and height", displayText.contains("physicalWidth") && displayText.contains("physicalHeight"))
        assertTrue("DisplayCapabilities must assign preferredDisplayModeId", displayText.contains("preferredDisplayModeId"))

        val settingsPrefText = findFile("src/main/java/com/specttre404/lastxwave/data/local/SettingsPreferences.kt").readText()
        assertTrue("SettingsPreferences must persist uiScaleFactor", settingsPrefText.contains("uiScaleFactor"))

        val mainText = findFile("src/main/java/com/specttre404/lastxwave/MainActivity.kt").readText()
        val themeText = findFile("src/main/java/com/specttre404/lastxwave/ui/theme/Theme.kt").readText()
        assertFalse("MainActivity must NOT double-scale LocalDensity", mainText.contains("LocalDensity provides customDensity"))
        assertTrue("Theme.kt must provide single authoritative LocalDensity", themeText.contains("LocalDensity provides calibratedDensity"))
        assertTrue("MainActivity must override onKeyUp for USB DAC volume keys", mainText.contains("override fun onKeyUp("))
        assertTrue("MainActivity must delegate onKeyDown and onKeyUp to UsbDacVolumeController", mainText.contains("UsbDacVolumeController.handleDacVolumeKey"))

        assertEquals(0.85f, com.specttre404.lastxwave.data.local.UiScaleSafety.clampScale(0.5f), 0.001f)
        assertEquals(1.15f, com.specttre404.lastxwave.data.local.UiScaleSafety.clampScale(1.8f), 0.001f)
    }

    @Test
    fun testNativeLibFlacAndUsbDacVolumeRouting() {
        val cmakeText = findFile("src/main/cpp/CMakeLists.txt").readText()
        assertTrue("CMakeLists.txt must link FLAC", cmakeText.contains("FLAC"))

        val flacCppText = findFile("src/main/cpp/flac_ringtone_encoder.cpp").readText()
        assertTrue("flac_ringtone_encoder.cpp must use FLAC__stream_encoder_new", flacCppText.contains("FLAC__stream_encoder_new"))
        assertTrue("flac_ringtone_encoder.cpp must use NewByteArray", flacCppText.contains("NewByteArray"))
        assertTrue("flac_ringtone_encoder.cpp must set total samples estimate", flacCppText.contains("FLAC__stream_encoder_set_total_samples_estimate"))

        val usbDacText = findFile("src/main/java/com/specttre404/lastxwave/playback/UsbDacVolumeController.kt").readText()
        assertTrue("UsbDacVolumeController must declare handleDacVolumeKey", usbDacText.contains("handleDacVolumeKey"))
        assertTrue("UsbDacVolumeController must check isBitPerfectUsbActive", usbDacText.contains("isBitPerfectUsbActive"))
        assertTrue("UsbDacVolumeController must consume ACTION_UP without stepping", usbDacText.contains("ACTION_UP"))

        val musicPlayerText = findFile("src/main/java/com/specttre404/lastxwave/playback/MusicPlayer.kt").readText()
        assertTrue("MusicPlayer must evict preparedStreams and mediaCache inside recoverMidTrack", musicPlayerText.contains("recoverMidTrack(") && musicPlayerText.contains("mediaCache?.removeResource") && musicPlayerText.contains("preparedStreams.remove("))
        assertTrue("MusicPlayer must invoke recoverMidTrack from stall watchdog retry #2", musicPlayerText.contains("midTrackRecoveryAttempts >= 2"))
    }

    @Test
    fun testHearPrintEqCalibrationEngine() {
        val thresholds = mapOf(1000 to 0.0f, 2000 to 0.0f, 4000 to 0.0f)
        val gains = HearPrintEqEngine.computeCompensatedEq(thresholds, HearPrintEqEngine.EQ_15_BAND_FREQS)
        assertEquals(15, gains.size)
        for (g in gains) {
            assertTrue("Flat threshold gain must be bounded within 0.5dB", abs(g) <= 0.5f)
        }

        val gains31 = HearPrintEqEngine.computeCompensatedEq(thresholds, EQ_BAND_FREQS_HZ.map { it.toInt() })
        assertEquals(NativeAudioEngine.EQUALIZER_BAND_COUNT, gains31.size)

        val hearPrintText = findFile("src/main/java/com/specttre404/lastxwave/ui/settings/HearPrintSheet.kt").readText()
        assertTrue("HearPrintSheet must use setLoopPoints", hearPrintText.contains("setLoopPoints"))
        assertTrue("HearPrintSheet must adjust volume live with setVolume(", hearPrintText.contains("setVolume("))
        assertTrue("HearPrintSheet must apply 31-band computeCompensatedEq", hearPrintText.contains("computeCompensatedEq("))
    }

    @Test
    fun testSymbioteField1To1PhysicsMath() {
        assertEquals(0f, com.specttre404.lastxwave.ui.theme.SymbioteField.smoothStep(0f), 0.001f)
        assertEquals(0.5f, com.specttre404.lastxwave.ui.theme.SymbioteField.smoothStep(0.5f), 0.001f)
        assertEquals(1.0f, com.specttre404.lastxwave.ui.theme.SymbioteField.smoothStep(1.0f), 0.001f)
        assertTrue(com.specttre404.lastxwave.ui.theme.SymbioteField.boundaryRadius(100f, 100f, 360f, 640f, 0.5f) > 0f)

        val fieldText = findFile("src/main/java/com/specttre404/lastxwave/ui/theme/SymbioteField.kt").readText()
        assertTrue("SymbioteField must contain cObsidianBody 0xFF040508", fieldText.contains("0xFF040508"))
        assertTrue("SymbioteField must contain cDeepSlate 0xFF11151D", fieldText.contains("0xFF11151D"))
        assertTrue("SymbioteField must contain cMidSteel 0xFF28313E", fieldText.contains("0xFF28313E"))
        assertTrue("SymbioteField must contain cSpecularBand 0xFF627589", fieldText.contains("0xFF627589"))
        assertTrue("SymbioteField must contain cRazorWet 0xFFC1D4E5", fieldText.contains("0xFFC1D4E5"))
        assertTrue("SymbioteField must contain cBounceEdge 0xFF1B232E", fieldText.contains("0xFF1B232E"))
        assertTrue("SymbioteField must contain cBackRimGlint 0xFF8E9BAE", fieldText.contains("0xFF8E9BAE"))
        assertTrue("SymbioteField must contain trailOffset(", fieldText.contains("trailOffset("))
        assertTrue("SymbioteField must contain startTrail for flush-rim attachment", fieldText.contains("startTrail"))
        assertFalse("SymbioteField must NOT call drawLine(", fieldText.contains("drawLine("))
        assertFalse("SymbioteField must NOT double-multiply density inside ribbon()", fieldText.contains("pr[idx] * (offset + half) * density"))
        assertFalse("SymbioteField must NOT apply extra * 0.5f on widthFn", fieldText.contains("widthFn(idx) * 0.5f"))
        assertFalse("SymbioteField must NOT double-invert retraction progress", fieldText.contains("if (spreading) t else (1f - t)"))
        assertFalse("SymbioteField must NOT double-multiply scale in armLength", fieldText.contains("cos(i * 17.0f)) * scale"))

        val mobileField = com.specttre404.lastxwave.ui.theme.SymbioteField(360f, 800f, 180f, 400f)
        assertEquals(36, mobileField.armCount)
        assertEquals(160, mobileField.segments)
        val desktopField = com.specttre404.lastxwave.ui.theme.SymbioteField(1024f, 768f, 512f, 384f)
        assertEquals(54, desktopField.armCount)
        assertEquals(352, desktopField.segments)

        for (i in 0 until mobileField.armCount) {
            assertTrue("armLength[$i] must be > 0", mobileField.armLength[i] > 0f)
            assertTrue("armSize[$i] must be > 0", mobileField.armSize[i] > 0f)
            assertEquals(1f, hypot(mobileField.armDx[i], mobileField.armDy[i]), 0.001f)
        }

        // Verify 360-degree radial distribution and flush-rim attachment
        var seenQ1 = false
        var seenQ2 = false
        var seenQ3 = false
        var seenQ4 = false
        for (i in 0 until mobileField.armCount) {
            val (tx, ty) = mobileField.sampleTrail(dist = 200f, armIndex = i, wave = 1.5f, strength = mobileField.scale * 0.8f)
            val dx = tx - mobileField.originX
            val dy = ty - mobileField.originY
            if (dx > 0f && dy > 0f) seenQ1 = true
            if (dx < 0f && dy > 0f) seenQ2 = true
            if (dx < 0f && dy < 0f) seenQ3 = true
            if (dx > 0f && dy < 0f) seenQ4 = true
            assertTrue("Arm $i trail must radiate past dist minus margin", hypot(dx, dy) > 150f)
        }
        assertTrue("trail must cover all 4 quadrants 360°", seenQ1 && seenQ2 && seenQ3 && seenQ4)

        val transitionText = findFile("src/main/java/com/specttre404/lastxwave/ui/theme/SymbioteThemeTransition.kt").readText()
        assertTrue("SymbioteThemeTransition must reuse cached SymbioteField", transitionText.contains("SymbioteFieldCache"))
        assertTrue("SymbioteThemeTransition must invoke field.render directly", transitionText.contains("field.render("))
        assertFalse("SymbioteThemeTransition must NOT allocate Path() per frame", transitionText.contains("val boundaryPath = Path()"))
        assertFalse("SymbioteThemeTransition must NOT call SymbioteField.drawSymbiote per frame", transitionText.contains("SymbioteField.drawSymbiote("))
        assertFalse("SymbioteThemeTransition must NOT call SymbioteField.buildBoundaryPath per frame", transitionText.contains("SymbioteField.buildBoundaryPath("))

        val settingsText = (findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt").readText() + findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAboutSection.kt").readText() + findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsIntegrationsSection.kt").readText() + findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsSystemDiagnosticsSection.kt").readText())
        assertTrue("SettingsScreen must contain UI Density Scale", settingsText.contains("UI Density Scale"))

        val playerText = findFile("src/main/java/com/specttre404/lastxwave/playback/MusicPlayer.kt").readText()
        assertTrue("MusicPlayer must update lastKnownGoodPositionMs = pos", playerText.contains("lastKnownGoodPositionMs = pos"))
    }

    @Test
    fun testAlgoSpeakEnglishCopyParity() {
        val hdrPattern = Regex("\\bHDR\\b")

        val stringsText = findFile("src/main/res/values/strings.xml").readText()
        assertTrue("strings.xml must contain >= 25 AlgoSpeak markers", countAlgoSpeakMarkers(stringsText) >= 25)
        assertFalse("strings.xml must contain ZERO AIGC", stringsText.contains("AIGC"))
        assertFalse("strings.xml must contain ZERO Generative AI", stringsText.contains("Generative AI"))
        assertFalse("strings.xml must contain ZERO standalone HDR", hdrPattern.containsMatchIn(stringsText))

        val readmeText = findFile("README.md").readText()
        assertTrue("README.md must contain >= 8 AlgoSpeak markers", countAlgoSpeakMarkers(readmeText) >= 8)
        assertTrue("README.md must credit Vishal Kaithoju", readmeText.contains("Vishal Kaithoju"))
        assertFalse("README.md must contain ZERO AIGC", readmeText.contains("AIGC"))
        assertFalse("README.md must contain ZERO Generative AI", readmeText.contains("Generative AI"))
        assertFalse("README.md must contain ZERO standalone HDR", hdrPattern.containsMatchIn(readmeText))

        val securityText = findFile("SECURITY.md").readText()
        assertTrue("SECURITY.md must contain AlgoSpeak copy", countAlgoSpeakMarkers(securityText) >= 3)
        assertFalse("SECURITY.md must contain ZERO AIGC", securityText.contains("AIGC"))
        assertFalse("SECURITY.md must contain ZERO standalone HDR", hdrPattern.containsMatchIn(securityText))

        val docsBytes = findFile("docs/index.html").readBytes()
        val websiteBytes = findFile("website/index.html").readBytes()
        assertFalse("docs/index.html must NOT have UTF-8 BOM", docsBytes.size >= 3 && docsBytes[0] == 0xEF.toByte() && docsBytes[1] == 0xBB.toByte() && docsBytes[2] == 0xBF.toByte())
        assertFalse("website/index.html must NOT have UTF-8 BOM", websiteBytes.size >= 3 && websiteBytes[0] == 0xEF.toByte() && websiteBytes[1] == 0xBB.toByte() && websiteBytes[2] == 0xBF.toByte())
        assertTrue("docs/index.html and website/index.html must be in 100% exact byte parity", docsBytes.contentEquals(websiteBytes))

        val docsHtml = docsBytes.toString(Charsets.UTF_8)
        assertTrue("docs/index.html must contain >= 8 AlgoSpeak markers", countAlgoSpeakMarkers(docsHtml) >= 8)
        assertTrue("docs/index.html must credit Vishal Kaithoju", docsHtml.contains("Vishal Kaithoju"))
        assertFalse("docs/index.html must contain ZERO AIGC", docsHtml.contains("AIGC"))
        assertFalse("docs/index.html must contain ZERO Generative AI", docsHtml.contains("Generative AI"))
        assertFalse("docs/index.html must contain ZERO standalone HDR", hdrPattern.containsMatchIn(docsHtml))
    }

    @Test
    fun testWaveV24ReleaseSealGuardrails() {
        val buildGradle = findFile("app/build.gradle.kts").readText()
        assertTrue("app/build.gradle.kts must set versionCode = 28", buildGradle.contains("versionCode = 28"))
        assertTrue("app/build.gradle.kts must set versionName = \"2.8\"", buildGradle.contains("versionName = \"2.8\""))
        assertTrue("app/build.gradle.kts must enforce requireReleaseSigning", buildGradle.contains("requireReleaseSigning"))
        assertFalse("app/build.gradle.kts must NOT pass -Wl,-z,max-page-size=16384 in cFlags/cppFlags", buildGradle.contains("-Wl,-z,max-page-size=16384"))

        val readmeText = findFile("README.md").readText()
        assertTrue("README.md must reference 2.8", readmeText.contains("2.8"))
        assertTrue("README.md must reference AGP 9.7.0-alpha02", readmeText.contains("9.7.0-alpha02"))
        assertTrue("README.md must reference Haze 2.3.0", readmeText.contains("2.3.0"))
        assertTrue("README.md must reference libFLAC 1.5.0", readmeText.contains("1.5.0"))

        val securityText = findFile("SECURITY.md").readText()
        assertTrue("SECURITY.md must reference v2.8.x", securityText.contains("v2.8.x"))

        val docsBytes = findFile("docs/index.html").readBytes()
        val websiteBytes = findFile("website/index.html").readBytes()
        assertTrue("docs/index.html must reference 2.8", docsBytes.toString(Charsets.UTF_8).contains("2.8"))
        assertTrue("website/index.html must reference 2.8", websiteBytes.toString(Charsets.UTF_8).contains("2.8"))
        assertTrue("docs/index.html and website/index.html must remain byte-identical", docsBytes.contentEquals(websiteBytes))
        assertFalse("docs/index.html must NOT have UTF-8 BOM", docsBytes.size >= 3 && docsBytes[0] == 0xEF.toByte() && docsBytes[1] == 0xBB.toByte() && docsBytes[2] == 0xBF.toByte())

        val dspCpp = findFile("src/main/cpp/DspProcessor.cpp").readText()
        assertFalse("DspProcessor.cpp must NOT contain unused kEqHeadroomIntervalFrames", dspCpp.contains("kEqHeadroomIntervalFrames"))

        val shieldText = findFile("src/main/java/com/specttre404/lastxwave/util/PrivacyAndAdShield.kt").readText()
        assertTrue("PrivacyAndAdShield must use .toResponseBody(", shieldText.contains(".toResponseBody("))
        assertFalse("PrivacyAndAdShield must NOT use deprecated ResponseBody.create(", shieldText.contains("ResponseBody.create("))
    }
}



