package com.specttre404.lastxwave.data.music.providers

import android.content.Context
import dagger.Lazy
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Base64
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class JioSaavnSong(
    val id: String,
    val song: String? = null,
    val title: String? = null,
    val primary_artists: String? = null,
    val singers: String? = null,
    val duration: String? = null,
    val encrypted_media_url: String? = null,
    val media_preview_url: String? = null,
    val image: String? = null,
)

@Serializable
private data class JioSaavnSearchResponse(
    val results: List<JioSaavnSong> = emptyList(),
)

data class ResolvedJioSaavnTrack(
    val id: String,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val streamUrl: String,
    val is320k: Boolean,
)

@Singleton
class JioSaavnProvider @Inject constructor(
    @ApplicationContext private val context: Context,
    private val okHttpClient: Lazy<OkHttpClient>,
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val failureCount = AtomicInteger(0)
    private var breakerOpenUntilMillis = 0L

    fun isCircuitBreakerOpen(): Boolean {
        val now = System.currentTimeMillis()
        if (now < breakerOpenUntilMillis) return true
        if (breakerOpenUntilMillis > 0L) {
            breakerOpenUntilMillis = 0L
            failureCount.set(0)
        }
        return false
    }

    @androidx.annotation.VisibleForTesting
    internal fun recordFailure() {
        if (failureCount.incrementAndGet() >= 3) {
            breakerOpenUntilMillis = System.currentTimeMillis() + (5 * 60 * 1000L) // 5 mins
        }
    }

    private fun recordSuccess() {
        failureCount.set(0)
        breakerOpenUntilMillis = 0L
    }

    suspend fun searchAndMatchTrack(
        targetTitle: String,
        targetArtist: String,
        targetDurationMs: Long? = null,
    ): ResolvedJioSaavnTrack? = withContext(Dispatchers.IO) {
        if (targetTitle.isBlank() || isCircuitBreakerOpen()) return@withContext null

        try {
            val query = "$targetTitle $targetArtist".trim()
            val encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
            val searchUrl = "https://www.jiosaavn.com/api.php?__call=search.getResults&_format=json&_marker=0&api_version=4&p=1&n=10&q=$encodedQuery"

            val request = Request.Builder()
                .url(searchUrl)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                .build()

            val client = okHttpClient.get().newBuilder()
                .callTimeout(1200, TimeUnit.MILLISECONDS)
                .build()
            val responseStr = client.newCall(request).execute().use { res ->
                if (!res.isSuccessful) {
                    recordFailure()
                    return@withContext null
                }
                res.body.string()
            }

            val searchResult = json.decodeFromString<JioSaavnSearchResponse>(responseStr)
            if (searchResult.results.isEmpty()) return@withContext null

            val bestMatch = findBestMatch(searchResult.results, targetTitle, targetArtist, targetDurationMs)
                ?: return@withContext null

            val decryptedUrl = decryptMediaUrl(bestMatch.encrypted_media_url ?: bestMatch.media_preview_url.orEmpty())
                ?: return@withContext null

            val highQualityUrl = decryptedUrl.replace("_96.mp4", "_320.mp4").replace("_160.mp4", "_320.mp4")
            val is320kAvailable = verifyHttpsReachability(highQualityUrl)
            val finalUrl = if (is320kAvailable) highQualityUrl else decryptedUrl

            recordSuccess()
            ResolvedJioSaavnTrack(
                id = bestMatch.id,
                title = bestMatch.song ?: bestMatch.title.orEmpty(),
                artist = bestMatch.primary_artists ?: bestMatch.singers.orEmpty(),
                durationMs = (bestMatch.duration?.toLongOrNull() ?: 0L) * 1000L,
                streamUrl = finalUrl,
                is320k = is320kAvailable,
            )
        } catch (e: Exception) {
            recordFailure()
            null
        }
    }

    fun findBestMatch(
        candidates: List<JioSaavnSong>,
        targetTitle: String,
        targetArtist: String,
        targetDurationMs: Long?,
    ): JioSaavnSong? {
        val normTargetTitle = normalizeString(targetTitle)
        val normTargetArtist = normalizeString(targetArtist)

        return candidates.minByOrNull { candidate ->
            val candTitle = normalizeString(candidate.song ?: candidate.title.orEmpty())
            val candArtist = normalizeString(candidate.primary_artists ?: candidate.singers.orEmpty())
            val candDurationMs = (candidate.duration?.toLongOrNull() ?: 0L) * 1000L

            var score = 0

            if (targetDurationMs != null && candDurationMs > 0L) {
                val diff = kotlin.math.abs(targetDurationMs - candDurationMs)
                if (diff > 3_000L) {
                    score += 500 // Penalty for duration mismatch > 3s
                }
            }

            val hasRemixTarget = normTargetTitle.contains("remix") || normTargetTitle.contains("lofi")
            val hasRemixCand = candTitle.contains("remix") || candTitle.contains("lofi") || candTitle.contains("slowed")
            if (hasRemixCand && !hasRemixTarget) {
                score += 1000 // Heavy penalty for unwanted remix/lofi
            }

            if (candTitle == normTargetTitle) score -= 100
            if (candArtist.contains(normTargetArtist) || normTargetArtist.contains(candArtist)) score -= 50

            score
        }?.takeIf { candidate ->
            val candDurationMs = (candidate.duration?.toLongOrNull() ?: 0L) * 1000L
            targetDurationMs == null || candDurationMs == 0L || kotlin.math.abs(targetDurationMs - candDurationMs) <= 10_000L
        }
    }

    fun decryptMediaUrl(encryptedUrl: String): String? {
        if (encryptedUrl.isBlank()) return null
        if (encryptedUrl.startsWith("http://") || encryptedUrl.startsWith("https://")) return encryptedUrl
        return try {
            val key = "3858f62230ac3c91"
            val cipher = Cipher.getInstance("DES/ECB/PKCS5Padding")
            val keySpec = SecretKeySpec(key.toByteArray(StandardCharsets.UTF_8), "DES")
            cipher.init(Cipher.DECRYPT_MODE, keySpec)
            val decodedBytes = Base64.getDecoder().decode(encryptedUrl.trim())
            val decryptedBytes = cipher.doFinal(decodedBytes)
            val url = String(decryptedBytes, StandardCharsets.UTF_8)
            url.replace("http://", "https://")
        } catch (e: Exception) {
            null
        }
    }

    private fun verifyHttpsReachability(url: String): Boolean {
        return try {
            val request = Request.Builder().url(url).head().build()
            okHttpClient.get().newCall(request).execute().use { res ->
                res.isSuccessful
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun normalizeString(input: String): String {
        return input.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9\\s]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
