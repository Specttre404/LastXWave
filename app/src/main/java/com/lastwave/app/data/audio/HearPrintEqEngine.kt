package com.lastwave.app.data.audio

import kotlin.math.abs
import kotlin.math.sin

object HearPrintEqEngine {

    val CALIBRATION_FREQS = listOf(250, 500, 1000, 2000, 4000, 8000)
    val EQ_15_BAND_FREQS = listOf(31, 62, 125, 250, 500, 750, 1000, 1500, 2000, 3000, 4000, 6000, 8000, 12000, 16000)

    fun generateSineTonePcm(frequencyHz: Int, durationMs: Long = 1000L, sampleRate: Int = 44100): FloatArray {
        val count = (sampleRate * (durationMs / 1000f)).toInt()
        val pcm = FloatArray(count)
        val phaseInc = 2.0 * Math.PI * frequencyHz / sampleRate
        val fadeCount = (sampleRate * 0.02f).toInt()

        for (i in 0 until count) {
            var sample = sin(i * phaseInc).toFloat() * 0.25f
            if (i < fadeCount) {
                sample *= (i.toFloat() / fadeCount)
            } else if (i > count - fadeCount) {
                sample *= ((count - i).toFloat() / fadeCount)
            }
            pcm[i] = sample
        }
        return pcm
    }

    fun computeCompensated15BandEq(
        thresholdsDb: Map<Int, Float>,
        maxBoostDb: Float = 6.0f,
    ): List<Float> {
        val bands = EQ_15_BAND_FREQS
        val gains = FloatArray(bands.size)

        for (i in bands.indices) {
            val freq = bands[i]
            val closestCal = CALIBRATION_FREQS.minByOrNull { abs(it - freq) } ?: 1000
            val rawThreshold = thresholdsDb[closestCal] ?: 0.0f
            val compensated = (rawThreshold * 0.50f).coerceIn(-maxBoostDb, maxBoostDb)
            gains[i] = compensated
        }

        val avg = gains.average().toFloat()
        return gains.map { (it - avg).coerceIn(-maxBoostDb, maxBoostDb) }
    }
}
