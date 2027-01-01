package com.specttre404.lastxwave.data.music.providers

import android.content.Context
import dagger.Lazy
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import javax.inject.Inject
import javax.inject.Singleton

data class ProviderHealthResult(
    val providerName: String,
    val endpointUrl: String,
    val isReachable: Boolean,
    val statusCode: Int,
    val latencyMs: Long,
)

@Singleton
class ProviderStatusTester @Inject constructor(
    @ApplicationContext private val context: Context,
    private val okHttpClient: Lazy<OkHttpClient>,
) {
    suspend fun testAllProviders(): List<ProviderHealthResult> = coroutineScope {
        val tasks = listOf(
            async { probeEndpoint("Internet Archive", "https://archive.org/advancedsearch.php?q=mediatype:audio&rows=1&output=json") },
            async { probeEndpoint("Radio Paradise FLAC", "https://api.radioparadise.com/api/now_playing?chan=0") },
            async { probeEndpoint("Radio Browser HTTPS", "https://de1.api.radio-browser.info/json/servers") },
            async { probeEndpoint("JioSaavn API", "https://www.jiosaavn.com/api.php?__call=search.getResults&_format=json&q=test") },
            async { probeEndpoint("YouTube InnerTube", "https://www.youtube.com/generate_204") },
            async { probeEndpoint("LRCLIB Lyrics", "https://lrclib.net/api/search?q=test") },
        )
        tasks.map { it.await() }
    }

    suspend fun generateDiagnosticSummary(): String = withContext(Dispatchers.IO) {
        val results = testAllProviders()
        val sb = StringBuilder()
        sb.appendLine("=== AUDIO PROVIDERS HEALTH DIAGNOSTICS ===")
        results.forEach { res ->
            val status = if (res.isReachable) "ONLINE (${res.statusCode})" else "OFFLINE (${res.statusCode})"
            sb.appendLine("• ${res.providerName.padEnd(20)} | $status | ${res.latencyMs} ms")
        }
        sb.toString()
    }

    private suspend fun probeEndpoint(name: String, url: String): ProviderHealthResult = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        try {
            val request = Request.Builder()
                .url(url)
                .head()
                .header("User-Agent", "LastXWave/Android")
                .build()
            val client = okHttpClient.get()
            client.newCall(request).execute().use { response ->
                val latency = System.currentTimeMillis() - start
                ProviderHealthResult(
                    providerName = name,
                    endpointUrl = url,
                    isReachable = response.isSuccessful || response.code in 200..399,
                    statusCode = response.code,
                    latencyMs = latency,
                )
            }
        } catch (_: Exception) {
            val latency = System.currentTimeMillis() - start
            ProviderHealthResult(
                providerName = name,
                endpointUrl = url,
                isReachable = false,
                statusCode = -1,
                latencyMs = latency,
            )
        }
    }
}
