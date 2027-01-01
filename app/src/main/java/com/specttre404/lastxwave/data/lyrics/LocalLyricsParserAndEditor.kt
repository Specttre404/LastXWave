package com.specttre404.lastxwave.data.lyrics

import android.content.Context
import android.net.Uri
import java.io.File
import java.util.Locale

data class ParsedLyricLine(
    val timestampMs: Long,
    val text: String,
    val endMs: Long? = null,
)

/**
 * Pure-Kotlin offline `.lrc` & `.ttml` parser, `.lrc` serializer, and
 * app-local `noBackupFilesDir/custom_lyrics` persistence manager.
 */
object LocalLyricsParserAndEditor {

    private val LRC_TAG_REGEX = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val TTML_P_REGEX = Regex(
        """<p\b[^>]*\bbegin\s*=\s*"([^"]+)"(?:[^>]*\bend\s*=\s*"([^"]+)")?[^>]*>(.*?)</p>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )
    private val XML_TAG_REGEX = Regex("""<[^>]+>""")

    fun parseLrc(content: String): List<ParsedLyricLine> {
        if (content.isBlank()) return emptyList()
        val globalOffset = LyricsEnhancements.extractLrcOffsetMs(content)
        val parsed = ArrayList<ParsedLyricLine>()
        content.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty()) return@forEach
            val matches = LRC_TAG_REGEX.findAll(line).toList()
            if (matches.isEmpty()) return@forEach
            val cleaned = LyricsEnhancements.stripWordKaraokeTags(line.replace(LRC_TAG_REGEX, ""))
            val displayText = if (cleaned.isEmpty()) "♪" else cleaned
            matches.forEach { m ->
                val min = m.groupValues[1].toLongOrNull() ?: return@forEach
                val sec = m.groupValues[2].toLongOrNull() ?: return@forEach
                val fracRaw = m.groupValues[3]
                val ms = when (fracRaw.length) {
                    0 -> 0L
                    1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                    else -> fracRaw.take(3).toLongOrNull() ?: 0L
                }
                val ts = (min * 60_000L + sec * 1_000L + ms + globalOffset).coerceAtLeast(0L)
                // Preserve intentional empty instrumental break markers only if text exists or timestamp > 0
                if (cleaned.isNotEmpty() || parsed.isNotEmpty()) {
                    parsed.add(ParsedLyricLine(timestampMs = ts, text = displayText))
                }
            }
        }
        return parsed.sortedBy { it.timestampMs }
    }

    fun parseTtml(xmlContent: String): List<ParsedLyricLine> {
        if (xmlContent.isBlank()) return emptyList()
        val parsed = ArrayList<ParsedLyricLine>()
        TTML_P_REGEX.findAll(xmlContent).forEach { m ->
            val beginMs = parseTtmlTimestamp(m.groupValues[1]) ?: return@forEach
            val endMs = m.groupValues[2].takeIf { it.isNotBlank() }?.let(::parseTtmlTimestamp)
            val cleaned = m.groupValues[3]
                .replace(Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE), " ")
                .replace(XML_TAG_REGEX, "")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace(Regex("""\s+"""), " ")
                .trim()
            if (cleaned.isNotEmpty()) {
                parsed.add(ParsedLyricLine(timestampMs = beginMs, text = cleaned, endMs = endMs))
            }
        }
        return parsed.sortedBy { it.timestampMs }
    }

    fun parseAny(content: String, hintFileName: String? = null): List<ParsedLyricLine> {
        val isTtml = hintFileName?.endsWith(".ttml", ignoreCase = true) == true ||
            hintFileName?.endsWith(".xml", ignoreCase = true) == true ||
            content.contains("<tt", ignoreCase = true) ||
            content.contains("<p ", ignoreCase = true) && content.contains("begin=", ignoreCase = true)
        return if (isTtml) parseTtml(content) else parseLrc(content)
    }

    fun serializeToLrc(lines: List<ParsedLyricLine>): String {
        val sorted = lines.sortedBy { it.timestampMs }
        return buildString {
            sorted.forEach { line ->
                val safeMs = line.timestampMs.coerceAtLeast(0L)
                val minutes = safeMs / 60_000L
                val seconds = (safeMs % 60_000L) / 1_000L
                val millis = safeMs % 1_000L
                append(String.format(Locale.US, "[%02d:%02d.%03d]%s\n", minutes, seconds, millis, line.text.trim()))
            }
        }.trimEnd()
    }

    private fun parseTtmlTimestamp(raw: String): Long? {
        val trimmed = raw.trim()
        if (trimmed.endsWith("ms", ignoreCase = true)) {
            return trimmed.dropLast(2).toDoubleOrNull()?.toLong()
        }
        if (trimmed.endsWith("s", ignoreCase = true)) {
            return trimmed.dropLast(1).toDoubleOrNull()?.let { (it * 1_000.0).toLong() }
        }
        val parts = trimmed.split(":")
        return when (parts.size) {
            3 -> {
                val h = parts[0].toLongOrNull() ?: return null
                val m = parts[1].toLongOrNull() ?: return null
                val s = parts[2].toDoubleOrNull() ?: return null
                ((h * 3600.0 + m * 60.0 + s) * 1000.0).toLong()
            }
            2 -> {
                val m = parts[0].toLongOrNull() ?: return null
                val s = parts[1].toDoubleOrNull() ?: return null
                ((m * 60.0 + s) * 1000.0).toLong()
            }
            1 -> parts[0].toDoubleOrNull()?.let { (it * 1000.0).toLong() }
            else -> null
        }
    }

    private fun customLyricsFile(context: Context, trackId: String): File {
        val dir = File(context.noBackupFilesDir, "custom_lyrics")
        if (!dir.exists()) dir.mkdirs()
        val safeName = trackId.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "track" }
        return File(dir, "$safeName.lrc")
    }

    fun saveCustomLyrics(context: Context, trackId: String, lines: List<ParsedLyricLine>): File {
        val file = customLyricsFile(context, trackId)
        file.writeText(serializeToLrc(lines), Charsets.UTF_8)
        return file
    }

    fun loadCustomLyrics(context: Context, trackId: String): List<ParsedLyricLine> {
        val file = customLyricsFile(context, trackId)
        if (!file.exists()) return emptyList()
        return runCatching { parseLrc(file.readText(Charsets.UTF_8)) }.getOrDefault(emptyList())
    }

    fun importFromUri(context: Context, uri: Uri, trackId: String): List<ParsedLyricLine> {
        val raw = runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.bufferedReader(Charsets.UTF_8).readText() }
        }.getOrNull().orEmpty()
        val parsed = parseAny(raw, uri.lastPathSegment)
        if (parsed.isNotEmpty()) {
            saveCustomLyrics(context, trackId, parsed)
        }
        return parsed
    }
}
