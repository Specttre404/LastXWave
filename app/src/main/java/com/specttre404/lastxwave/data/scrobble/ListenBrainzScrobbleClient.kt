package com.specttre404.lastxwave.data.scrobble

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.content.TextContent
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ListenBrainzScrobbleClient @Inject constructor(
    private val client: HttpClient,
) {
    private fun escapeJson(str: String): String {
        return str.replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")
    }

    suspend fun validateToken(userToken: String): Result<String> {
        if (userToken.isBlank()) return Result.failure(IllegalArgumentException("Token is blank"))
        return try {
            val response = client.get("https://api.listenbrainz.org/1/validate-token") {
                header(HttpHeaders.Authorization, "Token ${userToken.trim()}")
                header(HttpHeaders.UserAgent, "LastXWave/2.1 (https://github.com/Specttre404/LastXWave)")
            }
            if (response.status.value == 401 || response.status.value == 403) {
                return Result.failure(IllegalArgumentException("Invalid or revoked ListenBrainz token"))
            }
            if (response.status.value == 429 || response.status.value >= 500) {
                return Result.failure(IOException("ListenBrainz transient HTTP ${response.status.value}"))
            }
            if (!response.status.isSuccess()) {
                return Result.failure(IOException("ListenBrainz HTTP ${response.status.value}"))
            }
            val text = response.bodyAsText()
            val validMatch = Regex(""""valid"\s*:\s*true""").containsMatchIn(text)
            if (validMatch) {
                val nameMatch = Regex(""""user_name"\s*:\s*"([^"]+)"""").find(text)?.groupValues?.get(1)
                Result.success(nameMatch ?: "ListenBrainz User")
            } else {
                val msgMatch = Regex(""""message"\s*:\s*"([^"]+)"""").find(text)?.groupValues?.get(1)
                Result.failure(IllegalArgumentException(msgMatch ?: "Invalid ListenBrainz token"))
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
        durationMs: Long? = null,
    ): Result<Unit> {
        if (userToken.isBlank() || track.isBlank() || artist.isBlank()) return Result.success(Unit)
        return try {
            val albumJson = if (!album.isNullOrBlank()) ""","release_name":"${escapeJson(album.trim())}"""" else ""
            val durationJson = if (durationMs != null && durationMs > 0L) ""","duration_ms":$durationMs""" else ""
            val jsonPayload = """{"listen_type":"playing_now","payload":[{"track_metadata":{"artist_name":"${escapeJson(artist.trim())}","track_name":"${escapeJson(track.trim())}"$albumJson,"additional_info":{"media_player":"LastXWave","submission_client":"LastXWave","submission_client_version":"2.1"$durationJson}}}]}"""

            val response = client.post("https://api.listenbrainz.org/1/submit-listens") {
                header(HttpHeaders.Authorization, "Token ${userToken.trim()}")
                header(HttpHeaders.UserAgent, "LastXWave/2.1 (https://github.com/Specttre404/LastXWave)")
                setBody(TextContent(jsonPayload, ContentType.Application.Json))
            }

            if (response.status.value == 401 || response.status.value == 403) {
                return Result.failure(IllegalArgumentException("Invalid or revoked ListenBrainz token"))
            }
            if (response.status.value == 429 || response.status.value >= 500) {
                return Result.failure(IOException("ListenBrainz transient HTTP ${response.status.value}"))
            }
            if (!response.status.isSuccess()) {
                return Result.failure(IOException("ListenBrainz HTTP ${response.status.value}"))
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
        durationMs: Long? = null,
    ): Result<Unit> {
        if (userToken.isBlank() || track.isBlank() || artist.isBlank()) return Result.success(Unit)
        return try {
            val albumJson = if (!album.isNullOrBlank()) ""","release_name":"${escapeJson(album.trim())}"""" else ""
            val durationJson = if (durationMs != null && durationMs > 0L) ""","duration_ms":$durationMs""" else ""
            val jsonPayload = """{"listen_type":"single","payload":[{"listened_at":$listenedAtEpochSec,"track_metadata":{"artist_name":"${escapeJson(artist.trim())}","track_name":"${escapeJson(track.trim())}"$albumJson,"additional_info":{"media_player":"LastXWave","submission_client":"LastXWave","submission_client_version":"2.1"$durationJson}}}]}"""

            val response = client.post("https://api.listenbrainz.org/1/submit-listens") {
                header(HttpHeaders.Authorization, "Token ${userToken.trim()}")
                header(HttpHeaders.UserAgent, "LastXWave/2.1 (https://github.com/Specttre404/LastXWave)")
                setBody(TextContent(jsonPayload, ContentType.Application.Json))
            }

            if (response.status.value == 401 || response.status.value == 403) {
                return Result.failure(IllegalArgumentException("Invalid or revoked ListenBrainz token"))
            }
            if (response.status.value == 429 || response.status.value >= 500) {
                return Result.failure(IOException("ListenBrainz transient HTTP ${response.status.value}"))
            }
            if (!response.status.isSuccess()) {
                return Result.failure(IOException("ListenBrainz HTTP ${response.status.value}"))
            }
            Result.success(Unit)
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            Result.failure(e)
        }
    }
}
