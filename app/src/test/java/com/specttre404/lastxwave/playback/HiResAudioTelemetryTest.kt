package com.specttre404.lastxwave.playback

import com.google.common.truth.Truth.assertThat
import com.specttre404.lastxwave.ui.player.PrismSeekbarStyle
import org.junit.Test

class HiResAudioTelemetryTest {

    @Test
    fun testSeekbarStyleFromIdRoundTrip() {
        for (style in PrismSeekbarStyle.entries) {
            assertThat(PrismSeekbarStyle.fromId(style.id)).isEqualTo(style)
        }
        assertThat(PrismSeekbarStyle.fromId("wavy_fluid")).isEqualTo(PrismSeekbarStyle.ANDROID_18_M3E)
        assertThat(PrismSeekbarStyle.fromId("invalid_id")).isEqualTo(PrismSeekbarStyle.ANDROID_18_M3E)
        assertThat(PrismSeekbarStyle.entries.size).isEqualTo(9)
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
