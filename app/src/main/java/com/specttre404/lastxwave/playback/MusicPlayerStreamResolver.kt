@file:OptIn(UnstableApi::class)

package com.specttre404.lastxwave.playback

import com.specttre404.lastxwave.playback.MusicPlayer.Companion.MAX_PREPARED_STREAMS
import com.specttre404.lastxwave.playback.MusicPlayer.Companion.MODULE_RESOLVE_TIMEOUT_MS
import com.specttre404.lastxwave.playback.MusicPlayer.Companion.OFFLINE_LICENSE_RENEW_TIMEOUT_MS
import com.specttre404.lastxwave.playback.MusicPlayer.Companion.PERMANENT_PLAYBACK_ERROR_CODES
import com.specttre404.lastxwave.playback.MusicPlayer.Companion.PLAYBACK_RETRY_BASE_DELAY_MS
import com.specttre404.lastxwave.playback.MusicPlayer.Companion.PLAYBACK_RETRY_JITTER_MS
import com.specttre404.lastxwave.playback.MusicPlayer.Companion.RESOLVED_URL_EXPIRY_MARGIN_MS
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


internal suspend fun MusicPlayer.checkAndBuildLocalStream(
    targetUrl: String,
    displayTitle: String,
    displayArtist: String,
    badge: String? = null,
    isLosslessTrack: Boolean? = null,
    knownBitrate: Int? = null,
    fallbackMime: String? = null,
): ResolvedStream? {
    val uri = if (targetUrl.startsWith("/") && !targetUrl.startsWith("file://")) {
        Uri.fromFile(File(targetUrl))
    } else {
        Uri.parse(targetUrl)
    }

    val isAccessible = when {
        targetUrl.startsWith("content://") -> runCatching {
            appContext.contentResolver.openInputStream(uri)?.use { it.read() != -1 } == true
        }.getOrDefault(false)
        else -> runCatching {
            val file = if (targetUrl.startsWith("file://")) {
                File(uri.path.orEmpty())
            } else {
                File(targetUrl)
            }
            file.inputStream().use { it.read() != -1 }
        }.getOrDefault(false)
    }

    if (!isAccessible) return null

    // Module offline download: same bytes as streaming, keys in the
    // sidecar. Unusable here (no keys / unrenewable expiry) -> null so
    // playback falls through to streaming instead of failing on ciphertext.
    offlineModuleStream(
        targetUrl = targetUrl,
        uri = uri,
        displayTitle = displayTitle,
        displayArtist = displayArtist,
    )?.let { return it }

    val pathLower = (uri.path ?: targetUrl).lowercase()
    val mime = fallbackMime?.takeIf(String::isNotBlank) ?: when {
        pathLower.endsWith(".flac") -> "audio/flac"
        pathLower.endsWith(".m4a") || pathLower.endsWith(".mp4") || pathLower.endsWith(".aac") -> "audio/mp4"
        pathLower.endsWith(".opus") || pathLower.endsWith(".ogg") -> "audio/ogg"
        pathLower.endsWith(".mp3") -> "audio/mpeg"
        pathLower.endsWith(".webm") -> "audio/webm"
        pathLower.endsWith(".wav") -> "audio/x-wav"
        targetUrl.startsWith("content://") -> runCatching { appContext.contentResolver.getType(uri) }.getOrNull() ?: "audio/flac"
        else -> "audio/flac"
    }

    var bitrateKbps: Int? = knownBitrate
    var bitDepth: Int? = null
    var samplingRateKHz: Double? = null

    val _ = runCatching {
        val retriever = android.media.MediaMetadataRetriever()
        try {
            if (targetUrl.startsWith("content://")) {
                retriever.setDataSource(appContext, uri)
            } else {
                retriever.setDataSource(uri.path ?: targetUrl.removePrefix("file://"))
            }
            if (bitrateKbps == null || bitrateKbps == 0) {
                bitrateKbps = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_BITRATE)
                    ?.toIntOrNull()?.let { it / 1000 }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                samplingRateKHz = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)
                    ?.toDoubleOrNull()?.let { it / 1000.0 }
                bitDepth = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_BITS_PER_SAMPLE)
                    ?.toIntOrNull()
            }
        } finally {
            retriever.release()
        }
    }

    val resolvedBadge = badge ?: when {
        mime.contains("flac") -> if ((bitDepth ?: 0) > 16 || (samplingRateKHz ?: 0.0) > 48.0) "HI-RES FLAC" else "FLAC"
        mime.contains("mp4") || mime.contains("m4a") || mime.contains("aac") -> "M4A AAC"
        mime.contains("opus") || mime.contains("ogg") -> "OPUS"
        mime.contains("mp3") || mime.contains("mpeg") -> "320k MP3"
        else -> "AUDIO"
    }

    val isLossless = isLosslessTrack ?: mime.contains("flac")
    val trackKey = "${displayArtist.lowercase()}_${displayTitle.lowercase()}"

    return ResolvedStream(
        url = uri.toString(),
        mimeType = mime,
        bitrateKbps = bitrateKbps,
        audioCodec = resolvedBadge,
        cacheKey = "local:$trackKey",
        isLossless = isLossless,
        bitDepth = bitDepth,
        samplingRateKHz = samplingRateKHz,
    )
}

