package com.specttre404.lastxwave.data.repository

import com.specttre404.lastxwave.data.local.db.DownloadedTrackDao
import com.specttre404.lastxwave.data.local.db.SongPlayStatsDao
import com.specttre404.lastxwave.data.local.db.SongPlayStatsEntity
import com.specttre404.lastxwave.data.playlist.PlaylistRepository
import javax.inject.Inject
import javax.inject.Singleton

private fun trackKeyOf(title: String, artist: String) = "${title.trim()}|${artist.trim()}".lowercase()

/**
 * Local listening-behavior tracker & stats provider: real accumulated listened time
 * per track, skip records, and local stats aggregation for the Home / Stats UI when Last.fm
 * is disconnected.
 */
@Singleton
class SongPlayStatsRepository @Inject constructor(
    private val dao: SongPlayStatsDao,
    private val playlistRepository: PlaylistRepository,
    private val downloadedTrackDao: DownloadedTrackDao,
) {
    data class LocalStats(
        val stats: HomeStats,
        val topTracks: List<HomeTrack>,
        val topArtists: List<HomeArtistItem>,
        val topAlbums: List<HomeAlbum>,
    )

    suspend fun loadLocalStats(): LocalStats {
        val playlists = com.specttre404.lastxwave.util.runCatchingCancellable { playlistRepository.getAll() }.getOrDefault(emptyList())
        val liked = com.specttre404.lastxwave.util.runCatchingCancellable { playlistRepository.getLikedSongs()?.tracks.orEmpty() }.getOrDefault(emptyList())
        val downloaded = com.specttre404.lastxwave.util.runCatchingCancellable { downloadedTrackDao.getAllList() }.getOrDefault(emptyList())

        val allTracks = (playlists.flatMap { it.tracks } + liked)
            .filter { it.name.isNotBlank() && it.artist.isNotBlank() }

        val playCounts = allTracks.groupingBy { it.key }.eachCount()
        val totalPlays = playCounts.values.sum().toLong()
        val distinctTracks = playCounts.size.toLong()

        val artistPlays = allTracks.groupingBy { it.artist.trim().lowercase() }.eachCount()
        val artistDisplay = allTracks.groupBy { it.artist.trim().lowercase() }
            .mapValues { (_, tracks) -> tracks.firstOrNull()?.artist?.trim().orEmpty() }
        val distinctArtists = artistPlays.size.toLong()

        val albumKeys = allTracks.mapNotNull { it.album?.trim()?.takeIf(String::isNotBlank)?.lowercase() }
            .toSet().size.toLong()
        val downloadAlbums = downloaded.mapNotNull { it.album.trim().takeIf(String::isNotBlank)?.lowercase() }
            .toSet().size.toLong()
        val distinctAlbums = maxOf(albumKeys, downloadAlbums)

        val scrobbles = totalPlays + downloaded.size.toLong()

        val topTracks = playCounts.entries
            .sortedByDescending { it.value }
            .take(50)
            .mapNotNull { (key, count) ->
                val track = allTracks.firstOrNull { it.key == key } ?: return@mapNotNull null
                HomeTrack(
                    name = track.name,
                    artist = track.artist,
                    artworkUrl = track.artworkUrl,
                    timestampMillis = null,
                    playCount = count,
                )
            }

        val topArtists = artistPlays.entries
            .sortedByDescending { it.value }
            .take(30)
            .map { (key, count) ->
                val display = artistDisplay[key].orEmpty().ifBlank { key }
                val artwork = allTracks.firstOrNull {
                    it.artist.trim().lowercase() == key && !it.artworkUrl.isNullOrBlank()
                }?.artworkUrl
                HomeArtistItem(name = display, playCount = count.toLong(), artworkUrl = artwork)
            }

        data class AlbumSeed(val artist: String, val title: String, val artworkUrl: String?)
        val albumSeeds = allTracks.mapNotNull { t ->
            val album = t.album?.trim()?.takeIf(String::isNotBlank) ?: return@mapNotNull null
            AlbumSeed(t.artist.trim(), album, t.artworkUrl)
        } + downloaded.mapNotNull { d ->
            val album = d.album.trim().takeIf(String::isNotBlank) ?: return@mapNotNull null
            AlbumSeed(d.artist.trim().ifBlank { "Unknown artist" }, album, d.artworkUrl)
        }
        val albumGroups = albumSeeds.groupBy { "${it.artist.lowercase()}|${it.title.lowercase()}" }
        val topAlbums = albumGroups.entries
            .sortedByDescending { it.value.size }
            .take(10)
            .map { (_, seeds) ->
                val first = seeds.first()
                HomeAlbum(
                    name = first.title,
                    artist = first.artist,
                    artworkUrl = seeds.firstOrNull { !it.artworkUrl.isNullOrBlank() }?.artworkUrl,
                    playCount = seeds.size.toLong(),
                )
            }

        return LocalStats(
            stats = HomeStats(
                scrobbles = scrobbles,
                trackCount = distinctTracks,
                artistCount = distinctArtists,
                albumCount = distinctAlbums,
                avatarUrl = null,
            ),
            topTracks = topTracks,
            topArtists = topArtists,
            topAlbums = topAlbums,
        )
    }

    suspend fun load(): LocalStats = loadLocalStats()

    suspend fun recordListenedMs(
        title: String,
        artist: String,
        videoId: String?,
        artworkUrl: String?,
        listenedMs: Long,
        completed: Boolean,
    ) {
        if (title.isBlank() || artist.isBlank() || listenedMs <= 0L) return
        val key = trackKeyOf(title, artist)
        val existing = dao.find(key)
        dao.upsert(
            (existing ?: SongPlayStatsEntity(trackKey = key, title = title, artist = artist)).copy(
                videoId = videoId ?: existing?.videoId,
                artworkUrl = artworkUrl ?: existing?.artworkUrl,
                totalPlayTimeMs = (existing?.totalPlayTimeMs ?: 0L) + listenedMs,
                playCount = (existing?.playCount ?: 0) + if (completed) 1 else 0,
                lastPlayedAtMillis = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun recordSkip(title: String, artist: String, videoId: String?) {
        if (title.isBlank() || artist.isBlank()) return
        val key = trackKeyOf(title, artist)
        val existing = dao.find(key)
        dao.upsert(
            (existing ?: SongPlayStatsEntity(trackKey = key, title = title, artist = artist)).copy(
                videoId = videoId ?: existing?.videoId,
                skipCount = (existing?.skipCount ?: 0) + 1,
                lastPlayedAtMillis = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun mostPlayedSince(days: Int = 30, limit: Int = 100): List<SongPlayStatsEntity> =
        dao.mostPlayedSince(System.currentTimeMillis() - days * 86_400_000L, limit)

    suspend fun recentlyPlayed(limit: Int = 20): List<SongPlayStatsEntity> = dao.recentlyPlayed(limit)

    suspend fun skipCountFor(title: String, artist: String): Int =
        dao.find(trackKeyOf(title, artist))?.skipCount ?: 0

    /** Clears all stored play counts, listened durations, and skip records. */
    suspend fun resetStats() {
        dao.clearAll()
    }
}
