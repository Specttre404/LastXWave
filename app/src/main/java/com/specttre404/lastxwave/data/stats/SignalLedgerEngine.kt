package com.specttre404.lastxwave.data.stats

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.Month
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

enum class LedgerWindow(val id: String, val algoLabel: String) {
    ALL_TIME("all_time", "All-Time"),
    ANNUAL("annual", "Annual"),
    SEASONAL("seasonal", "Seasonal"),
    MONTHLY("monthly", "Monthly"),
}

enum class LedgerSeason(val label: String) {
    WINTER("Winter"),
    SPRING("Spring"),
    SUMMER("Summer"),
    AUTUMN("Autumn");

    companion object {
        fun fromMonth(month: Month): LedgerSeason = when (month) {
            Month.DECEMBER, Month.JANUARY, Month.FEBRUARY -> WINTER
            Month.MARCH, Month.APRIL, Month.MAY -> SPRING
            Month.JUNE, Month.JULY, Month.AUGUST -> SUMMER
            Month.SEPTEMBER, Month.OCTOBER, Month.NOVEMBER -> AUTUMN
        }
    }
}

@Serializable
data class LedgerPlayEntry(
    val trackKey: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val playedAtMs: Long,
    val playedMs: Long,
    val durationMs: Long,
    val codec: String = "OPUS",
    val isLossless: Boolean = false,
)

@Serializable
data class LedgerRankRow(
    val name: String,
    val subtitle: String = "",
    val plays: Int,
    val minutes: Int,
)

data class SignalLedgerSummary(
    val window: LedgerWindow,
    val totalPlays: Int,
    val totalHours: Double,
    val peakHourWindow: String,
    val losslessRatioPct: Int,
    val discoveryRatioPct: Int,
    val currentStreakDays: Int,
    val longestStreakDays: Int,
    val topTracks: List<LedgerRankRow>,
    val topArtists: List<LedgerRankRow>,
    val topAlbums: List<LedgerRankRow>,
)

/**
 * Pure deterministic local Signal Ledger math (zero server, zero tracking).
 * Verified play threshold: playedMs >= 30_000L OR playedMs >= durationMs / 2.
 */
object SignalLedgerMath {
    const val MIN_VERIFIED_PLAY_MS = 30_000L
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun shouldCountVerifiedPlay(
        playedMs: Long,
        durationMs: Long,
        isGhostSession: Boolean,
    ): Boolean {
        if (isGhostSession || playedMs <= 0L) return false
        if (playedMs >= MIN_VERIFIED_PLAY_MS) return true
        return durationMs > 0L && playedMs * 2L >= durationMs
    }

    fun filterByWindow(
        entries: List<LedgerPlayEntry>,
        window: LedgerWindow,
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): List<LedgerPlayEntry> {
        if (window == LedgerWindow.ALL_TIME) return entries
        val today = Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDate()
        val currentSeason = LedgerSeason.fromMonth(today.month)
        return entries.filter { ev ->
            val d = Instant.ofEpochMilli(ev.playedAtMs).atZone(zoneId).toLocalDate()
            when (window) {
                LedgerWindow.ALL_TIME -> true
                LedgerWindow.ANNUAL -> d.year == today.year
                LedgerWindow.MONTHLY -> d.year == today.year && d.month == today.month
                LedgerWindow.SEASONAL -> d.year == today.year && LedgerSeason.fromMonth(d.month) == currentSeason
            }
        }
    }