/**
 * Offline playback for module downloads: local MPD over the downloaded
 * bytes + persisted CDM keys. Returns null unless this exact file has
 * usable keys (fresh or renewed), letting remote streaming take over.
 */
internal suspend fun MusicPlayer.offlineModuleStream(
    targetUrl: String,
    uri: Uri,
    displayTitle: String,
    displayArtist: String,
): ResolvedStream? {
    val sidecar = moduleManager.readOfflineSidecar(displayTitle, displayArtist) ?: return null
    if (sidecar.keySetIdB64.isBlank()) return null
    val filePath = when {
        targetUrl.startsWith("content://") -> null
        targetUrl.startsWith("file://") -> uri.path
        else -> targetUrl
    }
    val matches = (filePath != null && sidecar.audioFilePath == filePath) ||
        (sidecar.mediaStoreUri.isNotBlank() && sidecar.mediaStoreUri == targetUrl) ||
        (sidecar.bytes > 0 && filePath != null &&
            runCatching { File(filePath).length() == sidecar.bytes }.getOrDefault(false))
    if (!matches) return null
    val initialDesc = runCatching {
        persistenceJson.decodeFromString<com.specttre404.lastxwave.data.plugin.SegmentedStreamDescriptor>(
            sidecar.descriptorJson,
        )
    }.getOrNull()
    val drm = initialDesc?.drm ?: return null
    val readyDesc = initialDesc.copy(drm = drm.copy(keySetIdB64 = sidecar.keySetIdB64, licenseUrl = sidecar.licenseUrl))
    val finalDesc = if (System.currentTimeMillis() > sidecar.licenseExpiresAtMs) {
        val renewed = withTimeoutOrNull(OFFLINE_LICENSE_RENEW_TIMEOUT_MS) {
            offlineLicense.renew(readyDesc, sidecar.keySetIdB64)
        } ?: return null
        val updated = readyDesc.copy(
            drm = readyDesc.drm?.copy(keySetIdB64 = renewed.keySetIdB64),
        )
        moduleManager.writeOfflineSidecar(
            displayTitle, displayArtist,
            sidecar.copy(
                keySetIdB64 = renewed.keySetIdB64,
                licenseExpiresAtMs = renewed.licenseExpiresAtMs,
                descriptorJson = moduleManager.encodeDescriptor(updated),
            ),
        )
        updated
    } else {
        readyDesc
    }
    var descriptor = finalDesc
    val s = descriptor.stream
    return ResolvedStream(
        url = segBridge.mpdUriForBase(descriptor, targetUrl).toString(),
        mimeType = MimeTypes.APPLICATION_MPD,
        bitrateKbps = s.bandwidth.takeIf { it > 0 }?.div(1000),
        audioCodec = segBridge.audioBadge(descriptor),
        cacheKey = "offline:${displayArtist.lowercase()}_${displayTitle.lowercase()}",
        isLossless = !s.codec.equals("opus", ignoreCase = true),
        bitDepth = s.bitDepth.takeIf { it > 0 },
        samplingRateKHz = s.sampleRate.takeIf { it > 0 }?.div(1000.0),
        segmentedDrm = descriptor,
    )
}

