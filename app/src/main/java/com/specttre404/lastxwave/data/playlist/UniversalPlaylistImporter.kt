package com.specttre404.lastxwave.data.playlist

import com.specttre404.lastxwave.data.generate.GeneratedTrack
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

data class ImportedTrackCandidate(
    val title: String,
    val artist: String,
    val album: String? = null,
    val durationMs: Long? = null,
    val artworkUrl: String? = null,
) {
    fun toGeneratedTrack(): GeneratedTrack = GeneratedTrack(
        name = title,
        artist = artist,
        artworkUrl = artworkUrl,
        url = "",
        album = album,
    )
}

enum class UniversalPlaylistSource(val id: String, val displayName: String) {
    SPOTIFY("spotify", "Spotify"),
    APPLE_MUSIC("apple_music", "Apple Music"),
    YOUTUBE_MUSIC("youtube_music", "YouTube Music"),
    DEEZER("deezer", "Deezer"),
    LOCAL_FILE("local_file", "Local File (.m3u8 / .xspf / .csv)"),
    UNKNOWN("unknown", "Unknown Source");

    companion object {
        fun detect(urlOrText: String): UniversalPlaylistSource {
            val str = urlOrText.lowercase().trim()
            return when {
                str.contains("spotify.com") -> SPOTIFY
                str.contains("apple.com") || str.contains("music.apple.com") -> APPLE_MUSIC
                str.contains("youtube.com") || str.contains("youtu.be") -> YOUTUBE_MUSIC
                str.contains("deezer.com") || str.contains("deezer.page.link") -> DEEZER
                str.endsWith(".m3u") || str.endsWith(".m3u8") || str.endsWith(".xspf") || str.endsWith(".csv") -> LOCAL_FILE
                else -> UNKNOWN
            }
        }
    }
}

