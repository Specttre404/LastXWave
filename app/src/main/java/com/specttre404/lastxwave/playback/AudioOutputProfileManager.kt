package com.specttre404.lastxwave.playback

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
enum class AudioOutputType(val id: String, val label: String) {
    USB_DAC("usb_dac", "USB DAC"),
    CAR_BT("car_bt", "Car Rig"),
    BLUETOOTH("bluetooth", "Bluetooth"),
    WIRED_HEADSET("wired_headset", "Wired Cans"),
    SPEAKER("speaker", "Speaker");

    companion object {
        fun fromId(id: String?): AudioOutputType =
            entries.firstOrNull { it.id == id } ?: SPEAKER
    }
}

@Serializable
enum class AudioFocusMode(val id: String, val label: String, val subtitle: String) {
    PAUSE("pause", "Pause", "Standard hush when alerts or apps grab audio"),
    DUCK("duck", "Duck 25%", "Smoothly dip vibe behind nav or calls"),
    IGNORE("ignore", "Keep Spinning", "Zero-interrupt playback over games & vids");

    companion object {
        fun fromId(id: String?): AudioFocusMode =
            entries.firstOrNull { it.id == id } ?: PAUSE
    }
}

@Serializable
data class OutputAudioProfile(
    val eqPresetName: String = "Flat",
    val eqGainsDb: List<Float> = List(31) { 0f },
    val autoEqId: String? = null,
    val crossfeedEnabled: Boolean = false,
    val spatialEnabled: Boolean = false,
    val bassHapticsEnabled: Boolean = false,
    val preampCeilingDb: Float = 0f,
)

/**
 * Classifies the active Android audio route into one of 5 dedicated output rigs
 * and handles deterministic JSON persistence of per-device audio profiles.
 */
object AudioOutputProfileManager {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val CAR_KEYWORDS = listOf(
        "car", "auto", "sync", "uconnect", "multimedia", "carplay", "android auto", "bmw", "audi", "ford", "honda", "toyota", "hyundai", "kia", "tesla",
    )

    fun classifyRoute(deviceTypes: List<Int>, deviceNames: List<String>): AudioOutputType {
        if (deviceTypes.any { it == AudioDeviceInfo.TYPE_USB_DEVICE || it == AudioDeviceInfo.TYPE_USB_HEADSET }) {
            return AudioOutputType.USB_DAC
        }
        val hasBt = deviceTypes.any {
            it == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                it == AudioDeviceInfo.TYPE_BLE_SPEAKER ||
                it == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
        }
        if (hasBt) {
            val isCar = deviceNames.any { rawName ->
                val lower = rawName.lowercase()
                CAR_KEYWORDS.any { kw -> lower.contains(kw) }
            }
            return if (isCar) AudioOutputType.CAR_BT else AudioOutputType.BLUETOOTH
        }
        if (deviceTypes.any { it == AudioDeviceInfo.TYPE_WIRED_HEADSET || it == AudioDeviceInfo.TYPE_WIRED_HEADPHONES }) {
            return AudioOutputType.WIRED_HEADSET
        }
        return AudioOutputType.SPEAKER
    }

    fun detectActiveOutputType(context: Context): AudioOutputType {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return AudioOutputType.SPEAKER
        val devices = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        return classifyRoute(
            deviceTypes = devices.map { it.type },
            deviceNames = devices.mapNotNull { it.productName?.toString() },
        )
    }

    fun encodeProfiles(profiles: Map<AudioOutputType, OutputAudioProfile>): String {
        val stringMap = profiles.mapKeys { it.key.id }
        return json.encodeToString(stringMap)
    }

    fun decodeProfiles(rawJson: String?): Map<AudioOutputType, OutputAudioProfile> {
        if (rawJson.isNullOrBlank()) return emptyMap()
        return runCatching {
            val decoded = json.decodeFromString<Map<String, OutputAudioProfile>>(rawJson)
            decoded.mapNotNull { (key, value) ->
                val type = AudioOutputType.entries.firstOrNull { it.id == key } ?: return@mapNotNull null
                type to value
            }.toMap()
        }.getOrDefault(emptyMap())
    }
}
