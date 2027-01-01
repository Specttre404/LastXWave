@file:OptIn(UnstableApi::class)

package com.specttre404.lastxwave.playback

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import com.specttre404.lastxwave.playback.MusicPlayer.Companion.MAX_PERSISTED_QUEUE_SIZE
import com.specttre404.lastxwave.playback.MusicPlayer.Companion.PLAYBACK_SESSION_KEY
import com.specttre404.lastxwave.playback.MusicPlayer.Companion.POSITION_PERSIST_INTERVAL_MS
import com.specttre404.lastxwave.playback.MusicPlayer.Companion.RESTORED_PREVIOUS_TRACKS
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

internal fun MusicPlayer.updateSignalPathImpl() {
    val snapshot = _state.value
    val trackKey = snapshot.current?.mediaIdKey()
    if (trackKey != lastHealthTrackKey) {
        lastHealthTrackKey = trackKey
        healthTracker.reset()
    }
    val initialized = playerDelegate.isInitialized()
    val sourceRateHz = snapshot.samplingRateKHz?.times(1000.0)?.toInt()?.takeIf { it > 0 }
    val appRateHz = audioSinks.firstNotNullOfOrNull { sink ->
        runCatching { sink.currentOutputSampleRateHz() }.getOrNull()?.takeIf { it > 0 }
    } ?: 0
    val platformRateHz = runCatching { audioManager?.mixerRateHz() }.getOrNull() ?: 0
    val speed = if (initialized) {
        runCatching { player.playbackParameters.speed }.getOrDefault(snapshot.speed)
    } else {
        snapshot.speed
    }
    val playerUnity = if (initialized) {
        runCatching { player.volume == 1f }.getOrDefault(true)
    } else {
        true
    }
    val appVolume = if (initialized) {
        val sinkVolume = audioSinks.minOfOrNull { sink ->
            runCatching { sink.currentVolume() }.getOrDefault(1f)
        } ?: 1f
        minOf(if (playerUnity) 1f else 0f, sinkVolume)
    } else {
        1f
    }
    val sysMax = runCatching {
        audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
    }.getOrNull() ?: 0
    val sysVol = runCatching {
        audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC)
    }.getOrNull() ?: 0
    val sysFixed = runCatching {
        audioManager?.isVolumeFixed()
    }.getOrNull() == true
    val dac = usbDacMonitor.state.value.dac
    val srcLabel = snapshot.audioCodec
        ?: if (snapshot.isLossless) "LOSSLESS" else "Audio"
    val sinkDirect = audioSinks.any { sink ->
        runCatching { sink.isBitPerfectBypassActive() }.getOrDefault(false)
    }
    val sinkStale = audioSinks.any { sink ->
        runCatching { sink.isBitPerfectConfigStale() }.getOrDefault(false)
    }
    val verdict = SignalPathVerifier.evaluate(
        isBitPerfectRequested = bitPerfectEnabled,
        isEqActive = snapshot.speed != 1.0f || snapshot.loopA != null,
        isCrossfeedActive = false,
        isMbcActive = false,
        isBalanceActive = false,
        isMonoActive = false,
        isVocalAttenuated = false,
        softwareVolume = snapshot.softwareVolume,
        speed = speed,
        pitchSemitones = 0.0f,
        isResampled = sourceRateHz != null && appRateHz != 0 && sourceRateHz != appRateHz,
    )
    val dspBypassActuallyActive =
        bitPerfectEnabled && nativeBitPerfectApplied && sinkDirect && !sinkStale && verdict.isBitPerfectVerified
    val telemetry = HiResStreamPolicy.classifyStream(
        mimeType = snapshot.current?.playbackMimeType,
        codec = snapshot.audioCodec,
        sampleRateHz = sourceRateHz ?: 44100,
        bitDepth = snapshot.bitDepth ?: 16,
        bitrateKbps = snapshot.bitrateKbps ?: 256,
        sourceName = srcLabel,
    )
    _resolvedStreamTelemetry.value = telemetry

    _signalPath.value = evaluateSignalPath(
        SignalPathInput(
            sourceLabel = srcLabel,
            sourceRateHz = sourceRateHz,
            sourceBitDepth = snapshot.bitDepth?.takeIf { it > 0 },
            isLossless = snapshot.isLossless,
            appOutputRateHz = appRateHz,
            platformMixerRateHz = platformRateHz,
            platformBitPerfectConfigured = audioSinks.any {
                runCatching { it.isPlatformBitPerfectConfigured() }.getOrDefault(false)
            },
            dspBypassEnabled = dspBypassActuallyActive,
            crossfadeMixing = outgoingPlayer != null,
            speed = speed,
            appVolume = appVolume,
            systemVolume = sysVol,
            systemVolumeMax = sysMax,
            systemVolumeFixed = sysFixed,
            dac = dac,
            routedToDac = routedDacDeviceId != null && routedDacDeviceId == dac?.deviceId,
            driftPpm = healthTracker.driftPpm,
            glitchCount = healthTracker.glitchCount,
            isPlaying = snapshot.isPlaying,
        ),
    )

    val isDsdOrDoP = snapshot.current?.playbackMimeType?.contains("dsd") == true ||
        snapshot.current?.title?.contains("DSD", ignoreCase = true) == true
    val routingState = bitPerfectOutputRouter.get().evaluateRouting(
        requestedSampleRate = sourceRateHz ?: 44100,
        requestedBitDepth = snapshot.bitDepth ?: 16,
        isDsdOrDoP = isDsdOrDoP,
        isExclusiveUsbRequested = bitPerfectEnabled,
        isExclusiveUsbConnected = usbDacMonitor.state.value.dac != null,
    )
    val decision = spatialAudioCapabilityProbe.get().makePlaybackDecision(
        mimeType = snapshot.current?.playbackMimeType,
    )
    _signalPathBadge.value = bitPerfectOutputRouter.get().formatSignalPathBadge(routingState, decision)
    _spatialDecision.value = decision

    if (isDsdOrDoP && routingState.dsdSafetyAction == DsdSafetyAction.FORCE_PCM_DECIMATION) {
        android.util.Log.i("MusicPlayer", "DSD/DoP safety lock engaged: forcing safe PCM decimation on non-USB route")
    }
}

