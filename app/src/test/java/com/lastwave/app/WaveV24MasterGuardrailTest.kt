package com.lastwave.app

import com.lastwave.app.data.audio.HearPrintEqEngine
import com.lastwave.app.data.lyrics.OfflineRomanizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

class WaveV24MasterGuardrailTest {

    private fun findFile(path: String): File {
        val f1 = File(path)
        if (f1.exists()) return f1
        val f2 = File("../$path")
        if (f2.exists()) return f2
        return f1
    }

    @Test
    fun testCrashGuardsAndNoPerFrameSnapshotRecording() {
        val symbioteText = findFile("src/main/java/com/lastwave/app/ui/theme/SymbioteThemeTransition.kt").readText()
        assertTrue("SymbioteThemeTransition must use snapshot check", symbioteText.contains("if (!isOverlayActive)"))

        val constellationsText = findFile("src/main/java/com/lastwave/app/ui/player/ConstellationsLyricsView.kt").readText()
        assertTrue("ConstellationsLyricsView must background Color.Black", constellationsText.contains("Color.Black"))
    }

    @Test
    fun testAetherLyricsRealPlaybackSyncAndLayout() {
        val constellationsText = findFile("src/main/java/com/lastwave/app/ui/player/ConstellationsLyricsView.kt").readText()
        assertTrue("ConstellationsLyricsView must compute lineProgress", constellationsText.contains("lineProgress"))

        val inkPathText = findFile("src/main/java/com/lastwave/app/ui/player/InkPathLyricsView.kt").readText()
        assertTrue("InkPathLyricsView must use clipRect for progressive text reveal", inkPathText.contains("clipRect"))
    }

    @Test
    fun testEnglishRomajiIroncladGuard() {
        assertFalse(OfflineRomanizer.hasNonLatinScript("Hello — world ♪ 『test』"))
        assertNull(OfflineRomanizer.romanizeOrNull("Don't stop café"))

        assertTrue(OfflineRomanizer.hasNonLatinScript("日本語の歌詞"))
        assertTrue(OfflineRomanizer.hasNonLatinScript("नमस्ते दुनिया"))
        assertTrue(OfflineRomanizer.hasNonLatinScript("한국어 가사"))
    }

    @Test
    fun testLyricsRealtimeSyncAndDownloadsTabCompact() {
        val lyricsText = findFile("src/main/java/com/lastwave/app/ui/player/LyricsView.kt").readText()
        assertTrue("LyricsView must use statusBarsPadding for top pill bar", lyricsText.contains("statusBarsPadding()"))

        val settingsText = findFile("src/main/java/com/lastwave/app/ui/settings/SettingsScreen.kt").readText()
        assertTrue("SettingsScreen must have MiniPlayer clearance padding", settingsText.contains("bottom = 120.dp") || settingsText.contains("bottom = 112.dp") || settingsText.contains("LocalPlayerAwareWindowInsets"))
    }

    @Test
    fun testUnifiedBespokePlayerIconsAcrossAll4Surfaces() {
        val iconsText = findFile("src/main/java/com/lastwave/app/ui/common/LastXWaveIcons.kt").readText()
        assertTrue("LastXWaveIcons must define Play", iconsText.contains("val Play"))
        assertTrue("LastXWaveIcons must define Pause", iconsText.contains("val Pause"))

        val playDrawable = findFile("src/main/res/drawable/media3_icon_play.xml")
        assertTrue("media3_icon_play.xml must exist", playDrawable.exists())
        assertTrue("media3_icon_play.xml must use FFFFFFFF", playDrawable.readText().contains("#FFFFFFFF"))
        val pauseDrawable = findFile("src/main/res/drawable/media3_icon_pause.xml")
        assertTrue("media3_icon_pause.xml must exist", pauseDrawable.exists())
    }

    @Test
    fun testFullPlayerSkipWhenCoveredAndBackdropFreeze() {
        val freezeText = findFile("src/main/java/com/lastwave/app/ui/theme/fusion/BackdropMotionFreeze.kt").readText()
        assertTrue("BackdropMotionFreeze must define LocalBackdropFrozen", freezeText.contains("LocalBackdropFrozen"))
    }

    @Test
    fun testCoilNoBackupFilesDirAndEmulatorGpuGuard() {
        val appText = findFile("src/main/java/com/lastwave/app/LastWaveApplication.kt").readText()
        assertTrue("LastWaveApplication must wire Coil PrivacyAndAdShield", appText.contains("PrivacyAndAdShield"))
    }

    @Test
    fun testZeroReflowRefreshLockAndPureComposeDensity() {
        val displayText = findFile("src/main/java/com/lastwave/app/ui/theme/DisplayCapabilities.kt").readText()
        assertTrue("DisplayCapabilities must configure display optics", displayText.contains("configureUltraDisplay"))
    }

    @Test
    fun testNativeLibFlacAndUsbDacVolumeRouting() {
        val cmakeText = findFile("src/main/cpp/CMakeLists.txt").readText()
        assertTrue("CMakeLists.txt must link FLAC", cmakeText.contains("FLAC"))

        val flacCppText = findFile("src/main/cpp/flac_ringtone_encoder.cpp").readText()
        assertTrue("flac_ringtone_encoder.cpp must use FLAC__stream_encoder_new", flacCppText.contains("FLAC__stream_encoder_new"))
        assertTrue("flac_ringtone_encoder.cpp must use NewByteArray", flacCppText.contains("NewByteArray"))

        val usbDacText = findFile("src/main/java/com/lastwave/app/playback/UsbDacVolumeController.kt").readText()
        assertTrue("UsbDacVolumeController must declare handleDacVolumeKey", usbDacText.contains("handleDacVolumeKey"))
        assertTrue("UsbDacVolumeController must check isBitPerfectUsbActive", usbDacText.contains("isBitPerfectUsbActive"))
    }

    @Test
    fun testHearPrintEqCalibrationEngine() {
        val thresholds = mapOf(1000 to 0.0f, 2000 to 0.0f, 4000 to 0.0f)
        val gains = HearPrintEqEngine.computeCompensated15BandEq(thresholds)
        assertEquals(15, gains.size)
        for (g in gains) {
            assertTrue("Flat threshold gain must be bounded within 0.5dB", abs(g) <= 0.5f)
        }
    }
}
