package com.lastwave.app.data.scrobble

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ListenBrainzScrobbleClient @Inject constructor(
    private val client: HttpClient,
) {
    suspend fun validateToken(userToken: String): Result<String> {
        if (userToken.isBlank()) return Result.failure(IllegalArgumentException("Token is blank"))
        return try {
            val response = client.get("https://api.listenbrainz.org/1/validate-token") {
                header("Authorization", "Token ${userToken.trim()}")
            }
            val text = response.bodyAsText()
            val json = JSONObject(text)
            if (json.optBoolean("valid", false)) {
                val user = json.optString("user_name", "ListenBrainz User")
                Result.success(user)
            } else {
                val message = json.optString("message", "Invalid ListenBrainz token")
                Result.failure(IllegalArgumentException(message))
            }
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            Result.failure(e)
        }
    }

    suspend fun submitPlayingNow(
        userToken: String,
        track: String,
        artist: String,
        album: String? = null,
    ): Result<Unit> {
        if (userToken.isBlank() || track.isBlank() || artist.isBlank()) return Result.success(Unit)
        return try {
            val payload = JSONObject().apply {
                put("listen_type", "playing_now")
                val trackMeta = JSONObject().apply {
                    put("artist_name", artist.trim())
                    put("track_name", track.trim())
                    if (!album.isNullOrBlank()) put("release_name", album.trim())
                }
                val item = JSONObject().apply {
                    put("track_metadata", trackMeta)
                }
                put("payload", JSONArray().put(item))
            }

            client.post("https://api.listenbrainz.org/1/submit-listens") {
                header("Authorization", "Token ${userToken.trim()}")
                contentType(ContentType.Application.Json)
                setBody(payload.toString())
            }
            Result.success(Unit)
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            Result.failure(e)
        }
    }

    suspend fun submitListen(
        userToken: String,
        track: String,
        artist: String,
        album: String? = null,
        listenedAtEpochSec: Long = System.currentTimeMillis() / 1000L,
    ): Result<Unit> {
        if (userToken.isBlank() || track.isBlank() || artist.isBlank()) return Result.success(Unit)
        return try {
            val payload = JSONObject().apply {
                put("listen_type", "single")
                val trackMeta = JSONObject().apply {
                    put("artist_name", artist.trim())
                    put("track_name", track.trim())
                    if (!album.isNullOrBlank()) put("release_name", album.trim())
                }
                val item = JSONObject().apply {
                    put("listened_at", listenedAtEpochSec)
                    put("track_metadata", trackMeta)
                }
                put("payload", JSONArray().put(item))
            }

            client.post("https://api.listenbrainz.org/1/submit-listens") {
                header("Authorization", "Token ${userToken.trim()}")
                contentType(ContentType.Application.Json)
                setBody(payload.toString())
            }
            Result.success(Unit)
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            Result.failure(e)
        }
    }
}
