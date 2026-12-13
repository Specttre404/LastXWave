package com.lastwave.app.util

import java.util.Locale

enum class StartPageOption(val id: String, val label: String, val tabIndex: Int) {
    FEED("feed", "Feed", 0),
    DISCOVER("discover", "Discover", 1),
    PLAYLISTS("playlists", "Playlists", 2),
    DOWNLOADS("downloads", "Downloads", 3);

    companion object {
        fun fromId(id: String?): StartPageOption = entries.firstOrNull { it.id == id } ?: FEED
    }
}

enum class ListCoverSize(val id: String, val label: String, val dpSize: Int) {
    COMPACT("compact", "Compact", 48),
    STANDARD("standard", "Standard", 56),
    LARGE("large", "Large", 68);

    companion object {
        fun fromId(id: String?): ListCoverSize = entries.firstOrNull { it.id == id } ?: STANDARD
    }
}

object PowerTweaksHelper {

    private val TrackingParams = setOf(
        "si", "pp", "feature", "fbclid", "igshid", "ref", "source",
    )

    fun sanitizeShareUrl(rawUrl: String): String {
        if (rawUrl.isBlank()) return rawUrl
        val isTargetHost = rawUrl.contains("youtube", ignoreCase = true) ||
            rawUrl.contains("youtu.be", ignoreCase = true) ||
            rawUrl.contains("spotify", ignoreCase = true) ||
            rawUrl.contains("last.fm", ignoreCase = true)
        if (!isTargetHost || !rawUrl.contains("?")) return rawUrl

        val base = rawUrl.substringBefore("?")
        val query = rawUrl.substringAfter("?")
        val params = query.split("&").filter { param ->
            val key = param.substringBefore("=").lowercase(Locale.ROOT)
            key !in TrackingParams && !key.startsWith("utm_")
        }

        return if (params.isEmpty()) base else "$base?${params.joinToString("&")}"
    }
}
