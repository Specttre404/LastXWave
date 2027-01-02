package com.specttre404.lastxwave.data.generate

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.exp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

enum class TasteExclusionKind {
    TRACK, ARTIST, ALBUM, FOLDER, GENRE
}

@Serializable
data class TasteExclusion(
    val kind: TasteExclusionKind,
    val normalizedValue: String,
    val displayLabel: String,
    val addedAtMs: Long,
)

@Serializable
data class TasteSnooze(
    val key: String,
    val displayLabel: String,
    val snoozedAtMs: Long,
    val expiresAtMs: Long,
)

@Serializable
data class TasteSignalRecord(
    val trackKey: String,
    val playCount: Int = 0,
    val skipCount: Int = 0,
    val lastPlayedMs: Long = 0L,
)

@Serializable
data class TasteMatrixSnapshot(
    val exclusions: List<TasteExclusion> = emptyList(),
    val snoozes: List<TasteSnooze> = emptyList(),
    val weights: Map<String, TasteSignalRecord> = emptyMap(),
)

data class TasteScoreBreakdown(
    val affinity: Double,
    val recency: Double,
    val skipPenalty: Double,
    val totalScore: Double,
    val suppressedReason: String?,
)

/**
 * Transparent local Taste Matrix scoring model:
 *   total = affinity + recency - skipPenalty
 * Zero cloud tracking, zero black boxes, auto-expiring 30-day snoozes.
 */
object TasteMatrixMath {
    const val SNOOZE_DURATION_MS = 30L * 24L * 60L * 60L * 1000L
    private const val RECENCY_HALF_LIFE_DAYS = 14.0
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun normalize(raw: String): String = raw.trim().lowercase()

    fun createSnooze(key: String, label: String, nowMs: Long = System.currentTimeMillis()): TasteSnooze =
        TasteSnooze(
            key = normalize(key),
            displayLabel = label,
            snoozedAtMs = nowMs,
            expiresAtMs = nowMs + SNOOZE_DURATION_MS,
        )

    fun activeSnoozes(snoozes: List<TasteSnooze>, nowMs: Long = System.currentTimeMillis()): List<TasteSnooze> =
        snoozes.filter { nowMs < it.expiresAtMs }

    fun evaluateTrack(
        trackKey: String,
        artist: String,
        album: String,
        folder: String,
        genre: String,
        snapshot: TasteMatrixSnapshot,
        nowMs: Long = System.currentTimeMillis(),
    ): TasteScoreBreakdown {
        val normTrack = normalize(trackKey)
        val normArtist = normalize(artist)
        val normAlbum = normalize(album)
        val normFolder = normalize(folder)
        val normGenre = normalize(genre)

        val excluded = snapshot.exclusions.firstOrNull { ex ->
            when (ex.kind) {
                TasteExclusionKind.TRACK -> ex.normalizedValue == normTrack
                TasteExclusionKind.ARTIST -> ex.normalizedValue == normArtist
                TasteExclusionKind.ALBUM -> normAlbum.isNotEmpty() && ex.normalizedValue == normAlbum
                TasteExclusionKind.FOLDER -> normFolder.isNotEmpty() && normFolder.startsWith(ex.normalizedValue)
                TasteExclusionKind.GENRE -> normGenre.isNotEmpty() && ex.normalizedValue == normGenre
            }
        }
        if (excluded != null) {
            return TasteScoreBreakdown(0.0, 0.0, 0.0, -999.0, "Excluded (${excluded.kind.name}: ${excluded.displayLabel})")
        }

        val activeSnooze = activeSnoozes(snapshot.snoozes, nowMs).firstOrNull {
            it.key == normTrack || it.key == normArtist
        }
        if (activeSnooze != null) {
            return TasteScoreBreakdown(0.0, 0.0, 0.0, -500.0, "30-day snooze active")
        }

        val rec = snapshot.weights[normTrack]
        val affinity = (rec?.playCount ?: 0) * 1.4
        val daysSince = if (rec != null && rec.lastPlayedMs > 0L) {
            ((nowMs - rec.lastPlayedMs).coerceAtLeast(0L)) / (24.0 * 60.0 * 60.0 * 1000.0)
        } else {
            999.0
        }
        val recency = if (daysSince < 365.0) 5.0 * exp(-daysSince / RECENCY_HALF_LIFE_DAYS) else 0.0
        val skipPenalty = (rec?.skipCount ?: 0) * 2.2
        val total = affinity + recency - skipPenalty
        return TasteScoreBreakdown(
            affinity = affinity,
            recency = recency,
            skipPenalty = skipPenalty,
            totalScore = total,
            suppressedReason = null,
        )
    }