internal suspend fun MusicPlayer.resolveLocalDownloadedAudioStream(track: PlayableTrack): ResolvedStream? {
    val title = track.title.trim()
    val artist = track.artist.trim()

    // 1. If track already carries a playbackUrl (e.g. from Downloads screen), check it first
    track.playbackUrl?.takeIf(String::isNotBlank)?.let { preUrl ->
        val resolved = checkAndBuildLocalStream(
            targetUrl = preUrl,
            displayTitle = title,
            displayArtist = artist,
            fallbackMime = track.playbackMimeType,
        )
        if (resolved != null) return resolved
    }

    if (title.isBlank()) return null

    val cleanTitle = cleanTrackTitle(title)
    val cleanArtist = cleanTrackArtist(artist)
    val downloadFolder = runCatching {
        com.specttre404.lastxwave.data.local.sanitizeDownloadFolderName(settingsPreferences.settings.first().downloadFolder)
    }.getOrDefault(com.specttre404.lastxwave.data.local.DEFAULT_DOWNLOAD_FOLDER)
    val downloadDirs = listOf(downloadFolder, com.specttre404.lastxwave.data.local.DEFAULT_DOWNLOAD_FOLDER)
        .distinct()
        .map { File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), it) }
    val appMusicDir = appContext.getExternalFilesDir(Environment.DIRECTORY_MUSIC)

    // 2. Query Room database with multiple fallbacks
    val dao = runCatching { downloadedTrackDao.get() }.getOrNull()
    var downloaded: DownloadedTrackEntity? = null
    if (dao != null) {
        val key = "${artist.lowercase()}_${title.lowercase()}"
        val cleanKey = "${cleanArtist.lowercase()}_${cleanTitle.lowercase()}"
        downloaded = runCatching {
            dao.findByTrackKey(key)
                ?: dao.findByTitleAndArtist(title, artist)
                ?: (if (cleanKey != key) dao.findByTrackKey(cleanKey) else null)
                ?: (if (cleanTitle != title || cleanArtist != artist) dao.findByTitleAndArtist(cleanTitle, cleanArtist) else null)
                ?: dao.getAllList().firstOrNull { entity ->
                    val eTitle = entity.title.trim()
                    val eArtist = entity.artist.trim()
                    eTitle.equals(title, ignoreCase = true) && eArtist.equals(artist, ignoreCase = true) ||
                        cleanTrackTitle(eTitle).equals(cleanTitle, ignoreCase = true) &&
                        (cleanTrackArtist(eArtist).equals(cleanArtist, ignoreCase = true) ||
                         eArtist.contains(cleanArtist, ignoreCase = true) ||
                         cleanArtist.contains(eArtist, ignoreCase = true))
                }
        }.getOrNull()
    }

    // 3. If entity found in DB, check its mediaStoreUri and filePath
    if (downloaded != null) {
        val candidates = mutableListOf<String>()
        downloaded.mediaStoreUri?.takeIf(String::isNotBlank)?.let { candidates.add(it) }
        downloaded.filePath.takeIf(String::isNotBlank)?.let { if (!candidates.contains(it)) candidates.add(it) }
        val fileName = File(downloaded.filePath).name
        findDownloadFileByName(downloadDirs, fileName)?.absolutePath
            ?.takeIf { !candidates.contains(it) }?.let { candidates.add(it) }

        for (candidate in candidates) {
            val resolved = checkAndBuildLocalStream(
                targetUrl = candidate,
                displayTitle = downloaded.title,
                displayArtist = downloaded.artist,
                badge = downloaded.formatBadge,
                isLosslessTrack = downloaded.isLossless,
                knownBitrate = downloaded.bitrateKbps,
            )
            if (resolved != null) {
                if (candidate != downloaded.filePath && candidate.startsWith("/")) {
                    val _ = runCatching { dao?.insert(downloaded.copy(filePath = candidate)) }
                }
                return resolved
            }
        }
    }

    // 4. Fallback: Search physical download directories (Music/<folder> + legacy Music/LastWave)
    val candidateExtensions = listOf("flac", "m4a", "mp3", "opus", "ogg", "webm", "wav")
    val candidateBases = listOf(
        "$artist - $title",
        "$cleanArtist - $cleanTitle",
        "$artist - $cleanTitle",
        title,
        cleanTitle,
    ).map { sanitizeFilename(it) }.distinct()

    val searchDirs = (downloadDirs.filter { it.exists() } + listOfNotNull(appMusicDir?.takeIf { it.exists() })).distinctBy { it.absolutePath }
    // Index each dir once (organized subfolders can hold many files).
    val indexedByName = mutableMapOf<String, File>()
    for (dir in searchDirs) {
        val _ = runCatching {
            dir.walkTopDown().maxDepth(6).forEach { f ->
                if (f.isFile && f.length() > 0) indexedByName.getOrPut(f.name) { f }
            }
        }
    }
    for (base in candidateBases) {
        for (ext in candidateExtensions) {
            val candidateFile = indexedByName["$base.$ext"] ?: continue
            val resolved = checkAndBuildLocalStream(
                targetUrl = candidateFile.absolutePath,
                displayTitle = title,
                displayArtist = artist,
            )
            if (resolved != null) {
                val _ = runCatching {
                    dao?.insert(
                        DownloadedTrackEntity(
                            trackKey = "${cleanArtist.lowercase()}_${cleanTitle.lowercase()}",
                            title = title,
                            artist = artist,
                            album = track.album.orEmpty(),
                            artworkUrl = track.artworkUrl,
                            filePath = candidateFile.absolutePath,
                            fileSizeBytes = candidateFile.length(),
                            formatBadge = ext.uppercase(),
                            isLossless = ext.equals("flac", ignoreCase = true),
                            downloadedAtMillis = candidateFile.lastModified(),
                        )
                    )
                }
                return resolved
            }
        }
    }

    return null
}

/** Finds a file by name under the given roots (top level first, then
 *  organized subfolders). Null when missing or empty. */
internal fun MusicPlayer.findDownloadFileByName(dirs: List<File>, fileName: String): File? {
    if (fileName.isBlank()) return null
    for (dir in dirs) {
        if (!dir.exists()) continue
        val direct = File(dir, fileName)
        if (direct.exists() && direct.length() > 0) return direct
        val nested = runCatching {
            dir.walkTopDown().maxDepth(6)
                .firstOrNull { it.isFile && it.name == fileName && it.length() > 0 }
        }.getOrNull()
        if (nested != null) return nested
    }
    return null
}

internal fun MusicPlayer.getEffectiveStreamingQuality(misc: MiscSettings): Int {
    if (!misc.autoDataSaverEnabled) return misc.losslessQuality
    val isWifi = isConnectedToWifi(appContext)
    val tier = com.specttre404.lastxwave.data.download.DownloadQueuePolicy.resolveActiveStreamQuality(
        isWifi = isWifi,
        wifiQuality = misc.wifiStreamQualityTier,
        cellularQuality = misc.cellularStreamQualityTier,
    )
    return com.specttre404.lastxwave.data.download.DownloadQueuePolicy.qualityPresetToInt(tier)
}

internal fun MusicPlayer.isConnectedToWifi(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager ?: return false
    val network = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(network) ?: return false
    return caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) ||
           caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET)
}

