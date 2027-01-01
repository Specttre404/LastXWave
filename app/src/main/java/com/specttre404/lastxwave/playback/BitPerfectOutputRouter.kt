package com.specttre404.lastxwave.playback

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

enum class BitPerfectTier {
    EXCLUSIVE_USB_UAC2_DIRECT,
    ANDROID14_OS_BITPERFECT_MIXER,
    QUALCOMM_DIRECT_PCM_HAL,
    STANDARD_SHARED_AUDIO_TRACK,
}

enum class DsdSafetyAction {
    NATIVE_DSD_OR_DOP_PASSTHROUGH,
    FORCE_PCM_DECIMATION,
}

data class BitPerfectRoutingState(
    val activeTier: BitPerfectTier,
    val isUsbDacConnected: Boolean,
    val isDsdOrDoPActive: Boolean,
    val dsdSafetyAction: DsdSafetyAction,
    val statusLabel: String,
)

@Singleton
class BitPerfectOutputRouter @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    fun resolveDsdOutputSafety(
        isDsdOrDoP: Boolean,
        activeDeviceType: Int,
        isExclusiveUsbDacConnected: Boolean,
    ): DsdSafetyAction {
        if (!isDsdOrDoP) return DsdSafetyAction.NATIVE_DSD_OR_DOP_PASSTHROUGH

        val isSafeUsbDac = isExclusiveUsbDacConnected &&
            (activeDeviceType == AudioDeviceInfo.TYPE_USB_DEVICE || activeDeviceType == AudioDeviceInfo.TYPE_USB_HEADSET)

        return if (isSafeUsbDac) {
            DsdSafetyAction.NATIVE_DSD_OR_DOP_PASSTHROUGH
        } else {
            // Speaker, Bluetooth, Wired Headset, or USB Detached MUST force PCM decimation
            DsdSafetyAction.FORCE_PCM_DECIMATION
        }
    }

    fun evaluateRouting(
        requestedSampleRate: Int,
        requestedBitDepth: Int,
        isDsdOrDoP: Boolean,
        isExclusiveUsbRequested: Boolean,
        isExclusiveUsbConnected: Boolean,
    ): BitPerfectRoutingState {
        val currentDevice = getActiveOutputDeviceType()
        val dsdSafety = resolveDsdOutputSafety(
            isDsdOrDoP = isDsdOrDoP,
            activeDeviceType = currentDevice,
            isExclusiveUsbDacConnected = isExclusiveUsbConnected,
        )

        val tier = when {
            isExclusiveUsbRequested && isExclusiveUsbConnected -> BitPerfectTier.EXCLUSIVE_USB_UAC2_DIRECT
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && isUsbOutputActive() ->
                BitPerfectTier.ANDROID14_OS_BITPERFECT_MIXER
            hasDirectPcmHalSupport(requestedSampleRate) -> BitPerfectTier.QUALCOMM_DIRECT_PCM_HAL
            else -> BitPerfectTier.STANDARD_SHARED_AUDIO_TRACK
        }

        val label = when (tier) {
            BitPerfectTier.EXCLUSIVE_USB_UAC2_DIRECT ->
                if (dsdSafety == DsdSafetyAction.NATIVE_DSD_OR_DOP_PASSTHROUGH) "Exclusive USB UAC2 · $requestedSampleRate Hz / $requestedBitDepth-bit"
                else "Exclusive USB UAC2 (PCM Decimation) · $requestedSampleRate Hz"
            BitPerfectTier.ANDROID14_OS_BITPERFECT_MIXER -> "Android 14 OS Bit-Perfect Mixer · $requestedSampleRate Hz"
            BitPerfectTier.QUALCOMM_DIRECT_PCM_HAL -> "Direct PCM HAL · $requestedSampleRate Hz"
            BitPerfectTier.STANDARD_SHARED_AUDIO_TRACK -> "Shared AudioTrack · Resampled"
        }

        return BitPerfectRoutingState(
            activeTier = tier,
            isUsbDacConnected = isExclusiveUsbConnected,
            isDsdOrDoPActive = isDsdOrDoP && dsdSafety == DsdSafetyAction.NATIVE_DSD_OR_DOP_PASSTHROUGH,
            dsdSafetyAction = dsdSafety,
            statusLabel = label,
        )
    }

    fun selectPreferredOutputDeviceType(deviceTypes: List<Int>): Int {
        if (deviceTypes.contains(AudioDeviceInfo.TYPE_USB_DEVICE)) return AudioDeviceInfo.TYPE_USB_DEVICE
        if (deviceTypes.contains(AudioDeviceInfo.TYPE_USB_HEADSET)) return AudioDeviceInfo.TYPE_USB_HEADSET
        if (deviceTypes.contains(AudioDeviceInfo.TYPE_HDMI_EARC)) return AudioDeviceInfo.TYPE_HDMI_EARC
        if (deviceTypes.contains(AudioDeviceInfo.TYPE_HDMI)) return AudioDeviceInfo.TYPE_HDMI
        if (deviceTypes.contains(AudioDeviceInfo.TYPE_WIRED_HEADPHONES)) return AudioDeviceInfo.TYPE_WIRED_HEADPHONES
        if (deviceTypes.contains(AudioDeviceInfo.TYPE_WIRED_HEADSET)) return AudioDeviceInfo.TYPE_WIRED_HEADSET
        if (deviceTypes.contains(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP)) return AudioDeviceInfo.TYPE_BLUETOOTH_A2DP
        if (deviceTypes.contains(AudioDeviceInfo.TYPE_BLE_HEADSET)) return AudioDeviceInfo.TYPE_BLE_HEADSET
        return deviceTypes.firstOrNull() ?: AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
    }

    fun getActiveOutputDeviceType(): Int {
        if (audioManager == null) return AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
        val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val deviceTypes = outputs.filter { it.isSink }.map { it.type }
        return selectPreferredOutputDeviceType(deviceTypes)
    }

    fun formatSignalPathBadge(
        routingState: BitPerfectRoutingState,
        spatialDecision: SpatialPlaybackDecision,
    ): String {
        return when {
            routingState.activeTier == BitPerfectTier.EXCLUSIVE_USB_UAC2_DIRECT ->
                if (routingState.isDsdOrDoPActive) "USB UAC2 · Native DSD/DoP" else "USB UAC2 · Bit-Perfect"
            spatialDecision == SpatialPlaybackDecision.HARDWARE_ATMOS_BYPASS_DSP -> "Hardware Atmos · DSP Bypassed"
            spatialDecision == SpatialPlaybackDecision.HDMI_EARC_TRUEHD_PASSTHROUGH -> "HDMI eARC · Dolby TrueHD"
            routingState.activeTier == BitPerfectTier.ANDROID14_OS_BITPERFECT_MIXER -> "Android 14 OS Bit-Perfect"
            routingState.activeTier == BitPerfectTier.QUALCOMM_DIRECT_PCM_HAL -> "Direct PCM HAL"
            spatialDecision == SpatialPlaybackDecision.SOFTWARE_CORE_TO_HRTF_OR_STEREO -> "Software HRTF Spatial"
            else -> "Standard PCM Pipeline"
        }
    }

    private fun isUsbOutputActive(): Boolean {
        val type = getActiveOutputDeviceType()
        return type == AudioDeviceInfo.TYPE_USB_DEVICE || type == AudioDeviceInfo.TYPE_USB_HEADSET
    }

    private fun hasDirectPcmHalSupport(sampleRate: Int): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || audioManager == null) return false
        return try {
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            val profiles = audioManager.getDirectProfilesForAttributes(attributes)
            profiles.any { profile ->
                profile.sampleRates.contains(sampleRate)
            }
        } catch (_: Exception) {
            false
        }
    }
}
