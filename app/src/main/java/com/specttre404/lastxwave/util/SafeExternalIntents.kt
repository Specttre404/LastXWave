package com.specttre404.lastxwave.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URI
import java.util.Locale

/**
 * Security and privacy guard for external web URLs and intent launches.
 * Enforces HTTPS safety, strips tracking parameters, and prevents intent redirection / scheme injection.
 * Uses java.net.URI internally for pure JVM compatibility in unit tests.
 */
object SafeExternalIntents {

    private val FORBIDDEN_SCHEMES = setOf(
        "javascript", "file", "content", "intent", "data", "android-app",
    )

    private val TRACKING_PARAMS = setOf(
        "si", "feature", "utm_source", "utm_medium", "utm_campaign",
        "utm_term", "utm_content", "fbclid", "gclid", "igshid", "pp",
    )

    /**
     * Validates whether a given URL is a safe web destination.
     * Rejects forbidden schemes, non-web URIs, and malformed strings.
     */
    fun isSafeWebUrl(rawUrl: String?, allowHttp: Boolean = false): Boolean {
        if (rawUrl.isNullOrBlank()) return false
        val trimmed = rawUrl.trim()
        val lower = trimmed.lowercase(Locale.ROOT)

        if (FORBIDDEN_SCHEMES.any { lower.startsWith("$it:") || lower.startsWith("$it//") }) {
            return false
        }

        return try {
            val javaUri = URI(trimmed)
            val scheme = javaUri.scheme?.lowercase(Locale.ROOT)
            val host = javaUri.host

            if (scheme == null || host.isNullOrBlank()) {
                false
            } else if (scheme == "https") {
                true
            } else if (allowHttp && scheme == "http") {
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Sanitizes tracking query parameters (e.g. ?si=, utm_*, fbclid) from a URL.
     * Preserves media parameters such as v, list, index.
     */
    fun sanitizeTrackingUrl(rawUrl: String): String {
        if (rawUrl.isBlank()) return rawUrl
        return try {
            val trimmed = rawUrl.trim()
            val javaUri = URI(trimmed)
            val scheme = javaUri.scheme
            if (scheme.isNullOrBlank() || FORBIDDEN_SCHEMES.contains(scheme.lowercase(Locale.ROOT))) {
                return rawUrl
            }

            val query = javaUri.rawQuery ?: return rawUrl
            if (query.isBlank()) return rawUrl

            val params = query.split("&")
            val newParams = mutableListOf<String>()
            var modified = false

            for (param in params) {
                val key = param.substringBefore("=").lowercase(Locale.ROOT)
                if (TRACKING_PARAMS.contains(key)) {
                    modified = true
                } else {
                    newParams.add(param)
                }
            }

            if (!modified) return rawUrl

            val newQuery = newParams.joinToString("&")
            URI(
                javaUri.scheme,
                javaUri.userInfo,
                javaUri.host,
                javaUri.port,
                javaUri.path,
                if (newQuery.isEmpty()) null else newQuery,
                javaUri.fragment,
            ).toString()
        } catch (_: Exception) {
            rawUrl
        }
    }

    /**
     * Validates, sanitizes, and safely launches an external web URL via Intent.ACTION_VIEW.
     * Returns true if successfully launched, false otherwise.
     */
    fun openSafeWebUrl(
        context: Context,
        rawUrl: String?,
        sanitize: Boolean = true,
        allowHttp: Boolean = false,
    ): Boolean {
        if (rawUrl.isNullOrBlank()) return false
        val candidate = if (sanitize) sanitizeTrackingUrl(rawUrl) else rawUrl

        if (!isSafeWebUrl(candidate, allowHttp = allowHttp)) {
            return false
        }

        return try {
            val targetUri = Uri.parse(candidate.trim())
            val intent = Intent(Intent.ACTION_VIEW, targetUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
