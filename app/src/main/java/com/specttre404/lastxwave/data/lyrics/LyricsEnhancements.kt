package com.specttre404.lastxwave.data.lyrics

import androidx.compose.ui.text.style.TextDirection
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Pure-Kotlin AETHER lyrics helpers:
 * - Instrumental break detection (>= 5,000 ms silence/gap between lines)
 * - Mixed-script RTL/LTR detection (Arabic, Hebrew, Urdu, Persian, Syriac, Thaana)
 * - LRU-500 JSON persistence for per-track lyric sync offsets (ms)
 */
object LyricsEnhancements {

    const val INSTRUMENTAL_BREAK_MS = 5_000L
    const val MAX_SYNC_OFFSET_ENTRIES = 500
    const val MIN_OFFSET_MS = -10_000L
    const val MAX_OFFSET_MS = 10_000L

    private val json = Json { ignoreUnknownKeys = true }

    fun isInstrumentalBreak(prevLineEndMs: Long, nextLineStartMs: Long): Boolean {
        if (prevLineEndMs < 0L || nextLineStartMs <= prevLineEndMs) return false
        return (nextLineStartMs - prevLineEndMs) >= INSTRUMENTAL_BREAK_MS
    }

    private fun isRtlCodePoint(cp: Int): Boolean {
        val dir = Character.getDirectionality(cp)
        if (dir == Character.DIRECTIONALITY_RIGHT_TO_LEFT ||
            dir == Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC ||
            dir == Character.DIRECTIONALITY_RIGHT_TO_LEFT_EMBEDDING ||
            dir == Character.DIRECTIONALITY_RIGHT_TO_LEFT_OVERRIDE
        ) {
            return true
        }
        return cp in 0x0590..0x08FF || // Hebrew, Arabic, Syriac, Thaana, Arabic Extended
            cp in 0xFB1D..0xFDFF || // Hebrew/Arabic presentation forms A
            cp in 0xFE70..0xFEFF // Arabic presentation forms B
    }

    private fun isLtrLetterCodePoint(cp: Int): Boolean {
        if (!Character.isLetter(cp)) return false
        return !isRtlCodePoint(cp)
    }

    fun detectLineDirection(text: String): TextDirection {
        var hasRtl = false
        var hasLtr = false
        var firstStrongRtl: Boolean? = null

        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            val charCount = Character.charCount(cp)
            when {
                isRtlCodePoint(cp) -> {
                    hasRtl = true
                    if (firstStrongRtl == null) firstStrongRtl = true
                }
                isLtrLetterCodePoint(cp) -> {
                    hasLtr = true
                    if (firstStrongRtl == null) firstStrongRtl = false
                }
            }
            i += charCount
        }