internal suspend fun MusicPlayer.resolveTrackAudioStream(
    track: PlayableTrack,
    videoId: String?,
    allowLossless: Boolean = true,
    excludedLosslessUrls: Set<String> = emptySet(),
    allowLocalDownloads: Boolean = true,
): ResolvedStream = withContext(Dispatchers.IO) {
    // Prioritize locally downloaded file if already saved to storage — enables
    // seamless offline playback across all screens and saves mobile data (Issue #31).
    if (allowLocalDownloads) {
        resolveLocalDownloadedAudioStream(track)?.let { localStream ->
            return@withContext localStream
        }
    }

    val rawMisc = runCatching { settingsPreferences.settings.first() }.getOrDefault(MiscSettings())
    val effectiveQuality = getEffectiveStreamingQuality(rawMisc)
    val misc = rawMisc.copy(losslessQuality = effectiveQuality)
    val key = listOf(track.title, track.artist, track.album, videoId, allowLossless, misc.losslessQuality, misc.preferLosslessStreaming, excludedLosslessUrls, allowLocalDownloads)
    val now = SystemClock.elapsedRealtime()
    resolutionRequests.entries.removeIf { now - it.value.first > 60_000L }
    if (resolutionRequests.size >= 64) {
        resolutionRequests.entries.removeIf { it.value.second.isCompleted }
    }
    resolutionRequests[key]?.let { existing ->
        if (existing.second.isCancelled || existing.second.isCompleted || (now - existing.first > 50_000L)) {
            resolutionRequests.remove(key, existing)
        }
    }

    val request = resolutionRequests.computeIfAbsent(key) {
        now to applicationScope.async(Dispatchers.IO) {
            resolveRemoteTrackAudioStream(track, videoId, allowLossless, misc, excludedLosslessUrls)
        }
    }
    try {
        val resolved = request.second.await()
        if (resolved.isExpired()) {
            resolutionRequests.remove(key, request)
            throw java.io.IOException("Prepared stream expired")
        }
        resolved
    } catch (error: Throwable) {
        if (error is CancellationException) throw error
        resolutionRequests.remove(key, request)
        throw error
    }
}

internal suspend fun MusicPlayer.resolveRemoteTrackAudioStream(
    track: PlayableTrack,
    videoId: String?,
    allowLossless: Boolean,
    misc: MiscSettings,
    excludedLosslessUrls: Set<String>,
): ResolvedStream {
    val isYouTubeRequested = misc.losslessQuality == com.specttre404.lastxwave.data.lossless.LosslessMusicApi.QUALITY_YOUTUBE || !misc.preferLosslessStreaming
    if (isYouTubeRequested || (!videoId.isNullOrBlank() &&
            (track.artist.isBlank() || track.artist.equals("Unknown artist", ignoreCase = true)))
    ) return resolveYoutubeTrackAudioStream(track, videoId)

    // Resolve YouTube in background as ultimate fallback
    val youtubeDeferred = applicationScope.async(Dispatchers.IO) {
        resolveYoutubeTrackAudioStream(track, videoId)
    }
    // Provider modules queried in parallel with backend; priority is Backend -> Module -> YouTube
    val moduleDeferred = applicationScope.async(Dispatchers.IO) {
        if (!misc.preferProviderModules) null
        else resolveModuleTrackAudioStream(track, misc)
    }
    return try {
        val backendStream = if (allowLossless) {
            resolveLosslessTrackAudioStream(track, misc, excludedLosslessUrls)
        } else null

        backendStream
            ?: runCatching {
                withTimeoutOrNull(MODULE_RESOLVE_TIMEOUT_MS) { moduleDeferred.await() }
            }.getOrNull()
            ?: youtubeDeferred.await()
    } finally {
        youtubeDeferred.cancel()
        moduleDeferred.cancel()
    }
}

internal suspend fun MusicPlayer.resolveModuleTrackAudioStream(
    track: PlayableTrack,
    misc: MiscSettings,
): ResolvedStream? {
    val descriptor = moduleResolver.resolve(track.title, track.artist, misc.losslessQuality)
        ?: return null
    val s = descriptor.stream
    // Progressive clear module streams play directly like backend URLs.
    if (s.type == "progressive" || (s.baseUrl.isNotBlank() && s.segments.isEmpty())) {
        val lossless = !s.codec.equals("opus", ignoreCase = true) &&
            !s.codec.equals("mp3", ignoreCase = true) &&
            !s.codec.equals("aac", ignoreCase = true)
        return ResolvedStream(
            url = s.baseUrl,
            mimeType = s.mimeType.ifBlank { "audio/flac" },
            bitrateKbps = s.bandwidth.takeIf { it > 0 }?.div(1000),
            audioCodec = if (lossless) {
                if ((s.bitDepth) > 16 || (s.sampleRate) > 48000) "HI-RES FLAC" else "LOSSLESS"
            } else s.codec.uppercase(),
            cacheKey = "modprog:${descriptor.trackId}:${s.quality}",
            requestHeaders = descriptor.headers,
            isLossless = lossless,
            bitDepth = s.bitDepth.takeIf { it > 0 },
            samplingRateKHz = s.sampleRate.takeIf { it > 0 }?.div(1000.0),
        )
    }
    return ResolvedStream(
        url = segBridge.mpdUri(descriptor).toString(),
        mimeType = MimeTypes.APPLICATION_MPD,
        bitrateKbps = s.bandwidth.takeIf { it > 0 }?.div(1000),
        audioCodec = try {
            moduleResolver.badgeFor(descriptor, segBridge.audioBadge(descriptor))
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            segBridge.audioBadge(descriptor)
        },
        cacheKey = descriptor.stableCacheKey(),
        isLossless = !s.codec.equals("opus", ignoreCase = true),
        bitDepth = s.bitDepth.takeIf { it > 0 },
        samplingRateKHz = s.sampleRate.takeIf { it > 0 }?.div(1000.0),
        segmentedDrm = descriptor,
    )
}

