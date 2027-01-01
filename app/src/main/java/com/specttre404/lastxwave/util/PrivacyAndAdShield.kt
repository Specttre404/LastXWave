package com.specttre404.lastxwave.util

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import java.net.URI

data class BlockedDomainEntry(
    val host: String,
    val sanitizedPath: String,
    val timestampMs: Long,
)

object PrivacyAndAdShield {

    const val MAX_BLOCKED_LOG = 50

    private val _blockedCount = MutableStateFlow(0)
    val blockedCount: StateFlow<Int> = _blockedCount.asStateFlow()

    private val blockedLogLock = Any()
    private val _blockedDomainLog = MutableStateFlow<List<BlockedDomainEntry>>(emptyList())
    val blockedDomainLog: StateFlow<List<BlockedDomainEntry>> = _blockedDomainLog.asStateFlow()

    fun incrementBlockedCount() {
        _blockedCount.value += 1
    }

    fun recordBlockedUrl(url: String, timestampMs: Long = System.currentTimeMillis()) {
        if (url.isBlank()) return
        val stripped = stripTrackingParams(url).substringBefore('?').substringBefore('#')
        val uri = runCatching { URI.create(stripped) }.getOrNull()
        val host = redactSensitiveData(uri?.host?.lowercase()?.takeIf { it.isNotBlank() } ?: stripped.take(64))
        val path = redactSensitiveData(uri?.path?.ifBlank { "/" } ?: "/").take(96)
        val entry = BlockedDomainEntry(host = host, sanitizedPath = path, timestampMs = timestampMs)
        synchronized(blockedLogLock) {
            val next = buildList(MAX_BLOCKED_LOG) {
                add(entry)
                val existing = _blockedDomainLog.value
                val takeCount = (MAX_BLOCKED_LOG - 1).coerceAtMost(existing.size)
                for (i in 0 until takeCount) add(existing[i])
            }
            _blockedDomainLog.value = next
        }
    }

    fun clearBlockedDomainLog() {
        synchronized(blockedLogLock) {
            _blockedDomainLog.value = emptyList()
        }
    }

    private val BLOCKED_HOSTS = setOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "adservice.google.com",
        "google-analytics.com",
        "analytics.google.com",
        "app-measurement.com",
        "firebaselogging.googleapis.com",
        "crashlyticsreports-pa.googleapis.com",
        "ads.youtube.com",
        "pagead2.googlesyndication.com",
        "tpc.googlesyndication.com",
        "ad.doubleclick.net",
        "stats.g.doubleclick.net",
        "pixel.advertising.com",
        "adsrvr.org",
        "scorecardresearch.com",
        "taboola.com",
        "outbrain.com",
        "mixpanel.com",
        "segment.io",
        "amplitude.com",
        "branch.io",
    )

    private val BLOCKED_PATH_PREFIXES = listOf(
        "/pagead/",
        "/ptracking",
        "/api/stats/ads",
        "/api/stats/qoe",
        "/api/stats/atr",
        "/youtubei/v1/log_event",
        "/youtubei/v1/feedback",
    )

    private val ALLOWED_PASS_THROUGH = listOf(
        "/youtubei/v1/player",
        "/youtubei/v1/browse",
        "/youtubei/v1/search",
        "/youtubei/v1/next",
        "/videoplayback",
    )

    fun isBlockedAdOrTrackerUrl(url: String): Boolean {
        if (url.isBlank()) return false
        val uri = runCatching { URI.create(url) }.getOrNull() ?: return false
        val host = uri.host?.lowercase() ?: return false
        val path = uri.path?.lowercase() ?: ""

        if (ALLOWED_PASS_THROUGH.any { path.startsWith(it) }) {
            return false
        }

        if (BLOCKED_HOSTS.any { host == it || host.endsWith(".$it") }) {
            return true
        }

        if (BLOCKED_PATH_PREFIXES.any { path.startsWith(it) }) {
            return true
        }

        return false
    }

    private val TRACKING_PARAMS = setOf(
        "si", "pp", "igsh", "igshid", "ref", "ref_src", "s", "t", "spm", "mkt_tok", "vero_id",
        "utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content", "utm_id",
        "fbclid", "gclid", "dclid", "yclid", "mc_cid", "mc_eid", "adurl", "feature",
    )

    fun stripTrackingParams(url: String): String {
        if (url.isBlank() || !url.contains("?")) return url
        if (url.contains("googlevideo.com") || url.contains("videoplayback")) return url

        val uri = runCatching { URI.create(url) }.getOrNull() ?: return url
        val query = uri.rawQuery ?: return url
        val params = query.split("&")
        val filtered = params.filter { param ->
            val key = param.substringBefore("=").lowercase()
            !TRACKING_PARAMS.contains(key) && !key.startsWith("utm_")
        }

        if (filtered.size == params.size) return url

        val newQuery = filtered.joinToString("&")
        val base = url.substringBefore("?")
        return if (newQuery.isEmpty()) base else "$base?$newQuery"
    }

    private val SENSITIVE_PATTERNS = listOf(
        Regex("""Bearer\s+[A-Za-z0-9._~+/-]+=*""", RegexOption.IGNORE_CASE),
        Regex("""x-api-key:\s*[A-Za-z0-9._~+/-]+""", RegexOption.IGNORE_CASE),
        Regex("""x-goog-api-key:\s*[A-Za-z0-9._~+/-]+""", RegexOption.IGNORE_CASE),
        Regex("""AIza[0-9A-Za-z_-]{20,}"""),
        Regex("""sk-[0-9A-Za-z_-]{16,}"""),
        Regex("""sk-ant-[0-9A-Za-z_-]{16,}"""),
        Regex("""gsk_[0-9A-Za-z_-]{16,}"""),
        Regex("""ghp_[0-9A-Za-z_-]{16,}"""),
        Regex("""github_pat_[0-9A-Za-z_-]{16,}"""),
        Regex("""api_key=[^&\s]+""", RegexOption.IGNORE_CASE),
        Regex("""key=[^&\s]+""", RegexOption.IGNORE_CASE),
        Regex("""Authorization:\s*[^&\s]+""", RegexOption.IGNORE_CASE),
    )

    fun redactSensitiveData(text: String): String {
        if (text.isBlank()) return text
        var result = text
        for (pattern in SENSITIVE_PATTERNS) {
            result = pattern.replace(result, "[REDACTED]")
        }
        return result
    }
}

class AdAndTrackerShieldInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val urlString = originalRequest.url.toString()

        if (PrivacyAndAdShield.isBlockedAdOrTrackerUrl(urlString)) {
            PrivacyAndAdShield.incrementBlockedCount()
            PrivacyAndAdShield.recordBlockedUrl(urlString)
            return Response.Builder()
                .request(originalRequest)
                .protocol(Protocol.HTTP_1_1)
                .code(204)
                .message("No Content")
                .body("".toResponseBody(null))
                .build()
        }

        val cleanedUrl = PrivacyAndAdShield.stripTrackingParams(urlString)
        val requestToUse = if (cleanedUrl != urlString && originalRequest.method.equals("GET", ignoreCase = true)) {
            originalRequest.newBuilder().url(cleanedUrl).build()
        } else {
            originalRequest
        }

        return chain.proceed(requestToUse)
    }
}
