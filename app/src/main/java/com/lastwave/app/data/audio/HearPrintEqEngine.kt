package com.lastwave.app.data.audio

import kotlin.math.abs
import kotlin.math.ln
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
    ): List<Float> = computeCompensatedEq(thresholdsDb, EQ_15_BAND_FREQS, maxBoostDb)

    /**
     * Log-frequency interpolated HearPrint compensation for any EQ band layout
     * (e.g. 31-band `NativeAudioEngine.EQUALIZER_BAND_COUNT` or legacy 15-band test grids).
     */
    fun computeCompensatedEq(
        thresholdsDb: Map<Int, Float>,
        targetFreqs: List<Int>,
        maxBoostDb: Float = 6.0f,
    ): List<Float> {
        if (targetFreqs.isEmpty()) return emptyList()
        val sortedCal = CALIBRATION_FREQS.sorted()
        val gains = FloatArray(targetFreqs.size)

        for (i in targetFreqs.indices) {
            val freq = targetFreqs[i].coerceAtLeast(1)
            val logF = ln(freq.toDouble())
            val rawThreshold = when {
                freq <= sortedCal.first() -> thresholdsDb[sortedCal.first()] ?: 0.0f
                freq >= sortedCal.last() -> thresholdsDb[sortedCal.last()] ?: 0.0f
                else -> {
                    val hiIdx = sortedCal.indexOfFirst { it >= freq }.coerceAtLeast(1)
                    val loFreq = sortedCal[hiIdx - 1]
                    val hiFreq = sortedCal[hiIdx]
                    val loVal = thresholdsDb[loFreq] ?: 0.0f
                    val hiVal = thresholdsDb[hiFreq] ?: 0.0f
                    val t = ((logF - ln(loFreq.toDouble())) / (ln(hiFreq.toDouble()) - ln(loFreq.toDouble()))).toFloat().coerceIn(0f, 1f)
                    loVal + (hiVal - loVal) * t
                }
            }
            gains[i] = (rawThreshold * 0.50f).coerceIn(-maxBoostDb, maxBoostDb)
        }

        val avg = gains.average().toFloat()
        return gains.map { (it - avg).coerceIn(-maxBoostDb, maxBoostDb) }
    }
}
