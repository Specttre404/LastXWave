package com.lastwave.app.playback

/**
 * Cohesive queue & radio filtering helpers extracted from [MusicPlayer].
 */
internal object MusicPlayerQueueOps {

    private val DISALLOWED_RADIO_KEYWORDS = listOf(
        "mashup", "mash up", "mash-up",
        "jukebox", "juke box",
        "mega mix", "megamix",
        "non stop", "nonstop", "non-stop",
        "all songs", "top songs", "audio jukebox",
        "full album", "full songs", "compilation",
        "slowed + reverb", "slowed and reverb", "slowed reverb",
        "bass boosted", "8d audio",
    )

    private val TITLE_CLEAN_PAREN_REGEX = Regex(
        """(?i)\s*[\(\[](feat\.|ft\.|official\s*(music)?\s*video|audio|lyrics|remastered?|hd|4k|visualizer)[^\)\]]*[\)\]]""",
    )
    private val TITLE_CLEAN_DASH_REGEX = Regex(
        """(?i)\s*-\s*(official\s*(music)?\s*video|audio|lyrics|remastered?).*""",
    )
    private val ARTIST_SPLIT_REGEX = Regex("""(?i)\s*(,|&|feat\.|ft\.|/|with)\s*""")
    private val SAFE_FILENAME_REGEX = Regex("[\\\\/:*?\"<>|]")
    private val NON_ALNUM_REGEX = Regex("[^a-zA-Z0-9 ]")

    fun isDisallowedRadioTitle(titleLower: String): Boolean =
        DISALLOWED_RADIO_KEYWORDS.any { titleLower.contains(it) }

    fun isSameCoreSong(titleLower: String, seedTitleLower: String): Boolean {
        if (titleLower == seedTitleLower) return true
        val cleanTitle = titleLower.replace(NON_ALNUM_REGEX, "").trim()
        val cleanSeed = seedTitleLower.replace(NON_ALNUM_REGEX, "").trim()
        if (cleanTitle == cleanSeed) return true
        if (cleanTitle.startsWith(cleanSeed) &&
            (cleanTitle.contains("remix") || cleanTitle.contains("lofi") ||
                cleanTitle.contains("version") || cleanTitle.contains("cover") ||
                cleanTitle.contains("reprise") || cleanTitle.contains("acoustic"))
        ) {
            return true
        }
        return false
    }

    fun cleanTrackTitle(raw: String): String =
        raw.replace(TITLE_CLEAN_PAREN_REGEX, "")
            .replace(TITLE_CLEAN_DASH_REGEX, "")
            .trim()

    fun cleanTrackArtist(raw: String): String =
        raw.split(ARTIST_SPLIT_REGEX).firstOrNull()?.trim() ?: raw.trim()

    fun sanitizeFilename(title: String): String =
        title.replace(SAFE_FILENAME_REGEX, "_").trim().ifBlank { "track" }
}
