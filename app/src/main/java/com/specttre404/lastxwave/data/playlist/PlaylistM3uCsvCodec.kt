package com.specttre404.lastxwave.data.playlist

import com.specttre404.lastxwave.playback.PlayableTrack

object PlaylistM3uCsvCodec {

    fun exportToM3u8(playlistTitle: String, tracks: List<PlayableTrack>): String {
        val sb = StringBuilder()
        sb.appendLine("#EXTM3U")
        sb.appendLine("#PLAYLIST:$playlistTitle")

        for (track in tracks) {
            sb.appendLine("#EXTINF:-1,${track.artist} - ${track.title}")
            sb.appendLine(track.playbackUrl ?: "")
        }

        return sb.toString()
    }

    fun exportToCsv(tracks: List<PlayableTrack>): String {
        val sb = StringBuilder()
        sb.appendLine("Track Name,Artist Name,Album Name,Video ID")

        for (track in tracks) {
            val title = track.title.replace("\"", "\"\"")
            val artist = track.artist.replace("\"", "\"\"")
            val album = (track.album ?: "").replace("\"", "\"\"")
            val videoId = track.videoId ?: ""
            sb.appendLine("\"$title\",\"$artist\",\"$album\",\"$videoId\"")
        }

        return sb.toString()
    }

    fun importFromCsv(csvContent: String): List<PlayableTrack> {
        val tracks = mutableListOf<PlayableTrack>()
        val lines = csvContent.lines()
        for ((index, line) in lines.withIndex()) {
            if (index == 0 || line.isBlank()) continue
            val parts = line.split(",")
            if (parts.size >= 2) {
                val title = parts[0].trim().removeSurrounding("\"")
                val artist = parts[1].trim().removeSurrounding("\"")
                val album = parts.getOrNull(2)?.trim()?.removeSurrounding("\"")
                val videoId = parts.getOrNull(3)?.trim()?.removeSurrounding("\"")
                if (title.isNotBlank() && artist.isNotBlank()) {
                    tracks.add(PlayableTrack(title = title, artist = artist, album = album, videoId = videoId))
                }
            }
        }
        return tracks
    }
}
