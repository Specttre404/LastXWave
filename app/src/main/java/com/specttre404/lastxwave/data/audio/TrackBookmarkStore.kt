package com.specttre404.lastxwave.data.audio

import java.util.UUID
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class TrackBookmark(
    val id: String,
    val positionMs: Long,
    val label: String,
    val createdAtMs: Long,
)

/**
 * Pure JSON-backed per-track Mix Timestamp Bookmark store (LRU-capped at 300 tracks).
 */
object TrackBookmarkStore {

    const val MAX_TRACK_KEYS = 300
    const val MAX_BOOKMARKS_PER_TRACK = 32
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun formatBookmarkTime(positionMs: Long): String {
        val totalSec = (positionMs.coerceAtLeast(0L) / 1000L)
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return if (h > 0L) {
            "%02d:%02d:%02d".format(h, m, s)
        } else {
            "%02d:%02d".format(m, s)
        }
    }

    fun addBookmark(
        existing: List<TrackBookmark>,
        positionMs: Long,
        label: String,
        createdAtMs: Long = System.currentTimeMillis(),
        id: String = UUID.randomUUID().toString(),
    ): List<TrackBookmark> {
        val cleanPos = positionMs.coerceAtLeast(0L)
        val cleanLabel = label.trim().ifBlank { "Pin @ ${formatBookmarkTime(cleanPos)}" }.take(48)
        val entry = TrackBookmark(id = id, positionMs = cleanPos, label = cleanLabel, createdAtMs = createdAtMs)
        return (existing + entry)
            .sortedBy { it.positionMs }
            .take(MAX_BOOKMARKS_PER_TRACK)
    }

    fun removeBookmark(existing: List<TrackBookmark>, bookmarkId: String): List<TrackBookmark> =
        existing.filterNot { it.id == bookmarkId }.sortedBy { it.positionMs }

    fun decodeAll(rawJson: String?): LinkedHashMap<String, List<TrackBookmark>> {
        val out = LinkedHashMap<String, List<TrackBookmark>>()
        if (rawJson.isNullOrBlank()) return out
        runCatching {
            val parsed = json.decodeFromString<Map<String, List<TrackBookmark>>>(rawJson)
            parsed.forEach { (k, v) ->
                if (k.isNotBlank() && v.isNotEmpty()) {
                    out[k] = v.sortedBy { it.positionMs }.take(MAX_BOOKMARKS_PER_TRACK)
                }
            }
        }
        return out
    }

    fun encodeAll(map: Map<String, List<TrackBookmark>>): String {
        val trimmed = LinkedHashMap<String, List<TrackBookmark>>()
        val entries = map.entries.filter { it.value.isNotEmpty() }
        val start = (entries.size - MAX_TRACK_KEYS).coerceAtLeast(0)
        for (i in start until entries.size) {
            trimmed[entries[i].key] = entries[i].value.sortedBy { it.positionMs }.take(MAX_BOOKMARKS_PER_TRACK)
        }
        return json.encodeToString(trimmed)
    }

    fun putTrackBookmarks(
        existing: Map<String, List<TrackBookmark>>,
        trackKey: String,
        bookmarks: List<TrackBookmark>,
    ): LinkedHashMap<String, List<TrackBookmark>> {
        val next = LinkedHashMap<String, List<TrackBookmark>>(existing)
        next.remove(trackKey)
        if (bookmarks.isNotEmpty()) {
            next[trackKey] = bookmarks.sortedBy { it.positionMs }.take(MAX_BOOKMARKS_PER_TRACK)
        }
        while (next.size > MAX_TRACK_KEYS) {
            val eldest = next.entries.iterator()
            if (eldest.hasNext()) {
                eldest.next()
                eldest.remove()
            }
        }
        return next
    }
}
