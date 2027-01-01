package com.specttre404.lastxwave.data.generate

import com.specttre404.lastxwave.data.local.db.RecommendationExclusionDao
import com.specttre404.lastxwave.data.local.db.SongPlayStatsDao
import com.specttre404.lastxwave.data.local.db.SongPlayStatsEntity
import com.specttre404.lastxwave.data.music.InnerTubeMusicApi
import com.specttre404.lastxwave.data.music.YouTubeMusicTrack
import com.specttre404.lastxwave.data.playlist.PlaylistRepository
import com.specttre404.lastxwave.util.runCatchingCancellable
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

private const val MAX_SUGGESTIONS = 50
private const val TIME_OF_DAY_BONUS = 1.3f
private val MORNING = 6..11
private val AFTERNOON = 12..17
private val EVENING = 18..21

/**
 * Local-listening-behavior alternative to [RecommendationEngine] — a port of
 * Nocturne's ForYouSuggestionEngine. Scores tracks purely on real playback
 * signal recorded by SongPlayStatsRepository (accumulated listened time,
 * skip count, recency, time-of-day) — no Last.fm account required — then
 * seeds YouTube Music's own "related songs" (watch-next) endpoint from the
 * top-scored local tracks via the existing InnerTubeMusicApi.fetchRelatedSongs.
 */