        return when {
            hasRtl && hasLtr -> TextDirection.Content
            hasRtl || firstStrongRtl == true -> TextDirection.Rtl
            else -> TextDirection.Ltr
        }
    }

    fun decodeSyncOffsets(rawJson: String?): LinkedHashMap<String, Long> {
        val result = LinkedHashMap<String, Long>()
        if (rawJson.isNullOrBlank()) return result
        runCatching {
            val decoded = json.decodeFromString<Map<String, Long>>(rawJson)
            decoded.forEach { (k, v) ->
                result[k] = v.coerceIn(MIN_OFFSET_MS, MAX_OFFSET_MS)
            }
        }
        return result
    }

    fun encodeSyncOffsets(map: Map<String, Long>): String {
        val trimmed = LinkedHashMap<String, Long>()
        val entries = map.entries.toList()
        val start = (entries.size - MAX_SYNC_OFFSET_ENTRIES).coerceAtLeast(0)
        for (i in start until entries.size) {
            trimmed[entries[i].key] = entries[i].value.coerceIn(MIN_OFFSET_MS, MAX_OFFSET_MS)
        }
        return json.encodeToString(trimmed)
    }

    fun putSyncOffset(
        existing: Map<String, Long>,
        trackId: String,
        offsetMs: Long,
    ): LinkedHashMap<String, Long> {
        val next = LinkedHashMap<String, Long>(existing)
        val key = trackId.trim()
        if (key.isNotEmpty()) {
            // Re-insert so the most recently adjusted track stays at the LRU tail
            next.remove(key)
            val clamped = offsetMs.coerceIn(MIN_OFFSET_MS, MAX_OFFSET_MS)
            if (clamped != 0L) {
                next[key] = clamped
            }
            while (next.size > MAX_SYNC_OFFSET_ENTRIES) {
                val eldest = next.entries.iterator()
                if (eldest.hasNext()) {
                    eldest.next()
                    eldest.remove()
                }
            }
        }
        return next
    }

    data class DualLanguageLyricLine(
        val timestampMs: Long,
        val primaryText: String,
        val secondaryText: String? = null,
    )

    private val lrcLineRegex = Regex("""^((?:\[\d{1,2}:\d{2}(?:[.:]\d{1,3})?])+)(.*)$""")
    private val singleTsRegex = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val offsetTagRegex = Regex("""^\[offset:\s*([+-]?\d+)\s*]$""", RegexOption.IGNORE_CASE)
    private val wordKaraokeRegex = Regex("""<(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?>([^<]+)""")

    data class WordKaraokeToken(
        val timestampMs: Long,
        val text: String,
    )

    private fun fracToMs(fracRaw: String): Long = when (fracRaw.length) {
        0 -> 0L
        1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
        2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
        else -> fracRaw.take(3).toLongOrNull() ?: 0L
    }

    /** Extracts global `[offset:+/-ms]` tag if present. */
    fun extractLrcOffsetMs(lrcText: String?): Long {
        if (lrcText.isNullOrBlank()) return 0L
        for (line in lrcText.lineSequence()) {
            val m = offsetTagRegex.matchEntire(line.trim()) ?: continue
            return (m.groupValues[1].toLongOrNull() ?: 0L).coerceIn(MIN_OFFSET_MS, MAX_OFFSET_MS)
        }
        return 0L
    }

    /** Parses inline `<mm:ss.xx>word` enhanced-LRC karaoke tokens cleanly. */
    fun parseWordKaraokeTokens(rawText: String, offsetMs: Long = 0L): List<WordKaraokeToken> {
        val matches = wordKaraokeRegex.findAll(rawText).toList()
        if (matches.isEmpty()) return emptyList()
        return matches.mapNotNull { m ->
            val min = m.groupValues[1].toLongOrNull() ?: return@mapNotNull null
            val sec = m.groupValues[2].toLongOrNull() ?: return@mapNotNull null
            val ts = (min * 60_000L + sec * 1_000L + fracToMs(m.groupValues[3]) + offsetMs).coerceAtLeast(0L)
            val txt = m.groupValues[4].trim()
            if (txt.isEmpty()) null else WordKaraokeToken(ts, txt)
        }.sortedBy { it.timestampMs }
    }

    /** Strips inline `<mm:ss.xx>` karaoke timing tags for clean readable display text. */
    fun stripWordKaraokeTags(rawText: String): String =
        rawText.replace(Regex("""<\d{1,2}:\d{2}(?:[.:]\d{1,3})?>"""), "").replace(Regex("""\s+"""), " ").trim()

    /**
     * Parses synced `.lrc` content supporting multi-timestamp lines (`[00:10.00][00:40.00]`),
     * `[offset:+/-ms]` tags, 2/3-digit millisecond precision, and inline karaoke tags.
     * Pairs consecutive lines within [maxDeltaMs] into dual-language cues.
     */
    fun parseDualLanguageLrc(lrcText: String?, maxDeltaMs: Long = 40L): List<DualLanguageLyricLine> {
        if (lrcText.isNullOrBlank()) return emptyList()
        val globalOffset = extractLrcOffsetMs(lrcText)
        val rawEntries = mutableListOf<Pair<Long, String>>()
        lrcText.lines().forEach { line ->
            val match = lrcLineRegex.matchEntire(line.trim()) ?: return@forEach
            val tsBlock = match.groupValues[1]
            val text = stripWordKaraokeTags(match.groupValues[2])
            if (text.isEmpty()) return@forEach
            singleTsRegex.findAll(tsBlock).forEach { tm ->
                val min = tm.groupValues[1].toLongOrNull() ?: return@forEach
                val sec = tm.groupValues[2].toLongOrNull() ?: return@forEach
                val ts = (min * 60_000L + sec * 1_000L + fracToMs(tm.groupValues[3]) + globalOffset).coerceAtLeast(0L)
                rawEntries.add(ts to text)
            }
        }
        if (rawEntries.isEmpty()) return emptyList()
        val sorted = rawEntries.sortedBy { it.first }
        val paired = mutableListOf<DualLanguageLyricLine>()
        var i = 0
        while (i < sorted.size) {
            val (ts, text) = sorted[i]
            val next = sorted.getOrNull(i + 1)
            if (next != null && kotlin.math.abs(next.first - ts) <= maxDeltaMs && next.second != text) {
                paired.add(DualLanguageLyricLine(timestampMs = ts, primaryText = text, secondaryText = next.second))
                i += 2
            } else {
                paired.add(DualLanguageLyricLine(timestampMs = ts, primaryText = text, secondaryText = null))
                i += 1
            }
        }
        return paired
    }

    /** Maps tapped lyric line time back to player position accounting for manual sync offset. */
    fun computeSeekPositionWithOffset(lineTimeMs: Long, manualSyncOffsetMs: Long, durationMs: Long): Long {
        if (durationMs <= 0L) return 0L
        return (lineTimeMs - manualSyncOffsetMs).coerceIn(0L, durationMs)
    }

    /**
     * Deterministic active-line progress in `0f..1f`. Safe on zero/negative durations
     * and out-of-range timestamps so all 6 Lyrics motion modes stay jitter-free.
     */
    fun computeLyricLineProgress(
        positionMs: Long,
        lineStartMs: Long,
        nextLineStartMs: Long,
    ): Float {
        if (nextLineStartMs <= lineStartMs) {
            return if (positionMs >= lineStartMs) 1f else 0f
        }
        val duration = (nextLineStartMs - lineStartMs).coerceAtLeast(1L)
        return ((positionMs - lineStartMs).toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    }

    data class ActiveWordProgress(
        val activeWordIndex: Int,
        val activeWordFraction: Float,
    )

    /**
     * Maps normalized line progress (`0f..1f`) cleanly onto a word list so
     * line-synced `.lrc` files animate identically smoothly to word-synced files.
     */
    fun computeActiveWordProgress(
        words: List<String>,
        lineProgress: Float,
    ): ActiveWordProgress {
        if (words.isEmpty()) return ActiveWordProgress(activeWordIndex = -1, activeWordFraction = 0f)
        val p = lineProgress.coerceIn(0f, 1f)
        if (p >= 1f) return ActiveWordProgress(activeWordIndex = words.lastIndex, activeWordFraction = 1f)
        val scaled = p * words.size.toFloat()
        val idx = scaled.toInt().coerceIn(0, words.lastIndex)
        return ActiveWordProgress(
            activeWordIndex = idx,
            activeWordFraction = (scaled - idx.toFloat()).coerceIn(0f, 1f),
        )
    }
}
