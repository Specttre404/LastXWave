package com.specttre404.lastxwave.navigation

import com.specttre404.lastxwave.util.PrivacyAndAdShield
import java.net.URI
import java.net.URLDecoder

sealed interface DeepLinkTarget {
    data class PlayVideo(val videoId: String) : DeepLinkTarget
    data class OpenPlaylist(val playlistId: String) : DeepLinkTarget
    data class ImportExternalUrl(val url: String) : DeepLinkTarget
    data class OpenLocalAudio(val uri: String) : DeepLinkTarget
    data class ImportPlaylistFile(val uri: String) : DeepLinkTarget
}

/**
 * Pure deterministic URI router for Music/YouTube/Spotify/local audio/playlist intents.
 * Strips tracking query params before routing via [PrivacyAndAdShield.stripTrackingParams].
 */
object DeepLinkRouter {

    private val AUDIO_EXTS = setOf("flac", "mp3", "opus", "m4a", "ogg", "wav")
    private val PLAYLIST_EXTS = setOf("m3u", "m3u8", "xspf")

    fun parseIncomingUri(uriString: String?): DeepLinkTarget? {
        if (uriString.isNullOrBlank()) return null
        val sanitized = PrivacyAndAdShield.stripTrackingParams(uriString.trim())
        val parsed = runCatching { URI(sanitized) }.getOrNull() ?: return null
        val scheme = parsed.scheme?.lowercase().orEmpty()
        val rawPath = parsed.path.orEmpty()
        val ext = rawPath.substringAfterLast('.', "").lowercase()

        if (scheme == "content" || scheme == "file") {
            return when {
                ext in PLAYLIST_EXTS -> DeepLinkTarget.ImportPlaylistFile(sanitized)
                ext in AUDIO_EXTS || scheme == "content" -> DeepLinkTarget.OpenLocalAudio(sanitized)
                else -> null
            }
        }

        if (scheme != "http" && scheme != "https") return null
        val host = parsed.host?.lowercase().orEmpty()
        val queryParams = parseQuery(parsed.rawQuery)

        return when (host) {
            "youtu.be" -> {
                val vid = rawPath.trim('/').substringBefore('/')
                if (vid.isNotBlank()) DeepLinkTarget.PlayVideo(vid) else null
            }
            "music.youtube.com", "youtube.com", "www.youtube.com", "m.youtube.com" -> {
                val listId = queryParams["list"]
                val vid = queryParams["v"]
                when {
                    rawPath.startsWith("/playlist") && !listId.isNullOrBlank() -> DeepLinkTarget.OpenPlaylist(listId)
                    !vid.isNullOrBlank() -> DeepLinkTarget.PlayVideo(vid)
                    !listId.isNullOrBlank() -> DeepLinkTarget.OpenPlaylist(listId)
                    else -> null
                }
            }
            "open.spotify.com", "spotify.link" -> {
                if (rawPath.startsWith("/track") || rawPath.startsWith("/playlist") || rawPath.startsWith("/album") || host == "spotify.link") {
                    DeepLinkTarget.ImportExternalUrl(sanitized)
                } else null
            }
            else -> if (ext in PLAYLIST_EXTS) DeepLinkTarget.ImportPlaylistFile(sanitized) else null
        }
    }

    private fun parseQuery(rawQuery: String?): Map<String, String> {
        if (rawQuery.isNullOrBlank()) return emptyMap()
        val map = LinkedHashMap<String, String>()
        rawQuery.split('&').forEach { part ->
            val idx = part.indexOf('=')
            if (idx > 0) {
                val k = runCatching { URLDecoder.decode(part.substring(0, idx), "UTF-8") }.getOrDefault(part.substring(0, idx))
                val v = runCatching { URLDecoder.decode(part.substring(idx + 1), "UTF-8") }.getOrDefault(part.substring(idx + 1))
                if (k.isNotBlank() && v.isNotBlank()) map[k] = v
            }
        }
        return map
    }
}
