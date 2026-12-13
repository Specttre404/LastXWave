package com.lastwave.app.playback

import com.google.common.truth.Truth.assertThat
import com.lastwave.app.data.local.SeekbarStyle
import org.junit.Test

class HiResAudioTelemetryTest {

    @Test
    fun testSeekbarStyleFromIdRoundTrip() {
        val styles = listOf(
            SeekbarStyle.WAVY_FLUID,
            SeekbarStyle.CAPSULE_PILL,
            SeekbarStyle.STUDIO_CONSOLE,
            SeekbarStyle.SEGMENTED_DASH,
            SeekbarStyle.MINIMAL_PILL,
            SeekbarStyle.PRISM_SPECTRUM,
            SeekbarStyle.NUVIA_WAVEFORM,
        )

        for (style in styles) {
            val resolved = SeekbarStyle.fromId(style.id)
            assertThat(resolved).isEqualTo(style)
        }

        val fallback = SeekbarStyle.fromId("invalid_id")
        assertThat(fallback).isEqualTo(SeekbarStyle.WAVY_FLUID)
    }

    @Test
    fun testHiResStreamPolicySelectTargetQualityTier() {
        val wifiTier = HiResStreamPolicy.selectTargetQualityTier(
            isWifi = true,
            autoDataSaver = true,
            preferLossless = true,
            wifiQuality = 27,
            cellularQuality = -1,
        )
        assertThat(wifiTier).isEqualTo(27)

        val cellularDataSaverTier = HiResStreamPolicy.selectTargetQualityTier(
            isWifi = false,
            autoDataSaver = true,
            preferLossless = true,
            wifiQuality = 27,
            cellularQuality = -1,
        )
        assertThat(cellularDataSaverTier).isEqualTo(-1)

        val preferLosslessOffTier = HiResStreamPolicy.selectTargetQualityTier(
            isWifi = true,
            autoDataSaver = false,
            preferLossless = false,
            wifiQuality = 27,
            cellularQuality = 27,
        )
        assertThat(preferLosslessOffTier).isEqualTo(-1)
    }

    @Test
    fun testHiResStreamPolicyClassifyStream() {
        val hiRes192 = HiResStreamPolicy.classifyStream(
            mimeType = "audio/flac",
            codec = "flac",
            sampleRateHz = 192000,
            bitDepth = 24,
            bitrateKbps = 4500,
        )
        assertThat(hiRes192.tier).isEqualTo(StreamAudioTier.HI_RES_192)
        assertThat(hiRes192.tier.isHiRes).isTrue()

        val hiRes96 = HiResStreamPolicy.classifyStream(
            mimeType = "audio/flac",
            codec = "flac",
            sampleRateHz = 96000,
            bitDepth = 24,
            bitrateKbps = 2800,
        )
        assertThat(hiRes96.tier).isEqualTo(StreamAudioTier.HI_RES_96)
        assertThat(hiRes96.tier.isHiRes).isTrue()

        val losslessCd = HiResStreamPolicy.classifyStream(
            mimeType = "audio/flac",
            codec = "flac",
            sampleRateHz = 44100,
            bitDepth = 16,
            bitrateKbps = 900,
        )
        assertThat(losslessCd.tier).isEqualTo(StreamAudioTier.LOSSLESS_CD)
        assertThat(losslessCd.tier.isLossless).isTrue()
        assertThat(losslessCd.tier.isHiRes).isFalse()

        val opusFallback = HiResStreamPolicy.classifyStream(
            mimeType = "audio/webm",
            codec = "opus",
            sampleRateHz = 48000,
            bitDepth = 16,
            bitrateKbps = 160,
        )
        assertThat(opusFallback.tier).isEqualTo(StreamAudioTier.STANDARD)
        assertThat(opusFallback.tier.isLossless).isFalse()
    }
}
