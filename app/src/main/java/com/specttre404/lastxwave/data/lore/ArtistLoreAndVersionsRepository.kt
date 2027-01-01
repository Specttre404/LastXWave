package com.specttre404.lastxwave.data.lore

import androidx.compose.runtime.Immutable
import com.specttre404.lastxwave.data.filter.AiMusicShield
import com.specttre404.lastxwave.data.generate.GeneratedTrack
import com.specttre404.lastxwave.data.metadata.TheAudioDbArtistProvider
import com.specttre404.lastxwave.data.music.InnerTubeMusicApi
import com.specttre404.lastxwave.util.runCatchingCancellable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import javax.inject.Inject
import javax.inject.Singleton

@Immutable
enum class TrackVersionTab(val label: String, val querySuffix: String) {
    OFFICIAL("Official", ""),
    LIVE("Live", "live performance"),
    REMIXES("Remixes", "remix"),
    COVERS("Covers", "cover acoustic"),
    DJ_SETS("DJ Sets", "dj set mix"),
}

@Immutable
data class ArtistLoreSummary(
    val artistName: String,
    val bioSummary: String,
    val origin: String? = null,
    val bannerUrl: String? = null,
    val source: String = "Wikipedia / TheAudioDB",
)

@Singleton
class ArtistLoreAndVersionsRepository @Inject constructor(
    private val okHttpClient: dagger.Lazy<OkHttpClient>,
    private val innerTube: InnerTubeMusicApi,
    private val aiMusicShield: AiMusicShield,
    private val audioDbProvider: TheAudioDbArtistProvider,
) {
    private val jsonParser = Json { ignoreUnknownKeys = true }

    suspend fun fetchArtistLore(artistName: String): ArtistLoreSummary = withContext(Dispatchers.IO) {
        val wikiLore = runCatchingCancellable {
            val encArtist = java.net.URLEncoder.encode(artistName.trim(), "UTF-8")
            val req = Request.Builder()
                .url("https://en.wikipedia.org/api/rest_v1/page/summary/$encArtist")
                .header("User-Agent", "LastXWave/2.2 (https://github.com/Specttre404/LastXWave)")
                .build()

            val body = okHttpClient.get().newCall(req).execute().use { res ->
                if (res.isSuccessful) res.body?.string().orEmpty() else null
            } ?: return@runCatchingCancellable null

            parseWikipediaSummaryJson(body)
        }.getOrNull()

        if (wikiLore != null && wikiLore.bioSummary.isNotBlank()) {
            return@withContext wikiLore
        }

        val audioDbMeta = runCatchingCancellable {
            audioDbProvider.fetchArtistMetadata(artistName)
        }.getOrNull()

        if (audioDbMeta != null) {
            ArtistLoreSummary(
                artistName = artistName,
                bioSummary = audioDbMeta.bio ?: "No biography available.",
                origin = audioDbMeta.country,
                bannerUrl = audioDbMeta.bannerUrl,
                source = "TheAudioDB",
            )
        } else {
            ArtistLoreSummary(
                artistName = artistName,
                bioSummary = "Artist lore is currently unavailable offline.",
            )
        }
    }

    suspend fun fetchTrackVersions(
        title: String,
        artist: String,
        tab: TrackVersionTab,
        limit: Int = 15,
    ): List<GeneratedTrack> = withContext(Dispatchers.IO) {
        runCatchingCancellable {
            val query = if (tab.querySuffix.isBlank()) {
                "$artist $title"
            } else {
                "$artist $title ${tab.querySuffix}"
            }

            val ytTracks = innerTube.searchSongs(query, limit = limit * 2)
            ytTracks
                .filterNot { aiMusicShield.isAiTrack(it.title, it.artist, it.album) }
                .distinctBy { "${it.title.lowercase().trim()}|${it.artist.lowercase().trim()}" }
                .take(limit)
                .map { yt ->
                    GeneratedTrack(
                        name = yt.title,
                        artist = yt.artist,
                        album = yt.album,
                        artworkUrl = yt.artworkUrl,
                        url = "https://music.youtube.com/watch?v=${yt.videoId}",
                    )
                }
        }.getOrDefault(emptyList())
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        fun parseWikipediaSummaryJson(jsonStr: String): ArtistLoreSummary? {
            if (jsonStr.isBlank()) return null
            return try {
                val root = json.parseToJsonElement(jsonStr).jsonObject
                val title = root["title"]?.jsonPrimitive?.content ?: return null
                val extract = root["extract"]?.jsonPrimitive?.content ?: return null

                ArtistLoreSummary(
                    artistName = title,
                    bioSummary = extract,
                    source = "Wikipedia REST API",
                )
            } catch (_: Exception) {
                null
            }
        }
    }
}
