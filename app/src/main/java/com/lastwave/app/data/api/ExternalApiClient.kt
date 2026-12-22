package com.lastwave.app.data.api

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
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
}
