package com.specttre404.lastxwave.data.playlist

import androidx.compose.runtime.Immutable
import com.specttre404.lastxwave.data.filter.AiMusicShield
import com.specttre404.lastxwave.data.filter.AiShieldVerdict
import javax.inject.Inject
import javax.inject.Singleton

@Immutable
data class FlaggedAiTrack(
    val candidate: ImportedTrackCandidate,
    val verdict: AiShieldVerdict,
)

@Immutable
data class PlaylistAiScanReport(
    val playlistTitle: String,
    val sourceLabel: String,
    val totalTracks: Int,
    val humanTracks: List<ImportedTrackCandidate>,
    val flaggedAiTracks: List<FlaggedAiTrack>,
    val humanPercentage: Float,
)

@Singleton
class PlaylistAiScanner @Inject constructor(
    private val aiMusicShield: AiMusicShield,
) {
    fun scan(
        title: String,
        sourceLabel: String,
        candidates: List<ImportedTrackCandidate>,
    ): PlaylistAiScanReport {
        if (candidates.isEmpty()) {
            return PlaylistAiScanReport(
                playlistTitle = title,
                sourceLabel = sourceLabel,
                totalTracks = 0,
                humanTracks = emptyList(),
                flaggedAiTracks = emptyList(),
                humanPercentage = 100f,
            )
        }

        val human = mutableListOf<ImportedTrackCandidate>()
        val flagged = mutableListOf<FlaggedAiTrack>()

        for (item in candidates) {
            val verdict = aiMusicShield.evaluateTrack(
                title = item.title,
                artist = item.artist,
                album = item.album,
                durationMs = item.durationMs,
            )
            if (verdict.isFlagged) {
                flagged.add(FlaggedAiTrack(item, verdict))
            } else {
                human.add(item)
            }
        }

        val pct = (human.size.toFloat() / candidates.size.toFloat() * 100f).coerceIn(0f, 100f)

        return PlaylistAiScanReport(
            playlistTitle = title,
            sourceLabel = sourceLabel,
            totalTracks = candidates.size,
            humanTracks = human,
            flaggedAiTracks = flagged,
            humanPercentage = pct,
        )
    }
}
