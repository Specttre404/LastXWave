package com.specttre404.lastxwave

import com.specttre404.lastxwave.data.audio.ParametricEqParser
import com.specttre404.lastxwave.data.audio.PeqFilterType
import com.specttre404.lastxwave.data.audio.TrackTrimStore
import com.specttre404.lastxwave.playback.CrossfadeCurve
import com.specttre404.lastxwave.playback.CrossfadeCurveMath
import com.specttre404.lastxwave.playback.PlayableTrack
import com.specttre404.lastxwave.playback.SignalIntegrityVerdict
import com.specttre404.lastxwave.playback.SignalPathInspector
import com.specttre404.lastxwave.playback.VarispeedMath
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveV28BProAudioDspTest {

    private fun projectFile(relativePath: String): File {
        val candidates = listOf(
            File(relativePath),
            File("../$relativePath"),
            File("app/$relativePath"),
        )
        return candidates.firstOrNull { it.exists() } ?: File(relativePath)
    }

    @Test
    fun parametricEqParserParsesAutoEqAndClampsExtremes() {
        val raw = """
            # Oratory1990 style test curve
            Preamp: -6.2 dB
            Filter 1: ON LSC Fc 105 Hz Gain 4.5 dB Q 0.71
            Filter 2: ON PK Fc 1000 Hz Gain -2,4 dB Q 1.41
            Filter 3: ON HSC Fc 9500 Hz Gain 30.0 dB Q 0.01
            Filter 4: ON BP Fc 40000 Hz Gain -25.0 dB Q 25.0
            Filter 5: OFF PK Fc 500 Hz Gain -3.0 dB Q 2.0
            Not a valid filter line
        """.trimIndent()

        val profile = ParametricEqParser.parseAutoEqTxt(raw, "HD600 Target")
        assertEquals("HD600 Target", profile.name)
        assertEquals(-6.2f, profile.preampDb, 0.01f)
        assertEquals(5, profile.bands.size)

        assertEquals(PeqFilterType.LOW_SHELF, profile.bands[0].type)
        assertTrue(profile.bands[0].enabled)
        assertEquals(105f, profile.bands[0].freqHz, 0.01f)

        assertEquals(PeqFilterType.PEAK, profile.bands[1].type)
        assertEquals(-2.4f, profile.bands[1].gainDb, 0.01f)

        assertEquals(PeqFilterType.HIGH_SHELF, profile.bands[2].type)
        assertEquals(18f, profile.bands[2].gainDb, 0.01f)
        assertEquals(0.1f, profile.bands[2].qFactor, 0.01f)

        assertEquals(PeqFilterType.BAND_PASS, profile.bands[3].type)
        assertEquals(20000f, profile.bands[3].freqHz, 0.01f)
        assertEquals(-18f, profile.bands[3].gainDb, 0.01f)
        assertEquals(18f, profile.bands[3].qFactor, 0.01f)

        assertFalse(profile.bands[4].enabled)
    }

    @Test
    fun varispeedMathLocksPitchOrPreservesIndependentStretch() {
        assertEquals(0.85f, VarispeedMath.resolveEffectivePitch(0.85f, 1.15f, varispeedLocked = true), 0.0001f)
        assertTrue(VarispeedMath.semitonesFromRatio(0.85f) < 0f)
        assertEquals(1.15f, VarispeedMath.resolveEffectivePitch(0.85f, 1.15f, varispeedLocked = false), 0.0001f)
        assertEquals(12f, VarispeedMath.semitonesFromRatio(2.0f), 0.01f)
        assertEquals(-12f, VarispeedMath.semitonesFromRatio(0.5f), 0.01f)
    }

    @Test
    fun signalPathInspectorReturnsStrictlyHonestVerdicts() {
        val bitPerfect = SignalPathInspector.buildSignalPathReport(
            sourceCodec = "FLAC",
            sourceSampleRateHz = 96_000,
            sourceBitDepth = 24,
            sourceBitrateKbps = 2900,
            dspSampleRateHz = 96_000,
            activeDspModules = emptyList(),
            outputRouteName = "Moondrop Dawn Pro",
            outputSampleRateHz = 96_000,
            isHardwareOffloadActive = false,
            isUsbDirectActive = true,
        )
        assertEquals(SignalIntegrityVerdict.BIT_PERFECT_DIRECT, bitPerfect.verdict)

        val dspActive = SignalPathInspector.buildSignalPathReport(
            sourceCodec = "FLAC",
            sourceSampleRateHz = 96_000,
            sourceBitDepth = 24,
            sourceBitrateKbps = 2900,
            dspSampleRateHz = 96_000,
            activeDspModules = listOf("16-Band PEQ", "Tube Warmth"),
            outputRouteName = "Moondrop Dawn Pro",
            outputSampleRateHz = 96_000,
            isHardwareOffloadActive = false,
            isUsbDirectActive = true,
        )
        assertEquals(SignalIntegrityVerdict.STUDIO_DSP_ACTIVE, dspActive.verdict)

        val resampled = SignalPathInspector.buildSignalPathReport(
            sourceCodec = "FLAC",
            sourceSampleRateHz = 44_100,
            sourceBitDepth = 16,
            sourceBitrateKbps = 900,
            dspSampleRateHz = 48_000,
            activeDspModules = emptyList(),
            outputRouteName = "Device Speaker",
            outputSampleRateHz = 48_000,
            isHardwareOffloadActive = false,
            isUsbDirectActive = false,
        )
        assertEquals(SignalIntegrityVerdict.ANDROID_SRC_RESAMPLED, resampled.verdict)
    }

    @Test
    fun crossfadeCurveMathAndAlbumGaplessGuard() {
        val (eqOut, eqIn) = CrossfadeCurveMath.computeCrossfadeGains(0.5f, CrossfadeCurve.EQUAL_POWER)
        assertEquals(0.7071f, eqOut, 0.01f)
        assertEquals(0.7071f, eqIn, 0.01f)

        val (linOut, linIn) = CrossfadeCurveMath.computeCrossfadeGains(0.5f, CrossfadeCurve.LINEAR)
        assertEquals(0.5f, linOut, 0.001f)
        assertEquals(0.5f, linIn, 0.001f)

        val (dipOut, dipIn) = CrossfadeCurveMath.computeCrossfadeGains(0.5f, CrossfadeCurve.DIP)
        assertEquals(0.25f, dipOut, 0.001f)
        assertEquals(0.25f, dipIn, 0.001f)

        val a1 = PlayableTrack("Speak to Me", "Pink Floyd", album = "The Dark Side of the Moon")
        val a2 = PlayableTrack("Breathe", "Pink Floyd", album = "The Dark Side of the Moon")
        val other = PlayableTrack("Time", "Different Artist", album = "Other Album")

        assertTrue(CrossfadeCurveMath.shouldSuppressCrossfadeForGaplessAlbum(a1, a2, guardEnabled = true))
        assertFalse(CrossfadeCurveMath.shouldSuppressCrossfadeForGaplessAlbum(a1, a2, guardEnabled = false))
        assertFalse(CrossfadeCurveMath.shouldSuppressCrossfadeForGaplessAlbum(a1, other, guardEnabled = true))
    }

    @Test
    fun trackTrimStoreValidatesClampsAndCapsLru() {
        val valid = TrackTrimStore.sanitizeTrimRange(5_000L, 180_000L, 210_000L)
        assertEquals(5_000L, valid.startMs)
        assertEquals(180_000L, valid.endMs)

        val invalidEnd = TrackTrimStore.sanitizeTrimRange(10_000L, 10_500L, 200_000L)
        assertEquals(0L, invalidEnd.endMs)

        val clamped = TrackTrimStore.sanitizeTrimRange(2_000L, 999_000L, 120_000L)
        assertEquals(120_000L, clamped.endMs)

        val openEnd = TrackTrimStore.sanitizeTrimRange(8_000L, 0L, 120_000L)
        assertEquals(8_000L, openEnd.startMs)
        assertEquals(0L, openEnd.endMs)

        var map = emptyMap<String, com.specttre404.lastxwave.data.audio.TrackTrimRange>()
        for (i in 0 until 505) {
            map = TrackTrimStore.putWithLruCap(map, "id:t$i", com.specttre404.lastxwave.data.audio.TrackTrimRange(1000L, 0L))
        }
        assertEquals(500, map.size)
        assertFalse(map.containsKey("id:t0"))
    }

    @Test
    fun cppLockFreeDspProGuardAndAlgoSpeakGuardrails() {
        val dspCpp = projectFile("app/src/main/cpp/DspProcessor.cpp").readText()
        listOf("setParametricEq", "setStereoChannelControls", "setAnalogDynamics", "lowShelf", "bandPass").forEach {
            assertTrue("DspProcessor.cpp missing $it", dspCpp.contains(it))
        }
        val procBody = dspCpp.substringAfter("void DspProcessor::process(").substringBefore("DspProcessor::Biquad DspProcessor::Biquad::highPass")
        assertFalse("DspProcessor::process must be lock-free", procBody.contains("lock_guard"))

        val rules = projectFile("app/proguard-rules.pro").readText()
        listOf("PeqFilterType", "PeqBand", "PeqProfile", "TrackTrimRange", "CrossfadeCurve").forEach {
            assertTrue("proguard-rules.pro missing keep for $it", rules.contains(it))
        }

        val musicPlayerLines = projectFile("app/src/main/java/com/specttre404/lastxwave/playback/MusicPlayer.kt").readLines().size
        assertTrue("MusicPlayer.kt must stay <= 2900 lines (was $musicPlayerLines)", musicPlayerLines <= 2900)

        listOf(
            "app/src/main/java/com/specttre404/lastxwave/ui/settings/AccentColorWheelSheet.kt",
            "app/src/main/java/com/specttre404/lastxwave/ui/common/TagEditorSheet.kt",
            "app/src/main/java/com/specttre404/lastxwave/ui/settings/ProAudioStudioCards.kt",
        ).forEach { path ->
            assertTrue("$path must include .imePadding()", projectFile(path).readText().contains(".imePadding()"))
        }

        listOf(
            "app/src/main/java/com/specttre404/lastxwave/ui/settings/ParametricEqStudioPanel.kt",
            "app/src/main/java/com/specttre404/lastxwave/ui/settings/ProAudioStudioCards.kt",
        ).forEach { path ->
            val src = projectFile(path).readText()
            assertFalse("$path must have zero plain Cancel/Save/Delete", src.contains("Text(\"Cancel\"") || src.contains("Text(\"Save\"") || src.contains("Text(\"Delete\""))
            assertFalse("$path must have zero standalone HDR", Regex("\"[^\"]*\\bHDR\\b[^\"]*\"").containsMatchIn(src))
        }
    }
}
