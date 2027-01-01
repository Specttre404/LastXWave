package com.specttre404.lastxwave.data.scrobble

import androidx.compose.runtime.Immutable
import com.specttre404.lastxwave.util.runCatchingCancellable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

@Immutable
data class ListenBrainzChartArtist(
    val artistName: String,
    val listenCount: Long,
)

@Immutable
data class AudioTwinMatch(
    val username: String,
    val similarityPercent: Int,
)

@Immutable
data class ListenBrainzUserStats(
    val username: String,
    val topArtists: List<ListenBrainzChartArtist>,
    val audioTwins: List<AudioTwinMatch>,
)

@Singleton
class ListenBrainzStatsClient @Inject constructor(
    private val okHttpClient: dagger.Lazy<OkHttpClient>,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun fetchSitewideTopArtists(range: String = "week", count: Int = 15): List<ListenBrainzChartArtist> =
        withContext(Dispatchers.IO) {
            runCatchingCancellable {
                val req = Request.Builder()
                    .url("https://api.listenbrainz.org/1/stats/sitewide/artists?range=$range&count=$count")
                    .header("User-Agent", "LastXWave/Android")
                    .build()
                val body = okHttpClient.get().newCall(req).execute().use { res ->
                    if (res.isSuccessful) res.body?.string().orEmpty() else null
                } ?: return@runCatchingCancellable emptyList()
                parseSitewideArtistsJson(body)
            }.getOrDefault(emptyList())
        }

    suspend fun fetchAudioTwins(username: String): List<AudioTwinMatch> = withContext(Dispatchers.IO) {
        if (username.isBlank()) return@withContext emptyList()
        runCatchingCancellable {
            val encodedUser = java.net.URLEncoder.encode(username.trim(), "UTF-8")
            val req = Request.Builder()
                .url("https://api.listenbrainz.org/1/user/$encodedUser/similar-users")
                .header("User-Agent", "LastXWave/Android")
                .build()
            val body = okHttpClient.get().newCall(req).execute().use { res ->
                if (res.isSuccessful) res.body?.string().orEmpty() else null
            } ?: return@runCatchingCancellable emptyList()
            parseAudioTwinsJson(body)
        }.getOrDefault(emptyList())
    }

    suspend fun fetchUserListeningStats(username: String, range: String = "this_month"): ListenBrainzUserStats? =
        withContext(Dispatchers.IO) {
            if (username.isBlank()) return@withContext null
            runCatchingCancellable {
                val encodedUser = java.net.URLEncoder.encode(username.trim(), "UTF-8")
                val req = Request.Builder()
                    .url("https://api.listenbrainz.org/1/stats/user/$encodedUser/artists?range=$range&count=10")
                    .header("User-Agent", "LastXWave/Android")
                    .build()
                val body = okHttpClient.get().newCall(req).execute().use { res ->
                    if (res.isSuccessful) res.body?.string().orEmpty() else null
                } ?: return@runCatchingCancellable null

                val artists = parseSitewideArtistsJson(body)
                val twins = fetchAudioTwins(username)
                ListenBrainzUserStats(username, artists, twins)
            }.getOrNull()
        }

    companion object {
        private val jsonParser = Json { ignoreUnknownKeys = true }

        @JvmStatic
        fun parseSitewideArtistsJson(jsonStr: String): List<ListenBrainzChartArtist> {
            if (jsonStr.isBlank()) return emptyList()
            return try {
                val root = jsonParser.parseToJsonElement(jsonStr).jsonObject
                val payload = root["payload"]?.jsonObject ?: root
                val artistsArray = payload["artists"]?.jsonArray
                    ?: payload["top_artists"]?.jsonArray
                    ?: root["artists"]?.jsonArray
                    ?: return emptyList()

                val list = mutableListOf<ListenBrainzChartArtist>()
                for (element in artistsArray) {
                    val obj = element.jsonObject
                    val name = (obj["artist_name"]?.jsonPrimitive?.content
                        ?: obj["name"]?.jsonPrimitive?.content
                        ?: obj["artist"]?.jsonPrimitive?.content).orEmpty().trim()

                    val count = obj["listen_count"]?.jsonPrimitive?.longOrNull
                        ?: obj["count"]?.jsonPrimitive?.longOrNull
                        ?: obj["listens"]?.jsonPrimitive?.longOrNull
                        ?: 0L

                    if (name.isNotBlank()) {
                        list.add(ListenBrainzChartArtist(name, count))
                    }
                }
                list
            } catch (_: Exception) {
                emptyList()
            }
        }

        @JvmStatic
        fun parseAudioTwinsJson(jsonStr: String): List<AudioTwinMatch> {
            if (jsonStr.isBlank()) return emptyList()
            return try {
                val root = jsonParser.parseToJsonElement(jsonStr).jsonObject
                val payload = root["payload"]?.jsonObject ?: root
                val twinsArray = payload["similar_users"]?.jsonArray
                    ?: payload["user_similarity"]?.jsonArray
                    ?: payload["similar"]?.jsonArray
                    ?: return emptyList()

                val list = mutableListOf<AudioTwinMatch>()
                for (element in twinsArray) {
                    val obj = element.jsonObject
                    val user = (obj["username"]?.jsonPrimitive?.content
                        ?: obj["user"]?.jsonPrimitive?.content).orEmpty().trim()

                    val score = obj["similarity"]?.jsonPrimitive?.doubleOrNull
                        ?: obj["score"]?.jsonPrimitive?.doubleOrNull
                        ?: 0.0

                    val pct = (score * 100.0).roundToInt().coerceIn(0, 100)
                    if (user.isNotBlank()) {
                        list.add(AudioTwinMatch(user, pct))
                    }
                }
                list.sortedByDescending { it.similarityPercent }.take(10)
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}