internal suspend fun MusicPlayer.resolveLosslessTrackAudioStream(
    track: PlayableTrack,
    misc: MiscSettings,
    excludedUrls: Set<String>,
): ResolvedStream? {
    val losslessStream = try {
        losslessMusicApi.resolveStream(
            title = track.title,
            artist = track.artist,
            expectedAlbum = track.album,
            preferredQuality = misc.losslessQuality,
            excludedUrls = excludedUrls,
        )
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (_: Exception) {
        return null
    } ?: return null
    val codec = when {
        losslessStream.bitDepth > 16 || losslessStream.samplingRate > 48.0 -> "HI-RES FLAC"
        losslessStream.formatId == LosslessMusicApi.QUALITY_CD_LOSSLESS -> "LOSSLESS"
        losslessStream.formatId == LosslessMusicApi.QUALITY_MP3_320 -> "MP3 320k"
        else -> "LOSSLESS"
    }
    // One stable CacheDataSource key per track + quality (no per-URL hash).
    // Provider FLAC URLs are signed and rotate; keying by URL fragments the
    // disk cache so backward/forward seeks can never hit locally cached
    // ranges. Playback reads (via ResolvingDataSource customCacheKey) and
    // the progressive current-stream cacher below share this key, so
    // cached ranges are served locally across seeks and URL refreshes.
    return ResolvedStream(
        url = losslessStream.url,
        mimeType = losslessStream.mimeType,
        bitrateKbps = losslessStream.bitrateKbps,
        audioCodec = codec,
        cacheKey = "lossless:${track.mediaIdKey()}:${losslessStream.formatId}",
        isLossless = true,
        bitDepth = losslessStream.bitDepth.takeIf { it > 0 },
        samplingRateKHz = losslessStream.samplingRate.takeIf { it > 0 },
    )
}

internal suspend fun MusicPlayer.resolveYoutubeTrackAudioStream(
    track: PlayableTrack,
    videoId: String?,
): ResolvedStream {
    val canSearch = track.title.isNotBlank() && track.artist.isNotBlank() &&
        !track.artist.equals("Unknown artist", ignoreCase = true)
    val rejectedVideoIds = mutableSetOf<String>()
    var lastFailure: java.io.IOException? = null
    var resolved: YouTubeAudioStream? = null
    for (attempt in 0 until 3) {
        try {
            val targetVideoId = videoId?.takeIf { attempt == 0 && it.isNotBlank() }
                ?: innerTube.findBestMatch(
                    title = track.title,
                    artist = track.artist,
                    prefetchStreams = false,
                    excludedVideoIds = rejectedVideoIds,
                ).videoId
            rejectedVideoIds += targetVideoId
            resolved = innerTube.resolveAudioStream(targetVideoId)
            break
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (failure: java.io.IOException) {
            lastFailure?.takeIf { it !== failure }?.let(failure::addSuppressed)
            lastFailure = failure
            if (!canSearch) throw failure
        }
    }
    val ytStream = resolved ?: throw (lastFailure ?: java.io.IOException("No playable match found"))
    val trueBitrate = ytStream.bitrate.takeIf { it > 0 }?.let { (it + 500) / 1_000 }
    val rawCodec = ytStream.codec?.substringBefore(',')?.trim()?.uppercase()?.ifBlank {
        ytStream.mimeType?.substringAfter("audio/")?.substringBefore(';')?.uppercase()?.ifBlank { "WEBM" } ?: "WEBM"
    } ?: "WEBM"
    val codec = when {
        rawCodec.contains("OPUS") || rawCodec == "WEBM" -> "OPUS"
        rawCodec.contains("M4A") || rawCodec.contains("MP4") || rawCodec.contains("MP4A") || rawCodec.contains("AAC") -> "AAC"
        else -> rawCodec
    }
    return ResolvedStream(
        url = ytStream.url,
        mimeType = ytStream.mimeType.orEmpty(),
        bitrateKbps = trueBitrate,
        audioCodec = codec,
        cacheKey = ytStream.mediaCacheKey,
        requestHeaders = ytStream.requestHeaders,
        isLossless = false,
        samplingRateKHz = ytStream.sampleRateHz?.let { it / 1_000.0 },
        youtubeCandidate = ytStream,
    )
}

internal fun MusicPlayer.publishResolvedQuality(resolved: ResolvedStream) {
    _state.update {
        it.copy(
            bitrateKbps = resolved.bitrateKbps,
            audioCodec = resolved.audioCodec,
            isLossless = resolved.isLossless,
            bitDepth = resolved.bitDepth,
            samplingRateKHz = resolved.samplingRateKHz,
        )
    }
    updateBitPerfectState()
}

internal suspend fun MusicPlayer.resolveTrackAudioStreamWithRetry(
    track: PlayableTrack,
    videoId: String?,
    allowLossless: Boolean,
): ResolvedStream {
    val _ = runCatching { streamResolutionWakeLock?.acquire(60_000L) }
    try {
        var lastFailure: Throwable? = null
        repeat(2) { attempt ->
            try {
                return resolveTrackAudioStream(track, videoId, allowLossless)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Throwable) {
                lastFailure = error
                if (attempt == 0 && error is java.io.IOException) {
                    delay(PLAYBACK_RETRY_BASE_DELAY_MS + Random.nextLong(PLAYBACK_RETRY_JITTER_MS + 1L))
                } else {
                    throw error
                }
            }
        }
        throw lastFailure ?: java.io.IOException("Unable to resolve audio")
    } finally {
        val _ = runCatching {
            if (streamResolutionWakeLock?.isHeld == true) streamResolutionWakeLock?.release()
        }
    }
}

internal fun MusicPlayer.registerPreparedStream(stream: ResolvedStream) {
    preparedStreams.entries.removeIf { it.value.isExpired() }
    preparedStreams[stream.cacheKey] = stream
    if (preparedStreams.size <= MAX_PREPARED_STREAMS) return
    val activeKeys = if (playerDelegate.isInitialized()) {
        (0 until player.mediaItemCount).mapNotNullTo(mutableSetOf()) {
            player.getMediaItemAt(it).localConfiguration?.customCacheKey
        }
    } else {
        emptySet()
    }
    preparedStreams.keys
        .asSequence()
        .filterNot(activeKeys::contains)
        .take(preparedStreams.size - MAX_PREPARED_STREAMS)
        .forEach(preparedStreams::remove)
}

internal fun MusicPlayer.logStreamEvent(
    stage: String,
    stream: ResolvedStream,
    retry: Int,
    httpStatus: Int? = null,
    error: Throwable? = null,
) {
    val candidate = stream.youtubeCandidate
    val expiry = when {
        candidate?.expiresAtEpochMs == null -> "unknown"
        candidate.expiresAtEpochMs <= System.currentTimeMillis() -> "expired"
        else -> "fresh"
    }
    PlaybackDiagnostics.event(
        "Stream",
        "stage=$stage videoId=${candidate?.videoId.orEmpty()} " +
            "client=${candidate?.clientProfile ?: if (stream.isLossless) "LOSSLESS" else "unknown"} " +
            "itag=${candidate?.itag ?: -1} mime=${stream.mimeType} expiry=$expiry " +
            "retry=$retry http=${httpStatus ?: 0} error=${error?.javaClass?.simpleName.orEmpty()}",
    )
}

internal fun MusicPlayer.logResolutionFailure(
    track: PlayableTrack,
    stage: String,
    retry: Int,
    error: Throwable,
) {
    PlaybackDiagnostics.event(
        "Stream",
        "stage=$stage videoId=${track.videoId.orEmpty()} client=unresolved itag=-1 " +
            "mime=unknown expiry=unknown retry=$retry http=${error.httpStatusCodeOrNull() ?: 0} " +
            "error=${error.javaClass.simpleName}",
    )
    android.util.Log.e(
        "MusicPlayer",
        "Playback stream failure at $stage (${error.javaClass.simpleName})",
    )
}

internal fun MusicPlayer.ResolvedStream.isExpired(now: Long = System.currentTimeMillis()): Boolean =
    youtubeCandidate?.expiresAtEpochMs?.let { it - now <= RESOLVED_URL_EXPIRY_MARGIN_MS } == true

internal fun Throwable.causeChain(): Sequence<Throwable> =
    generateSequence(this) { current -> current.cause?.takeUnless { it === current } }

internal fun Throwable.httpStatusCodeOrNull(): Int? = causeChain()
    .filterIsInstance<HttpDataSource.InvalidResponseCodeException>()
    .firstOrNull()
    ?.responseCode

internal fun MusicPlayer.playbackRetryDelayMs(error: PlaybackException, retry: Int): Long {
    val status = error.httpStatusCodeOrNull()
    val transientHttp = status == 408 || status == 429 || (status != null && status in 500..599)
    val transientNetwork = error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
        error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ||
        error.errorCode == PlaybackException.ERROR_CODE_IO_UNSPECIFIED
    if (!transientHttp && !transientNetwork) return 0L
    val exponential = PLAYBACK_RETRY_BASE_DELAY_MS * (1L shl (retry - 1).coerceAtMost(3))
    return exponential + Random.nextLong(PLAYBACK_RETRY_JITTER_MS + 1L)
}

internal fun MusicPlayer.isRetryablePlaybackFailure(error: PlaybackException): Boolean {
    if (isUnsupportedMediaFailure(error)) return true
    val status = error.httpStatusCodeOrNull()
    if (status == 401 || status == 403 || status == 404 || status == 410 ||
        status == 408 || status == 429 || (status != null && status in 500..599)
    ) return true
    return error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
        error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ||
        error.errorCode == PlaybackException.ERROR_CODE_IO_INVALID_HTTP_CONTENT_TYPE ||
        error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ||
        error.errorCode == PlaybackException.ERROR_CODE_IO_UNSPECIFIED
}

internal fun MusicPlayer.publishStreamQuality(stream: com.specttre404.lastxwave.data.music.YouTubeAudioStream) {
    val trueBitrate = stream.bitrate.takeIf { value -> value > 0 }?.let { (it + 500) / 1_000 }
    val rawCodec = stream.mimeType?.substringAfter("audio/")?.substringBefore(';')?.uppercase()?.ifBlank { "WEBM" } ?: "WEBM"
    val codec = when {
        rawCodec.contains("OPUS") || rawCodec == "WEBM" -> "WEBM"
        rawCodec.contains("M4A") || rawCodec.contains("MP4") || rawCodec.contains("AAC") -> "M4A"
        else -> rawCodec
    }
    _state.update {
        it.copy(
            bitrateKbps = trueBitrate,
            audioCodec = codec,
            isLossless = false,
        )
    }
    updateBitPerfectState()
}

internal fun MusicPlayer.publishLocalTrackQuality(track: PlayableTrack) {
    val url = track.playbackUrl ?: return
    val retriever = android.media.MediaMetadataRetriever()
    try {
        if (url.startsWith("content://")) {
            retriever.setDataSource(appContext, Uri.parse(url))
        } else {
            retriever.setDataSource(url.removePrefix("file://"))
        }
        val mime = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_MIMETYPE)?.lowercase().orEmpty()
        val bitrateStr = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_BITRATE)
        val bitrateKbps = bitrateStr?.toIntOrNull()?.let { it / 1000 }
        val sampleRateStr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)
        } else null
        val sampleRateKHz = sampleRateStr?.toDoubleOrNull()?.let { it / 1000.0 }
        val bitDepthStr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_BITS_PER_SAMPLE)
        } else null
        val bitDepth = bitDepthStr?.toIntOrNull()

        val isFlac = mime.contains("flac") || url.endsWith(".flac", ignoreCase = true)
        val isM4a = mime.contains("mp4") || mime.contains("m4a") || mime.contains("aac") || url.endsWith(".m4a", ignoreCase = true)
        val isOpus = mime.contains("opus") || mime.contains("ogg") || url.endsWith(".opus", ignoreCase = true)
        val isMp3 = mime.contains("mp3") || mime.contains("mpeg") || url.endsWith(".mp3", ignoreCase = true)

        val codec = when {
            isFlac && ((bitDepth ?: 0) > 16 || (sampleRateKHz ?: 0.0) > 48.0) -> "HI-RES FLAC"
            isFlac -> "FLAC"
            isM4a -> "AAC"
            isOpus -> "OPUS"
            isMp3 -> "MP3"
            else -> "LOCAL AUDIO"
        }

        _state.update {
            it.copy(
                audioCodec = codec,
                bitrateKbps = bitrateKbps,
                bitDepth = bitDepth ?: if (isFlac) 16 else null,
                samplingRateKHz = sampleRateKHz ?: if (isFlac) 44.1 else null,
                isLossless = isFlac && (bitDepth ?: 0) > 16,
            )
        }
        updateBitPerfectState()
    } catch (_: Exception) {
        val isFlac = url.endsWith(".flac", ignoreCase = true)
        _state.update {
            it.copy(
                audioCodec = if (isFlac) "FLAC" else "AUDIO",
                bitDepth = if (isFlac) 16 else null,
                samplingRateKHz = if (isFlac) 44.1 else null,
                isLossless = isFlac,
            )
        }
        updateBitPerfectState()
    } finally {
        val _ = runCatching { retriever.release() }
    }
}

