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
}
