package com.specttre404.lastxwave.data.audio

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class TrackTrimRange(
    val startMs: Long = 0L,
    val endMs: Long = 0L,
)

object TrackTrimStore {
    const val MAX_STORED_TRIMS = 500
    const val MIN_PLAYABLE_SPAN_MS = 1000L

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Validates and clamps a per-track custom intro/outro trim range.
     * `endMs == 0L` means play until natural track end.
     */
    fun sanitizeTrimRange(
        startMs: Long,
        endMs: Long,
        durationMs: Long,
    ): TrackTrimRange {
        val safeDur = durationMs.coerceAtLeast(0L)
        val clampedStart = when {
            safeDur > MIN_PLAYABLE_SPAN_MS -> startMs.coerceIn(0L, safeDur - MIN_PLAYABLE_SPAN_MS)
            else -> startMs.coerceAtLeast(0L)
        }
        val clampedEnd = when {
            endMs <= 0L -> 0L
            safeDur > 0L -> endMs.coerceAtMost(safeDur)
            else -> endMs
        }
        val validEnd = if (clampedEnd > 0L && clampedEnd <= clampedStart + MIN_PLAYABLE_SPAN_MS) {
            0L
        } else {
            clampedEnd
        }
        return TrackTrimRange(startMs = clampedStart, endMs = validEnd)
    }

    fun decodeTrimMap(raw: String?): Map<String, TrackTrimRange> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching { json.decodeFromString<Map<String, TrackTrimRange>>(raw) }
            .getOrDefault(emptyMap())
    }

    fun encodeTrimMap(map: Map<String, TrackTrimRange>): String =
        runCatching { json.encodeToString(map) }.getOrDefault("")

    fun putWithLruCap(
        existing: Map<String, TrackTrimRange>,
        trackKey: String,
        range: TrackTrimRange,
        cap: Int = MAX_STORED_TRIMS,
    ): Map<String, TrackTrimRange> {
        val mutable = LinkedHashMap(existing)
        mutable.remove(trackKey)
        if (range.startMs > 0L || range.endMs > 0L) {
            mutable[trackKey] = range
        }
        while (mutable.size > cap) {
            val eldest = mutable.keys.firstOrNull() ?: break
            mutable.remove(eldest)
        }
        return mutable
    }
}
