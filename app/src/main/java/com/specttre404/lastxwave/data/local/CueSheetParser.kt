package com.specttre404.lastxwave.data.local

import kotlinx.serialization.Serializable

@Serializable
data class CueTrackEntry(
    val trackNumber: Int,
    val title: String,
    val performer: String,
    val albumTitle: String,
    val audioFileName: String,
    val startMs: Long,
    val endMs: Long,
)

/**
 * Pure CDRWIN / Red Book `.cue` sheet parser for single-file FLAC/WAVE albums.
 * Uses exact 75 frames/second CD-DA math: `ms = (mm * 60 + ss) * 1000L + (ff * 1000L) / 75L`.
 */
object CueSheetParser {

    private val quotedRegex = Regex(""""([^"]*)"""")
    private val trackRegex = Regex("""^TRACK\s+(\d+)\s+AUDIO""", RegexOption.IGNORE_CASE)
    private val index01Regex = Regex("""^INDEX\s+01\s+(\d{1,3}):(\d{2}):(\d{2})""", RegexOption.IGNORE_CASE)

    fun parseRedBookTimestampMs(minutes: Int, seconds: Int, frames: Int): Long {
        val safeMin = minutes.coerceAtLeast(0).toLong()
        val safeSec = seconds.coerceIn(0, 59).toLong()
        val safeFrames = frames.coerceIn(0, 74).toLong()
        return (safeMin * 60L + safeSec) * 1000L + (safeFrames * 1000L) / 75L
    }

    private fun extractValue(line: String, keyword: String): String {
        val rest = line.substring(keyword.length).trim()
        val quoted = quotedRegex.find(rest)?.groupValues?.getOrNull(1)
        return (quoted ?: rest).trim()
    }

    fun parseCueSheet(
        rawCueText: String,
        totalAudioDurationMs: Long = 0L,
    ): List<CueTrackEntry> {
        if (rawCueText.isBlank()) return emptyList()

        var albumPerformer = ""
        var albumTitle = ""
        var activeFileName = ""

        data class MutableCueTrack(
            val trackNumber: Int,
            var title: String = "",
            var performer: String = "",
            val audioFileName: String,
            var startMs: Long = -1L,
        )

        val tracks = mutableListOf<MutableCueTrack>()
        var current: MutableCueTrack? = null

        rawCueText.lines().forEach { rawLine ->
            val line = rawLine.trim().removePrefix("\uFEFF")
            if (line.isEmpty()) return@forEach

            when {
                line.startsWith("FILE ", ignoreCase = true) -> {
                    activeFileName = quotedRegex.find(line)?.groupValues?.getOrNull(1)
                        ?: line.substring(5).trim().substringBefore(' ').trim()
                }
                trackRegex.containsMatchIn(line) -> {
                    val m = trackRegex.find(line) ?: return@forEach
                    val num = m.groupValues[1].toIntOrNull() ?: (tracks.size + 1)
                    val entry = MutableCueTrack(
                        trackNumber = num,
                        performer = albumPerformer,
                        audioFileName = activeFileName,
                    )
                    tracks.add(entry)
                    current = entry
                }
                line.startsWith("TITLE ", ignoreCase = true) -> {
                    val v = extractValue(line, "TITLE")
                    val cur = current
                    if (cur != null) cur.title = v else albumTitle = v
                }
                line.startsWith("PERFORMER ", ignoreCase = true) -> {
                    val v = extractValue(line, "PERFORMER")
                    val cur = current
                    if (cur != null) cur.performer = v else albumPerformer = v
                }
                index01Regex.containsMatchIn(line) -> {
                    val cur = current ?: return@forEach
                    val m = index01Regex.find(line) ?: return@forEach
                    val mm = m.groupValues[1].toIntOrNull() ?: 0
                    val ss = m.groupValues[2].toIntOrNull() ?: 0
                    val ff = m.groupValues[3].toIntOrNull() ?: 0
                    cur.startMs = parseRedBookTimestampMs(mm, ss, ff)
                }
            }
        }

        val valid = tracks.filter { it.startMs >= 0L }
        if (valid.isEmpty()) return emptyList()

        return valid.mapIndexed { idx, tr ->
            val nextTrack = valid.getOrNull(idx + 1)
            val endMs = when {
                nextTrack != null && nextTrack.audioFileName == tr.audioFileName && nextTrack.startMs > tr.startMs ->
                    nextTrack.startMs
                totalAudioDurationMs > tr.startMs -> totalAudioDurationMs
                else -> 0L
            }
            CueTrackEntry(
                trackNumber = tr.trackNumber,
                title = tr.title.ifBlank { "Track ${tr.trackNumber.toString().padStart(2, '0')}" },
                performer = tr.performer.ifBlank { albumPerformer.ifBlank { "Unknown Artist" } },
                albumTitle = albumTitle,
                audioFileName = tr.audioFileName,
                startMs = tr.startMs,
                endMs = endMs,
            )
        }
    }
}
