package com.specttre404.lastxwave.data.lyrics

import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

@Serializable
data class LrclibCandidate(
    val id: Long = 0L,
    val trackName: String = "",
    val artistName: String = "",
    val albumName: String? = null,
    val duration: Double = 0.0,
    val syncedLyrics: String? = null,
    val plainLyrics: String? = null,
) {
    val isSynced: Boolean get() = !syncedLyrics.isNullOrBlank()
}

/**
 * Manual LRCLIB match search & top-5 duration-ranked swapper.
 * Uses the hardened app [OkHttpClient] (honors DoH / Proxy / PrivacyAndAdShield).
 */
object LrclibMatchSwapper {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun rankLrclibCandidates(
        candidates: List<LrclibCandidate>,
        targetDurationSec: Double,
        limit: Int = 5,
    ): List<LrclibCandidate> {
        if (candidates.isEmpty() || limit <= 0) return emptyList()
        val hasTarget = targetDurationSec > 0.0
        return candidates
            .asSequence()
            .filter { !it.syncedLyrics.isNullOrBlank() || !it.plainLyrics.isNullOrBlank() }
            .distinctBy { if (it.id != 0L) "id:${it.id}" else "${it.trackName}|${it.artistName}|${it.duration}" }
            .sortedWith(
                compareByDescending<LrclibCandidate> { it.isSynced }
                    .thenBy { cand ->
                        if (hasTarget && cand.duration > 0.0) abs(cand.duration - targetDurationSec)
                        else 9999.0
                    },
            )
            .take(limit)
            .toList()
    }

    suspend fun searchTopCandidates(
        okHttpClient: OkHttpClient,
        title: String,
        artist: String,
        targetDurationSec: Double,
    ): List<LrclibCandidate> = withContext(Dispatchers.IO) {
        val query = "$artist $title".trim()
        if (query.isBlank()) return@withContext emptyList()
        val url = "https://lrclib.net/api/search".toHttpUrlOrNull()
            ?.newBuilder()
            ?.addQueryParameter("q", query)
            ?.build() ?: return@withContext emptyList()
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "LastXWave-Android/2.8 (https://github.com/Specttre404/LastXWave)")
            .build()
        runCatching {
            okHttpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val body = resp.body.string()
                val raw = json.decodeFromString<List<LrclibRecord>>(body)
                val mapped = raw.map { rec ->
                    LrclibCandidate(
                        id = rec.id ?: 0L,
                        trackName = rec.trackName ?: rec.name.orEmpty(),
                        artistName = rec.artistName.orEmpty(),
                        albumName = rec.albumName,
                        duration = rec.duration ?: 0.0,
                        syncedLyrics = rec.syncedLyrics,
                        plainLyrics = rec.plainLyrics,
                    )
                }
                rankLrclibCandidates(mapped, targetDurationSec, limit = 5)
            }
        }.getOrDefault(emptyList())
    }
}