    fun exportJson(snapshot: TasteMatrixSnapshot): String = json.encodeToString(snapshot)
    fun importJson(raw: String): TasteMatrixSnapshot = runCatching {
        json.decodeFromString<TasteMatrixSnapshot>(raw)
    }.getOrDefault(TasteMatrixSnapshot())
}

@Singleton
class TasteMatrixStore private constructor(
    private val file: File,
) {
    @Inject constructor(
        @ApplicationContext context: Context,
    ) : this(File(context.applicationContext.filesDir, FILE_NAME))

    private val _snapshot = MutableStateFlow(load())
    val snapshot: StateFlow<TasteMatrixSnapshot> = _snapshot.asStateFlow()

    private fun load(): TasteMatrixSnapshot = runCatching {
        if (file.exists()) TasteMatrixMath.importJson(file.readText()) else TasteMatrixSnapshot()
    }.getOrDefault(TasteMatrixSnapshot())

    @Synchronized
    private fun save(next: TasteMatrixSnapshot) {
        _snapshot.value = next
        runCatching {
            file.parentFile?.mkdirs()
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeText(TasteMatrixMath.exportJson(next))
            if (!tmp.renameTo(file)) {
                file.writeText(TasteMatrixMath.exportJson(next))
                val _ = tmp.delete()
            }
        }
    }

    fun addExclusion(kind: TasteExclusionKind, value: String, label: String = value) {
        val norm = TasteMatrixMath.normalize(value)
        if (norm.isBlank()) return
        val cur = _snapshot.value
        val updated = cur.exclusions.filterNot { it.kind == kind && it.normalizedValue == norm } +
            TasteExclusion(kind, norm, label.ifBlank { value }, System.currentTimeMillis())
        save(cur.copy(exclusions = updated))
    }

    fun removeExclusion(kind: TasteExclusionKind, value: String) {
        val norm = TasteMatrixMath.normalize(value)
        save(_snapshot.value.copy(exclusions = _snapshot.value.exclusions.filterNot { it.kind == kind && it.normalizedValue == norm }))
    }

    fun snooze30Days(key: String, label: String, nowMs: Long = System.currentTimeMillis()) {
        val cur = _snapshot.value
        val norm = TasteMatrixMath.normalize(key)
        val active = TasteMatrixMath.activeSnoozes(cur.snoozes, nowMs).filterNot { it.key == norm }
        save(cur.copy(snoozes = active + TasteMatrixMath.createSnooze(key, label, nowMs)))
    }

    fun pruneExpiredSnoozes(nowMs: Long = System.currentTimeMillis()) {
        val cur = _snapshot.value
        val active = TasteMatrixMath.activeSnoozes(cur.snoozes, nowMs)
        if (active.size != cur.snoozes.size) save(cur.copy(snoozes = active))
    }

    fun recordPlayOrSkip(trackKey: String, isSkip: Boolean, isGhostSession: Boolean, nowMs: Long = System.currentTimeMillis()) {
        if (isGhostSession) return
        val norm = TasteMatrixMath.normalize(trackKey)
        val cur = _snapshot.value
        val prev = cur.weights[norm] ?: TasteSignalRecord(norm)
        val nextRec = if (isSkip) {
            prev.copy(skipCount = prev.skipCount + 1)
        } else {
            prev.copy(playCount = prev.playCount + 1, lastPlayedMs = nowMs)
        }
        save(cur.copy(weights = cur.weights + (norm to nextRec)))
    }

    fun resetWeights() {
        save(_snapshot.value.copy(weights = emptyMap()))
    }

    companion object {
        private const val FILE_NAME = "taste_matrix_v1.json"

        @Volatile
        private var sharedInstance: TasteMatrixStore? = null

        fun shared(context: Context): TasteMatrixStore =
            sharedInstance ?: synchronized(this) {
                sharedInstance ?: TasteMatrixStore(context.applicationContext).also { sharedInstance = it }
            }

        /** Creates a file-backed store instance for deterministic process-death tests. */
        fun forFile(file: File): TasteMatrixStore = TasteMatrixStore(file)
    }
}
