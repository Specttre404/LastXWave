@file:OptIn(UnstableApi::class)

package com.specttre404.lastxwave.playback

import com.specttre404.lastxwave.playback.MusicPlayer.Companion.DISCOVER_QUEUE_BATCH_SIZE
import com.specttre404.lastxwave.playback.MusicPlayer.Companion.DISCOVER_QUEUE_REFILL_THRESHOLD
import com.specttre404.lastxwave.playback.MusicPlayer.Companion.RADIO_QUEUE_BATCH_SIZE
import com.specttre404.lastxwave.playback.MusicPlayer.Companion.RADIO_QUEUE_REFILL_THRESHOLD
import com.specttre404.lastxwave.playback.MusicPlayer.Companion.NEXT_TRACK_PREFETCH_BYTES
import com.specttre404.lastxwave.playback.MusicPlayer.Companion.NEXT_TRACK_PREFETCH_DELAY_MS
import com.specttre404.lastxwave.playback.MusicPlayer.Companion.CURRENT_TRACK_CACHE_START_DELAY_MS
import com.specttre404.lastxwave.playback.MusicPlayer.Companion.CURRENT_TRACK_CACHE_CHUNK_BYTES
import com.specttre404.lastxwave.playback.MusicPlayer.Companion.CURRENT_TRACK_CACHE_CHUNK_DELAY_MS
import com.specttre404.lastxwave.playback.MusicPlayer.Companion.CURRENT_TRACK_CACHE_MAX_BYTES
import com.specttre404.lastxwave.playback.MusicPlayer.Companion.CURRENT_TRACK_CACHE_MAX_SKIP_WINDOWS
import com.specttre404.lastxwave.playback.MusicPlayer.ResolvedStream

import android.content.Context
import android.content.Intent
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.SystemClock
import androidx.annotation.MainThread
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.Cache
import android.os.Handler
import java.util.ArrayList
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.drm.DrmSessionManager
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import com.specttre404.lastxwave.data.discover.DiscoverRepository
import com.specttre404.lastxwave.data.generate.GeneratedTrack
import com.specttre404.lastxwave.data.generate.youtubeVideoIdOrNull
import com.specttre404.lastxwave.data.local.MiscSettings
import com.specttre404.lastxwave.data.local.EqualizerPreferences
import com.specttre404.lastxwave.data.local.SettingsPreferences
import com.specttre404.lastxwave.data.local.db.DownloadedTrackEntity
import com.specttre404.lastxwave.data.music.InnerTubeMusicApi
import com.specttre404.lastxwave.data.music.ConfirmedUnplayableMediaException
import com.specttre404.lastxwave.data.music.YouTubeAudioStream
import com.specttre404.lastxwave.data.music.YOUTUBE_WEB_USER_AGENT
import com.specttre404.lastxwave.data.lossless.LosslessAudioStream
import com.specttre404.lastxwave.data.lossless.LosslessMusicApi
import com.specttre404.lastxwave.data.plugin.ModulePlaybackResolver
import com.specttre404.lastxwave.data.plugin.ModuleDrmFactory
import com.specttre404.lastxwave.data.plugin.SegmentedDashBridge
import com.specttre404.lastxwave.data.plugin.stableCacheKey
import kotlinx.coroutines.flow.first
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.isActive
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.util.concurrent.CompletableFuture
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.yield
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton
import java.util.concurrent.atomic.AtomicLong
import kotlin.random.Random


