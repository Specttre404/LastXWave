@file:OptIn(UnstableApi::class)

package com.lastwave.app.playback

import android.media.AudioDeviceInfo
import android.media.AudioManager
import androidx.annotation.OptIn
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.util.UnstableApi
import com.lastwave.app.data.audio.ParametricEqParser
import com.lastwave.app.data.audio.TrackTrimRange
import com.lastwave.app.data.audio.TrackTrimStore
import com.lastwave.app.data.local.MiscSettings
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