    fun aggregate(
        allEntries: List<LedgerPlayEntry>,
        window: LedgerWindow,
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): SignalLedgerSummary {
        val filtered = filterByWindow(allEntries, window, nowMs, zoneId)
        if (filtered.isEmpty()) {
            return SignalLedgerSummary(
                window = window,
                totalPlays = 0,
                totalHours = 0.0,
                peakHourWindow = "—",
                losslessRatioPct = 0,
                discoveryRatioPct = 0,
                currentStreakDays = 0,
                longestStreakDays = 0,
                topTracks = emptyList(),
                topArtists = emptyList(),
                topAlbums = emptyList(),
            )
        }

        val hours = IntArray(24)
        var totalPlayedMs = 0L
        var lossless = 0
        val tracks = LinkedHashMap<String, Triple<String, String, MutableList<Long>>>()
        val artists = LinkedHashMap<String, MutableList<Long>>()
        val albums = LinkedHashMap<String, Pair<String, MutableList<Long>>>()
        val activeDays = sortedSetOf<LocalDate>()

        filtered.forEach { ev ->
            val zdt = Instant.ofEpochMilli(ev.playedAtMs).atZone(zoneId)
            hours[zdt.hour]++
            activeDays += zdt.toLocalDate()
            val dur = ev.playedMs.coerceAtLeast(0L)
            totalPlayedMs += dur
            if (ev.isLossless) lossless++

            val tKey = ev.trackKey.ifBlank { "${ev.artist.lowercase()}|${ev.title.lowercase()}" }
            tracks.getOrPut(tKey) { Triple(ev.title, ev.artist, mutableListOf()) }.third += dur

            val aKey = ev.artist.trim().ifBlank { "Unknown Artist" }
            artists.getOrPut(aKey) { mutableListOf() } += dur

            val alName = ev.album.trim()
            if (alName.isNotEmpty()) {
                albums.getOrPut("$aKey|$alName") { alName to mutableListOf() }.second += dur
            }
        }

        val peakHour = hours.indices.maxByOrNull { hours[it] } ?: 0
        val peakWindow = "%02d:00–%02d:00".format(peakHour, (peakHour + 1) % 24)
        val losslessPct = ((lossless * 100.0) / filtered.size).toInt().coerceIn(0, 100)
        val uniqueTracks = tracks.size
        val discoveryPct = ((uniqueTracks * 100.0) / filtered.size).toInt().coerceIn(0, 100)
        val (curStreak, maxStreak) = computeStreaks(activeDays, Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDate())

        return SignalLedgerSummary(
            window = window,
            totalPlays = filtered.size,
            totalHours = (totalPlayedMs / 3_600_000.0),
            peakHourWindow = peakWindow,
            losslessRatioPct = losslessPct,
            discoveryRatioPct = discoveryPct,
            currentStreakDays = curStreak,
            longestStreakDays = maxStreak,
            topTracks = tracks.values
                .sortedByDescending { it.third.size }
                .take(10)
                .map { (title, artist, list) -> LedgerRankRow(title, artist, list.size, (list.sum() / 60_000L).toInt()) },
            topArtists = artists.entries
                .sortedByDescending { it.value.size }
                .take(10)
                .map { (artist, list) -> LedgerRankRow(artist, "", list.size, (list.sum() / 60_000L).toInt()) },
            topAlbums = albums.values
                .sortedByDescending { it.second.size }
                .take(10)
                .map { (album, list) -> LedgerRankRow(album, "", list.size, (list.sum() / 60_000L).toInt()) },
        )
    }

    private fun computeStreaks(days: Set<LocalDate>, today: LocalDate): Pair<Int, Int> {
        if (days.isEmpty()) return 0 to 0
        val sorted = days.sorted()
        var longest = 1
        var run = 1
        for (i in 1 until sorted.size) {
            if (sorted[i - 1].plusDays(1) == sorted[i]) {
                run++
                if (run > longest) longest = run
            } else {
                run = 1
            }
        }
        var current = 0
        var cursor = if (today in days) today else today.minusDays(1)
        while (cursor in days) {
            current++
            cursor = cursor.minusDays(1)
        }
        return current to longest
    }

    fun exportJson(entries: List<LedgerPlayEntry>): String =
        json.encodeToString(entries)

    fun importJson(raw: String): List<LedgerPlayEntry> = runCatching {
        json.decodeFromString<List<LedgerPlayEntry>>(raw)
    }.getOrDefault(emptyList())
}

