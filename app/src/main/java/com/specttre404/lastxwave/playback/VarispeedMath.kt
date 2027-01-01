package com.specttre404.lastxwave.playback

import kotlin.math.ln

object VarispeedMath {
    private val LN2 = ln(2.0).toFloat()

    /**
     * When [varispeedLocked] is enabled, pitch tracks turntable speed (`speed -> pitch`)
     * for authentic Slowed+Reverb and Nightcore vinyl physics. Otherwise [userPitch]
     * stays decoupled via WSOLA/Sonic time-stretch.
     */
    fun resolveEffectivePitch(
        speed: Float,
        userPitch: Float,
        varispeedLocked: Boolean,
    ): Float {
        return if (varispeedLocked) {
            if (speed.isFinite()) speed.coerceIn(0.25f, 4.0f) else 1.0f
        } else {
            if (userPitch.isFinite()) userPitch.coerceIn(0.5f, 2.0f) else 1.0f
        }
    }

    /** Converts a playback pitch ratio (`1.0f` = unity) to musical semitones (`12 * log2(r)`). */
    fun semitonesFromRatio(ratio: Float): Float {
        val safe = if (ratio.isFinite() && ratio > 0.01f) ratio else 1.0f
        return 12f * (ln(safe) / LN2)
    }

    fun formatSemitones(ratio: Float): String {
        val st = semitonesFromRatio(ratio)
        val sign = if (st > 0.05f) "+" else ""
        return "$sign${"%.1f".format(st)} st"
    }
}