internal fun PlayableTrack.withYoutubeArtwork(): PlayableTrack =
    if (artworkUrl.isNullOrBlank() && !videoId.isNullOrBlank()) {
        copy(artworkUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg")
    } else this

internal fun PlayableTrack.toMediaItem(resolved: MusicPlayer.ResolvedStream? = null): MediaItem {
    val playbackUri = if (resolved != null) {
        Uri.parse(resolved.url)
    } else if (playbackUrl?.isNotBlank() == true) {
        if (playbackUrl.startsWith("/")) {
            Uri.fromFile(java.io.File(playbackUrl))
        } else {
            Uri.parse(playbackUrl)
        }
    } else if (!videoId.isNullOrBlank()) {
        Uri.Builder().scheme("lastwave").authority("youtube").appendPath(videoId)
            .appendQueryParameter("title", title)
            .appendQueryParameter("artist", artist)
            .build()
    } else {
        Uri.Builder().scheme("lastwave").authority("search")
            .appendQueryParameter("title", title)
            .appendQueryParameter("artist", artist)
            .build()
    }
    val mediaIdKey = mediaIdKey()
    return MediaItem.Builder()
        .setMediaId(mediaIdKey)
        .setUri(playbackUri)
        .apply {
            (resolved?.mimeType ?: playbackMimeType)?.takeIf(String::isNotBlank)?.let(::setMimeType)
            resolved?.let {
                setCustomCacheKey(it.cacheKey)
                // Segmented provider module: MPD uri + Widevine config so the
                // stock DASH source decrypts chunk-by-chunk via MediaCrypto.
                it.segmentedDrm?.let { descriptor ->
                    SegmentedDashBridge.drmConfigurationFor(descriptor)?.let(::setDrmConfiguration)
                }
            }
        }
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .setArtworkUri((artworkUrl?.takeIf(String::isNotBlank)
                    ?: (videoId ?: resolved?.youtubeCandidate?.videoId)?.let {
                        "https://i.ytimg.com/vi/$it/hqdefault.jpg"
                    })?.let(Uri::parse))
                .setIsPlayable(true)
                .build(),
        )
        .build()
}

