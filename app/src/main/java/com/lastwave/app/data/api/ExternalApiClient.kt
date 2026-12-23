package com.lastwave.app.data.api

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExternalApiClient @Inject constructor(
    private val okHttpClient: OkHttpClient,
) {
    suspend fun testConnection(
        provider: ExternalApiProvider,
        baseUrl: String,
        modelId: String,
        apiKey: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (provider == ExternalApiProvider.NONE) {
                return@runCatching "External API Provider is disabled"
            }

            val targetUrl = buildModelsProbeUrl(provider, baseUrl)
            if (targetUrl.isBlank()) {
                error("Missing endpoint URL for ${provider.displayName}")
            }

            if (provider.requiresKey && apiKey.isBlank()) {
                error("API key required for ${provider.displayName}")
            }

            val requestBuilder = Request.Builder().url(targetUrl)

            when (provider) {
                ExternalApiProvider.GEMINI -> {
                    if (apiKey.isNotBlank()) {
                        requestBuilder.header("x-goog-api-key", apiKey)
                    }
                }
                ExternalApiProvider.CLAUDE -> {
                    if (apiKey.isNotBlank()) {
                        requestBuilder.header("x-api-key", apiKey)
                        requestBuilder.header("anthropic-version", "2023-06-01")
                    }
                }
                else -> {
                    if (apiKey.isNotBlank()) {
                        requestBuilder.header("Authorization", "Bearer $apiKey")
                    }
                }
            }

            val probeClient = okHttpClient.newBuilder()
                .connectTimeout(8, TimeUnit.SECONDS)
                .readTimeout(8, TimeUnit.SECONDS)
                .build()

            val startTime = System.currentTimeMillis()
            probeClient.newCall(requestBuilder.build()).execute().use { response ->
                val elapsedMs = System.currentTimeMillis() - startTime

                if (response.isSuccessful || response.code in 200..299) {
                    val model = modelId.ifBlank { provider.defaultModel }
                    "Connected • HTTP ${response.code} • ${elapsedMs}ms ($model)"
                } else {
                    error("HTTP ${response.code} ${response.message}")
                }
            }
        }
    }

    suspend fun completePrompt(
        provider: ExternalApiProvider,
        baseUrl: String,
        modelId: String,
        apiKey: String,
        systemPrompt: String,
        userPrompt: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (provider == ExternalApiProvider.NONE) {
                error("External API Provider is disabled")
            }

            val targetUrl = buildCompletionEndpointUrl(provider, baseUrl, modelId)
            if (targetUrl.isBlank()) {
                error("Missing completion endpoint URL for ${provider.displayName}")
            }

            if (provider.requiresKey && apiKey.isBlank()) {
                error("API key required for ${provider.displayName}")
            }

            val requestBuilder = Request.Builder().url(targetUrl)

            when (provider) {
                ExternalApiProvider.GEMINI -> {
                    if (apiKey.isNotBlank()) {
                        requestBuilder.header("x-goog-api-key", apiKey)
                    }
                }
                ExternalApiProvider.CLAUDE -> {
                    if (apiKey.isNotBlank()) {
                        requestBuilder.header("x-api-key", apiKey)
                        requestBuilder.header("anthropic-version", "2023-06-01")
                    }
                }
                else -> {
                    if (apiKey.isNotBlank()) {
                        requestBuilder.header("Authorization", "Bearer $apiKey")
                    }
                }
            }

            val requestJson = buildJsonObject {
                val effectiveModel = modelId.trim().ifBlank { provider.defaultModel }
                when (provider) {
                    ExternalApiProvider.GEMINI -> {
                        if (systemPrompt.isNotBlank()) {
                            putJsonObject("systemInstruction") {
                                putJsonArray("parts") {
                                    addJsonObject { put("text", systemPrompt) }
                                }
                            }
                        }
                        putJsonArray("contents") {
                            addJsonObject {
                                putJsonArray("parts") {
                                    addJsonObject { put("text", userPrompt) }
                                }
                            }
                        }
                    }
                    ExternalApiProvider.CLAUDE -> {
                        put("model", effectiveModel)
                        put("max_tokens", 1024)
                        if (systemPrompt.isNotBlank()) put("system", systemPrompt)
                        putJsonArray("messages") {
                            addJsonObject {
                                put("role", "user")
                                put("content", userPrompt)
                            }
                        }
                    }
                    else -> {
                        put("model", effectiveModel)
                        putJsonArray("messages") {
                            if (systemPrompt.isNotBlank()) {
                                addJsonObject {
                                    put("role", "system")
                                    put("content", systemPrompt)
                                }
                            }
                            addJsonObject {
                                put("role", "user")
                                put("content", userPrompt)
                            }
                        }
                    }
                }
            }

            val mediaType = "application/json; charset=utf-8".toMediaType()
            val requestBody = requestJson.toString().toRequestBody(mediaType)
            requestBuilder.post(requestBody)

            val client = okHttpClient.newBuilder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .build()

            client.newCall(requestBuilder.build()).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (response.isSuccessful || response.code in 200..299) {
                    val text = extractCompletionText(provider, bodyStr)
                    text ?: error("Empty response from ${provider.displayName}")
                } else {
                    error("HTTP ${response.code} — ${provider.displayName}")
                }
            }
        }
    }

    suspend fun translateLyricsBlock(
        provider: ExternalApiProvider,
        baseUrl: String,
        modelId: String,
        apiKey: String,
        lyricsText: String,
        targetLanguage: String = "English",
    ): Result<String> {
        val sysPrompt = "You are an expert music translator. Translate the provided song lyrics into $targetLanguage while preserving poetic rhythm and verse structure. Output ONLY the translated lyrics without conversational prefix or code blocks."
        return completePrompt(
            provider = provider,
            baseUrl = baseUrl,
            modelId = modelId,
            apiKey = apiKey,
            systemPrompt = sysPrompt,
            userPrompt = lyricsText,
        )
    }

    suspend fun generateTrackLinerNotes(
        provider: ExternalApiProvider,
        baseUrl: String,
        modelId: String,
        apiKey: String,
        title: String,
        artist: String,
        album: String? = null,
    ): Result<String> {
        val sysPrompt = "You are a senior musicologist. Write concise 2-sentence album liner notes explaining the musical style, genre origins, and production character for the given song. Output ONLY the liner notes."
        val trackInfo = "Song: $title by $artist" + if (album.isNullOrBlank()) "" else " (Album: $album)"
        return completePrompt(
            provider = provider,
            baseUrl = baseUrl,
            modelId = modelId,
            apiKey = apiKey,
            systemPrompt = sysPrompt,
            userPrompt = trackInfo,
        )
    }
}