internal fun MusicPlayer.enrichUpcomingQueue(currentIndex: Int) {
    queueEnrichmentJob?.cancel()
    queueEnrichmentJob = applicationScope.launch {
        val targetIndices = withContext(Dispatchers.Main.immediate) {
            val list = mutableListOf<Int>()
            for (i in (currentIndex + 1) until minOf(currentIndex + 3, player.mediaItemCount)) {
                list.add(i)
            }
            if (player.shuffleModeEnabled) {
                val next = player.nextMediaItemIndex
                if (next != C.INDEX_UNSET && next !in list && next in 0 until player.mediaItemCount) {
                    list.add(0, next)
                }
            }
            list
        }
        data class PendingEnrich(val index: Int, val original: PlayableTrack, val expectedMediaId: String)
        val pending = targetIndices.mapNotNull { index ->
            val original = withContext(Dispatchers.Main.immediate) {
                if (index >= player.mediaItemCount) null else player.getMediaItemAt(index).toPlayableTrack()
            } ?: return@mapNotNull null
            if (original.playbackUrl != null || (!original.videoId.isNullOrBlank() && !original.artworkUrl.isNullOrBlank())) return@mapNotNull null
            PendingEnrich(
                index = index,
                original = original,
                expectedMediaId = original.videoId ?: "query:${original.artist.lowercase()}|${original.title.lowercase()}",
            )
        }
        if (pending.isEmpty()) return@launch
        coroutineScope {
            pending.forEach { item ->
                launch(Dispatchers.IO) {
                    val enriched = try {
                        matchMetadata(item.original)
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        return@launch
                    }
                    val expectedMediaId = item.expectedMediaId
                    val index = item.index
                    withContext(Dispatchers.Main.immediate) {
                        val queuedItem = if (index in 0 until player.mediaItemCount) player.getMediaItemAt(index) else null
                        if (index != player.currentMediaItemIndex && queuedItem?.mediaId == expectedMediaId) {
                            val prepared = queuedItem.localConfiguration
                                ?.customCacheKey
                                ?.let(preparedStreams::get)
                                ?.takeUnless { it.isExpired() }
                                ?.takeIf { stream ->
                                    val streamVideoId = stream.youtubeCandidate?.videoId
                                    streamVideoId == null || enriched.videoId == null || streamVideoId == enriched.videoId
                                }
                            player.replaceMediaItem(index, enriched.toMediaItem(prepared))
                        }
                    }
                }
            }
        }
    }
}


/**
 * Pre-resolves a useful opening window of the upcoming track into the disk
 * cache. This reduces transition stalls without downloading the full track
 * or competing indefinitely with current playback.
 */
@MainThread
internal fun MusicPlayer.preloadNextQueueItem(currentIndex: Int) {
    val nextIndex = if (player.shuffleModeEnabled) player.nextMediaItemIndex else currentIndex + 1
    if (nextIndex == C.INDEX_UNSET || nextIndex !in 0 until player.mediaItemCount) return
    val nextItem = player.getMediaItemAt(nextIndex)
    if (nextItem.localConfiguration?.uri?.scheme != "lastwave") return
    preloadNextTrack(nextIndex, nextItem.toPlayableTrack())
}

internal fun MusicPlayer.preloadNextTrack(nextIndex: Int, nextTrack: PlayableTrack?) {
    if (nextTrack == null) return
    val nextVid = nextTrack.videoId
    if (!nextVid.isNullOrBlank() && sponsorBlockEnabled && !skipSegmentsCache.containsKey(nextVid)) {
        applicationScope.launch(Dispatchers.IO) {
            val _ = runCatching {
                val segments = sponsorBlockRepository.getSkipSegments(nextVid)
                if (segments.isNotEmpty()) skipSegmentsCache[nextVid] = segments
            }
        }
    }
    if (nextTrack.playbackUrl != null) return
    if (cachedMiscSettings.wifiOnlyPrefetch) {
        val cm = appContext.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
        val onWifi = cm?.getNetworkCapabilities(cm.activeNetwork)
            ?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) == true
        if (!onWifi) return
    }
    warmArtwork(nextTrack)
    val expectedQueueKey = nextTrack.queueKey()
    preloadJob?.cancel()
    preloadJob = applicationScope.launch(Dispatchers.IO) {
        delay(NEXT_TRACK_PREFETCH_DELAY_MS)
        if (!_state.value.isPlaying) return@launch
        val resolved = runCatching {
            resolveTrackAudioStream(nextTrack, nextTrack.videoId)
        }.onFailure { logResolutionFailure(nextTrack, "next-preload", 0, it) }
            .getOrNull() ?: return@launch

        val installed = withContext(Dispatchers.Main.immediate) {
            val queuedTrack = (if (nextIndex in 0 until player.mediaItemCount) {
                player.getMediaItemAt(nextIndex).toPlayableTrack()
            } else null) ?: return@withContext false
            if (queuedTrack.queueKey() != expectedQueueKey || nextIndex == player.currentMediaItemIndex) {
                return@withContext false
            }
            val resolvedVideoId = resolved.youtubeCandidate?.videoId
            if (resolvedVideoId != null && queuedTrack.videoId != null &&
                resolvedVideoId != queuedTrack.videoId
            ) {
                return@withContext false
            }
            registerPreparedStream(resolved)
            player.replaceMediaItem(nextIndex, queuedTrack.toMediaItem(resolved))
            logStreamEvent("next-prepared", resolved, retry = 0)
            true
        }
        if (!installed) return@launch

        val dataSpec = DataSpec.Builder()
            .setUri(Uri.parse(resolved.url))
            .setPosition(0)
            .setLength(NEXT_TRACK_PREFETCH_BYTES)
            .setKey(resolved.cacheKey)
            .build()
            .withRequestHeaders(resolved.requestHeaders)

        runCatching {
            val cacheWriter = CacheWriter(
                cacheDataSourceFactory.createDataSource(),
                dataSpec,
                null,
                null,
            )
            val cancellationHandle = currentCoroutineContext()[Job]?.invokeOnCompletion { cause ->
                if (cause is CancellationException) cacheWriter.cancel()
            }
            try {
                cacheWriter.cache()
            } finally {
                cancellationHandle?.dispose()
            }
        }.onFailure { logResolutionFailure(nextTrack, "next-cache", 0, it) }
    }
}