internal fun MusicPlayer.stopAndClearImpl(clearSession: Boolean = true) = onMain {
    cancelCrossfade()
    resolutionRequests.values.forEach { it.second.cancel() }
    resolutionRequests.clear()
    cancelPendingPlaybackResolution()
    queueEnrichmentJob?.cancel()
    disableDiscoverQueue()
    disableRadioQueue()
    unavailableSkipJob?.cancel()
    sleepTimerDeadlineMs = null
    sleepTimerStep = 0
    sleepTimerRemainingTracks = null
    player.stop()
    player.clearMediaItems()
    preparedStreams.clear()
    _state.value = MusicPlayerState()
    if (clearSession) clearPersistedPlaybackSession()
    val _ = runCatching {
        if (noisyReceiverRegistered) {
            appContext.unregisterReceiver(becomingNoisyReceiver)
            noisyReceiverRegistered = false
        }
    }
    audioDeviceCallback?.let { cb ->
        val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val _ = runCatching { am?.unregisterAudioDeviceCallback(cb) }
        audioDeviceCallback = null
    }
    audioFocusRequest?.let { req ->
        val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val _ = runCatching { am?.abandonAudioFocusRequest(req) }
        audioFocusRequest = null
    }
    sleepTimerSensorController.release()
    appContext.stopService(Intent(appContext, MusicPlaybackService::class.java))
}

