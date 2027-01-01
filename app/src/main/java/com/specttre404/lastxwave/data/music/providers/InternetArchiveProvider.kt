package com.specttre404.lastxwave.data.music.providers

import android.content.Context
import dagger.Lazy
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class ArchiveSearchResultItem(
    val identifier: String,
    val title: String? = null,
    val creator: String? = null,
    val date: String? = null,
)

@Serializable
data class ArchiveFileItem(
    val name: String,
    val format: String? = null,
    val size: String? = null,
    val length: String? = null,
    val bitDepth: Int? = null,
    val sampleRate: Int? = null,
)

@Serializable
data class ArchiveItemMetadata(
    val identifier: String? = null,
    val files: List<ArchiveFileItem> = emptyList(),
)

@Serializable
private data class ArchiveSearchResponseDoc(
    val docs: List<ArchiveSearchResultItem> = emptyList(),
)

@Serializable
private data class ArchiveSearchResponse(
    val response: ArchiveSearchResponseDoc = ArchiveSearchResponseDoc(),
)

data class ResolvedArchiveAudioStream(
    val identifier: String,
    val fileName: String,
    val downloadUrl: String,
    val formatLabel: String,
    val isLossless: Boolean,
    val is24BitHiRes: Boolean,
    val estimatedBitrateKbps: Int,
)

@Singleton
class InternetArchiveProvider @Inject constructor(
    @ApplicationContext private val context: Context,
    private val okHttpClient: Lazy<OkHttpClient>,
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val rateLimiter = Semaphore(2)

    suspend fun searchAudio(query: String, limit: Int = 20): List<ArchiveSearchResultItem> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        rateLimiter.withPermit {
            try {
                val encodedQuery = URLEncoder.encode("($query) AND (collection:etree OR mediatype:audio)", StandardCharsets.UTF_8.name())
                val url = "https://archive.org/advancedsearch.php?q=$encodedQuery&fl[]=identifier,title,creator,date&sort[]=downloads+desc&rows=$limit&page=1&output=json"

                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "LastXWave/Android")
                    .build()

                val client = okHttpClient.get()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext emptyList()
                    val bodyStr = response.body?.string() ?: return@withContext emptyList()
                    val parsed = json.decodeFromString<ArchiveSearchResponse>(bodyStr)
                    parsed.response.docs
                }
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    suspend fun resolveBestAudioStream(identifier: String): ResolvedArchiveAudioStream? = withContext(Dispatchers.IO) {
        if (identifier.isBlank()) return@withContext null
        rateLimiter.withPermit {
            try {
                val url = "https://archive.org/metadata/$identifier"
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "LastXWave/Android")
                    .build()

                val client = okHttpClient.get()
                val metadata = client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext null
                    val bodyStr = response.body?.string() ?: return@withContext null
                    json.decodeFromString<ArchiveItemMetadata>(bodyStr)
                }

                val bestFile = selectBestAudioFile(metadata.files) ?: return@withContext null
                val encodedFileName = URLEncoder.encode(bestFile.name, StandardCharsets.UTF_8.name()).replace("+", "%20")
                val streamUrl = "https://archive.org/download/$identifier/$encodedFileName"

                val is24Bit = bestFile.format?.lowercase(Locale.ROOT)?.contains("24bit") == true || (bestFile.bitDepth ?: 0) >= 24
                val isFlac = bestFile.format?.lowercase(Locale.ROOT)?.contains("flac") == true
                val formatLabel = when {
                    is24Bit -> "24/96 FLAC"
                    isFlac -> "16/44.1 FLAC"
                    else -> "320k OGG"
                }

                ResolvedArchiveAudioStream(
                    identifier = identifier,
                    fileName = bestFile.name,
                    downloadUrl = streamUrl,
                    formatLabel = formatLabel,
                    isLossless = isFlac || is24Bit,
                    is24BitHiRes = is24Bit,
                    estimatedBitrateKbps = if (is24Bit) 2800 else if (isFlac) 950 else 320,
                )
            } catch (e: Exception) {
                null
            }
        }
    }

    fun selectBestAudioFile(files: List<ArchiveFileItem>): ArchiveFileItem? {
        if (files.isEmpty()) return null
        val audioFiles = files.filter { file ->
            val name = file.name.lowercase(Locale.ROOT)
            val fmt = file.format?.lowercase(Locale.ROOT).orEmpty()
            !name.endsWith(".mp3") && !name.endsWith(".png") && !name.endsWith(".jpg") &&
                !name.endsWith(".md5") && !name.endsWith(".txt") && !name.endsWith(".ffp") &&
                !name.endsWith(".xml") &&
                (fmt.contains("flac") || fmt.contains("ogg") || fmt.contains("vorbis") || fmt.contains("audio"))
        }

        return audioFiles.firstOrNull { it.format?.lowercase(Locale.ROOT)?.contains("24bit") == true }
            ?: audioFiles.firstOrNull { it.format?.lowercase(Locale.ROOT)?.contains("flac") == true }
            ?: audioFiles.firstOrNull { it.format?.lowercase(Locale.ROOT)?.contains("ogg") == true || it.format?.lowercase(Locale.ROOT)?.contains("vorbis") == true }
            ?: files.firstOrNull { it.name.endsWith(".flac", ignoreCase = true) }
    }
}
