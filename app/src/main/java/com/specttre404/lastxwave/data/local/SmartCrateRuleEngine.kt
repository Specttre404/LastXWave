package com.specttre404.lastxwave.data.local

import kotlinx.serialization.Serializable

@Serializable
enum class SmartCratePreset(
    val id: String,
    val title: String,
    val subtitle: String,
) {
    UNSPUN_OFFLINE_FLACS(
        id = "unspun_offline_flacs",
        title = "Unspun Lossless Vault",
        subtitle = "Local FLAC heat waiting for its first spin",
    ),
    HEAVY_ROTATION_MONTH(
        id = "heavy_rotation_month",
        title = "20× Monthly Burners",
        subtitle = "Top tracks spun 20+ times in the last 30 days",
    ),
    ADDED_LAST_7_DAYS(
        id = "added_last_7_days",
        title = "Fresh 7-Day Stash",
        subtitle = "Newest drops pulled into your vault this week",
    ),
    HI_RES_24_BIT(
        id = "hi_res_24_bit",
        title = "24-Bit Studio Heat",
        subtitle = "24-bit or >48 kHz master-grade audio files",
    ),
    SHORT_BOPS_UNDER_3M(
        id = "short_bops_under_3m",
        title = "Quick Hits <3m",
        subtitle = "Punchy under-3-minute tracks for instant vibes",
    );

    companion object {
        fun fromId(raw: String?): SmartCratePreset =
            entries.firstOrNull { it.id == raw } ?: UNSPUN_OFFLINE_FLACS
    }
}

@Serializable
data class SmartCrateRule(
    val preset: SmartCratePreset,
    val minPlays30d: Int = 20,
    val maxDurationMs: Long = 179_999L,
)

data class SmartCrateTrackCandidate(
    val key: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val artworkUrl: String? = null,
    val filePathOrUri: String? = null,
    val videoId: String? = null,
    val formatBadge: String = "",
    val isLocalOrDownloaded: Boolean = false,
    val bitDepth: Int = 16,
    val sampleRateHz: Int = 44_100,
    val durationMs: Long = 0L,
    val playCount: Int = 0,
    val playCountLast30d: Int = 0,
    val addedAtMs: Long = 0L,
    val skipCount: Int = 0,
    val lastPlayedMs: Long = 0L,
    val releaseYear: Int = 0,
    val genre: String = "",
)

object SmartCrateRuleEngine {

    const val SEVEN_DAYS_MS = 7L * 24L * 60L * 60L * 1000L

    fun evaluateSmartCrate(
        preset: SmartCratePreset,
        candidates: List<SmartCrateTrackCandidate>,
        nowMs: Long = System.currentTimeMillis(),
    ): List<SmartCrateTrackCandidate> {
        if (candidates.isEmpty()) return emptyList()
        val deduped = candidates.distinctBy { it.key }
        return when (preset) {
            SmartCratePreset.UNSPUN_OFFLINE_FLACS -> deduped
                .filter { c ->
                    val isFlac = c.formatBadge.contains("flac", ignoreCase = true) ||
                        c.filePathOrUri?.endsWith(".flac", ignoreCase = true) == true
                    c.isLocalOrDownloaded && isFlac && c.playCount == 0
                }
                .sortedByDescending { it.addedAtMs }

            SmartCratePreset.HEAVY_ROTATION_MONTH -> deduped
                .filter { it.playCountLast30d >= 20 }
                .sortedWith(
                    compareByDescending<SmartCrateTrackCandidate> { it.playCountLast30d }
                        .thenByDescending { it.playCount },
                )

            SmartCratePreset.ADDED_LAST_7_DAYS -> {
                val cutoff = nowMs - SEVEN_DAYS_MS
                deduped
                    .filter { it.addedAtMs in cutoff..nowMs }
                    .sortedByDescending { it.addedAtMs }
            }

            SmartCratePreset.HI_RES_24_BIT -> deduped
                .filter { it.bitDepth >= 24 || it.sampleRateHz > 48_000 }
                .sortedWith(
                    compareByDescending<SmartCrateTrackCandidate> { it.bitDepth }
                        .thenByDescending { it.sampleRateHz },
                )

            SmartCratePreset.SHORT_BOPS_UNDER_3M -> deduped
                .filter { it.durationMs in 1L..179_999L }
                .sortedBy { it.durationMs }
        }
    }

    /**
     * Evaluates declarative custom Smart Playlist rules across codec, bit depth,
     * sample rate, play/skip counts, last-played recency, duration, release year,
     * genre, folder, and Official/Unofficial catalog classification.
     */
    fun evaluateCustomRuleSet(
        rules: SmartPlaylistRuleSet,
        candidates: List<SmartCrateTrackCandidate>,
        nowMs: Long = System.currentTimeMillis(),
    ): List<SmartCrateTrackCandidate> {
        if (candidates.isEmpty()) return emptyList()
        return candidates.distinctBy { it.key }.filter { c ->
            val fmtOk = rules.codecs.isEmpty() || rules.codecs.any { c.formatBadge.contains(it, ignoreCase = true) }
            val bitOk = c.bitDepth >= rules.minBitDepth
            val rateOk = c.sampleRateHz >= rules.minSampleRateHz
            val playOk = c.playCount in rules.minPlayCount..rules.maxPlayCount
            val skipOk = c.skipCount <= rules.maxSkipCount
            val durOk = c.durationMs <= 0L || c.durationMs in rules.minDurationMs..rules.maxDurationMs
            val yearOk = c.releaseYear == 0 || c.releaseYear in rules.minYear..rules.maxYear
            val genreOk = rules.genres.isEmpty() || rules.genres.any { c.genre.equals(it, ignoreCase = true) }
            val folderOk = rules.folderPrefix.isBlank() || c.filePathOrUri.orEmpty().startsWith(rules.folderPrefix, ignoreCase = true)
            val recencyOk = rules.maxDaysSinceLastPlayed == null || c.lastPlayedMs <= 0L ||
                (nowMs - c.lastPlayedMs) <= rules.maxDaysSinceLastPlayed * 24L * 60L * 60L * 1000L
            val variant = UnofficialCatalogClassifier.classify(c.title, c.album, c.filePathOrUri.orEmpty())
            val variantOk = rules.allowedVariants.isEmpty() || variant in rules.allowedVariants
            fmtOk && bitOk && rateOk && playOk && skipOk && durOk && yearOk && genreOk && folderOk && recencyOk && variantOk
        }
    }
}

@Serializable
data class SmartPlaylistRuleSet(
    val name: String,
    val codecs: Set<String> = emptySet(),
    val minBitDepth: Int = 0,
    val minSampleRateHz: Int = 0,
    val minPlayCount: Int = 0,
    val maxPlayCount: Int = Int.MAX_VALUE,
    val maxSkipCount: Int = Int.MAX_VALUE,
    val maxDaysSinceLastPlayed: Int? = null,
    val minDurationMs: Long = 0L,
    val maxDurationMs: Long = Long.MAX_VALUE,
    val minYear: Int = 0,
    val maxYear: Int = 9999,
    val genres: Set<String> = emptySet(),
    val folderPrefix: String = "",
    val allowedVariants: Set<CatalogVariant> = setOf(CatalogVariant.OFFICIAL),
)
