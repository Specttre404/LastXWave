@file:OptIn(UnstableApi::class)

package com.specttre404.lastxwave.playback

import com.specttre404.lastxwave.playback.MusicPlayer.Companion.SLEEP_TIMER_MINUTES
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


internal fun MusicPlayer.setPlaybackSpeedImpl(speed: Float) = onMain {
    val targetSpeed = speed.coerceIn(0.5f, 2.0f)
    cancelCrossfade()
    if (playerDelegate.isInitialized()) {
        val curPitch = player.playbackParameters.pitch
        applyVarispeedPlaybackParams(targetSpeed, curPitch)
    }
    _state.update { it.copy(speed = targetSpeed) }
    persistPlaybackSession()
    }

internal fun MusicPlayer.setSpatialAudioImpl(enabled: Boolean, roomSize: Float = 0.6f, damping: Float = 0.5f, haasDelayMs: Float = 18.0f, widthRatio: Float = 1.3f) {
    val _ = runCatching { nativeAudioEngine.get().setSpatialAudio(enabled, roomSize, damping, haasDelayMs, widthRatio) }
    }

internal fun MusicPlayer.setVocalRemoverImpl(enabled: Boolean, strength: Float = 0.85f) {
    val _ = runCatching { nativeAudioEngine.get().setVocalRemover(enabled, strength) }
    }

internal fun MusicPlayer.getAudioMetersImpl(outputMeters: FloatArray = FloatArray(4)): FloatArray {
    return runCatching { nativeAudioEngine.get().getAudioMeters(outputMeters) }.getOrDefault(outputMeters)
    }

internal fun MusicPlayer.setMbcPresetImpl(presetId: Int) {
    val _ = runCatching { nativeAudioEngine.get().setMbcPreset(presetId) }
    }

internal fun MusicPlayer.setStereoBalanceImpl(balance: Float) {
    val _ = runCatching { nativeAudioEngine.get().setStereoBalance(balance) }
    }

internal fun MusicPlayer.setMonoDownmixImpl(enabled: Boolean) {
    val _ = runCatching { nativeAudioEngine.get().setMonoDownmix(enabled) }
    }

internal fun MusicPlayer.setHearingGuardLimitDbImpl(limitDb: Float) {
    val _ = runCatching { nativeAudioEngine.get().setHearingGuardLimitDb(limitDb) }
    }

internal fun MusicPlayer.setCorrectionEqBandsImpl(gainsDb: FloatArray) {
    val _ = runCatching { nativeAudioEngine.get().setCorrectionEqBands(gainsDb) }
    }

internal fun MusicPlayer.setLiveprogGainDbImpl(gainDb: Float) {
    val _ = runCatching { nativeAudioEngine.get().setLiveprogGainDb(gainDb) }
    }

internal fun MusicPlayer.setCrossfeedPresetImpl(presetId: Int) {
    val _ = runCatching { nativeAudioEngine.get().setCrossfeedPreset(presetId) }
    }

internal fun MusicPlayer.applyAutoTunedRoutingImpl(profile: com.specttre404.lastxwave.audio.AutoHardwareAudioTuner.HardwareAudioProfile) {
    // 1. Crossfeed
    if (profile.crossfeedRecommended) {
        val _ = runCatching { nativeAudioEngine.get().setCrossfeed(enabled = true, levelDb = 4.5f, cutoffHz = 700f) }
    } else {
        val _ = runCatching { nativeAudioEngine.get().setCrossfeed(enabled = false) }
    }

    // 2. Sub-Bass Haptics based on hardware profile
    val _ = runCatching {
        audioEffectsEngine.setSubBassHapticsEnabled(profile.hapticsEnabled)
    }

    // 3. AutoEQ Headphone Target Profile
    com.specttre404.lastxwave.audio.AutoEqDatabase.findProfile(profile.connectedDeviceName)?.let { gains ->
        runCatching { audioEffectsEngine.setParametricEqBands(gains) }
    }
    }

internal fun MusicPlayer.setSlowedReverbImpl(enabled: Boolean) {
    if (enabled) {
        setPlaybackSpeed(0.85f)
        val _ = runCatching { nativeAudioEngine.get().setSpatialAudio(true, roomSize = 0.75f, damping = 0.4f, haasDelayMs = 22.0f, widthRatio = 1.4f) }
    } else {
        setPlaybackSpeed(1.0f)
        val _ = runCatching { nativeAudioEngine.get().setSpatialAudio(false, 0f, 0f, 0f, 1f) }
    }
    }

    private var lastInsertedIndex: Int = -1

