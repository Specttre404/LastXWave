package com.specttre404.lastxwave.playback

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

    const val MAX_SESSION_HISTORY = 100

    /**
     * Removes duplicate upcoming entries (strictly after [currentIndex]) while
     * preserving the active track, history prefix, and exact relative order.
     * Returns the deduplicated queue and count of removed duplicates.
     */
    fun deduplicateUpcoming(
        queue: List<PlayableTrack>,
        currentIndex: Int,
    ): Pair<List<PlayableTrack>, Int> {
        if (queue.isEmpty()) return emptyList<PlayableTrack>() to 0
        val splitIdx = currentIndex.coerceIn(0, queue.lastIndex)
        val seenKeys = HashSet<String>()
        val result = ArrayList<PlayableTrack>(queue.size)
        for (i in 0..splitIdx) {
            result.add(queue[i])
            seenKeys.add(dedupeKey(queue[i]))
        }
        var removed = 0
        for (i in (splitIdx + 1) until queue.size) {
            val item = queue[i]
            val key = dedupeKey(item)
            if (seenKeys.add(key)) {
                result.add(item)
            } else {
                removed++
            }
        }
        return result to removed
    }

    private fun dedupeKey(track: PlayableTrack): String {
        val id = track.videoId?.trim()
        return if (!id.isNullOrEmpty()) "id:$id" else "t:${track.title.trim().lowercase()}|${track.artist.trim().lowercase()}"
    }

    /**
     * Records played tracks in session history (consecutively deduped, newest first,
     * capped at [maxSize]).
     */
    fun appendSessionHistory(
        existing: List<PlayableTrack>,
        track: PlayableTrack,
        maxSize: Int = MAX_SESSION_HISTORY,
    ): List<PlayableTrack> {
        val newKey = dedupeKey(track)
        if (existing.firstOrNull()?.let(::dedupeKey) == newKey) return existing
        val next = ArrayList<PlayableTrack>(minOf(existing.size + 1, maxSize))
        next.add(track)
        for (item in existing) {
            if (next.size >= maxSize) break
            next.add(item)
        }
        return next
    }

    /**
     * Restores previously cleared upcoming tracks right after the active index.
     */
    fun restoreClearedUpcoming(
        currentQueue: List<PlayableTrack>,
        currentIndex: Int,
        restored: List<PlayableTrack>,
    ): List<PlayableTrack> {
        if (restored.isEmpty()) return currentQueue
        val insertAt = (currentIndex.coerceAtLeast(0) + 1).coerceAtMost(currentQueue.size)
        val merged = ArrayList<PlayableTrack>(currentQueue.size + restored.size)
        merged.addAll(currentQueue.subList(0, insertAt))
        merged.addAll(restored)
        if (insertAt < currentQueue.size) {
            merged.addAll(currentQueue.subList(insertAt, currentQueue.size))
        }
        return merged
    }
}