internal fun PlayableTrack.mediaIdKey(): String = when {
    !playbackUrl.isNullOrBlank() -> "local:${playbackUrl}"
    !videoId.isNullOrBlank() -> videoId
    else -> "query:${artist.lowercase()}|${title.lowercase()}"
}

internal fun MediaItem.toPlayableTrack(): PlayableTrack {
    val uriStr = localConfiguration?.uri?.toString()
    val localUri = when {
        uriStr?.startsWith("content://") == true || uriStr?.startsWith("file://") == true || uriStr?.startsWith("/") == true -> uriStr
        mediaId.startsWith("local:") -> mediaId.removePrefix("local:")
        else -> null
    }
    return PlayableTrack(
        title = mediaMetadata.title?.toString().orEmpty().ifBlank { "Unknown track" },
        artist = mediaMetadata.artist?.toString().orEmpty().ifBlank { "Unknown artist" },
        album = mediaMetadata.albumTitle?.toString(),
        artworkUrl = mediaMetadata.artworkUri?.toString(),
        videoId = mediaId.takeUnless { it.startsWith("query:") || it.startsWith("local:") },
        playbackUrl = localUri,
        playbackMimeType = localConfiguration?.mimeType,
    )
}

fun GeneratedTrack.toPlayableTrack(): PlayableTrack {
    val videoId = youtubeVideoIdOrNull()
    return PlayableTrack(
        title = name,
        artist = artist,
        album = album,
        artworkUrl = artworkUrl ?: videoId?.let { "https://i.ytimg.com/vi/$it/hqdefault.jpg" },
        videoId = videoId,
    )
}

