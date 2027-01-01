package com.specttre404.lastxwave.data.metadata

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

data class TheAudioDbArtistMetadata(
    val name: String,
    val bio: String? = null,
    val genre: String? = null,
    val style: String? = null,
    val country: String? = null,
    val formedYear: String? = null,
    val thumbUrl: String? = null,
    val bannerUrl: String? = null,
    val fanartUrls: List<String> = emptyList(),
)

@Singleton
class TheAudioDbArtistProvider @Inject constructor(
    private val client: HttpClient,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val cache = ConcurrentHashMap<String, TheAudioDbArtistMetadata>()

    suspend fun fetchArtistMetadata(
        artistName: String,
        customApiKey: String? = null,
    ): TheAudioDbArtistMetadata? {
        val cleanArtist = artistName.trim()
        if (cleanArtist.isBlank()) return null
        val cacheKey = cleanArtist.lowercase()
        cache[cacheKey]?.let { return it }

        val apiKey = customApiKey?.trim()?.ifBlank { null } ?: PUBLIC_API_KEY
        val encodedArtist = URLEncoder.encode(cleanArtist, "UTF-8")
        val requestUrl = "https://www.theaudiodb.com/api/v1/json/$apiKey/search.php?s=$encodedArtist"

        return try {
            val response = client.get(requestUrl)
            if (!response.status.isSuccess()) return null
            val body = response.bodyAsText()
            if (body.isBlank() || body == "null") return null

            val rootObj = json.parseToJsonElement(body).jsonObject
            val artistObj = rootObj["artists"]?.jsonArray?.firstOrNull()?.jsonObject ?: return null

            fun getField(key: String): String? {
                return artistObj[key]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() && it != "null" }
            }

            val name = getField("strArtist") ?: cleanArtist
            val bio = getField("strBiographyEN")
            val genre = getField("strGenre")
            val style = getField("strStyle")
            val country = getField("strCountry")
            val formedYear = getField("intFormedYear")
            val thumbUrl = getField("strArtistThumb")
            val bannerUrl = getField("strArtistBanner")

            val fanart = buildList {
                getField("strArtistFanart")?.let { add(it) }
                getField("strArtistFanart2")?.let { add(it) }
                getField("strArtistFanart3")?.let { add(it) }
            }

            val result = TheAudioDbArtistMetadata(
                name = name,
                bio = bio,
                genre = genre,
                style = style,
                country = country,
                formedYear = formedYear,
                thumbUrl = thumbUrl,
                bannerUrl = bannerUrl,
                fanartUrls = fanart,
            )

            cache[cacheKey] = result
            result
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            null
        }
    }

    companion object {
        const val PUBLIC_API_KEY = "123"
    }
}
