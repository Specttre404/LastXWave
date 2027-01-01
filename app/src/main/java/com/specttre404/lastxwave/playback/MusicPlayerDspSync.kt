package com.specttre404.lastxwave.playback

import android.content.Context
import com.specttre404.lastxwave.playback.haptics.BassHapticDriver
import kotlin.math.expm1

/**
 * Cohesive DSP & haptic synchronization helpers extracted from [MusicPlayer].
 */
internal object MusicPlayerDspSync {

    const val SLEEP_FADE_WINDOW_MS = 10_000L

    fun computeSleepFadeFactor(remainingMs: Long, windowMs: Long = SLEEP_FADE_WINDOW_MS): Float {
        if (remainingMs <= 0L) return 0f
        if (remainingMs >= windowMs) return 1f
        val linear = (remainingMs.toFloat() / windowMs.toFloat()).coerceIn(0f, 1f)
        return (expm1(linear * 2f) / expm1(2f)).coerceIn(0f, 1f)
    }

    fun dispatchBassHapticsPulse(
        context: Context,
        meters: FloatArray,
        intensity: Float,
    ) {
        if (meters.size < 2) return
        val energy = maxOf(meters[0], meters[1]).coerceIn(0f, 1f)
        val driver = BassHapticDriver.getInstance(context)
        driver.enabled = true
        driver.intensity = intensity
        driver.processLowFrequencyTransient(energy, true)
    }
}
