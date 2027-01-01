package com.specttre404.lastxwave.data.lyrics

import com.specttre404.lastxwave.data.lyrics.LyricLine

data class ParsedTtmlResult(
    val lines: List<LyricLine>,
    val isDuet: Boolean = false,
    val hasBackgroundVocals: Boolean = false,
)

object TtmlLyricsParser {

    fun parse(xmlContent: String): ParsedTtmlResult {
        if (xmlContent.isBlank()) return ParsedTtmlResult(emptyList())

        val lines = mutableListOf<LyricLine>()
        var isDuet = false
        var hasBg = false

        // Simple regex-based TTML tag parser for <p begin="..." end="...">text</p>
        val pPattern = Regex("""<p\s+[^>]*begin="([^"]+)"[^>]*>(.*?)</p>""", RegexOption.DOT_MATCHES_ALL)
        val matches = pPattern.findAll(xmlContent)

        for (match in matches) {
            val beginTimeStr = match.groupValues[1]
            val rawText = match.groupValues[2].replace(Regex("""<[^>]+>"""), "").trim()
            val timeMs = parseTimestampToMs(beginTimeStr)

            if (match.value.contains("agent") || match.value.contains("vocal")) {
                isDuet = true
            }
            if (match.value.contains("x-bg") || match.value.contains("background")) {
                hasBg = true
            }

            if (rawText.isNotBlank()) {
                lines.add(LyricLine(timeMs = timeMs, text = rawText))
            }
        }

        return ParsedTtmlResult(
            lines = lines.sortedBy { it.timeMs },
            isDuet = isDuet,
            hasBackgroundVocals = hasBg,
        )
    }

    private fun parseTimestampToMs(timeStr: String): Long {
        val parts = timeStr.replace("s", "").split(":")
        return when (parts.size) {
            3 -> {
                val h = parts[0].toLongOrNull() ?: 0L
                val m = parts[1].toLongOrNull() ?: 0L
                val s = parts[2].toDoubleOrNull() ?: 0.0
                h * 3600000L + m * 60000L + (s * 1000).toLong()
            }
            2 -> {
                val m = parts[0].toLongOrNull() ?: 0L
                val s = parts[1].toDoubleOrNull() ?: 0.0
                m * 60000L + (s * 1000).toLong()
            }
            1 -> {
                val s = parts[0].toDoubleOrNull() ?: 0.0
                (s * 1000).toLong()
            }
            else -> 0L
        }
    }
}
