package com.specttre404.lastxwave.playback

/**
 * Controls how Infinite Radio Auto-Queue selects upcoming candidates.
 */
enum class RadioDiscoveryBias(val id: String, val algoLabel: String, val desc: String) {
    COMFORT_BOPS("comfort", "Comfort Bops", "Stays close to your familiar artists & vibes"),
    DEEP_CUTS("deep_cuts", "Deep Cuts", "Swaps mainstream repeats for rare gems"),
    FRESH_DROPS("fresh_drops", "Fresh Drops", "Pushes brand-new artists outside your loop");

    companion object {
        fun fromId(raw: String?): RadioDiscoveryBias =
            entries.firstOrNull { it.id == raw } ?: COMFORT_BOPS
    }
}

data class RadioCandidate(
    val id: String,
    val title: String,
    val artist: String,
    val familiarityScore: Float, // 0f = brand new, 1f = heavily played
    val freshnessScore: Float, // 0f = old catalog, 1f = fresh drop
    val baseAffinity: Float, // 0f..1f seed similarity
)

/**
 * Pure deterministic Infinite Radio ranker honoring [RadioDiscoveryBias].
 */
fun rankRadioCandidates(
    candidates: List<RadioCandidate>,
    bias: RadioDiscoveryBias,
    excludeIds: Set<String> = emptySet(),
): List<RadioCandidate> {
    if (candidates.isEmpty()) return emptyList()
    return candidates
        .asSequence()
        .filter { it.id !in excludeIds }
        .distinctBy { it.id }
        .sortedByDescending { c ->
            val fam = c.familiarityScore.coerceIn(0f, 1f)
            val fresh = c.freshnessScore.coerceIn(0f, 1f)
            val aff = c.baseAffinity.coerceIn(0f, 1f)
            when (bias) {
                RadioDiscoveryBias.COMFORT_BOPS -> aff * 0.45f + fam * 0.45f + fresh * 0.10f
                RadioDiscoveryBias.DEEP_CUTS -> aff * 0.40f + (1f - fam) * 0.55f + (1f - fresh) * 0.05f
                RadioDiscoveryBias.FRESH_DROPS -> aff * 0.30f + fresh * 0.55f + (1f - fam) * 0.15f
            }
        }
        .toList()
}