@Singleton
class SignalLedgerStore private constructor(
    private val file: File,
) {
    @Inject constructor(
        @ApplicationContext context: Context,
    ) : this(File(context.applicationContext.filesDir, FILE_NAME))

    private val _entries = MutableStateFlow(loadFromDisk())
    val entries: StateFlow<List<LedgerPlayEntry>> = _entries.asStateFlow()

    private fun loadFromDisk(): List<LedgerPlayEntry> = runCatching {
        if (file.exists()) SignalLedgerMath.importJson(file.readText()) else emptyList()
    }.getOrDefault(emptyList())

    @Synchronized
    private fun persist(list: List<LedgerPlayEntry>) {
        val _ = runCatching {
            file.parentFile?.mkdirs()
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeText(SignalLedgerMath.exportJson(list))
            if (!tmp.renameTo(file)) {
                file.writeText(SignalLedgerMath.exportJson(list))
                val _ = tmp.delete()
            }
        }
    }

    fun recordPlay(entry: LedgerPlayEntry, isGhostSession: Boolean): Boolean {
        if (!SignalLedgerMath.shouldCountVerifiedPlay(entry.playedMs, entry.durationMs, isGhostSession)) return false
        val next = (_entries.value + entry).takeLast(20_000)
        _entries.value = next
        persist(next)
        return true
    }

    fun exportLedgerJson(): String = SignalLedgerMath.exportJson(_entries.value)

    fun importLedgerJson(raw: String): Int {
        val imported = SignalLedgerMath.importJson(raw)
        if (imported.isEmpty()) return 0
        val merged = (_entries.value + imported).distinctBy { "${it.trackKey}|${it.playedAtMs}" }.takeLast(20_000)
        _entries.value = merged
        persist(merged)
        return merged.size
    }

    fun clearAll() {
        _entries.value = emptyList()
        val _ = runCatching { file.delete() }
    }

    companion object {
        private const val FILE_NAME = "signal_ledger_v1.json"

        @Volatile
        private var sharedInstance: SignalLedgerStore? = null

        fun shared(context: Context): SignalLedgerStore =
            sharedInstance ?: synchronized(this) {
                sharedInstance ?: SignalLedgerStore(context.applicationContext).also { sharedInstance = it }
            }

        /** Creates a file-backed store instance for deterministic process-death tests. */
        fun forFile(file: File): SignalLedgerStore = SignalLedgerStore(file)
    }
}

/**
 * Shared runtime hook invoked off the main thread by MusicPlayer on every track
 * transition to persist verified plays and Taste Matrix weights/snoozes.
 */
object Wave1PlaybackTelemetryHook {
    fun recordTransition(
        context: Context,
        trackKey: String,
        title: String,
        artist: String,
        album: String?,
        playbackUrl: String?,
        codec: String,
        playedMs: Long,
        durationMs: Long,
        wasSkip: Boolean,
        isGhostSession: Boolean,
    ) {
        val isLossless = codec.contains("FLAC", ignoreCase = true) ||
            codec.contains("ALAC", ignoreCase = true) ||
            codec.contains("WAV", ignoreCase = true)
        val variantTag = com.specttre404.lastxwave.data.local.UnofficialCatalogClassifier
            .classify(title, album.orEmpty(), playbackUrl.orEmpty()).id
        SignalLedgerStore.shared(context).recordPlay(
            entry = LedgerPlayEntry(
                trackKey = trackKey,
                title = title,
                artist = artist,
                album = album.orEmpty().ifBlank { variantTag },
                playedAtMs = System.currentTimeMillis(),
                playedMs = playedMs,
                durationMs = durationMs,
                codec = codec,
                isLossless = isLossless,
            ),
            isGhostSession = isGhostSession,
        )
        val playedRatio = if (durationMs > 0L) playedMs.toDouble() / durationMs.toDouble() else 1.0
        val taste = com.specttre404.lastxwave.data.generate.TasteMatrixStore.shared(context)
        taste.pruneExpiredSnoozes()
        taste.recordPlayOrSkip(
            trackKey = trackKey,
            isSkip = wasSkip && playedMs < 30_000L && playedRatio < 0.5,
            isGhostSession = isGhostSession,
        )
    }
}
