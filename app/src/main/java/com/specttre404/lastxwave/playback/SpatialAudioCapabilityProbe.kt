package com.specttre404.lastxwave.playback

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.MediaCodecList
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

enum class SpatialPlaybackDecision {
    HARDWARE_ATMOS_BYPASS_DSP,
    HDMI_EARC_TRUEHD_PASSTHROUGH,
    SOFTWARE_CORE_TO_HRTF_OR_STEREO,
    STANDARD_PCM_PIPELINE,
}

data class SpatialHardwareCapabilities(
    val hasHardwareEac3JocCodec: Boolean,
    val hasHardwareAc4Codec: Boolean,
    val hasDirectAtmosProfile: Boolean,
    val hasHdmiEArcOutput: Boolean,
    val isSystemSpatializerActive: Boolean,
)

@Singleton
class SpatialAudioCapabilityProbe @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val audioManager: AudioManager? = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    fun probeCapabilities(): SpatialHardwareCapabilities {
        val am: AudioManager? = audioManager
        val hasEac3Joc = hasCodecForMime("audio/eac3-joc")
        val hasAc4 = hasCodecForMime("audio/ac4")
        val hasHdmi = checkHdmiOutputActive()

        var hasDirectAtmos = false
        var spatializerActive = false

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && am != null) {
            runCatching {
                val attributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
                val profiles = am.getDirectProfilesForAttributes(attributes)
                hasDirectAtmos = profiles.any { profile ->
                    profile.format == AudioFormat.ENCODING_E_AC3_JOC ||
                        profile.format == AudioFormat.ENCODING_AC4 ||
                        (hasHdmi && profile.format == AudioFormat.ENCODING_DOLBY_TRUEHD)
                }
            }
            runCatching {
                val spatializer = am.spatializer
                spatializerActive = spatializer.isAvailable && spatializer.isEnabled
            }
        }

        return SpatialHardwareCapabilities(
            hasHardwareEac3JocCodec = hasEac3Joc,
            hasHardwareAc4Codec = hasAc4,
            hasDirectAtmosProfile = hasDirectAtmos,
            hasHdmiEArcOutput = hasHdmi,
            isSystemSpatializerActive = spatializerActive,
        )
    }

    fun makePlaybackDecision(
        mimeType: String?,
        caps: SpatialHardwareCapabilities = probeCapabilities(),
    ): SpatialPlaybackDecision {
        val cleanMime = mimeType?.lowercase(Locale.ROOT).orEmpty()
        val isDolbyAtmosStream = cleanMime.contains("eac3-joc") || cleanMime.contains("ac4") || cleanMime.contains("joc")
        val isTrueHdStream = cleanMime.contains("truehd") || cleanMime.contains("true-hd")

        return when {
            isTrueHdStream && caps.hasHdmiEArcOutput -> SpatialPlaybackDecision.HDMI_EARC_TRUEHD_PASSTHROUGH
            isDolbyAtmosStream && (caps.hasHardwareEac3JocCodec || caps.hasHardwareAc4Codec || caps.hasDirectAtmosProfile) ->
                SpatialPlaybackDecision.HARDWARE_ATMOS_BYPASS_DSP
            isDolbyAtmosStream -> SpatialPlaybackDecision.SOFTWARE_CORE_TO_HRTF_OR_STEREO
            caps.isSystemSpatializerActive -> SpatialPlaybackDecision.SOFTWARE_CORE_TO_HRTF_OR_STEREO
            else -> SpatialPlaybackDecision.STANDARD_PCM_PIPELINE
        }
    }

    private fun checkHdmiOutputActive(): Boolean {
        if (audioManager == null) return false
        val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        return devices.any { dev ->
            dev.type == AudioDeviceInfo.TYPE_HDMI || dev.type == AudioDeviceInfo.TYPE_HDMI_EARC
        }
    }

    private fun hasCodecForMime(mime: String): Boolean {
        return try {
            val list = MediaCodecList(MediaCodecList.REGULAR_CODECS)
            list.codecInfos.any { info ->
                !info.isEncoder && info.supportedTypes.any { it.equals(mime, ignoreCase = true) }
            }
        } catch (_: Exception) {
            false
        }
    }
}