internal fun MusicPlayer.insertAfterLatestImpl(tracks: List<PlayableTrack>) = onMain {
    if (tracks.isEmpty()) return@onMain
    val currentQueue = _state.value.queue
    val insertPos = if (lastInsertedIndex in 0..currentQueue.size) {
        (lastInsertedIndex + 1).coerceAtMost(currentQueue.size)
    } else {
        (player.currentMediaItemIndex + 1).coerceIn(0, currentQueue.size)
    }
    val mediaItems = tracks.map { it.toMediaItem() }
    if (playerDelegate.isInitialized()) {
        player.addMediaItems(insertPos, mediaItems)
    }
    val mutableQueue = currentQueue.toMutableList()
    mutableQueue.addAll(insertPos, tracks)
    lastInsertedIndex = insertPos + tracks.size - 1
    _state.update { it.copy(queue = mutableQueue) }
    persistPlaybackSession()
    }

internal fun MusicPlayer.startFlowEndlessQueueImpl(tracks: List<PlayableTrack>, fallback: List<PlayableTrack> = emptyList()) = onMain {
    val list = if (tracks.isNotEmpty()) tracks else fallback
    if (list.isNotEmpty()) {
        playQueueInternal(list, startIndex = 0, endlessDiscover = true, sourceLabel = "FLOW Endless Radio")
    }
    }

internal fun MusicPlayer.setRepeatNImpl(count: Int) = onMain {
    val validCount = count.coerceAtLeast(0)
    _state.update { it.copy(repeatNRemaining = validCount) }
    }

internal fun MusicPlayer.setLoopAImpl(posMs: Long?) = onMain {
    _state.update { it.copy(loopA = posMs) }
    }

internal fun MusicPlayer.setLoopBImpl(posMs: Long?) = onMain {
    _state.update { it.copy(loopB = posMs) }
    }

internal fun MusicPlayer.clearABLoopImpl() = onMain {
    _state.update { it.copy(loopA = null, loopB = null) }
    }

internal fun MusicPlayer.setSoftwareVolumeImpl(vol: Float) = onMain {
    val target = vol.coerceIn(0f, 1f)
    _state.update { it.copy(softwareVolume = target) }
    usbDacMonitor.setUsbDacHardwareVolume(target)
    if (playerDelegate.isInitialized() && !bitPerfectEnabled) {
        player.volume = target
    }
    }

internal fun MusicPlayer.getAudioCacheUsageMbImpl(): Long {
    return runCatching { (mediaCache?.cacheSpace ?: 0L) / (1024 * 1024) }.getOrDefault(0L)
    }

internal fun MusicPlayer.clearAudioCacheImpl() {
    applicationScope.launch(Dispatchers.IO) {
        val _ = runCatching {
            val cache = mediaCache ?: return@launch
            cache.keys.forEach { key ->
                cache.removeResource(key)
            }
        }
    }
    }

internal fun MusicPlayer.setBitcrusherImpl(enabled: Boolean, bits: Int = 10, downsampleFactor: Int = 4) {
    val _ = runCatching { nativeAudioEngine.get().setBitcrusher(enabled, bits, downsampleFactor) }
    }

internal fun MusicPlayer.setSurroundVirtualizerImpl(enabled: Boolean, strength: Int = 800) {
    val _ = runCatching { nativeAudioEngine.get().setSpatialAudio(enabled, roomSize = 0.8f, damping = 0.3f, haasDelayMs = 24.0f, widthRatio = 1.8f) }
    }

internal fun MusicPlayer.setHotCueImpl(index: Int) {
    val currentPos = player.currentPosition
    hotCues[index] = currentPos
    }

internal fun MusicPlayer.jumpToHotCueImpl(index: Int) {
    hotCues[index]?.let { targetPos ->
        seekTo(targetPos)
    }
    }

internal fun MusicPlayer.clearHotCueImpl(index: Int) {
    hotCues.remove(index)
    }

internal fun MusicPlayer.startPhraseLoopImpl(bars: Int, bpm: Float) {
    if (_activeLoopBars.value == bars && isLooping) {
        exitLoop()
        return
    }
    val currentPos = player.currentPosition.coerceAtLeast(0L)
    val barDurationMs = ((60000f / bpm.coerceIn(70f, 160f)) * 4f).toLong().coerceAtLeast(3500L)
    loopStartMs = currentPos
    loopEndMs = currentPos + (bars * barDurationMs)
    isLooping = true
    _activeLoopBars.value = bars
    }

internal fun MusicPlayer.exitLoopImpl() {
    isLooping = false
    loopStartMs = -1L
    loopEndMs = -1L
    _activeLoopBars.value = 0
    }

internal fun MusicPlayer.updateCurrentTrackMetadataImpl(newTitle: String, newArtist: String, newAlbum: String) {
    _state.update { st ->
        st.copy(current = st.current?.copy(title = newTitle, artist = newArtist, album = newAlbum))
    }
    }

internal fun MusicPlayer.nudgePlaybackImpl(forward: Boolean) {
    val currentSpeed = player.playbackParameters.speed
    val nudgeFactor = if (forward) 1.03f else 0.97f
    player.setPlaybackSpeed(currentSpeed * nudgeFactor)
    applicationScope.launch {
        kotlinx.coroutines.delay(350)
        player.setPlaybackSpeed(currentSpeed)
    }
    }