internal fun PlayableTrack.queueKey(): String = "$title|$artist".lowercase()

/**
 * Samsung One UI ships vendor FLAC decoders (c2.sec.flac.decoder,
 * OMX.SEC.FLAC.Decoder, OMX.Exynos.FLAC.Decoder) that decode 24-bit hi-res
 * FLAC to packed 24-bit PCM while failing to advertise
 * KEY_PCM_ENCODING = ENCODING_PCM_24BIT_PACKED in the output MediaFormat.
 * The 3-byte samples are then consumed as 2-byte: buffers drain exactly
 * 3/2 faster — chipmunk pitch at ~1.5x speed — and broken Left/Right byte
 * boundaries surface as harsh digital noise. Only FLAC is affected;
 * Opus/AAC/MP3 play normally, which is why the fault isolated to Samsung
 * hardware playing lossless files.
 *
 * Demotes Samsung vendor decoders to the end of the FLAC codec list so the
 * reliable reference AOSP software decoder (c2.android.flac.decoder) wins.
 * Every other mime type keeps Android's default codec order untouched.
 */
@get:OptIn(UnstableApi::class)
@OptIn(UnstableApi::class)
internal val accurateAudioMediaCodecSelector =
    MediaCodecSelector { mimeType, requiresSecureDecoder, requiresTunnelingDecoder ->
        val decoderInfos = runCatching {
            MediaCodecSelector.DEFAULT.getDecoderInfos(
                mimeType,
                requiresSecureDecoder,
                requiresTunnelingDecoder,
            )
        }.getOrDefault(emptyList())
        if (decoderInfos.isEmpty()) {
            emptyList()
        } else {
            // Deprioritize buggy vendor decoders (Samsung One UI / Exynos hardware decoders)
            // across audio MIME types to avoid misreported sample rates, 1.5x fast pitch shifts,
            // or digital boundary distortion. Standard AOSP/Google reference decoders take priority.
            decoderInfos.sortedBy { info -> audioDecoderPriority(info.name) }
        }
    }

/** 0 = trusted reference decoder, 1 = proprietary vendor decoder (demoted to avoid clock skew). */
internal fun audioDecoderPriority(name: String): Int {
    val lower = name.lowercase()
    return if (lower.contains("sec.") || lower.contains("exynos")) 1 else 0
}

internal fun PlayableTrack.searchQueueTitleKey(): String = title
    .lowercase()
    .replace(SEARCH_TITLE_VARIANT, " ")
    .replace(SEARCH_TITLE_NON_CHARACTER, "")

internal val SEARCH_TITLE_VARIANT = Regex(
    """\s*[\[(][^)\]]*\b(?:official|video|audio|lyrics?|cover|karaoke|remaster(?:ed)?|live|version|edit|mix|slowed|reverb)[^)\]]*[])]""",
    RegexOption.IGNORE_CASE,
)
internal val SEARCH_TITLE_NON_CHARACTER = Regex("[^\\p{L}\\p{N}]+")

