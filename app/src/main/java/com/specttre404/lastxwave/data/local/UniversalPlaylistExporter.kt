package com.specttre404.lastxwave.data.local

data class ExportableTrack(
    val title: String,
    val artist: String,
    val album: String = "",
    val durationSec: Int = 0,
    val sourceUri: String = "",
)

/**
 * Pure deterministic universal playlist exporters: `.m3u8`, `.xspf` (XML 1.0), and RFC 4180 `.csv`.
 */
object UniversalPlaylistExporter {

    fun escapeXml(raw: String): String = buildString(raw.length) {
        for (ch in raw) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> append(ch)
            }
        }
    }

    fun escapeCsvField(raw: String): String {
        val needsQuotes = raw.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuotes) {
            "\"${raw.replace("\"", "\"\"")}\""
        } else {
            raw
        }
    }

    fun exportToM3u8(crateName: String, tracks: List<ExportableTrack>): String = buildString {
        appendLine("#EXTM3U")
        appendLine("#PLAYLIST:${crateName.trim().ifBlank { "LastXWave Crate" }}")
        tracks.forEach { tr ->
            val dur = if (tr.durationSec > 0) tr.durationSec else -1
            appendLine("#EXTINF:$dur,${tr.artist.trim()} - ${tr.title.trim()}")
            appendLine(tr.sourceUri.trim().ifBlank { "${tr.artist.trim()} - ${tr.title.trim()}" })
        }
    }.trimEnd()

    fun exportToXspf(crateName: String, tracks: List<ExportableTrack>): String = buildString {
        appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
        appendLine("""<playlist version="1" xmlns="http://xspf.org/ns/0/">""")
        appendLine("  <title>${escapeXml(crateName.trim().ifBlank { "LastXWave Crate" })}</title>")
        appendLine("  <trackList>")
        tracks.forEach { tr ->
            appendLine("    <track>")
            appendLine("      <title>${escapeXml(tr.title)}</title>")
            appendLine("      <creator>${escapeXml(tr.artist)}</creator>")
            if (tr.album.isNotBlank()) {
                appendLine("      <album>${escapeXml(tr.album)}</album>")
            }
            if (tr.durationSec > 0) {
                appendLine("      <duration>${tr.durationSec * 1000L}</duration>")
            }
            if (tr.sourceUri.isNotBlank()) {
                appendLine("      <location>${escapeXml(tr.sourceUri)}</location>")
            }
            appendLine("    </track>")
        }
        appendLine("  </trackList>")
        append("</playlist>")
    }

    fun exportToCsv(tracks: List<ExportableTrack>): String = buildString {
        appendLine("Title,Artist,Album,DurationSec,SourceUri")
        tracks.forEach { tr ->
            append(escapeCsvField(tr.title))
            append(',')
            append(escapeCsvField(tr.artist))
            append(',')
            append(escapeCsvField(tr.album))
            append(',')
            append(tr.durationSec.coerceAtLeast(0))
            append(',')
            appendLine(escapeCsvField(tr.sourceUri))
        }
    }.trimEnd()
}