internal fun MusicPlayer.setChannelBalanceImpl(pan: Float) {
    val clampedPan = pan.coerceIn(-1.0f, 1.0f)
    val angle = (clampedPan + 1.0f) * (Math.PI.toFloat() / 4.0f)
    val leftVol = kotlin.math.cos(angle)
    val rightVol = kotlin.math.sin(angle)
    val _ = runCatching { nativeAudioEngine.get().setSpatialAudio(true, roomSize = 0.5f, damping = 0.5f, haasDelayMs = 0f, widthRatio = rightVol / (leftVol.coerceAtLeast(0.01f))) }
    }

internal fun MusicPlayer.setConvolutionParamsImpl(
    preDelayMs: Float,
    tailTrimPercent: Float,
    stereoWidth: Float,
    lowCutHz: Float,
    highCutHz: Float
    ) {
    val _ = runCatching {
        nativeAudioEngine.get().setSpatialAudio(
            true,
            roomSize = tailTrimPercent.coerceIn(0.1f, 1.0f),
            damping = (highCutHz / 20000f).coerceIn(0.1f, 0.9f),
            haasDelayMs = preDelayMs.coerceIn(0f, 100f),
            widthRatio = stereoWidth.coerceIn(0.5f, 2.5f)
        )
    }
    }

internal fun MusicPlayer.setDecoupledSpeedAndPitchImpl(speed: Float, pitchSemitones: Float) = onMain {
    val pitchFactor = Math.pow(2.0, (pitchSemitones.coerceIn(-12f, 12f) / 12.0)).toFloat()
    applyVarispeedPlaybackParams(speed, pitchFactor)
    }

internal fun MusicPlayer.setPlaybackPitchImpl(semitones: Float) = onMain {
    val factor = Math.pow(2.0, (semitones.coerceIn(-12f, 12f) / 12.0)).toFloat()
    if (playerDelegate.isInitialized()) {
        val currentSpeed = player.playbackParameters.speed
        applyVarispeedPlaybackParams(currentSpeed, factor)
    }
    }

internal fun MusicPlayer.isBlacklistedImpl(track: PlayableTrack): Boolean {
    val misc = cachedMiscSettings
    val isMuted = track.videoId != null && track.videoId in misc.mutedTrackIds
    val isBlocked = misc.blockedArtists.any { it.equals(track.artist.trim(), ignoreCase = true) }
    return isMuted || isBlocked
    }

internal fun MusicPlayer.cycleSpeedImpl() = onMain {
    val current = if (playerDelegate.isInitialized()) player.playbackParameters.speed else 1f
    val next = when {
        current < 1f -> 1f
        current < 1.25f -> 1.25f
        current < 1.5f -> 1.5f
        current < 2f -> 2f
        else -> 0.75f
    }
    setPlaybackSpeed(next)
    }
internal fun MusicPlayer.cycleSleepTimerImpl() = onMain {
    setSleepTimerMinutes(SLEEP_TIMER_MINUTES[(sleepTimerStep + 1) % SLEEP_TIMER_MINUTES.size])
    }

internal fun MusicPlayer.setSleepTimerMinutesImpl(minutes: Int) = onMain {
    if (minutes <= 0) {
        clearSleepTimer()
        return@onMain
    }
    sleepTimerStep = SLEEP_TIMER_MINUTES.indexOf(minutes).coerceAtLeast(0)
    sleepTimerDeadlineMs = SystemClock.elapsedRealtime() + minutes * 60_000L
    sleepTimerRemainingTracks = null
    _state.update {
        it.copy(
            sleepTimerRemainingMs = sleepTimerDeadlineMs?.minus(SystemClock.elapsedRealtime()),
            sleepTimerRemainingTracks = null,
        )
    }
    }

internal fun MusicPlayer.setSleepTimerTracksImpl(tracks: Int) = onMain {
    if (tracks <= 0) {
        clearSleepTimer()
        return@onMain
    }
    sleepTimerDeadlineMs = null
    sleepTimerStep = 0
    sleepTimerRemainingTracks = tracks
    _state.update {
        it.copy(
            sleepTimerRemainingMs = null,
            sleepTimerRemainingTracks = tracks,
        )
    }
    }

internal fun MusicPlayer.setSleepTimerAfterCurrentTrackImpl() = setSleepTimerTracks(1)

internal fun MusicPlayer.clearSleepTimerImpl() = onMain {
    sleepTimerDeadlineMs = null
    sleepTimerStep = 0
    sleepTimerRemainingTracks = null
    if (playerDelegate.isInitialized()) player.volume = 1f
    _state.update {
        it.copy(
            sleepTimerRemainingMs = null,
            sleepTimerRemainingTracks = null,
        )
    }
    }