@Singleton
class UniversalPlaylistImporter @Inject constructor(
    private val okHttpClient: dagger.Lazy<OkHttpClient>,
) {
    fun parseM3u8(content: String): List<ImportedTrackCandidate> {
        val tracks = mutableListOf<ImportedTrackCandidate>()
        var currentTitle = ""
        var currentArtist = ""
        var currentDurationMs: Long? = null

        val lines = content.lines()
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.startsWith("#EXTINF:", ignoreCase = true)) {
                val header = trimmed.removePrefix("#EXTINF:").removePrefix("#extinf:")
                val secondsStr = header.substringBefore(',').trim()
                val sec = secondsStr.toLongOrNull()
                if (sec != null && sec > 0) currentDurationMs = sec * 1000L

                val meta = header.substringAfter(',', "").trim()
                if (meta.contains(" - ")) {
                    currentArtist = meta.substringBefore(" - ").trim()
                    currentTitle = meta.substringAfter(" - ").trim()
                } else if (meta.isNotBlank()) {
                    currentTitle = meta
                    currentArtist = "Unknown Artist"
                }
            } else if (!trimmed.startsWith("#") && trimmed.isNotBlank()) {
                val titleToUse = currentTitle.ifBlank {
                    trimmed.substringAfterLast('/').substringAfterLast('\\').substringBeforeLast('.')
                }
                val artistToUse = currentArtist.ifBlank { "Unknown Artist" }

                if (titleToUse.isNotBlank()) {
                    tracks.add(
                        ImportedTrackCandidate(
                            title = titleToUse,
                            artist = artistToUse,
                            durationMs = currentDurationMs,
                        ),
                    )
                }
                currentTitle = ""
                currentArtist = ""
                currentDurationMs = null
            }
        }
        return tracks
    }

    fun parseXspf(xml: String): List<ImportedTrackCandidate> {
        val tracks = mutableListOf<ImportedTrackCandidate>()
        val trackRegex = Regex("""<track>(.*?)</track>""", RegexOption.DOT_MATCHES_ALL)
        val titleRegex = Regex("""<title>(.*?)</title>""", RegexOption.DOT_MATCHES_ALL)
        val creatorRegex = Regex("""<creator>(.*?)</creator>""", RegexOption.DOT_MATCHES_ALL)
        val albumRegex = Regex("""<album>(.*?)</album>""", RegexOption.DOT_MATCHES_ALL)
        val durationRegex = Regex("""<duration>(.*?)</duration>""", RegexOption.DOT_MATCHES_ALL)

        trackRegex.findAll(xml).forEach { match ->
            val trackXml = match.groupValues[1]
            val title = titleRegex.find(trackXml)?.groupValues?.get(1)?.trim().orEmpty()
            val creator = creatorRegex.find(trackXml)?.groupValues?.get(1)?.trim().orEmpty()
            val album = albumRegex.find(trackXml)?.groupValues?.get(1)?.trim()
            val durationMs = durationRegex.find(trackXml)?.groupValues?.get(1)?.trim()?.toLongOrNull()

            if (title.isNotBlank()) {
                tracks.add(
                    ImportedTrackCandidate(
                        title = title,
                        artist = creator.ifBlank { "Unknown Artist" },
                        album = album,
                        durationMs = durationMs,
                    ),
                )
            }
        }
        return tracks
    }

    fun parseCsv(csv: String): List<ImportedTrackCandidate> {
        val tracks = mutableListOf<ImportedTrackCandidate>()
        val lines = csv.lines()
        if (lines.isEmpty()) return emptyList()

        val header = lines.first().split(',').map { it.trim().trim('"').lowercase() }
        val titleCol = header.indexOfFirst { it.contains("track") || it.contains("title") || it.contains("name") }
        val artistCol = header.indexOfFirst { it.contains("artist") || it.contains("creator") }
        val albumCol = header.indexOfFirst { it.contains("album") }

        if (titleCol == -1) return emptyList()

        for (i in 1 until lines.size) {
            val rowStr = lines[i].trim()
            if (rowStr.isBlank()) continue
            val tokens = parseCsvLine(rowStr)
            val title = tokens.getOrNull(titleCol)?.trim().orEmpty()
            val artist = if (artistCol != -1) tokens.getOrNull(artistCol)?.trim().orEmpty() else "Unknown Artist"
            val album = if (albumCol != -1) tokens.getOrNull(albumCol)?.trim() else null

            if (title.isNotBlank()) {
                tracks.add(
                    ImportedTrackCandidate(
                        title = title,
                        artist = artist.ifBlank { "Unknown Artist" },
                        album = album,
                    ),
                )
            }
        }
        return tracks
    }

    private fun parseCsvLine(line: String): List<String> {
        val tokens = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when (ch) {
                '"' -> inQuotes = !inQuotes
                ',' -> {
                    if (inQuotes) sb.append(ch)
                    else {
                        tokens.add(sb.toString())
                        sb.clear()
                    }
                }
                else -> sb.append(ch)
            }
        }
        tokens.add(sb.toString())
        return tokens
    }

    fun fetchDeezerPlaylist(playlistUrl: String): List<ImportedTrackCandidate> {
        val id = playlistUrl.substringAfter("playlist/").substringBefore("?").substringBefore("/")
        if (id.isBlank() || !id.all { it.isDigit() }) return emptyList()

        return try {
            val req = Request.Builder()
                .url("https://api.deezer.com/playlist/$id")
                .header("User-Agent", "LastXWave/Android")
                .build()
            val body = okHttpClient.get().newCall(req).execute().use { res ->
                if (res.isSuccessful) res.body?.string().orEmpty() else null
            } ?: return emptyList()

            val json = JSONObject(body)
            val tracksArray = json.optJSONObject("tracks")?.optJSONArray("data") ?: return emptyList()

            val list = mutableListOf<ImportedTrackCandidate>()
            for (i in 0 until tracksArray.length()) {
                val item = tracksArray.getJSONObject(i)
                val title = item.optString("title", "").trim()
                val artist = item.optJSONObject("artist")?.optString("name", "")?.trim().orEmpty()
                val album = item.optJSONObject("album")?.optString("title", "")?.trim()
                val durationSec = item.optLong("duration", 0L)
                val artwork = item.optJSONObject("album")?.optString("cover_medium", "")

                if (title.isNotBlank()) {
                    list.add(
                        ImportedTrackCandidate(
                            title = title,
                            artist = artist.ifBlank { "Unknown Artist" },
                            album = album,
                            durationMs = if (durationSec > 0) durationSec * 1000L else null,
                            artworkUrl = artwork,
                        ),
                    )
                }
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }
}
