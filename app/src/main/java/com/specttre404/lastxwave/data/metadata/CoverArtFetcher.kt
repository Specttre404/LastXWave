package com.specttre404.lastxwave.data.metadata

import com.specttre404.lastxwave.network.PrivacyDnsAndProxy
import com.specttre404.lastxwave.network.SovereignOfflineInterceptor
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request

@Serializable
data class CoverArtCandidate(
    val title: String,
    val artist: String,
    val album: String,
    val thumbUrl: String,
    val highResUrl: String,
    val source: String,
)

/**
 * Keyless online high-res cover art fetcher (iTunes Search -> Cover Art Archive fallback).
 * Strictly honors Sovereign Offline Kill-Switch, DoH, Proxy, and <= 2 MB byte cap.
 */
object CoverArtFetcher {

    const val MAX_COVER_BYTES = 2 * 1024 * 1024
    private val sizeRegex = Regex("""/\d{2,4}x\d{2,4}bb\.""")
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun upgradeItunesArtworkUrl(url: String, sizePx: Int = 1200): String {
        val safePx = sizePx.coerceIn(300, 3000)
        return if (sizeRegex.containsMatchIn(url)) {
            url.replace(sizeRegex, "/${safePx}x${safePx}bb.")
        } else {
            url
        }
    }

    fun parseItunesCoverCandidates(rawJson: String, limit: Int = 8): List<CoverArtCandidate> {
        if (rawJson.isBlank() || limit <= 0) return emptyList()
        return runCatching {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val results = root["results"]?.jsonArray ?: return@runCatching emptyList()
            results.mapNotNull { elem ->
                val obj = elem.jsonObject
                val thumb = obj["artworkUrl100"]?.jsonPrimitive?.content
                    ?: obj["artworkUrl60"]?.jsonPrimitive?.content
                    ?: return@mapNotNull null
                val collection = obj["collectionName"]?.jsonPrimitive?.content.orEmpty()
                val artist = obj["artistName"]?.jsonPrimitive?.content.orEmpty()
                val track = obj["trackName"]?.jsonPrimitive?.content ?: collection
                CoverArtCandidate(
                    title = track,
                    artist = artist,
                    album = collection,
                    thumbUrl = thumb,
                    highResUrl = upgradeItunesArtworkUrl(thumb, 1200),
                    source = "iTunes Studio",
                )
            }
                .distinctBy { it.highResUrl }
                .take(limit)
        }.getOrDefault(emptyList())
    }

    private fun buildHardenedClient(): OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(SovereignOfflineInterceptor)
        .dns(PrivacyDnsAndProxy.dynamicDns)
        .proxySelector(PrivacyDnsAndProxy.dynamicProxySelector)
        .build()

    suspend fun searchCandidates(
        artist: String,
        albumOrTitle: String,
        client: OkHttpClient = buildHardenedClient(),
    ): List<CoverArtCandidate> = withContext(Dispatchers.IO) {
        val query = "$artist $albumOrTitle".trim()
        if (query.isBlank()) return@withContext emptyList()
        val encoded = runCatching { URLEncoder.encode(query, "UTF-8") }.getOrDefault(query)
        val itunesUrl = "https://itunes.apple.com/search?entity=album&limit=8&term=$encoded"
        val fromItunes = runCatching {
            val req = Request.Builder().url(itunesUrl).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) emptyList()
                else parseItunesCoverCandidates(resp.body.string(), limit = 8)
            }
        }.getOrDefault(emptyList())
        if (fromItunes.isNotEmpty()) return@withContext fromItunes

        // Cover Art Archive / MusicBrainz fallback (keyless)
        val mbUrl = "https://musicbrainz.org/ws/2/release/?query=$encoded&fmt=json&limit=5"
        runCatching {
            val req = Request.Builder()
                .url(mbUrl)
                .header("User-Agent", "LastXWave-Android/2.8 (https://github.com/Specttre404/LastXWave)")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val root = json.parseToJsonElement(resp.body.string()).jsonObject
                val releases = root["releases"]?.jsonArray ?: return@use emptyList()
                releases.mapNotNull { rel ->
                    val ro = rel.jsonObject
                    val mbid = ro["id"]?.jsonPrimitive?.content ?: return@mapNotNull null
                    val title = ro["title"]?.jsonPrimitive?.content.orEmpty()
                    val credit = ro["artist-credit"]?.jsonArray?.firstOrNull()
                        ?.jsonObject?.get("name")?.jsonPrimitive?.content.orEmpty()
                    CoverArtCandidate(
                        title = title,
                        artist = credit.ifBlank { artist },
                        album = title,
                        thumbUrl = "https://coverartarchive.org/release/$mbid/front-250",
                        highResUrl = "https://coverartarchive.org/release/$mbid/front-1200",
                        source = "Cover Art Archive",
                    )
                }.take(8)
            }
        }.getOrDefault(emptyList())
    }

    suspend fun downloadCoverBytes(
        imageUrl: String,
        client: OkHttpClient = buildHardenedClient(),
    ): ByteArray? = withContext(Dispatchers.IO) {
        if (!imageUrl.startsWith("https://", ignoreCase = true)) return@withContext null
        runCatching {
            val req = Request.Builder().url(imageUrl).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val stream = resp.body.byteStream()
                val buffer = java.io.ByteArrayOutputStream()
                val chunk = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = stream.read(chunk)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_COVER_BYTES) return@use null
                    buffer.write(chunk, 0, read)
                }
                buffer.toByteArray().takeIf { it.isNotEmpty() }
            }
        }.getOrNull()
    }
}
