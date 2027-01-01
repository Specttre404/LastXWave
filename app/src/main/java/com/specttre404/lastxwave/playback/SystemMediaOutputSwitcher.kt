package com.specttre404.lastxwave.playback

import android.content.Context
import android.content.Intent
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.provider.Settings
import android.widget.Toast

/**
 * Pure label resolver & 1-tap native Android 15+ SystemUI Media Output Switcher.
 * Graceful fallback chain: SystemUI Media Output Dialog -> Volume Panel -> Bluetooth Settings.
 */
object SystemMediaOutputSwitcher {

    const val ACTION_MEDIA_OUTPUT_DIALOG = "com.android.systemui.action.LAUNCH_MEDIA_OUTPUT_DIALOG"
    const val EXTRA_PACKAGE_NAME = "com.android.systemui.extra.PACKAGE_NAME"

    fun resolveActiveOutputLabel(deviceType: Int, productName: String? = null): String {
        val cleanName = productName?.trim()?.takeIf { it.isNotBlank() }
        return when (deviceType) {
            AudioDeviceInfo.TYPE_USB_DEVICE,
            AudioDeviceInfo.TYPE_USB_HEADSET,
            AudioDeviceInfo.TYPE_USB_ACCESSORY,
            -> cleanName?.let { "USB DAC · $it" } ?: "USB DAC Rig"
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLE_HEADSET,
            AudioDeviceInfo.TYPE_BLE_SPEAKER,
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
            -> cleanName?.let { "BT · $it" } ?: "BT Buds"
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_LINE_ANALOG,
            AudioDeviceInfo.TYPE_LINE_DIGITAL,
            -> cleanName?.let { "Wired · $it" } ?: "Wired Cans"
            AudioDeviceInfo.TYPE_HDMI,
            AudioDeviceInfo.TYPE_HDMI_ARC,
            AudioDeviceInfo.TYPE_HDMI_EARC,
            -> cleanName ?: "HDMI Deck"
            else -> "Phone Rig"
        }
    }

    fun getCurrentOutputLabel(context: Context): String {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return "Phone Rig"
        val devices = runCatching { am.getDevices(AudioManager.GET_DEVICES_OUTPUTS) }.getOrNull().orEmpty()
        val preferred = devices.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_USB_DEVICE || it.type == AudioDeviceInfo.TYPE_USB_HEADSET
        } ?: devices.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || it.type == AudioDeviceInfo.TYPE_BLE_HEADSET
        } ?: devices.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES || it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET
        } ?: devices.firstOrNull()
        return preferred?.let { resolveActiveOutputLabel(it.type, it.productName?.toString()) } ?: "Phone Rig"
    }

    fun launchOutputDialog(context: Context): Boolean {
        val candidates = listOf(
            Intent(ACTION_MEDIA_OUTPUT_DIALOG).apply {
                putExtra(EXTRA_PACKAGE_NAME, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            Intent(Settings.Panel.ACTION_VOLUME).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
        for (intent in candidates) {
            val ok = runCatching {
                if (intent.resolveActivity(context.packageManager) != null) {
                    context.startActivity(intent)
                    true
                } else {
                    false
                }
            }.getOrDefault(false)
            if (ok) return true
        }
        Toast.makeText(context, "Route deck unavailable on this ROM", Toast.LENGTH_SHORT).show()
        return false
    }
}