@Singleton
class LocalTasteSuggestionEngine @Inject constructor(
    private val songPlayStatsDao: SongPlayStatsDao,
    private val recommendationExclusionDao: RecommendationExclusionDao,
    private val playlistRepository: PlaylistRepository,
    private val innerTube: InnerTubeMusicApi,
) {
    private fun YouTubeMusicTrack.toGeneratedTrack() = GeneratedTrack(
        name = title,
        artist = artist,
        artworkUrl = artworkUrl,
        url = "https://music.youtube.com/watch?v=$videoId",
        album = album,
    )

    private fun currentTimeOfDay(): String = when (LocalTime.now().hour) {
        in MORNING -> "morning"
        in AFTERNOON -> "afternoon"
        in EVENING -> "evening"
        else -> "night"
    }

    fun scoreCandidate(
        totalPlayTimeMs: Long,
        playCount: Int,
        skipCount: Int,
        isLiked: Boolean,
        isRecentlyPlayed24h: Boolean,
        lastPlayedAtMs: Long = 0L,
    ): Float {
        if (skipCount >= 3 && playCount <= 1) return 0f

        val hoursSinceLastPlayed = if (lastPlayedAtMs > 0L) {
            (System.currentTimeMillis() - lastPlayedAtMs).toFloat() / 3_600_000f
        } else 100f

        val recencyDecay = kotlin.math.exp(-hoursSinceLastPlayed / 168f)

        var score = (totalPlayTimeMs.toFloat() / 1000f) * 0.1f + (playCount * 2.5f)
        score *= (0.5f + 0.5f * recencyDecay)
        if (isLiked) score += 15.0f
        if (skipCount > 0) {
            val skipRatio = skipCount.toFloat() / (playCount + skipCount).toFloat()
            score *= (1.0f - 0.7f * skipRatio).coerceAtLeast(0.1f)
        }
        if (isRecentlyPlayed24h) {
            score *= 0.35f
        }
        return score.coerceAtLeast(0f)
    }

    fun diversifyByArtist(tracks: List<GeneratedTrack>, maxPerArtist: Int = 2): List<GeneratedTrack> {
        if (tracks.isEmpty()) return emptyList()
        val artistCounts = mutableMapOf<String, Int>()
        val filtered = mutableListOf<GeneratedTrack>()

        for (track in tracks) {
            val cleanArtist = track.artist.trim().lowercase()
            val count = artistCounts.getOrDefault(cleanArtist, 0)
            if (count < maxPerArtist) {
                artistCounts[cleanArtist] = count + 1
                filtered.add(track)
            }
        }

        val result = mutableListOf<GeneratedTrack>()
        var lastArtist = ""
        val remaining = filtered.toMutableList()

        while (remaining.isNotEmpty()) {
            val nextIdx = remaining.indexOfFirst { it.artist.trim().lowercase() != lastArtist }
            val chosenIdx = if (nextIdx >= 0) nextIdx else 0
            val chosen = remaining.removeAt(chosenIdx)
            result.add(chosen)
            lastArtist = chosen.artist.trim().lowercase()
        }
        return result
    }

    private fun scoreStats(
        stats: SongPlayStatsEntity,
        likedKeys: Set<String>,
        recentKeys: Set<String>,
        timeOfDay: String,
    ): Float {
        val isLiked = stats.trackKey in likedKeys
        val isRecent = stats.trackKey in recentKeys

        var score = scoreCandidate(
            totalPlayTimeMs = stats.totalPlayTimeMs,
            playCount = stats.playCount,
            skipCount = stats.skipCount,
            isLiked = isLiked,
            isRecentlyPlayed24h = isRecent,
            lastPlayedAtMs = stats.lastPlayedAtMillis,
        )

        val hourBonus = when (timeOfDay) {
            "morning" -> if (isRecent) TIME_OF_DAY_BONUS else 1.0f
            "night" -> if (isLiked) TIME_OF_DAY_BONUS else 1.0f
            else -> 1.0f
        }
        score *= hourBonus
        return score.coerceAtLeast(0f)
    }

    suspend fun run(total: Int = MAX_SUGGESTIONS): List<GeneratedTrack> {
        val blacklist = recommendationExclusionDao.getAll().map { it.trackKey }.toSet()
        val timeOfDay = currentTimeOfDay()

        val recentStats = songPlayStatsDao.mostPlayedSince(
            sinceMillis = System.currentTimeMillis() - 30L * 86_400_000L,
            limit = 100,
        )
        if (recentStats.isEmpty()) return emptyList()

        val likedSongs = runCatchingCancellable { playlistRepository.getLikedSongs()?.tracks.orEmpty() }
            .getOrDefault(emptyList())
        val likedKeys = likedSongs.map { it.key }.toSet()
        val recentKeys = songPlayStatsDao.recentlyPlayed(20).map { it.trackKey }.toSet()

        val scored = recentStats
            .filter { it.trackKey !in blacklist }
            .sortedByDescending { scoreStats(it, likedKeys, recentKeys, timeOfDay) }

        val seedVideoIds = scored.take(5).mapNotNull { it.videoId?.takeIf(String::isNotBlank) }

        val suggestions = mutableListOf<GeneratedTrack>()
        val seenKeys = mutableSetOf<String>()

        for (seedVideoId in seedVideoIds) {
            if (suggestions.size >= total) break
            val related = runCatchingCancellable {
                innerTube.fetchRelatedSongs(seedVideoId, limit = 30, prefetchStreams = false)
            }.getOrDefault(emptyList())
            val filtered = related
                .map { it.toGeneratedTrack() }
                .filter { it.key !in blacklist && it.key !in seenKeys }
                .shuffled()
                .take(10)
            suggestions.addAll(filtered)
            seenKeys.addAll(filtered.map { it.key })
        }

        if (suggestions.size < total && likedSongs.isNotEmpty()) {
            val likedSeedVideoId = likedSongs.shuffled().firstNotNullOfOrNull { it.youtubeVideoIdOrNull() }
            if (likedSeedVideoId != null) {
                val related = runCatchingCancellable {
                    innerTube.fetchRelatedSongs(likedSeedVideoId, limit = 30, prefetchStreams = false)
                }.getOrDefault(emptyList())
                val filtered = related
                    .map { it.toGeneratedTrack() }
                    .filter { it.key !in blacklist && it.key !in seenKeys }
                    .shuffled()
                    .take(total - suggestions.size)
                suggestions.addAll(filtered)
            }
        }

        return diversifyByArtist(suggestions, maxPerArtist = 2).take(total)
    }
}
