package com.specttre404.lastxwave.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed class Screen(val route: String) : NavKey {
    @Serializable data object Splash : Screen("splash")
    @Serializable data object Login : Screen("login")
    @Serializable data object MainShell : Screen("main_shell")

    // Bottom-nav swipeable tabs (Home module wires these + the pager together)
    @Serializable data object Home : Screen("home")
    @Serializable data object Create : Screen("create")
    @Serializable data object Playlist : Screen("playlist")

    // Pushed screens, slide-in from the right (matches PAGE_TRANSITIONS in nav.js)
    @Serializable data object Discover : Screen("discover")
    @Serializable data object Genres : Screen("genres")
    @Serializable data object Search : Screen("search")
    @Serializable object Settings : Screen("settings") {
        @Serializable data object Diagnostics : Screen("settings/diagnostics")
    }
    @Serializable data object ScrobblerApps : Screen("scrobbler_apps")
    @Serializable data object Friends : Screen("friends")
    @Serializable data object Downloads : Screen("downloads")
    @Serializable data object HomeSections : Screen("home_sections")
    @Serializable data object ExcludedSongs : Screen("excluded_songs")
    @Serializable data object YouTubeImport : Screen("youtube_import")
    @Serializable data object YouTubeLogin : Screen("youtube_login")
    @Serializable data object ExternalPlaylistImport : Screen("external_playlist_import")
    @Serializable data object NewReleases : Screen("new_releases")

    @Serializable
    data class FeedPlaylistDetailKey(val playlistId: String) : Screen("feed_playlist/$playlistId")

    @Serializable
    data class PlaylistDetailKey(val playlistId: Long) : Screen("playlist_detail/$playlistId")

    @Serializable
    data class ArtistDetailKey(val artistName: String, val browseId: String? = null) :
        Screen("artist_detail/$artistName")

    @Serializable
    data class AlbumDetailKey(val albumTitle: String, val artistName: String = "", val browseId: String? = null) :
        Screen("album_detail/$albumTitle")

    @Serializable
    data class FriendProfileKey(val username: String, val displayName: String? = null, val avatarUrl: String? = null) :
        Screen("friend_profile/$username")

    data object FeedPlaylistDetail : Screen("feed_playlist/{playlistId}") {
        fun createRoute(playlistId: String) = "feed_playlist/${encodeArg(playlistId)}"
    }
    data object PlaylistDetail : Screen("playlist_detail/{playlistId}") {
        fun createRoute(playlistId: Long) = "playlist_detail/$playlistId"
    }
    data object ArtistDetail : Screen("artist_detail/{artistName}?browseId={browseId}") {
        fun createRoute(artistName: String, browseId: String? = null): String {
            val encName = encodeArg(artistName)
            val encBrowseId = if (!browseId.isNullOrBlank()) encodeArg(browseId) else ""
            return "artist_detail/$encName?browseId=$encBrowseId"
        }
    }
    data object AlbumDetail : Screen("album_detail/{albumTitle}?artistName={artistName}&browseId={browseId}") {
        fun createRoute(albumTitle: String, artistName: String = "", browseId: String? = null): String {
            val encTitle = encodeArg(albumTitle)
            val encArtist = encodeArg(artistName)
            val encBrowseId = if (!browseId.isNullOrBlank()) encodeArg(browseId) else ""
            return "album_detail/$encTitle?artistName=$encArtist&browseId=$encBrowseId"
        }
    }
    data object FriendProfile : Screen("friend_profile/{username}?displayName={displayName}&avatarUrl={avatarUrl}") {
        fun createRoute(username: String, displayName: String? = null, avatarUrl: String? = null): String {
            val encName = encodeArg(username)
            val encDisplay = if (!displayName.isNullOrBlank()) encodeArg(displayName) else ""
            val encAvatar = if (!avatarUrl.isNullOrBlank()) encodeArg(avatarUrl) else ""
            return "friend_profile/$encName?displayName=$encDisplay&avatarUrl=$encAvatar"
        }
    }

    companion object {
        fun encodeArg(raw: String): String =
            android.net.Uri.encode(raw)
                ?.replace("/", "%2F")
                ?.replace("?", "%3F")
                ?.replace("&", "%26")
                ?.replace("#", "%23")
                .orEmpty()

        fun fromRouteString(rawRoute: String): Screen? {
            if (rawRoute.isBlank()) return null
            return when {
                rawRoute == "splash" -> Splash
                rawRoute == "login" -> Login
                rawRoute == "main_shell" -> MainShell
                rawRoute == "home" -> Home
                rawRoute == "create" -> Create
                rawRoute == "playlist" -> Playlist
                rawRoute == "discover" -> Discover
                rawRoute == "genres" -> Genres
                rawRoute == "search" -> Search
                rawRoute == "settings" -> Settings
                rawRoute == "settings/diagnostics" -> Settings.Diagnostics
                rawRoute == "scrobbler_apps" -> ScrobblerApps
                rawRoute == "friends" -> Friends
                rawRoute == "downloads" -> Downloads
                rawRoute == "home_sections" -> HomeSections
                rawRoute == "excluded_songs" -> ExcludedSongs
                rawRoute == "youtube_import" -> YouTubeImport
                rawRoute == "youtube_login" -> YouTubeLogin
                rawRoute == "external_playlist_import" -> ExternalPlaylistImport
                rawRoute == "new_releases" -> NewReleases
                rawRoute.startsWith("feed_playlist/") -> {
                    val id = decodeParam(rawRoute.substringAfter("feed_playlist/"))
                    FeedPlaylistDetailKey(id)
                }
                rawRoute.startsWith("playlist_detail/") -> {
                    val id = rawRoute.substringAfter("playlist_detail/").toLongOrNull() ?: 0L
                    PlaylistDetailKey(id)
                }
                rawRoute.startsWith("artist_detail/") -> {
                    val pathAndQuery = rawRoute.substringAfter("artist_detail/")
                    val nameEncoded = pathAndQuery.substringBefore("?")
                    val query = if (pathAndQuery.contains("?")) pathAndQuery.substringAfter("?") else ""
                    val params = parseQueryParams(query)
                    val name = decodeParam(nameEncoded)
                    val browseId = params["browseId"]?.takeIf { it.isNotBlank() }
                    ArtistDetailKey(artistName = name, browseId = browseId)
                }
                rawRoute.startsWith("album_detail/") -> {
                    val pathAndQuery = rawRoute.substringAfter("album_detail/")
                    val titleEncoded = pathAndQuery.substringBefore("?")
                    val query = if (pathAndQuery.contains("?")) pathAndQuery.substringAfter("?") else ""
                    val params = parseQueryParams(query)
                    val title = decodeParam(titleEncoded)
                    val artist = params["artistName"].orEmpty()
                    val browseId = params["browseId"]?.takeIf { it.isNotBlank() }
                    AlbumDetailKey(albumTitle = title, artistName = artist, browseId = browseId)
                }
                rawRoute.startsWith("friend_profile/") -> {
                    val pathAndQuery = rawRoute.substringAfter("friend_profile/")
                    val usernameEncoded = pathAndQuery.substringBefore("?")
                    val query = if (pathAndQuery.contains("?")) pathAndQuery.substringAfter("?") else ""
                    val params = parseQueryParams(query)
                    val username = decodeParam(usernameEncoded)
                    val display = params["displayName"]?.takeIf { it.isNotBlank() }
                    val avatar = params["avatarUrl"]?.takeIf { it.isNotBlank() }
                    FriendProfileKey(username = username, displayName = display, avatarUrl = avatar)
                }
                else -> null
            }
        }

        private fun decodeParam(raw: String): String {
            if (raw.isEmpty()) return ""
            return try {
                java.net.URLDecoder.decode(raw, "UTF-8")
            } catch (_: Exception) {
                raw
            }
        }

        private fun parseQueryParams(queryString: String): Map<String, String> {
            if (queryString.isBlank()) return emptyMap()
            val map = mutableMapOf<String, String>()
            for (pair in queryString.split("&")) {
                val parts = pair.split("=", limit = 2)
                if (parts.size == 2) {
                    map[parts[0].trim()] = decodeParam(parts[1].trim())
                }
            }
            return map
        }
    }
}
