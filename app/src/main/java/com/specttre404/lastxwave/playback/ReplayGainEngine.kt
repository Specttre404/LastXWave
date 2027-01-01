package com.specttre404.lastxwave.playback

import kotlin.math.ln
import kotlin.math.min
import kotlin.math.pow

enum class ReplayGainMode(val id: String, val label: String) {
    OFF("off", "Off"),
    TRACK("track", "Track"),
    ALBUM("album", "Album");

    companion object {
        fun fromId(id: String?): ReplayGainMode =
            entries.firstOrNull { it.id == id } ?: OFF
    }
}

data class ReplayGainMetadata(
    val trackGainDb: Float? = null,
    val trackPeakLinear: Float? = null,
    val albumGainDb: Float? = null,
    val albumPeakLinear: Float? = null,
)

/**
 * Pure-Kotlin ReplayGain & LUFS target leveling calculator with clipping-safe
 * true-peak clamping: gainDb = min(requestedGainDb, -peakLinearDb - 0.5f).
 * Standard ReplayGain reference is -18.0 LUFS; adjusting [targetLufs] offsets
 * cleanly relative to that reference.
 */
object ReplayGainEngine {

    const val REFERENCE_LUFS = -18.0f
    const val MIN_TARGET_LUFS = -18.0f
    const val MAX_TARGET_LUFS = -11.0f
    const val MIN_FALLBACK_PREAMP_DB = -6.0f
    const val MAX_FALLBACK_PREAMP_DB = 6.0f
    const val TRUE_PEAK_HEADROOM_DB = 0.5f

    fun computeGainDb(
        mode: ReplayGainMode,
        metadata: ReplayGainMetadata?,
        targetLufs: Float = -14.0f,
        fallbackPreampDb: Float = 0.0f,
    ): Float {
        if (mode == ReplayGainMode.OFF) return 0.0f

        val clampedTarget = targetLufs.coerceIn(MIN_TARGET_LUFS, MAX_TARGET_LUFS)
        val lufsOffsetDb = clampedTarget - REFERENCE_LUFS
        val safeFallback = fallbackPreampDb.coerceIn(MIN_FALLBACK_PREAMP_DB, MAX_FALLBACK_PREAMP_DB)

        val tagGainDb = when (mode) {
            ReplayGainMode.TRACK -> metadata?.trackGainDb
            ReplayGainMode.ALBUM -> metadata?.albumGainDb ?: metadata?.trackGainDb
            ReplayGainMode.OFF -> null
        }
        val tagPeakLinear = when (mode) {
            ReplayGainMode.TRACK -> metadata?.trackPeakLinear
            ReplayGainMode.ALBUM -> metadata?.albumPeakLinear ?: metadata?.trackPeakLinear
            ReplayGainMode.OFF -> null
        }

        val requestedGainDb = if (tagGainDb != null && tagGainDb.isFinite()) {
            tagGainDb + lufsOffsetDb
        } else {
            safeFallback
        }

        val clampedByPeak = if (tagPeakLinear != null && tagPeakLinear.isFinite() && tagPeakLinear > 1e-6f) {
            val peakLinearDb = (20.0 * ln(tagPeakLinear.toDouble()) / ln(10.0)).toFloat()
            min(requestedGainDb, -peakLinearDb - TRUE_PEAK_HEADROOM_DB)
        } else {
            requestedGainDb
        }

        return clampedByPeak.coerceIn(-24.0f, 12.0f)
    }

    fun computeLinearGain(
        mode: ReplayGainMode,
        metadata: ReplayGainMetadata?,
        targetLufs: Float = -14.0f,
        fallbackPreampDb: Float = 0.0f,
    ): Float {
        val db = computeGainDb(mode, metadata, targetLufs, fallbackPreampDb)
        if (db == 0.0f) return 1.0f
        return 10.0.pow(db.toDouble() / 20.0).toFloat().coerceIn(0.05f, 4.0f)
    }
}
