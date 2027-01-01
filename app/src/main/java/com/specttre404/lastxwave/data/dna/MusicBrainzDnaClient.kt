package com.specttre404.lastxwave.data.dna

import androidx.compose.runtime.Immutable
import com.specttre404.lastxwave.util.runCatchingCancellable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Immutable
enum class DnaNodeType(val label: String) {
    TRACK("Song Track"),
    PRODUCER("Producer"),
    VOCALIST("Vocalist"),
    ENGINEER("Audio Engineer"),
    SAMPLE("Sampled Source"),
    INTERPOLATION("Interpolation"),
    WRITER("Songwriter"),
}

@Immutable
data class DnaNode(
    val id: String,
    val label: String,
    val role: String,
    val type: DnaNodeType,
)

@Immutable
data class SongDnaGraph(
    val trackTitle: String,
    val artistName: String,
    val recordingMbid: String? = null,
    val nodes: List<DnaNode> = emptyList(),
)

@Singleton
class MusicBrainzDnaClient @Inject constructor(
    private val okHttpClient: dagger.Lazy<OkHttpClient>,
) {
    private val cache = ConcurrentHashMap<String, SongDnaGraph>()

    suspend fun fetchSongDna(title: String, artist: String): SongDnaGraph = withContext(Dispatchers.IO) {
        val cacheKey = "${title.trim().lowercase()}|${artist.trim().lowercase()}"
        cache[cacheKey]?.let { return@withContext it }

        runCatchingCancellable {
            val encTitle = java.net.URLEncoder.encode(title.trim(), "UTF-8")
            val encArtist = java.net.URLEncoder.encode(artist.trim(), "UTF-8")
            val searchUrl = "https://musicbrainz.org/ws/2/recording?query=recording:$encTitle%20AND%20artist:$encArtist&fmt=json"

            val searchReq = Request.Builder()
                .url(searchUrl)
                .header("User-Agent", "LastXWave/2.2 (https://github.com/Specttre404/LastXWave)")
                .build()

            val searchBody = okHttpClient.get().newCall(searchReq).execute().use { res ->
                if (res.isSuccessful) res.body?.string().orEmpty() else null
            } ?: return@runCatchingCancellable SongDnaGraph(title, artist)

            val root = Json.parseToJsonElement(searchBody).jsonObject
            val recordings = root["recordings"]?.jsonArray
            val mbid = recordings?.firstOrNull()?.jsonObject?.get("id")?.jsonPrimitive?.content

            if (mbid.isNullOrBlank()) {
                val fallbackGraph = SongDnaGraph(title, artist)
                cache[cacheKey] = fallbackGraph
                return@runCatchingCancellable fallbackGraph
            }

            val detailUrl = "https://musicbrainz.org/ws/2/recording/$mbid?inc=artist-rels+recording-rels+work-rels&fmt=json"
            val detailReq = Request.Builder()
                .url(detailUrl)
                .header("User-Agent", "LastXWave/2.2 (https://github.com/Specttre404/LastXWave)")
                .build()

            val detailBody = okHttpClient.get().newCall(detailReq).execute().use { res ->
                if (res.isSuccessful) res.body?.string().orEmpty() else null
            } ?: return@runCatchingCancellable SongDnaGraph(title, artist, mbid)

            val graph = parseRecordingRelationsJson(title, artist, mbid, detailBody)
            cache[cacheKey] = graph
            graph
        }.getOrDefault(SongDnaGraph(title, artist))
    }

    companion object {
        private val jsonParser = Json { ignoreUnknownKeys = true }

        fun parseRecordingRelationsJson(
            title: String,
            artist: String,
            mbid: String?,
            jsonStr: String,
        ): SongDnaGraph {
            if (jsonStr.isBlank()) return SongDnaGraph(title, artist, mbid)
            return try {
                val root = jsonParser.parseToJsonElement(jsonStr).jsonObject
                val relations = root["relations"]?.jsonArray ?: emptyList()
                val nodes = mutableListOf<DnaNode>()

                for (rel in relations) {
                    val relObj = rel.jsonObject
                    val typeStr = relObj["type"]?.jsonPrimitive?.content.orEmpty().lowercase()
                    val artistObj = relObj["artist"]?.jsonObject
                    val recordingObj = relObj["recording"]?.jsonObject
                    val name = (artistObj?.get("name")?.jsonPrimitive?.content
                        ?: recordingObj?.get("title")?.jsonPrimitive?.content).orEmpty().trim()
                    val relId = (artistObj?.get("id")?.jsonPrimitive?.content
                        ?: recordingObj?.get("id")?.jsonPrimitive?.content).orEmpty()

                    if (name.isNotBlank()) {
                        val nodeType = when {
                            typeStr.contains("producer") -> DnaNodeType.PRODUCER
                            typeStr.contains("vocal") || typeStr.contains("performer") -> DnaNodeType.VOCALIST
                            typeStr.contains("mix") || typeStr.contains("engineer") -> DnaNodeType.ENGINEER
                            typeStr.contains("sample") -> DnaNodeType.SAMPLE
                            typeStr.contains("writer") || typeStr.contains("composer") -> DnaNodeType.WRITER
                            else -> DnaNodeType.INTERPOLATION
                        }
                        nodes.add(DnaNode(relId.ifBlank { name }, name, typeStr.ifBlank { nodeType.label }, nodeType))
                    }
                }
                SongDnaGraph(title, artist, mbid, nodes.distinctBy { it.label })
            } catch (_: Exception) {
                SongDnaGraph(title, artist, mbid)
            }
        }
    }
}
