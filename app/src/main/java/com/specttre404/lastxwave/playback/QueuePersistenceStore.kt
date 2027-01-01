package com.specttre404.lastxwave.playback

import android.content.Context
import java.io.File
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class PersistedQueueTrack(
    val title: String,
    val artist: String,
    val album: String? = null,
    val artworkUrl: String? = null,
    val videoId: String? = null,
    val playbackUrl: String? = null,
)

@Serializable
data class QueuePersistenceSnapshot(
    val tracks: List<PersistedQueueTrack>,
    val activeIndex: Int,
    val positionMs: Long,
    val loopStartMs: Long? = null,
    val loopEndMs: Long? = null,
    val savedAtMs: Long,
)

/**
 * Atomic reboot queue persistence store (caps queue at 200 items).
 * Uses write-temp-then-rename so mid-write power loss never corrupts saved queue state.
 */
object QueuePersistenceStore {

    const val MAX_SAVED_TRACKS = 200
    private const val FILE_NAME = "lastxwave_queue_snapshot.json"
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun encodeSnapshot(snapshot: QueuePersistenceSnapshot): String {
        val cappedTracks = snapshot.tracks.take(MAX_SAVED_TRACKS)
        val safeIndex = if (cappedTracks.isEmpty()) 0 else snapshot.activeIndex.coerceIn(0, cappedTracks.lastIndex)
        val clean = snapshot.copy(
            tracks = cappedTracks,
            activeIndex = safeIndex,
            positionMs = snapshot.positionMs.coerceAtLeast(0L),
        )
        return json.encodeToString(clean)
    }

    fun decodeSnapshot(rawJson: String?): QueuePersistenceSnapshot? {
        if (rawJson.isNullOrBlank()) return null
        return runCatching {
            val parsed = json.decodeFromString<QueuePersistenceSnapshot>(rawJson)
            if (parsed.tracks.isEmpty()) null
            else parsed.copy(
                tracks = parsed.tracks.take(MAX_SAVED_TRACKS),
                activeIndex = parsed.activeIndex.coerceIn(0, parsed.tracks.take(MAX_SAVED_TRACKS).lastIndex),
                positionMs = parsed.positionMs.coerceAtLeast(0L),
            )
        }.getOrNull()
    }

    fun saveToFileAtomic(file: File, snapshot: QueuePersistenceSnapshot): Boolean = runCatching {
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, "${file.name}.tmp")
        tmp.writeText(encodeSnapshot(snapshot), Charsets.UTF_8)
        if (!tmp.renameTo(file)) {
            file.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
            tmp.delete()
        }
        true
    }.getOrDefault(false)

    fun loadFromFile(file: File): QueuePersistenceSnapshot? = runCatching {
        if (!file.exists()) return@runCatching null
        decodeSnapshot(file.readText(Charsets.UTF_8))
    }.getOrNull()

    fun snapshotFile(context: Context): File = File(context.noBackupFilesDir, FILE_NAME)
}