/**
 * Progressively caches the current stream ahead of playback under one
 * stable [ResolvedStream.cacheKey].
 *
 * Startup stays streaming-immediate: playback is prepared/started first
 * and this job begins only after [CURRENT_TRACK_CACHE_START_DELAY_MS],
 * then fills bounded [CURRENT_TRACK_CACHE_CHUNK_BYTES] windows with
 * [CURRENT_TRACK_CACHE_CHUNK_DELAY_MS] yields so it never competes as a
 * full-track predownload. Playback reads go through the same
 * CacheDataSource key (see [createPlayer]'s ResolvingDataSource), so
 * backward seeks hit ranges ExoPlayer already buffered and forward seeks
 * increasingly hit progressively cached ranges locally. YouTube fallback
 * resolution/playback is untouched; this job only adds cache.
 */
internal fun MusicPlayer.isWifiTransportActive(): Boolean {
    val cm = appContext.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
        ?: return false
    return cm.getNetworkCapabilities(cm.activeNetwork)
        ?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) == true
}

internal fun MusicPlayer.cacheCurrentTrackStream(stream: ResolvedStream?) {
    currentTrackCacheJob?.cancel()
    if (stream == null) return
    if (cachedMiscSettings.wifiOnlyPrefetch && !isWifiTransportActive()) return
    val uri = Uri.parse(stream.url)
    if (uri.scheme !in setOf("http", "https")) return
    val cacheKey = stream.cacheKey
    val requestHeaders = stream.requestHeaders
    currentTrackCacheJob = applicationScope.launch(Dispatchers.IO) {
        // Let ExoPlayer open the stream and buffer the opening window
        // first; background caching must never delay audibility.
        delay(CURRENT_TRACK_CACHE_START_DELAY_MS)
        currentCoroutineContext().ensureActive()
        var offset = 0L
        while (isActive) {
            currentCoroutineContext().ensureActive()
            if (cachedMiscSettings.wifiOnlyPrefetch && !isWifiTransportActive()) return@launch
            // Skip windows ExoPlayer already cached while playing so we
            // extend ahead of playback instead of re-downloading it.
            var skippedWindows = 0
            while (isActive && skippedWindows < CURRENT_TRACK_CACHE_MAX_SKIP_WINDOWS &&
                runCatching { mediaCache?.isCached(cacheKey, offset, CURRENT_TRACK_CACHE_CHUNK_BYTES) ?: false }.getOrDefault(false)
            ) {
                offset += CURRENT_TRACK_CACHE_CHUNK_BYTES
                skippedWindows++
                if (offset >= CURRENT_TRACK_CACHE_MAX_BYTES) return@launch
            }
            if (offset >= CURRENT_TRACK_CACHE_MAX_BYTES) return@launch
            currentCoroutineContext().ensureActive()
            val dataSpec = DataSpec.Builder()
                .setUri(uri)
                .setPosition(offset)
                .setLength(CURRENT_TRACK_CACHE_CHUNK_BYTES)
                .setKey(cacheKey)
                .build()
                .withRequestHeaders(requestHeaders)
            try {
                cacheSingleChunk(dataSpec)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                // Upstream range failure (e.g. rotated signed URL) must
                // never break playback; ExoPlayer keeps streaming and the
                // next resolve restarts this job with the same stable key.
                break
            }
            offset += CURRENT_TRACK_CACHE_CHUNK_BYTES
            if (offset >= CURRENT_TRACK_CACHE_MAX_BYTES) break
            delay(CURRENT_TRACK_CACHE_CHUNK_DELAY_MS)
        }
    }
}