internal fun MusicPlayer.restorePlaybackSessionImpl(): Boolean {
    val raw = playbackPreferences.getString(PLAYBACK_SESSION_KEY, null) ?: return false
    val session = runCatching {
        persistenceJson.decodeFromString<PersistedPlaybackSession>(raw)
    }.getOrElse {
        clearPersistedPlaybackSession()
        return false
    }
    val restoredQueue = session.queue
        .filter { it.title.isNotBlank() && it.artist.isNotBlank() }
        .map {
            val isLocal = it.playbackUrl?.let { url ->
                url.startsWith("/") || url.startsWith("content://") || url.startsWith("file://")
            } == true
            if (isLocal) it else it.copy(playbackUrl = null, playbackMimeType = null)
        }
    if (restoredQueue.isEmpty()) {
        clearPersistedPlaybackSession()
        return false
    }
    val restoredIndex = session.currentIndex.coerceIn(restoredQueue.indices)
    discoverQueueActive = session.isEndlessQueue && session.sourceLabel == "Discover"
    radioQueueActive = session.isEndlessQueue && session.sourceLabel != "Discover"
    _state.value = MusicPlayerState(
        current = restoredQueue[restoredIndex],
        queue = restoredQueue,
        currentIndex = restoredIndex,
        sourceLabel = session.sourceLabel,
        isEndlessQueue = session.isEndlessQueue,
        positionMs = session.positionMs.coerceAtLeast(0),
        shuffleEnabled = session.shuffleEnabled,
        repeatMode = session.repeatMode,
        speed = session.speed,
    )
    pendingRestoredSession = session.copy(
        queue = restoredQueue,
        currentIndex = restoredIndex,
    )
    return true
}

internal fun MusicPlayer.persistPlaybackSessionImpl() {
    val snapshot = _state.value
    val sourceQueue = snapshot.queue.ifEmpty {
        snapshot.current?.let(::listOf).orEmpty()
    }
    if (sourceQueue.isEmpty()) {
        clearPersistedPlaybackSession()
        return
    }
    val sourceIndex = snapshot.currentIndex.coerceIn(sourceQueue.indices)
    val startIndex = (sourceIndex - RESTORED_PREVIOUS_TRACKS).coerceAtLeast(0)
    val endIndex = minOf(sourceQueue.size, startIndex + MAX_PERSISTED_QUEUE_SIZE)
    val persistedQueue = sourceQueue.subList(startIndex, endIndex).map {
        val isLocal = it.playbackUrl?.let { url ->
            url.startsWith("/") || url.startsWith("content://") || url.startsWith("file://")
        } == true
        if (isLocal) it else it.copy(playbackUrl = null, playbackMimeType = null)
    }
    val persistedIndex = sourceIndex - startIndex
    val signature = buildString {
        append(persistedQueue.size).append('|')
        append(persistedIndex).append('|')
        append(persistedQueue[persistedIndex].queueKey()).append('|')
        append(snapshot.positionMs / POSITION_PERSIST_INTERVAL_MS).append('|')
        append(snapshot.sourceLabel).append('|')
        append(snapshot.isEndlessQueue).append('|')
        append(snapshot.shuffleEnabled).append('|')
        append(snapshot.repeatMode).append('|')
        append(snapshot.speed)
    }
    if (signature == lastPersistedSignature) return
    val session = PersistedPlaybackSession(
        queue = persistedQueue,
        currentIndex = persistedIndex,
        positionMs = snapshot.positionMs.coerceAtLeast(0),
        sourceLabel = snapshot.sourceLabel,
        isEndlessQueue = snapshot.isEndlessQueue,
        shuffleEnabled = snapshot.shuffleEnabled,
        repeatMode = snapshot.repeatMode,
        speed = snapshot.speed,
    )
    lastPersistedSignature = signature
    val generation = ++persistenceGeneration
    playbackPersistenceJob?.cancel()
    playbackPersistenceJob = applicationScope.launch(Dispatchers.IO) {
        val encoded = runCatching { persistenceJson.encodeToString(session) }.getOrNull()
            ?: return@launch
        synchronized(playbackPersistenceLock) {
            if (generation == persistenceGeneration) {
                playbackPreferences.edit().putString(PLAYBACK_SESSION_KEY, encoded).apply()
            }
        }
    }
}

