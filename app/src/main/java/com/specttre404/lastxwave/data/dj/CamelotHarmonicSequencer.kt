package com.specttre404.lastxwave.data.dj

import androidx.compose.runtime.Immutable
import kotlin.math.abs

@Immutable
data class DjTrackMeta(
    val id: String,
    val title: String,
    val artist: String,
    val bpm: Float,
    val camelotKey: String,
    val filePath: String? = null,
    val durationSec: Int = 0,
)

object CamelotHarmonicSequencer {

    /** Parses Camelot keys like "8A", "1B", "12A" into step integer (1..12) and mode ("A" or "B"). */
    fun parseCamelot(keyStr: String): Pair<Int, String>? {
        val clean = keyStr.trim().uppercase()
        val numStr = clean.filter { it.isDigit() }
        val mode = clean.filter { it.isLetter() }
        val num = numStr.toIntOrNull() ?: return null
        if (num !in 1..12) return null
        val validMode = if (mode == "B") "B" else "A"
        return num to validMode
    }

    /** Camelot Wheel Distance:
     *  0: Same key (8A -> 8A)
     *  1: Relative Major/Minor (8A <-> 8B) OR +/- 1 step on 12-hour wheel (12A <-> 1A, 8A <-> 7A/9A)
     *  2: +/- 2 energy boost (8A -> 10A)
     *  3+: Clashing keys
     */
    fun harmonicDistance(keyA: String, keyB: String): Int {
        val p1 = parseCamelot(keyA) ?: return 5
        val p2 = parseCamelot(keyB) ?: return 5

        val (step1, mode1) = p1
        val (step2, mode2) = p2

        if (step1 == step2 && mode1 == mode2) return 0

        // Relative Major <-> Minor (e.g. 8A <-> 8B)
        if (step1 == step2 && mode1 != mode2) return 1

        // Wheel step difference on 12-hour clock
        val rawDiff = abs(step1 - step2)
        val wheelDiff = minOf(rawDiff, 12 - rawDiff)

        return if (mode1 == mode2) wheelDiff else wheelDiff + 1
    }

    /** 1-Tap Harmonic + BPM Ramp Sequencer (Greedy nearest-neighbor path). */
    fun sequenceHarmonically(tracks: List<DjTrackMeta>): List<DjTrackMeta> {
        if (tracks.size <= 2) return tracks

        // Start from lowest BPM opener
        val unvisited = tracks.toMutableList()
        val result = mutableListOf<DjTrackMeta>()

        val opener = unvisited.minByOrNull { it.bpm.takeIf { b -> b > 0f } ?: 120f } ?: unvisited.first()
        result.add(opener)
        unvisited.remove(opener)

        var current = opener
        while (unvisited.isNotEmpty()) {
            val next = unvisited.minByOrNull { candidate ->
                val distKey = harmonicDistance(current.camelotKey, candidate.camelotKey)
                val effectiveCandidateBpm = if (current.bpm > 0f && candidate.bpm > 0f && abs(current.bpm * 2f - candidate.bpm) < 6f) {
                    candidate.bpm / 2f
                } else if (current.bpm > 0f && candidate.bpm > 0f && abs(current.bpm / 2f - candidate.bpm) < 6f) {
                    candidate.bpm * 2f
                } else {
                    candidate.bpm
                }

                val bpmDiff = if (current.bpm > 0f && effectiveCandidateBpm > 0f) {
                    abs(current.bpm - effectiveCandidateBpm)
                } else 0f

                distKey * 18.0f + bpmDiff * 0.8f
            } ?: unvisited.first()

            result.add(next)
            unvisited.remove(next)
            current = next
        }

        return result
    }

    /** Generates valid AlphaTheta / Pioneer Rekordbox DJ_PLAYLISTS v1.0.0 XML. */
    fun buildRekordboxXml(playlistName: String, tracks: List<DjTrackMeta>): String {
        val escapeXml = { s: String ->
            s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;")
        }

        val sb = StringBuilder()
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        sb.append("<DJ_PLAYLISTS Version=\"1.0.0\">\n")
        sb.append("  <PRODUCT Name=\"LastXWave\" Version=\"2.2.0\" Company=\"Specttre404\"/>\n")
        sb.append("  <COLLECTION Entries=\"${tracks.size}\">\n")

        tracks.forEachIndexed { idx, t ->
            val trackId = idx + 1
            val loc = t.filePath?.takeIf { it.isNotBlank() } ?: "file://localhost/Music/${t.artist} - ${t.title}.flac"
            val fileUrl = if (loc.startsWith("file://")) loc else "file://localhost/$loc"

            sb.append("    <TRACK TrackID=\"$trackId\" Name=\"${escapeXml(t.title)}\" Artist=\"${escapeXml(t.artist)}\" ")
            sb.append("AverageBpm=\"${"%.2f".format(t.bpm.coerceAtLeast(0f))}\" ")
            sb.append("Tonality=\"${escapeXml(t.camelotKey)}\" TotalTime=\"${t.durationSec.coerceAtLeast(0)}\" ")
            sb.append("Location=\"${escapeXml(fileUrl)}\"/>\n")
        }

        sb.append("  </COLLECTION>\n")
        sb.append("  <PLAYLISTS>\n")
        sb.append("    <NODE Type=\"0\" Name=\"ROOT\">\n")
        sb.append("      <NODE Name=\"${escapeXml(playlistName)}\" Type=\"1\" KeyType=\"0\" Entries=\"${tracks.size}\">\n")

        tracks.forEachIndexed { idx, _ ->
            sb.append("        <TRACK Key=\"${idx + 1}\"/>\n")
        }

        sb.append("      </NODE>\n")
        sb.append("    </NODE>\n")
        sb.append("  </PLAYLISTS>\n")
        sb.append("</DJ_PLAYLISTS>")

        return sb.toString()
    }
}