/** Caches one bounded [dataSpec] window; cancellable via the parent job. */
internal suspend fun MusicPlayer.cacheSingleChunk(dataSpec: DataSpec) {
    val cacheWriter = CacheWriter(
        cacheDataSourceFactory.createDataSource(),
        dataSpec,
        null,
        null,
    )
    val cancellationHandle = currentCoroutineContext()[Job]?.invokeOnCompletion { cause ->
        if (cause is CancellationException) cacheWriter.cancel()
    }
    try {
        cacheWriter.cache()
    } finally {
        cancellationHandle?.dispose()
    }
}

/** Keeps a Discover-started queue supplied before its loaded tail is reached. */
internal fun MusicPlayer.extendDiscoverQueueIfNeeded(currentIndex: Int) {
    if (!discoverQueueActive || discoverQueueLoadJob?.isActive == true) return
    discoverQueueLoadJob = applicationScope.launch {
        try {
            val shouldLoad = withContext(Dispatchers.Main.immediate) {
                discoverQueueActive &&
                    currentIndex >= 0 &&
                    player.mediaItemCount - currentIndex - 1 <= DISCOVER_QUEUE_REFILL_THRESHOLD
            }
            if (!shouldLoad) return@launch

            val batch = runCatching {
                discoverRepository.nextBatch(DISCOVER_QUEUE_BATCH_SIZE)
            }.onFailure { error ->
                android.util.Log.d("MusicPlayer", "Discover queue refill failed", error)
            }.getOrDefault(emptyList())
            appendMissingDiscoverTracks(batch.map(GeneratedTrack::toPlayableTrack))
        } finally {
            discoverQueueLoadJob = null
        }
    }
}

internal fun MusicPlayer.appendMissingDiscoverTracks(tracks: List<PlayableTrack>) {
    if (tracks.isEmpty()) return
    onMain {
        val known = (0 until player.mediaItemCount).map {
            player.getMediaItemAt(it).toPlayableTrack().queueKey()
        }.toSet()
        val fresh = tracks.filterNot { it.queueKey() in known || aiMusicShield.get().isAiTrack(it.title, it.artist, it.album) }
        if (fresh.isNotEmpty()) {
            player.addMediaItems(fresh.map(PlayableTrack::toMediaItem))
        }
    }
}

internal fun MusicPlayer.disableDiscoverQueue() {
    discoverQueueActive = false
    discoverQueueLoadJob?.cancel()
    discoverQueueLoadJob = null
}

internal fun MusicPlayer.disableRadioQueue() {
    radioQueueActive = false
    radioQueueLoadJob?.cancel()
    radioQueueLoadJob = null
    radioUsedSeeds.clear()
}

internal fun MusicPlayer.isDisallowedRadioTitle(titleLower: String): Boolean =
    MusicPlayerQueueOps.isDisallowedRadioTitle(titleLower)

internal fun MusicPlayer.isSameCoreSong(titleLower: String, seedTitleLower: String): Boolean =
    MusicPlayerQueueOps.isSameCoreSong(titleLower, seedTitleLower)

