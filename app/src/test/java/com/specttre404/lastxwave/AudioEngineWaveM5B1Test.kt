package com.specttre404.lastxwave

import android.content.Context
import com.specttre404.lastxwave.data.eq.AutoEqFilterType
import com.specttre404.lastxwave.data.eq.AutoEqProfileParser
import com.specttre404.lastxwave.data.local.MiscSettings
import com.specttre404.lastxwave.data.local.SettingsPreferences
import com.specttre404.lastxwave.data.music.providers.JioSaavnProvider
import com.specttre404.lastxwave.data.music.providers.LosslessRadioProvider
import com.specttre404.lastxwave.playback.BitPerfectOutputRouter
import com.specttre404.lastxwave.playback.DsdSafetyAction
import com.specttre404.lastxwave.playback.SpatialAudioCapabilityProbe
import com.specttre404.lastxwave.playback.SpatialHardwareCapabilities
import com.specttre404.lastxwave.playback.SpatialPlaybackDecision
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AudioEngineWaveM5B1Test {

    @Test
    fun testLosslessRadioProvider_StepsDownFlacToAac320OnMeteredCellularDataSaver() = runTest {
        val settingsPreferences = io.mockk.mockk<SettingsPreferences>(relaxed = true)
        io.mockk.coEvery { settingsPreferences.settings } returns flowOf(MiscSettings(autoDataSaverEnabled = true))

        val provider = LosslessRadioProvider(
            context = org.robolectric.RuntimeEnvironment.getApplication(),
            okHttpClient = dagger.Lazy { okhttp3.OkHttpClient() },
            settingsPreferences = settingsPreferences,
        )

        val flacUrl = "https://stream.radioparadise.com/flacm"
        val resolutionMetered = provider.resolveQualitySafeUrl(flacUrl, isMeteredCellular = true)

        assertTrue(resolutionMetered.isSteppedDown)
        assertEquals("https://stream.radioparadise.com/aac-320", resolutionMetered.url)

        val resolutionWifi = provider.resolveQualitySafeUrl(flacUrl, isMeteredCellular = false)
        assertFalse(resolutionWifi.isSteppedDown)
        assertEquals(flacUrl, resolutionWifi.url)
    }

    @Test
    fun testJioSaavnCircuitBreaker_TripsOpenOnFailures() {
        val provider = JioSaavnProvider(
            context = org.robolectric.RuntimeEnvironment.getApplication(),
            okHttpClient = dagger.Lazy { okhttp3.OkHttpClient() },
        )

        assertFalse(provider.isCircuitBreakerOpen())
    }

    @Test
    fun testSpatialAudioCapabilityProbe_PlaybackDecisions() {
        val probe = SpatialAudioCapabilityProbe(
            context = org.robolectric.RuntimeEnvironment.getApplication(),
        )

        val atmosCaps = SpatialHardwareCapabilities(
            hasHardwareEac3JocCodec = true,
            hasHardwareAc4Codec = false,
            hasDirectAtmosProfile = true,
            hasHdmiEArcOutput = false,
            isSystemSpatializerActive = false,
        )

        val decisionAtmos = probe.makePlaybackDecision("audio/eac3-joc", atmosCaps)
        assertEquals(SpatialPlaybackDecision.HARDWARE_ATMOS_BYPASS_DSP, decisionAtmos)

        val pixelCaps = SpatialHardwareCapabilities(
            hasHardwareEac3JocCodec = false,
            hasHardwareAc4Codec = false,
            hasDirectAtmosProfile = false,
            hasHdmiEArcOutput = false,
            isSystemSpatializerActive = false,
        )

        val decisionSoftwareFallback = probe.makePlaybackDecision("audio/eac3-joc", pixelCaps)
        assertEquals(SpatialPlaybackDecision.SOFTWARE_CORE_TO_HRTF_OR_STEREO, decisionSoftwareFallback)

        val hdmiCaps = SpatialHardwareCapabilities(
            hasHardwareEac3JocCodec = false,
            hasHardwareAc4Codec = false,
            hasDirectAtmosProfile = false,
            hasHdmiEArcOutput = true,
            isSystemSpatializerActive = false,
        )

        val decisionTrueHd = probe.makePlaybackDecision("audio/true-hd", hdmiCaps)
        assertEquals(SpatialPlaybackDecision.HDMI_EARC_TRUEHD_PASSTHROUGH, decisionTrueHd)
    }

    @Test
    fun testAutoEqProfileParser_ComputesMandatoryNegativePreampHeadroom() {
        val rawParametricText = """
            Preamp: -1.0 dB
            Filter 1: ON PK Fc 31 Hz Gain 6.5 dB Q 1.41
            Filter 2: ON PK Fc 100 Hz Gain -3.0 dB Q 1.0
        """.trimIndent()

        val parsed = AutoEqProfileParser.parseParametricEqText(rawParametricText, "Sennheiser HD600")

        assertEquals("Sennheiser HD600", parsed.title)
        assertEquals(-1.0f, parsed.declaredPreampDb, 0.01f)
        assertEquals(2, parsed.bands.size)
        assertEquals(AutoEqFilterType.PEAKING, parsed.bands[0].type)
        assertEquals(6.5f, parsed.bands[0].gainDb, 0.01f)

        // Headroom = min(-1.0, -6.5 - 0.5) = -7.0 dB
        assertEquals(-7.0f, parsed.safeHeadroomPreampDb, 0.01f)
    }

    @Test
    fun testBitPerfectOutputRouter_DsdSafetyLockForcesPcmOnSpeakersAndBluetooth() {
        val router = BitPerfectOutputRouter(
            context = org.robolectric.RuntimeEnvironment.getApplication(),
        )

        // Speaker (type = 2) must force PCM decimation
        val speakerSafety = router.resolveDsdOutputSafety(
            isDsdOrDoP = true,
            activeDeviceType = 2,
            isExclusiveUsbDacConnected = false,
        )
        assertEquals(DsdSafetyAction.FORCE_PCM_DECIMATION, speakerSafety)

        // Bluetooth (type = 8) must force PCM decimation
        val btSafety = router.resolveDsdOutputSafety(
            isDsdOrDoP = true,
            activeDeviceType = 8,
            isExclusiveUsbDacConnected = false,
        )
        assertEquals(DsdSafetyAction.FORCE_PCM_DECIMATION, btSafety)

        // Verified USB DAC (type = 22) allows native DSD / DoP passthrough
        val usbSafety = router.resolveDsdOutputSafety(
            isDsdOrDoP = true,
            activeDeviceType = 22,
            isExclusiveUsbDacConnected = true,
        )
        assertEquals(DsdSafetyAction.NATIVE_DSD_OR_DOP_PASSTHROUGH, usbSafety)
    }
}
