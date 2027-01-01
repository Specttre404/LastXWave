package com.specttre404.lastxwave.data.charts

import com.specttre404.lastxwave.data.filter.AiMusicShield
import com.specttre404.lastxwave.data.generate.GeneratedTrack
import com.specttre404.lastxwave.data.local.HyperLocalRegion
import com.specttre404.lastxwave.data.music.InnerTubeMusicApi
import com.specttre404.lastxwave.util.runCatchingCancellable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HyperLocalChartsRepository @Inject constructor(
    private val innerTube: InnerTubeMusicApi,
    private val jioSaavnApi: com.specttre404.lastxwave.data.jiosaavn.JioSaavnApi,
    private val aiMusicShield: AiMusicShield,
) {
    suspend fun fetchRegionalCharts(region: HyperLocalRegion, limit: Int = 20): List<GeneratedTrack> =
        withContext(Dispatchers.IO) {
            runCatchingCancellable {
                val rawTracks = if (region.isIndiaRegional) {
                    val saavnResult = runCatchingCancellable {
                        jioSaavnApi.searchTracks(region.queryHint)
                    }.getOrDefault(emptyList())

                    if (saavnResult.isNotEmpty()) {
                        saavnResult.map { s ->
                            GeneratedTrack(
                                name = s.title,
                                artist = s.artist,
                                album = s.album,
                                artworkUrl = s.artworkUrl,
                                url = s.playbackUrl.orEmpty(),
                            )
                        }
                    } else {
                        fetchInnerTubeRegion(region.queryHint, limit * 2)
                    }
                } else {
                    fetchInnerTubeRegion(region.queryHint, limit * 2)
                }

                rawTracks
                    .filterNot { aiMusicShield.isAiTrack(it.name, it.artist, it.album) }
                    .distinctBy { "${it.name.trim().lowercase()}|${it.artist.trim().lowercase()}" }
                    .take(limit)
            }.getOrDefault(emptyList())
        }

    private suspend fun fetchInnerTubeRegion(queryHint: String, limit: Int): List<GeneratedTrack> {
        val ytTracks = innerTube.searchSongs(queryHint, limit = limit)
        return ytTracks.map { yt ->
            GeneratedTrack(
                name = yt.title,
                artist = yt.artist,
                album = yt.album,
                artworkUrl = yt.artworkUrl,
                url = "https://music.youtube.com/watch?v=${yt.videoId}",
            )
        }
    }
}
