package com.specttre404.lastxwave.data.stats

import androidx.compose.runtime.Immutable

@Immutable
enum class CardTier(val displayName: String, val badgeColorHex: Long) {
    DIAMOND("DIAMOND", 0xFF00E5FF),
    PLATINUM("PLATINUM", 0xFFE2E8F0),
    GOLD("GOLD", 0xFFF59E0B),
    OBSIDIAN("OBSIDIAN", 0xFF64748B),
}

@Immutable
data class ArtistTradingCard(
    val artistName: String,
    val playCount: Long,
    val rank: Int,
    val tier: CardTier,
    val sharePercent: Int,
    val artworkUrl: String? = null,
    val badgeLabel: String = "Top Artist",
)

@Immutable
data class PraharRagaAura(
    val praharName: String,
    val ragaName: String,
    val timeSlot: String,
    val auraDescription: String,
    val moodColorHex: Long,
)

@Immutable
data class LocalPulseRecap(
    val totalMinutesListened: Long,
    val uniqueTracksCount: Long,
    val uniqueArtistsCount: Long,
    val dominantAura: PraharRagaAura,
    val tradingCards: List<ArtistTradingCard>,
)

object PraharRagaRecapEngine {

    fun classifyPraharRaga(peakHour: Int): PraharRagaAura {
        val h = peakHour.coerceIn(0, 23)
        return when (h) {
            in 4..7 -> PraharRagaAura(
                praharName = "Pratah (Dawn)",
                ragaName = "Raga Bhairav",
                timeSlot = "04:00 – 07:59",
                auraDescription = "Dawn Meditator — Calm, deep morning resonance",
                moodColorHex = 0xFFF59E0B,
            )
            in 8..11 -> PraharRagaAura(
                praharName = "Purvahna (Morning)",
                ragaName = "Raga Bilawal",
                timeSlot = "08:00 – 11:59",
                auraDescription = "Morning Momentum — Bright, focused daytime flow",
                moodColorHex = 0xFF10B981,
            )
            in 12..15 -> PraharRagaAura(
                praharName = "Madhyahna (Afternoon)",
                ragaName = "Raga Vrindavani Sarang",
                timeSlot = "12:00 – 15:59",
                auraDescription = "Midday Groove — Vibrant, sunlit rhythm",
                moodColorHex = 0xFF06B6D4,
            )
            in 16..19 -> PraharRagaAura(
                praharName = "Sayahna (Dusk)",
                ragaName = "Raga Yaman",
                timeSlot = "16:00 – 19:59",
                auraDescription = "Golden Hour Listener — Warm, melodic twilight",
                moodColorHex = 0xFFF43F5E,
            )
            in 20..23 -> PraharRagaAura(
                praharName = "Ratri (Night)",
                ragaName = "Raga Darbari Kanada",
                timeSlot = "20:00 – 23:59",
                auraDescription = "Night Owl Audiophile — Deep, immersive late-night acoustics",
                moodColorHex = 0xFFA855F7,
            )
            else -> PraharRagaAura(
                praharName = "Nishitha (Midnight)",
                ragaName = "Raga Malkauns",
                timeSlot = "00:00 – 03:59",
                auraDescription = "Midnight Echo — Hypnotic after-hours sanctuary",
                moodColorHex = 0xFF6366F1,
            )
        }
    }

    fun buildTradingCards(
        topArtists: List<com.specttre404.lastxwave.data.repository.HomeArtistItem>,
        totalPlays: Long,
    ): List<ArtistTradingCard> {
        if (topArtists.isEmpty()) return emptyList()
        val safeTotal = totalPlays.coerceAtLeast(1L)
        val cards = mutableListOf<ArtistTradingCard>()

        topArtists.take(10).forEachIndexed { index, item ->
            val rank = index + 1
            val share = ((item.playCount.toDouble() / safeTotal.toDouble()) * 100.0).toInt().coerceIn(1, 100)
            val tier = when {
                rank == 1 -> CardTier.DIAMOND
                rank in 2..3 -> CardTier.PLATINUM
                rank in 4..5 -> CardTier.GOLD
                else -> CardTier.OBSIDIAN
            }
            cards.add(
                ArtistTradingCard(
                    artistName = item.name,
                    playCount = item.playCount,
                    rank = rank,
                    tier = tier,
                    sharePercent = share,
                    artworkUrl = item.artworkUrl,
                    badgeLabel = "${tier.displayName} #${rank}",
                ),
            )
        }
        return cards
    }
}