internal fun MusicPlayer.startRadioQueue(seed: PlayableTrack) {
    radioQueueLoadJob?.cancel()
    radioUsedSeeds.clear()
    seed.videoId?.takeIf(String::isNotBlank)?.let { radioUsedSeeds.add(it) }

    radioQueueLoadJob = applicationScope.launch(Dispatchers.IO) {
        try {
            val seedVideoId = seed.videoId?.takeIf(String::isNotBlank)
                ?: innerTube.findBestMatchOrNull(seed.title, seed.artist, prefetchStreams = false)?.videoId
                ?: runCatching { innerTube.fetchCharts().firstOrNull()?.videoId }.getOrNull()
                ?: return@launch

            radioUsedSeeds.add(seedVideoId)
            // Smoothly handles both YouTube Music connected and
            // accountless states: fetchRelatedSongs works with or without
            // cookies (InnerTube falls back to anonymous). When it comes
            // back empty (offline / guest with no seed match), public
            // charts + home songs keep the endless queue alive.
            val relatedPrimary = runCatching {
                innerTube.fetchRelatedSongs(seedVideoId, limit = RADIO_QUEUE_BATCH_SIZE, prefetchStreams = false)
            }.getOrDefault(emptyList())
            val related = relatedPrimary.ifEmpty {
                if (!radioQueueActive) return@launch
                runCatching { innerTube.fetchCharts().take(RADIO_QUEUE_BATCH_SIZE) }
                    .getOrDefault(emptyList())
                    .ifEmpty {
                        runCatching { innerTube.fetchHomeSongs().take(RADIO_QUEUE_BATCH_SIZE) }
                            .getOrDefault(emptyList())
                    }
            }
            if (related.isEmpty() || !radioQueueActive) return@launch

            val seedTitleLower = seed.title.trim().lowercase()
            val seedArtistLower = seed.artist.trim().lowercase()

            val fresh = related.mapNotNull { yt ->
                val title = yt.title.trim()
                val titleLower = title.lowercase()
                val artist = yt.artist.trim()
                val artistLower = artist.lowercase()

                val isSameTrack = yt.videoId == seedVideoId ||
                    (titleLower == seedTitleLower && artistLower == seedArtistLower) ||
                    isSameCoreSong(titleLower, seedTitleLower)
                val isJunk = isDisallowedRadioTitle(titleLower)
                val isAi = aiMusicShield.get().isAiTrack(title, artist, yt.album)

                if (isSameTrack || isJunk || isAi || title.isBlank() || artist.isBlank()) {
                    null
                } else {
                    PlayableTrack(
                        title = title,
                        artist = artist,
                        album = yt.album,
                        artworkUrl = yt.artworkUrl,
                        videoId = yt.videoId,
                    )
                }
            }

            if (fresh.isEmpty() || !radioQueueActive) return@launch

            withContext(Dispatchers.Main.immediate) {
                if (!radioQueueActive || !playerDelegate.isInitialized()) return@withContext
                val current = player.currentMediaItem?.toPlayableTrack()
                val stillCurrentSeed = current?.videoId == seedVideoId ||
                    (current?.title.equals(seed.title, ignoreCase = true) && current?.artist.equals(seed.artist, ignoreCase = true))
                if (!stillCurrentSeed) return@withContext

                val existingVideoIds = (0 until player.mediaItemCount).mapNotNullTo(mutableSetOf()) {
                    player.getMediaItemAt(it).toPlayableTrack().videoId
                }
                val existingKeys = (0 until player.mediaItemCount).mapTo(mutableSetOf()) {
                    player.getMediaItemAt(it).toPlayableTrack().queueKey()
                }

                val toAdd = fresh.filter {
                    (it.videoId == null || it.videoId !in existingVideoIds) && it.queueKey() !in existingKeys
                }

                if (toAdd.isNotEmpty()) {
                    player.addMediaItems(toAdd.map(PlayableTrack::toMediaItem))
                    refresh(player)
                    _state.update { it.copy(isEndlessQueue = true) }
                    enrichUpcomingQueue(player.currentMediaItemIndex)
                    val nextIndex = player.currentMediaItemIndex + 1
                    if (nextIndex in 0 until player.mediaItemCount) {
                        preloadNextTrack(nextIndex, player.getMediaItemAt(nextIndex).toPlayableTrack())
                    }
                }
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (e: Exception) {
            android.util.Log.d("MusicPlayer", "Failed to start radio queue", e)
        }
    }
}

internal fun MusicPlayer.extendRadioQueueIfNeeded(currentIndex: Int) {
    if (!cachedMiscSettings.autoQueueInfiniteRadio) return
    if (radioQueueLoadJob?.isActive == true) return
    val currentCount = player.mediaItemCount
    if (currentIndex < 0 || (currentCount - currentIndex - 1 > RADIO_QUEUE_REFILL_THRESHOLD && !radioQueueActive)) return

    radioQueueActive = true
    _state.update { it.copy(isEndlessQueue = true) }

    radioQueueLoadJob = applicationScope.launch(Dispatchers.IO) {
        try {
            val currentQueue = withContext(Dispatchers.Main.immediate) {
                if (!playerDelegate.isInitialized()) emptyList()
                else (0 until player.mediaItemCount).map { player.getMediaItemAt(it).toPlayableTrack() }
            }
            if (currentQueue.isEmpty()) return@launch

            val nextSeed = currentQueue
                .drop(currentIndex.coerceAtLeast(0))
                .firstOrNull { it.videoId != null && it.videoId !in radioUsedSeeds }
                ?: currentQueue.firstOrNull { it.videoId != null && it.videoId !in radioUsedSeeds }

            val seedVideoId = nextSeed?.videoId
                ?: currentQueue.getOrNull(currentIndex)?.let { track ->
                    innerTube.findBestMatchOrNull(track.title, track.artist, prefetchStreams = false)?.videoId
                }
                ?: return@launch

            radioUsedSeeds.add(seedVideoId)
            // Same connected/accountless contract as startRadioQueue:
            // related radio first, public charts/home as the offline pad.
            val relatedPrimaryExtend = runCatching {
                innerTube.fetchRelatedSongs(seedVideoId, limit = RADIO_QUEUE_BATCH_SIZE, prefetchStreams = false)
            }.getOrDefault(emptyList())
            val related = relatedPrimaryExtend.ifEmpty {
                runCatching { innerTube.fetchCharts().take(RADIO_QUEUE_BATCH_SIZE) }
                    .getOrDefault(emptyList())
                    .ifEmpty {
                        runCatching { innerTube.fetchHomeSongs().take(RADIO_QUEUE_BATCH_SIZE) }
                            .getOrDefault(emptyList())
                    }
            }
            if (related.isEmpty()) return@launch

            val knownVideoIds = currentQueue.mapNotNullTo(mutableSetOf()) { it.videoId }
            val knownTitleArtists = currentQueue.mapTo(mutableSetOf()) {
                "${it.title.trim().lowercase()}|${it.artist.trim().lowercase()}"
            }
            val currentSeedTitle = nextSeed?.title?.trim()?.lowercase().orEmpty()

            val fresh = related.mapNotNull { yt ->
                val title = yt.title.trim()
                val titleLower = title.lowercase()
                val artist = yt.artist.trim()
                val artistLower = artist.lowercase()

                val isSameTrack = yt.videoId in knownVideoIds ||
                    "$titleLower|$artistLower" in knownTitleArtists ||
                    (currentSeedTitle.isNotBlank() && isSameCoreSong(titleLower, currentSeedTitle))
                val isJunk = isDisallowedRadioTitle(titleLower)
                val isAi = aiMusicShield.get().isAiTrack(title, artist, yt.album)

                if (isSameTrack || isJunk || isAi || title.isBlank() || artist.isBlank()) {
                    null
                } else {
                    PlayableTrack(
                        title = title,
                        artist = artist,
                        album = yt.album,
                        artworkUrl = yt.artworkUrl,
                        videoId = yt.videoId,
                    )
                }
            }.let { list ->
                val bias = RadioDiscoveryBias.fromId(cachedMiscSettings.radioDiscoveryBias)
                val byId = list.associateBy { it.videoId ?: it.queueKey() }
                val ranked = rankRadioCandidates(
                    candidates = list.mapIndexed { idx, track ->
                        val fam = if (idx < list.size / 2) 0.75f else 0.25f
                        val freshScore = (idx.toFloat() / list.size.coerceAtLeast(1)).coerceIn(0f, 1f)
                        RadioCandidate(
                            id = track.videoId ?: track.queueKey(),
                            title = track.title,
                            artist = track.artist,
                            familiarityScore = fam,
                            freshnessScore = freshScore,
                            baseAffinity = (1f - idx * 0.03f).coerceIn(0.1f, 1f),
                        )
                    },
                    bias = bias,
                )
                ranked.mapNotNull { byId[it.id] }
            }

            if (fresh.isEmpty()) return@launch

            withContext(Dispatchers.Main.immediate) {
                if (!playerDelegate.isInitialized()) return@withContext
                val existingKeys = (0 until player.mediaItemCount).mapTo(mutableSetOf()) {
                    player.getMediaItemAt(it).toPlayableTrack().queueKey()
                }
                val toAdd = fresh.filter { it.queueKey() !in existingKeys }
                if (toAdd.isNotEmpty()) {
                    player.addMediaItems(toAdd.map(PlayableTrack::toMediaItem))
                    refresh(player)
                    _state.update { it.copy(isEndlessQueue = true) }
                    enrichUpcomingQueue(currentIndex)
                }
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (e: Exception) {
            android.util.Log.d("MusicPlayer", "Failed to extend radio queue", e)
        }
    }
}

