package com.specttre404.lastxwave.data.dsp

import androidx.compose.runtime.Immutable
import kotlin.math.pow

@Immutable
data class LiveRemixConfig(
    val id: String,
    val name: String,
    val subtitle: String,
    val speed: Float = 1.00f,
    val pitchSemitones: Float = 0.0f,
    val reverbWetMix: Float = 0.0f,
    val bassBoostDb: Float = 0.0f,
    val warmthLowPassHz: Int = 20000,
    val spatialWidth: Float = 1.00f,
)

object LiveRemixPreset {

    val ORIGINAL = LiveRemixConfig(
        id = "original",
        name = "Original Master",
        subtitle = "Bypass / Original Studio Master",
        speed = 1.00f,
        pitchSemitones = 0.0f,
        reverbWetMix = 0.0f,
        bassBoostDb = 0.0f,
        warmthLowPassHz = 20000,
        spatialWidth = 1.00f,
    )

    val SLOWED_REVERB = LiveRemixConfig(
        id = "slowed_reverb",
        name = "Slowed + Reverb",
        subtitle = "0.84x • -2 st detune • 42% Hall Reverb • +2.5 dB Sub",
        speed = 0.84f,
        pitchSemitones = -2.0f,
        reverbWetMix = 0.42f,
        bassBoostDb = 2.5f,
        warmthLowPassHz = 14000,
        spatialWidth = 1.25f,
    )

    val NIGHTCORE = LiveRemixConfig(
        id = "nightcore",
        name = "Nightcore",
        subtitle = "1.22x • +3 st pitch boost • High-energy air",
        speed = 1.22f,
        pitchSemitones = 3.0f,
        reverbWetMix = 0.08f,
        bassBoostDb = 1.5f,
        warmthLowPassHz = 20000,
        spatialWidth = 1.10f,
    )

    val TAPE_WARMTH = LiveRemixConfig(
        id = "tape_warmth",
        name = "Vinyl / Analog Tape",
        subtitle = "0.98x • -0.3 st • Warm 11.5 kHz tape rolloff",
        speed = 0.98f,
        pitchSemitones = -0.3f,
        reverbWetMix = 0.14f,
        bassBoostDb = 2.0f,
        warmthLowPassHz = 11500,
        spatialWidth = 1.00f,
    )

    val CONCERT_HALL_3D = LiveRemixConfig(
        id = "concert_hall_3d",
        name = "Spatial Concert Hall",
        subtitle = "1.00x • 35% Hall Reverb • 1.45x 3D Width",
        speed = 1.00f,
        pitchSemitones = 0.0f,
        reverbWetMix = 0.35f,
        bassBoostDb = 1.0f,
        warmthLowPassHz = 18000,
        spatialWidth = 1.45f,
    )

    val PITCH_432HZ = LiveRemixConfig(
        id = "pitch_432hz",
        name = "432 Hz Tuning",
        subtitle = "1.00x • -0.31767 st detune (Concert A4 = 432 Hz)",
        speed = 1.00f,
        pitchSemitones = -0.31767f,
        reverbWetMix = 0.00f,
        bassBoostDb = 0.0f,
        warmthLowPassHz = 20000,
        spatialWidth = 1.00f,
    )

    val PRESETS = listOf(
        ORIGINAL,
        SLOWED_REVERB,
        NIGHTCORE,
        TAPE_WARMTH,
        CONCERT_HALL_3D,
        PITCH_432HZ,
    )

    fun semitonesToPitchFactor(semitones: Float): Float {
        return 2.0.pow(semitones.toDouble() / 12.0).toFloat().coerceIn(0.5f, 2.0f)
    }
}
