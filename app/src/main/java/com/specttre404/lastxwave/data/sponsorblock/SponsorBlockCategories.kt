package com.specttre404.lastxwave.data.sponsorblock

/**
 * Granular SponsorBlock skip categories supported by LastXWave.
 */
enum class SponsorBlockCategory(val apiId: String, val label: String) {
    SPONSOR("sponsor", "Paid Plugs"),
    SELF_PROMO("selfpromo", "Self-Promo"),
    MUSIC_OFFTOPIC("music_offtopic", "Non-Music Fluff"),
    INTRO("intro", "Dead Intro"),
    OUTRO("outro", "Outro Drift"),
    INTERACTION("interaction", "Like/Sub Begs");

    companion object {
        val DEFAULT_ENABLED_IDS: Set<String> = setOf(
            MUSIC_OFFTOPIC.apiId,
            SPONSOR.apiId,
            SELF_PROMO.apiId,
            INTRO.apiId,
            OUTRO.apiId,
        )

        val ALL_API_IDS: List<String> = entries.map { it.apiId }

        fun filterEnabledSegments(
            segments: List<SkipSegment>,
            enabledCategoryIds: Set<String>,
        ): List<SkipSegment> {
            if (segments.isEmpty() || enabledCategoryIds.isEmpty()) return emptyList()
            return segments.filter { it.category in enabledCategoryIds }
        }

        /**
         * Formats cumulative fluff time skipped into crisp mm:ss (or Xh Ym ss once >= 1 hour).
         */
        fun formatTimeSaved(totalMs: Long): String {
            val safeSeconds = (totalMs.coerceAtLeast(0L) / 1_000L)
            val hours = safeSeconds / 3_600L
            val minutes = (safeSeconds % 3_600L) / 60L
            val seconds = safeSeconds % 60L
            return if (hours > 0L) {
                "%dh %02dm %02ds".format(hours, minutes, seconds)
            } else {
                "%02d:%02d".format(minutes, seconds)
            }
        }
    }
}
