@file:OptIn(UnstableApi::class)

package com.specttre404.lastxwave.playback

import android.media.AudioDeviceInfo
import android.media.AudioManager
import androidx.annotation.OptIn
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.util.UnstableApi
import com.specttre404.lastxwave.data.audio.ParametricEqParser
import com.specttre404.lastxwave.data.audio.TrackTrimRange
import com.specttre404.lastxwave.data.audio.TrackTrimStore
import com.specttre404.lastxwave.data.local.MiscSettings
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Cohesive V2.8B Pro Audio DSP & playback ops extracted from [MusicPlayer]
 * so `MusicPlayer.kt` remains compact and maintainable.
 */
internal fun MusicPlayer.syncProAudioSettingsToEngine(settings: MiscSettings) {
    val peqProfile = ParametricEqParser.decodeProfile(settings.peqProfileJson)
    nativeAudioEngine.get().setParametricEq(settings.peqEnabled, peqProfile.preampDb, peqProfile.bands)
    nativeAudioEngine.get().setStereoChannelControls(
        balance = settings.stereoBalance,
        monoDownmix = settings.monoDownmix,
        channelSwap = settings.channelSwap,
        phaseInvert = settings.phaseInvert,
    )
    nativeAudioEngine.get().setAnalogDynamics(
        nightEnabled = settings.nightCompressorEnabled,
        nightStrength = settings.nightCompressorStrength,
        tubeWarmth = settings.tubeWarmthAmount,
        subBassHarmonics = settings.subBassHarmonicsAmount,
    )
    vinylVarispeedLock = settings.vinylVarispeedLock
    crossfadeCurve = CrossfadeCurve.fromId(settings.crossfadeCurve)
    keepAlbumTracksGapless = settings.keepAlbumTracksGapless
    microFadeMs = settings.microFadeMs
    cachedTrimMap = TrackTrimStore.decodeTrimMap(settings.trackTrimMapJson)
    cachedBookmarksMap = com.specttre404.lastxwave.data.audio.TrackBookmarkStore.decodeAll(settings.trackBookmarksJson)
}

internal fun MusicPlayer.bookmarksFor(track: PlayableTrack?): List<com.specttre404.lastxwave.data.audio.TrackBookmark> {
    val key = trackTrimKey(track) ?: return emptyList()
    return cachedBookmarksMap[key].orEmpty()
}

internal fun MusicPlayer.addBookmarkImpl(track: PlayableTrack, positionMs: Long, label: String) {
    val key = trackTrimKey(track) ?: return
    val current = cachedBookmarksMap[key].orEmpty()
    val nextList = com.specttre404.lastxwave.data.audio.TrackBookmarkStore.addBookmark(current, positionMs, label)
    val nextMap = com.specttre404.lastxwave.data.audio.TrackBookmarkStore.putTrackBookmarks(cachedBookmarksMap, key, nextList)
    cachedBookmarksMap = nextMap
    applicationScope.launch {
        settingsPreferences.setTrackBookmarksJson(com.specttre404.lastxwave.data.audio.TrackBookmarkStore.encodeAll(nextMap))
    }
}

internal fun MusicPlayer.removeBookmarkImpl(track: PlayableTrack, bookmarkId: String) {
    val key = trackTrimKey(track) ?: return
    val current = cachedBookmarksMap[key].orEmpty()
    val nextList = com.specttre404.lastxwave.data.audio.TrackBookmarkStore.removeBookmark(current, bookmarkId)
    val nextMap = com.specttre404.lastxwave.data.audio.TrackBookmarkStore.putTrackBookmarks(cachedBookmarksMap, key, nextList)
    cachedBookmarksMap = nextMap
    applicationScope.launch {
        settingsPreferences.setTrackBookmarksJson(com.specttre404.lastxwave.data.audio.TrackBookmarkStore.encodeAll(nextMap))
    }
}

internal fun MusicPlayer.dropQuickBookmarkImpl() {
    val active = _state.value.current ?: return
    val pos = _state.value.positionMs.coerceAtLeast(0L)
    addBookmarkImpl(active, pos, "Pin @ ${com.specttre404.lastxwave.data.audio.TrackBookmarkStore.formatBookmarkTime(pos)}")
}

