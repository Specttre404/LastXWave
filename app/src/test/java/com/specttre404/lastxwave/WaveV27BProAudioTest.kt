package com.specttre404.lastxwave

import android.media.AudioDeviceInfo
import com.specttre404.lastxwave.data.audio.ConvolutionRoomPreset
import com.specttre404.lastxwave.data.audio.ProceduralIrGenerator
import com.specttre404.lastxwave.data.ringtone.RingtoneTarget
import com.specttre404.lastxwave.playback.AudioFocusMode
import com.specttre404.lastxwave.playback.AudioOutputProfileManager
import com.specttre404.lastxwave.playback.AudioOutputType
import com.specttre404.lastxwave.playback.OutputAudioProfile
import com.specttre404.lastxwave.playback.ReplayGainEngine
import com.specttre404.lastxwave.playback.ReplayGainMetadata
import com.specttre404.lastxwave.playback.ReplayGainMode
import com.specttre404.lastxwave.playback.UsbDacVolumeController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs
import kotlin.math.sqrt

class WaveV27BProAudioTest {

    private fun findFile(relativePath: String): File {
        val fromModule = File(relativePath)
        if (fromModule.exists()) return fromModule
        val fromRoot = File("app/$relativePath")
        if (fromRoot.exists()) return fromRoot
        return File(relativePath)
    }

    private fun rms(samples: FloatArray, start: Int, end: Int): Double {
        var sum = 0.0
        var count = 0
        for (i in start until minOf(end, samples.size)) {
            sum += samples[i].toDouble() * samples[i].toDouble()
            count++
        }
        return if (count > 0) sqrt(sum / count) else 0.0
    }

    @Test
    fun testProceduralIrGeneratorAllFiveRoomsDeterministicAndHeadroomSafe() {
        assertEquals(5, ConvolutionRoomPreset.entries.size)
        for (preset in ConvolutionRoomPreset.entries) {
            val irA = ProceduralIrGenerator.generate(preset)
            val irB = ProceduralIrGenerator.generate(preset)

            assertTrue("${preset.id} left must be non-empty", irA.left.isNotEmpty())
            assertEquals("${preset.id} stereo length match", irA.left.size, irA.right.size)
            assertTrue("${preset.id} must stay <= 16,384 taps", irA.frameCount <= ProceduralIrGenerator.MAX_FRAMES)
            assertEquals("${preset.id} sample rate must be 48 kHz", 48_000, irA.sampleRate)

            // Peak headroom <= 0.72f (-3 dBFS)
            val maxPeak = maxOf(
                irA.left.maxOf { abs(it) },
                irA.right.maxOf { abs(it) },
            )
            assertTrue("${preset.id} peak $maxPeak must be <= 0.72f (-3 dBFS)", maxPeak <= 0.72f)
            assertTrue("${preset.id} peak $maxPeak must be meaningful (> 0.65f)", maxPeak > 0.65f)

            // Determinism
            assertTrue("${preset.id} must be deterministic", irA.left.contentEquals(irB.left) && irA.right.contentEquals(irB.right))

            // Decaying energy envelope (tail RMS < early RMS)
            val earlyRms = rms(irA.left, 0, irA.frameCount / 4)
            val tailRms = rms(irA.left, (irA.frameCount * 3) / 4, irA.frameCount)
            assertTrue("${preset.id} tail RMS ($tailRms) must decay below early RMS ($earlyRms)", tailRms < earlyRms)
        }
    }

    @Test
    fun testReplayGainEngineModesTargetsAndTruePeakClamp() {
        val meta = ReplayGainMetadata(
            trackGainDb = -2.0f,
            trackPeakLinear = 0.9f, // ~ -0.92 dBFS peak -> max safe gain = +0.42 dB
            albumGainDb = -5.0f,
            albumPeakLinear = 0.5f, // ~ -6.02 dBFS peak -> max safe gain = +5.52 dB
        )

        // OFF mode always returns 0 dB / 1.0f
        assertEquals(0.0f, ReplayGainEngine.computeGainDb(ReplayGainMode.OFF, meta, -14.0f, 3.0f), 0.001f)
        assertEquals(1.0f, ReplayGainEngine.computeLinearGain(ReplayGainMode.OFF, meta, -14.0f, 3.0f), 0.001f)

        // TRACK mode at -18 LUFS reference -> -2.0 dB
        assertEquals(-2.0f, ReplayGainEngine.computeGainDb(ReplayGainMode.TRACK, meta, -18.0f, 0.0f), 0.02f)

        // TRACK mode at -11 LUFS (+7 dB offset -> requested +5 dB) MUST clamp safely by true peak (-peakDb - 0.5 dB = ~+0.42 dB)
        val clamped = ReplayGainEngine.computeGainDb(ReplayGainMode.TRACK, meta, -11.0f, 0.0f)
        assertTrue("True-peak clamp must cap gain <= 0.5 dB (was $clamped)", clamped <= 0.5f && clamped > 0.3f)

        // ALBUM mode uses albumGainDb (-5.0 dB) + offset (+4.0 dB at -14 LUFS) = -1.0 dB
        assertEquals(-1.0f, ReplayGainEngine.computeGainDb(ReplayGainMode.ALBUM, meta, -14.0f, 0.0f), 0.02f)

        // Untagged track uses fallback preamp
        assertEquals(3.5f, ReplayGainEngine.computeGainDb(ReplayGainMode.TRACK, null, -14.0f, 3.5f), 0.001f)
        assertEquals(-6.0f, ReplayGainEngine.computeGainDb(ReplayGainMode.TRACK, null, -14.0f, -12.0f), 0.001f)
    }

