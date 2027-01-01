package com.specttre404.lastxwave.playback

import com.google.common.truth.Truth.assertThat
import com.specttre404.lastxwave.data.dsp.LiveprogScriptEngine
import com.specttre404.lastxwave.data.eq.AutoEqProfileParser
import com.specttre404.lastxwave.data.local.db.TrackAudioPresetEntity
import org.junit.Test

class Phase2AudioEngineTest {

    @Test
    fun testAutoEqParserWaveletFormat() {
        val waveletInput = "GraphicEQ: 20 2.5; 100 4.0; 1000 -1.5; 10000 3.0"
        val parsed = AutoEqProfileParser.parse(waveletInput, "Sennheiser HD 600")

        assertThat(parsed.targetName).isEqualTo("Sennheiser HD 600")
        assertThat(parsed.preampDb).isEqualTo(-4.0f) // Combined headroom preamp -4dB for max boost 4dB
        assertThat(parsed.gainsDb.size).isEqualTo(31)
    }

    @Test
    fun testAutoEqParserEqualizerApoFormat() {
        val apoInput = """
            Preamp: -3.5 dB
            Filter 1: ON PK Fc 100 Hz Gain 3.5 dB Q 1.41
            Filter 2: ON PK Fc 1000 Hz Gain -2.0 dB Q 1.0
        """.trimIndent()

        val parsed = AutoEqProfileParser.parse(apoInput, "Beyerdynamic DT 770")

        assertThat(parsed.targetName).isEqualTo("Beyerdynamic DT 770")
        assertThat(parsed.preampDb).isEqualTo(-3.5f)
        assertThat(parsed.gainsDb[7]).isEqualTo(3.5f) // 100 Hz band
    }

    @Test
    fun testLiveprogEel2ScriptEngine() {
        val eelScript = """
            desc: Vinyl Saturation & Warmth
            slider1:0<-12,12,0.1>Preamp Gain (dB)
            slider2:50<0,100,1>Warmth Drive (%)
            @init
            @sample
            spl0 = spl0 * 1.0;
        """.trimIndent()

        val parsed = LiveprogScriptEngine.parse(eelScript)

        assertThat(parsed.title).isEqualTo("Vinyl Saturation & Warmth")
        assertThat(parsed.sliders.size).isEqualTo(2)
        assertThat(parsed.sliders[0].name).isEqualTo("Preamp Gain (dB)")
        assertThat(parsed.sliders[1].name).isEqualTo("Warmth Drive (%)")
    }

    @Test
    fun testSignalPathVerifierRules() {
        val verdict1 = SignalPathVerifier.evaluate(
            isBitPerfectRequested = true,
            isEqActive = true,
            isCrossfeedActive = false,
            isMbcActive = false,
            isBalanceActive = false,
            isMonoActive = false,
            isVocalAttenuated = false,
            softwareVolume = 1.0f,
            speed = 1.0f,
            pitchSemitones = 0.0f,
            isResampled = false,
        )
        assertThat(verdict1.isBitPerfectVerified).isFalse()
        assertThat(verdict1.revocationReason).contains("Equalizer")

        val verdict2 = SignalPathVerifier.evaluate(
            isBitPerfectRequested = true,
            isEqActive = false,
            isCrossfeedActive = false,
            isMbcActive = false,
            isBalanceActive = false,
            isMonoActive = false,
            isVocalAttenuated = false,
            softwareVolume = 0.85f,
            speed = 1.0f,
            pitchSemitones = 0.0f,
            isResampled = false,
        )
        assertThat(verdict2.isBitPerfectVerified).isFalse()
        assertThat(verdict2.revocationReason).contains("Software volume at 85%")

        val verdict3 = SignalPathVerifier.evaluate(
            isBitPerfectRequested = true,
            isEqActive = false,
            isCrossfeedActive = false,
            isMbcActive = false,
            isBalanceActive = false,
            isMonoActive = false,
            isVocalAttenuated = false,
            softwareVolume = 1.0f,
            speed = 1.0f,
            pitchSemitones = 0.0f,
            isResampled = false,
        )
        assertThat(verdict3.isBitPerfectVerified).isTrue()
        assertThat(verdict3.revocationReason).isNull()
    }

    @Test
    fun testTrackAudioPresetEntity() {
        val preset = TrackAudioPresetEntity(
            trackKey = "artist_song",
            speed = 1.15f,
            pitchSemitones = -1.5f,
            volumeTrim = 0.9f,
        )

        assertThat(preset.trackKey).isEqualTo("artist_song")
        assertThat(preset.speed).isEqualTo(1.15f)
        assertThat(preset.pitchSemitones).isEqualTo(-1.5f)
        assertThat(preset.volumeTrim).isEqualTo(0.9f)
    }
}
