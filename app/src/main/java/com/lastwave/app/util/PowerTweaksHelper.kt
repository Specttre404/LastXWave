package com.lastwave.app.util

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

    fun sanitizeShareUrl(rawUrl: String): String {
        return SafeExternalIntents.sanitizeTrackingUrl(rawUrl)
    }
}