    @Test
    fun testAudioOutputProfileManagerClassificationAndJsonRoundTrip() {
        assertEquals(AudioOutputType.USB_DAC, AudioOutputProfileManager.classifyRoute(listOf(AudioDeviceInfo.TYPE_USB_DEVICE), listOf("FiiO KA17")))
        assertEquals(AudioOutputType.CAR_BT, AudioOutputProfileManager.classifyRoute(listOf(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP), listOf("Android Auto Uconnect")))
        assertEquals(AudioOutputType.BLUETOOTH, AudioOutputProfileManager.classifyRoute(listOf(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP), listOf("Sony WH-1000XM5")))
        assertEquals(AudioOutputType.WIRED_HEADSET, AudioOutputProfileManager.classifyRoute(listOf(AudioDeviceInfo.TYPE_WIRED_HEADPHONES), listOf("HD600")))
        assertEquals(AudioOutputType.SPEAKER, AudioOutputProfileManager.classifyRoute(listOf(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER), listOf("Phone Speaker")))

        val original = mapOf(
            AudioOutputType.USB_DAC to OutputAudioProfile(
                eqPresetName = "Harman",
                eqGainsDb = List(31) { if (it == 0) 2.5f else 0f },
                autoEqId = "hd600",
                crossfeedEnabled = true,
                spatialEnabled = false,
                bassHapticsEnabled = true,
                preampCeilingDb = -2.5f,
            ),
            AudioOutputType.CAR_BT to OutputAudioProfile(
                eqPresetName = "Bass",
                eqGainsDb = List(31) { 0f },
                crossfeedEnabled = false,
                spatialEnabled = true,
                bassHapticsEnabled = false,
                preampCeilingDb = -1.0f,
            ),
        )
        val encoded = AudioOutputProfileManager.encodeProfiles(original)
        val decoded = AudioOutputProfileManager.decodeProfiles(encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun testVolumeStepsEnumsSkipSilenceAndAlgoSpeakGuardrails() {
        assertEquals(3, RingtoneTarget.entries.size)
        assertEquals(3, AudioFocusMode.entries.size)

        // 15 / 30 / 50 step delta math
        assertEquals(1f / 15f, UsbDacVolumeController.stepDeltaFraction(15), 0.0001f)
        assertEquals(1f / 30f, UsbDacVolumeController.stepDeltaFraction(30), 0.0001f)
        assertEquals(1f / 50f, UsbDacVolumeController.stepDeltaFraction(50), 0.0001f)
        assertEquals(30, UsbDacVolumeController.sanitizeSteps(22))

        // Native C++20 pre-delay, volumeBoost, ADPF, libFLAC multithreading
        val dspHeader = findFile("src/main/cpp/DspProcessor.h").readText()
        assertTrue("DspProcessor.h must define setConvolutionParams", dspHeader.contains("setConvolutionParams"))
        assertTrue("DspProcessor.h must define setVolumeBoostDb", dspHeader.contains("setVolumeBoostDb"))

        val audioEngineCpp = findFile("src/main/cpp/AudioEngine.cpp").readText()
        assertTrue("AudioEngine.cpp must call setPerformanceHintEnabled", audioEngineCpp.contains("setPerformanceHintEnabled"))
        assertTrue("AudioEngine.cpp must call notifyWorkloadIncrease", audioEngineCpp.contains("notifyWorkloadIncrease"))

        val flacCpp = findFile("src/main/cpp/flac_ringtone_encoder.cpp").readText()
        assertTrue("flac_ringtone_encoder.cpp must call FLAC__stream_encoder_set_num_threads", flacCpp.contains("FLAC__stream_encoder_set_num_threads"))

        // CMakeLists preserves 16 KB ELF alignment on both soxr & lastwave_audio
        val cmake = findFile("src/main/cpp/CMakeLists.txt").readText()
        assertTrue("CMakeLists must retain target_link_options 16 KB alignment", cmake.contains("target_link_options(") && cmake.contains("max-page-size=16384"))

        // Settings & UI wiring + zero forbidden strings
        val newFiles = listOf(
            "src/main/java/com/specttre404/lastxwave/data/audio/ProceduralIrGenerator.kt",
            "src/main/java/com/specttre404/lastxwave/playback/AudioOutputProfileManager.kt",
            "src/main/java/com/specttre404/lastxwave/playback/ReplayGainEngine.kt",
            "src/main/java/com/specttre404/lastxwave/ui/player/RealtimeAudioMetersOverlay.kt",
            "src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAudioDspSection.kt",
            "src/main/java/com/specttre404/lastxwave/ui/ringtone/RingtoneStudioSheet.kt",
        )
        newFiles.forEach { path ->
            val txt = findFile(path).readText()
            assertFalse("$path must contain ZERO AIGC", txt.contains("AIGC"))
            assertFalse("$path must contain ZERO Generative AI", txt.contains("Generative AI"))
            assertFalse("$path must contain ZERO standalone HDR", Regex("\\bHDR\\b").containsMatchIn(txt))
        }

        val prefsText = findFile("src/main/java/com/specttre404/lastxwave/data/local/SettingsPreferences.kt").readText()
        assertTrue("SettingsPreferences must clamp silenceThresholdDb to (-50..-30)", prefsText.contains(".coerceIn(-50.0f, -30.0f)"))
        assertTrue("SettingsPreferences must clamp minSilenceDurationMs to (150..1000)", prefsText.contains(".coerceIn(150L, 1000L)"))

        val musicPlayerLines = findFile("src/main/java/com/specttre404/lastxwave/playback/MusicPlayer.kt").readLines().size
        assertTrue("MusicPlayer.kt must stay < 3200 lines (was $musicPlayerLines)", musicPlayerLines < 3200)
    }
}
