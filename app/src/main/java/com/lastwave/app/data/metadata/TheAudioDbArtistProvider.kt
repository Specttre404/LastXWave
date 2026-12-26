package com.lastwave.app.data.metadata

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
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
    private val cache = ConcurrentHashMap<String, TheAudioDbArtistMetadata>()

    private fun extractJsonField(json: String, fieldName: String): String? {
        val pattern = Regex(""""$fieldName"\s*:\s*"([^"]+)"""")
        val match = pattern.find(json)?.groupValues?.get(1)?.trim()
        return match?.takeIf { it.isNotBlank() && it != "null" }
    }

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
            if (body.isBlank() || body == "null" || body.contains(""""artists":null""") || body.contains(""""artists": null""")) return null

            val name = extractJsonField(body, "strArtist") ?: cleanArtist
            val bio = extractJsonField(body, "strBiographyEN")
            val genre = extractJsonField(body, "strGenre")
            val style = extractJsonField(body, "strStyle")
            val country = extractJsonField(body, "strCountry")
            val formedYear = extractJsonField(body, "intFormedYear")
            val thumbUrl = extractJsonField(body, "strArtistThumb")
            val bannerUrl = extractJsonField(body, "strArtistBanner")

            val fanart = buildList {
                extractJsonField(body, "strArtistFanart")?.let { add(it) }
                extractJsonField(body, "strArtistFanart2")?.let { add(it) }
                extractJsonField(body, "strArtistFanart3")?.let { add(it) }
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
        const val PUBLIC_API_KEY = "2"
    }
}
