package com.specttre404.lastxwave.data.stats

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.serialization.Serializable

enum class RecapWindow(val id: String, val algoLabel: String, val days: Long) {
    WEEK_7D("7d", "7-Day Pulse", 7L),
    MONTH_30D("30d", "30-Day Pulse", 30L),
    YEAR_365D("365d", "Year Wrapped", 365L);

    companion object {
        fun fromId(raw: String?): RecapWindow =
            entries.firstOrNull { it.id == raw } ?: MONTH_30D
    }
}

@Serializable
data class PlayEventSample(
    val title: String,
    val artist: String,
    val timestampMs: Long,
    val durationMs: Long,
    val isLossless: Boolean = false,
)

@Serializable
data class RecapRankItem(
    val name: String,
    val subtitle: String = "",
    val spins: Int,
    val minutes: Int,
)

@Serializable
data class PulseRecapSnapshot(
    val windowId: String,
    val totalSpins: Int,
    val totalMinutes: Int,
    val hourlyBuckets: List<Int>,
    val peakHour: Int,
    val peakHourLabel: String,
    val losslessCount: Int,
    val lossyCount: Int,
    val losslessPercent: Int,
    val currentStreakDays: Int,
    val longestStreakDays: Int,
    val topArtists: List<RecapRankItem>,
    val topBops: List<RecapRankItem>,
)

/**
 * Pure 100% offline Pulse Recap & 24-hour listening heatmap calculator.
 */
object PulseRecapAnalytics {

    fun formatPeakHourLabel(hour: Int): String {
        val h = ((hour % 24) + 24) % 24
        val display = when (h) {
            0 -> "12 AM"
            in 1..11 -> "$h AM"
            12 -> "12 PM"
            else -> "${h - 12} PM"
        }
        val vibe = when (h) {
            in 0..4 -> "Late-Night Ghost"
            in 5..10 -> "Morning Rise"
            in 11..16 -> "Daylight Drift"
            in 17..20 -> "Golden Hour"
            else -> "Night Owl"
        }
        return "$display $vibe"
    }

    fun computePulseRecap(
        events: List<PlayEventSample>,
        window: RecapWindow,
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): PulseRecapSnapshot {
        val cutoffMs = nowMs - (window.days * 24L * 60L * 60L * 1000L)
        val filtered = events.filter { it.timestampMs in cutoffMs..nowMs }
        val hours = IntArray(24)
        var losslessCount = 0
        var lossyCount = 0
        var totalMs = 0L

        val artistMap = LinkedHashMap<String, Pair<Int, Long>>()
        val bopMap = LinkedHashMap<String, Triple<String, Int, Long>>()
        val activeDays = sortedSetOf<LocalDate>()

        filtered.forEach { ev ->
            val zdt = Instant.ofEpochMilli(ev.timestampMs).atZone(zoneId)
            hours[zdt.hour]++
            activeDays.add(zdt.toLocalDate())
            if (ev.isLossless) losslessCount++ else lossyCount++
            val safeDur = ev.durationMs.coerceAtLeast(0L)
            totalMs += safeDur

            val artKey = ev.artist.trim().ifBlank { "Unknown Artist" }
            val prevA = artistMap[artKey] ?: (0 to 0L)
            artistMap[artKey] = (prevA.first + 1) to (prevA.second + safeDur)

            val bopKey = "${ev.title.trim().lowercase()}|${artKey.lowercase()}"
            val prevB = bopMap[bopKey] ?: Triple(artKey, 0, 0L)
            bopMap[bopKey] = Triple(prevB.first, prevB.second + 1, prevB.third + safeDur)
        }

        val peakHour = hours.indices.maxByOrNull { hours[it] } ?: 0
        val totalSpins = filtered.size
        val losslessPct = if (totalSpins == 0) 0 else ((losslessCount * 100.0) / totalSpins).toInt().coerceIn(0, 100)

        val (currentStreak, longestStreak) = computeStreaks(activeDays, Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDate())

        val topArtists = artistMap.entries
            .sortedByDescending { it.value.first }
            .take(5)
            .map { (name, pair) -> RecapRankItem(name = name, spins = pair.first, minutes = (pair.second / 60_000L).toInt()) }

        val topBops = bopMap.entries
            .sortedByDescending { it.value.second }
            .take(5)
            .mapNotNull { (key, triple) ->
                val rawTitle = filtered.firstOrNull { "${it.title.trim().lowercase()}|${it.artist.trim().lowercase()}" == key }?.title ?: return@mapNotNull null
                RecapRankItem(name = rawTitle, subtitle = triple.first, spins = triple.second, minutes = (triple.third / 60_000L).toInt())
            }

        return PulseRecapSnapshot(
            windowId = window.id,
            totalSpins = totalSpins,
            totalMinutes = (totalMs / 60_000L).toInt(),
            hourlyBuckets = hours.toList(),
            peakHour = peakHour,
            peakHourLabel = formatPeakHourLabel(peakHour),
            losslessCount = losslessCount,
            lossyCount = lossyCount,
            losslessPercent = losslessPct,
            currentStreakDays = currentStreak,
            longestStreakDays = longestStreak,
            topArtists = topArtists,
            topBops = topBops,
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
}