internal fun MusicPlayer.saveQueueSnapshotAtomicAsync() {
    val st = _state.value
    if (st.queue.isEmpty()) return
    val snapshot = QueuePersistenceSnapshot(
        tracks = st.queue.take(QueuePersistenceStore.MAX_SAVED_TRACKS).map { t ->
            PersistedQueueTrack(
                title = t.title,
                artist = t.artist,
                album = t.album,
                artworkUrl = t.artworkUrl,
                videoId = t.videoId,
                playbackUrl = t.playbackUrl,
            )
        },
        activeIndex = st.currentIndex.coerceAtLeast(0),
        positionMs = st.positionMs.coerceAtLeast(0L),
        loopStartMs = _abLoopState.value.pointAMs,
        loopEndMs = _abLoopState.value.pointBMs,
        savedAtMs = System.currentTimeMillis(),
    )
    applicationScope.launch(kotlinx.coroutines.Dispatchers.IO) {
        QueuePersistenceStore.saveToFileAtomic(QueuePersistenceStore.snapshotFile(appContext), snapshot)
    }
}

internal fun MusicPlayer.restoreQueueSnapshotIfAvailable() {
    if (_state.value.queue.isNotEmpty()) return
    applicationScope.launch(kotlinx.coroutines.Dispatchers.IO) {
        val snapshot = QueuePersistenceStore.loadFromFile(QueuePersistenceStore.snapshotFile(appContext)) ?: return@launch
        val restored = snapshot.tracks.map { t ->
            PlayableTrack(
                title = t.title,
                artist = t.artist,
                album = t.album,
                artworkUrl = t.artworkUrl,
                videoId = t.videoId,
                playbackUrl = t.playbackUrl,
            )
        }
        if (restored.isEmpty()) return@launch
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main.immediate) {
            if (_state.value.queue.isEmpty()) {
                _state.update {
                    it.copy(
                        queue = restored,
                        currentIndex = snapshot.activeIndex.coerceIn(0, restored.lastIndex),
                        current = restored.getOrNull(snapshot.activeIndex.coerceIn(0, restored.lastIndex)),
                        positionMs = snapshot.positionMs.coerceAtLeast(0L),
                        isPlaying = false, // Restore silently without blasting audio after reboot
                    )
                }
            }
        }
    }
}

internal fun MusicPlayer.trackTrimKey(track: PlayableTrack?): String? {
    if (track == null) return null
    val vid = track.videoId?.trim()
    return if (!vid.isNullOrEmpty()) "id:$vid" else "t:${track.title.trim().lowercase()}|${track.artist.trim().lowercase()}"
}

internal fun MusicPlayer.trimRangeFor(track: PlayableTrack?): TrackTrimRange? {
    val key = trackTrimKey(track) ?: return null
    return cachedTrimMap[key]
}

internal fun MusicPlayer.saveTrackTrimRangeImpl(track: PlayableTrack, startMs: Long, endMs: Long, durationMs: Long) {
    val key = trackTrimKey(track) ?: return
    val sanitized = TrackTrimStore.sanitizeTrimRange(startMs, endMs, durationMs)
    cachedTrimMap = TrackTrimStore.putWithLruCap(cachedTrimMap, key, sanitized)
    applicationScope.launch { settingsPreferences.saveTrackTrimRange(key, sanitized) }
}