internal fun MusicPlayer.clearPersistedPlaybackSessionImpl() {
    pendingRestoredSession = null
    persistenceGeneration++
    playbackPersistenceJob?.cancel()
    playbackPersistenceJob = null
    lastPersistedSignature = ""
    synchronized(playbackPersistenceLock) {
        playbackPreferences.edit().remove(PLAYBACK_SESSION_KEY).apply()
    }
}

internal fun MusicPlayer.scheduleUnavailableMediaSkipImpl(
    failedIndex: Int,
    failedMediaId: String?,
    expectedGeneration: Long = playRequestGeneration.get(),
    failure: Throwable,
    allowAutoSkip: Boolean = true,
) {
    if (failure is kotlinx.coroutines.CancellationException || expectedGeneration != playRequestGeneration.get()) return
    if (!allowAutoSkip || !PlaybackSkipCircuitBreaker.shouldAllowSkip()) {
        player.pause()
        _state.update { it.copy(isPlaying = false, isBuffering = false, error = "Multiple tracks unavailable. Playback paused.") }
        return
    }
    if (failedIndex == androidx.media3.common.C.INDEX_UNSET || failedMediaId == null) return
    unavailableSkipJob?.cancel()
    unavailableSkipJob = applicationScope.launch(Dispatchers.Main.immediate) {
        kotlinx.coroutines.yield()
        val snapshot = _state.value
        val hasTimeline = !player.currentTimeline.isEmpty
        val failedItemStillQueued = if (hasTimeline) {
            failedIndex in 0 until player.mediaItemCount && player.getMediaItemAt(failedIndex).mediaId == failedMediaId
        } else {
            snapshot.queue.getOrNull(failedIndex)?.mediaIdKey() == failedMediaId
        }
        if (expectedGeneration != playRequestGeneration.get() ||
            !failedItemStillQueued || _state.value.currentIndex != failedIndex || player.isPlaying
        ) {
            unavailableSkipJob = null
            return@launch
        }
        unavailableMediaIds += failedMediaId
        if (!hasTimeline) {
            unavailableSkipJob = null
            val nextIndex = nextQueueIndex(snapshot)
            if (nextIndex == androidx.media3.common.C.INDEX_UNSET) {
                player.stop()
                _state.update { it.copy(isPlaying = false, isBuffering = false, error = "Track unavailable") }
            } else {
                playPendingQueueItem(nextIndex, snapshot)
            }
            return@launch
        }
        val timeline = player.currentTimeline
        val repeatMode = if (player.repeatMode == androidx.media3.common.Player.REPEAT_MODE_ALL) {
            androidx.media3.common.Player.REPEAT_MODE_ALL
        } else {
            androidx.media3.common.Player.REPEAT_MODE_OFF
        }
        var nextIndex = timeline.getNextWindowIndex(failedIndex, repeatMode, player.shuffleModeEnabled)
        var visited = 0
        while (nextIndex != androidx.media3.common.C.INDEX_UNSET && visited < player.mediaItemCount) {
            if (nextIndex == failedIndex) {
                nextIndex = androidx.media3.common.C.INDEX_UNSET
                break
            }
            if (player.getMediaItemAt(nextIndex).mediaId !in unavailableMediaIds) break
            nextIndex = timeline.getNextWindowIndex(nextIndex, repeatMode, player.shuffleModeEnabled)
            visited++
        }
        if (visited >= player.mediaItemCount) nextIndex = androidx.media3.common.C.INDEX_UNSET
        unavailableSkipJob = null
        if (nextIndex == androidx.media3.common.C.INDEX_UNSET) {
            player.stop()
            _state.update { it.copy(isPlaying = false, isBuffering = false, error = "Track unavailable") }
            return@launch
        }
        ensureForegroundService()
        _state.update { it.copy(error = null, isBuffering = true) }
        resolveAndPlayQueueItem(nextIndex)
    }
}
