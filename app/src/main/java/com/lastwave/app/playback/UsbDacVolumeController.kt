package com.lastwave.app.playback

import android.content.Context
import android.view.KeyEvent
import java.util.Locale

object UsbDacVolumeController {

    @Volatile
    var isBitPerfectUsbActive: Boolean = false

    @Volatile
    var onDacGainChanged: ((Float) -> Unit)? = null

    var dacPreampGainDb: Float = 0.0f
        private set

    fun formatGainReadout(gainDb: Float = dacPreampGainDb): String =
        String.format(Locale.US, "USB DAC • %.1f dB", gainDb)

    fun handleDacVolumeKey(context: Context, keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode != KeyEvent.KEYCODE_VOLUME_UP && keyCode != KeyEvent.KEYCODE_VOLUME_DOWN) {
            return false
        }
        if (!isBitPerfectUsbActive || onDacGainChanged == null) return false

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager ?: return false
        val devices = audioManager.getDevices(android.media.AudioManager.GET_DEVICES_OUTPUTS)
        val hasUsbDac = devices.any {
            it.type == android.media.AudioDeviceInfo.TYPE_USB_DEVICE ||
                it.type == android.media.AudioDeviceInfo.TYPE_USB_HEADSET
        }
        if (!hasUsbDac) return false

        // Consume ACTION_UP without stepping so Android's software volume UI never pops up on release
        if (event.action == KeyEvent.ACTION_UP) {
            return true
        }
        if (event.action != KeyEvent.ACTION_DOWN) return false

        return when (keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> {
                dacPreampGainDb = (dacPreampGainDb + 1.5f).coerceAtMost(0.0f)
                onDacGainChanged?.invoke(dacPreampGainDb)
                true
            }
            KeyEvent.KEYCODE_VOLUME_DOWN -> {
                dacPreampGainDb = (dacPreampGainDb - 1.5f).coerceAtLeast(-48.0f)
                onDacGainChanged?.invoke(dacPreampGainDb)
                true
            }
            else -> false
        }
    }
}