internal fun MusicPlayer.buildLiveSignalPathInspection(): SignalPathInspectionReport {
    val st = _state.value
    val misc = cachedMiscSettings
    val activeModules = buildList {
        if (misc.peqEnabled) add("16-Band PEQ")
        if (misc.convolutionPresetId != "off" && misc.convolutionPresetId.isNotBlank()) add("Convolution IR")
        if (misc.isStudioMasterClarityEnabled) add("Studio Clarity")
        if (misc.crossfeedEnabled) add("BS2B Crossfeed")
        if (misc.nightCompressorEnabled) add("2 AM Night Rig")
        if (misc.tubeWarmthAmount > 0.01f) add("Tube Warmth")
        if (misc.subBassHarmonicsAmount > 0.01f) add("Sub-Bass Harmonics")
        if (misc.volumeBoostDb > 0.05f) add("Boost +${"%.1f".format(misc.volumeBoostDb)} dB")
        if (misc.stereoBalance != 0f) add("L/R Pan")
        if (misc.monoDownmix) add("Mono")
        if (misc.channelSwap) add("L↔R Swap")
        if (misc.phaseInvert) add("Ø Invert")
    }
    val am = audioManager
    val outDevices = runCatching { am?.getDevices(AudioManager.GET_DEVICES_OUTPUTS) }.getOrNull().orEmpty()
    val preferred = outDevices.firstOrNull {
        it.type == AudioDeviceInfo.TYPE_USB_DEVICE || it.type == AudioDeviceInfo.TYPE_USB_HEADSET
    } ?: outDevices.firstOrNull {
        it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || it.type == AudioDeviceInfo.TYPE_BLE_HEADSET
    } ?: outDevices.firstOrNull {
        it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES || it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET
    } ?: outDevices.firstOrNull()
    val routeName = preferred?.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Device Speaker"
    val srcRateHz = ((st.samplingRateKHz ?: 48.0) * 1000.0).toInt()
    val outRateHz = runCatching {
        nativeAudioEngine.get().outputSampleRate.takeIf { it > 0 }
            ?: am?.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toIntOrNull()
            ?: 48_000
    }.getOrDefault(48_000)
    val usbDirect = preferred != null &&
        (preferred.type == AudioDeviceInfo.TYPE_USB_DEVICE || preferred.type == AudioDeviceInfo.TYPE_USB_HEADSET) &&
        bitPerfectEnabled &&
        nativeBitPerfectApplied

    return SignalPathInspector.buildSignalPathReport(
        sourceCodec = st.audioCodec ?: if (st.isLossless) "FLAC" else "Opus/AAC",
        sourceSampleRateHz = srcRateHz,
        sourceBitDepth = st.bitDepth ?: 16,
        sourceBitrateKbps = st.bitrateKbps ?: 0,
        dspSampleRateHz = outRateHz,
        activeDspModules = activeModules,
        outputRouteName = routeName,
        outputSampleRateHz = outRateHz,
        isHardwareOffloadActive = false,
        isUsbDirectActive = usbDirect,
    )
}

internal fun MusicPlayer.applyVolumeRampAsync(
    from: Float,
    to: Float,
    durationMs: Int,
    onComplete: (() -> Unit)? = null,
) {
    microFadeJob?.cancel()
    if (durationMs <= 0 || !playerDelegate.isInitialized() || bitPerfectEnabled) {
        if (playerDelegate.isInitialized()) player.volume = to.coerceIn(0f, 1f)
        onComplete?.invoke()
        return
    }
    val steps = (durationMs / 16).coerceIn(3, 25)
    val stepDelayMs = (durationMs / steps).toLong().coerceAtLeast(8L)
    microFadeJob = applicationScope.launch(kotlinx.coroutines.Dispatchers.Main.immediate) {
        for (i in 1..steps) {
            val frac = i.toFloat() / steps.toFloat()
            val v = (from + (to - from) * frac).coerceIn(0f, 1f)
            if (playerDelegate.isInitialized()) player.volume = v
            delay(stepDelayMs)
        }
        onComplete?.invoke()
    }
}

internal fun MusicPlayer.applyVarispeedPlaybackParams(speed: Float, userPitchRatio: Float) {
    if (!playerDelegate.isInitialized()) return
    val clampedSpeed = speed.coerceIn(0.5f, 2.0f)
    val effectivePitch = VarispeedMath.resolveEffectivePitch(
        speed = clampedSpeed,
        userPitch = userPitchRatio,
        varispeedLocked = vinylVarispeedLock,
    )
    player.playbackParameters = PlaybackParameters(clampedSpeed, effectivePitch)
}
