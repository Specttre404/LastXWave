package com.specttre404.lastxwave.data.playlist

import androidx.compose.runtime.Immutable
import com.specttre404.lastxwave.data.generate.GeneratedTrack

@Immutable
data class SmartCrateCriteria(
    val title: String = "Smart Crate",
    val moodOrTagKeywords: Set<String> = emptySet(),
    val artistInclude: String = "",
    val minPlayCount: Int = 0,
    val maxSkipCount: Int = 2,
    val unplayedOnly: Boolean = false,
    val losslessOnly: Boolean = false,
    val maxTracks: Int = 35,
)

@Immutable
data class CrateCandidateTrack(
    val title: String,
    val artist: String,
    val album: String? = null,
    val tags: Set<String> = emptySet(),
    val playCount: Int = 0,
    val skipCount: Int = 0,
    val isLossless: Boolean = false,
    val artworkUrl: String? = null,
    val url: String = "",
)

object SmartCrateBuilder {

    fun buildCrate(pool: List<CrateCandidateTrack>, criteria: SmartCrateCriteria): List<GeneratedTrack> {
        if (pool.isEmpty()) return emptyList()

        val filtered = pool.filter { candidate ->
            if (candidate.skipCount > criteria.maxSkipCount) return@filter false

            if (criteria.unplayedOnly && candidate.playCount > 0) return@filter false
            if (!criteria.unplayedOnly && criteria.minPlayCount > 0 && candidate.playCount < criteria.minPlayCount) return@filter false

            if (criteria.losslessOnly && !candidate.isLossless) return@filter false

            if (criteria.artistInclude.isNotBlank() && !candidate.artist.contains(criteria.artistInclude, ignoreCase = true)) {
                return@filter false
            }

            if (criteria.moodOrTagKeywords.isNotEmpty()) {
                val matchesTag = criteria.moodOrTagKeywords.any { kw ->
                    candidate.tags.any { t -> t.contains(kw, ignoreCase = true) } ||
                        candidate.title.contains(kw, ignoreCase = true) ||
                        candidate.album?.contains(kw, ignoreCase = true) == true
                }
                if (!matchesTag) return@filter false
            }

            true
        }

        val deduplicated = filtered.distinctBy { "${it.title.lowercase().trim()}|${it.artist.lowercase().trim()}" }
        val capped = deduplicated.take(criteria.maxTracks)

        return capped.map { candidate ->
            GeneratedTrack(
                name = candidate.title,
                artist = candidate.artist,
                album = candidate.album,
                artworkUrl = candidate.artworkUrl,
                url = candidate.url,
            )
        }
    }
}
