package com.specttre404.lastxwave.playback

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.view.KeyEvent
import java.util.Locale
import kotlin.math.roundToInt

object UsbDacVolumeController {

    const val MIN_DB = -48.0f
    const val MAX_DB = 0.0f

    @Volatile
    var isBitPerfectUsbActive: Boolean = false

    @Volatile
    var configuredSteps: Int = 30

    @Volatile
    var currentNormalizedStep: Int = 30
        private set

    @Volatile
    var onDacGainChanged: ((Float) -> Unit)? = null

    var dacPreampGainDb: Float = 0.0f
        private set

    fun stepDeltaFraction(steps: Int = configuredSteps): Float {
        val safeSteps = sanitizeSteps(steps)
        return 1f / safeSteps.toFloat()
    }

    fun sanitizeSteps(steps: Int): Int = if (steps in setOf(15, 30, 50)) steps else 30

    fun setVolumeSteps(steps: Int) {
        val safe = sanitizeSteps(steps)
        val frac = (currentNormalizedStep.toFloat() / sanitizeSteps(configuredSteps).toFloat()).coerceIn(0f, 1f)
        configuredSteps = safe
        currentNormalizedStep = (frac * safe).roundToInt().coerceIn(0, safe)
    }

    fun formatGainReadout(gainDb: Float = dacPreampGainDb): String {
        val steps = sanitizeSteps(configuredSteps)
        return String.format(Locale.US, "USB DAC • %d/%d • %.1f dB", currentNormalizedStep, steps, gainDb)
    }

    fun handleDacVolumeKey(context: Context, keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode != KeyEvent.KEYCODE_VOLUME_UP && keyCode != KeyEvent.KEYCODE_VOLUME_DOWN) {
            return false
        }
        if (!isBitPerfectUsbActive || onDacGainChanged == null) return false

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val hasUsbDac = devices.any {
            it.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                it.type == AudioDeviceInfo.TYPE_USB_HEADSET
        }
        if (!hasUsbDac) return false

        // Consume ACTION_UP without stepping so Android's software volume UI never pops up on release
        if (event.action == KeyEvent.ACTION_UP) {
            return true
        }
        if (event.action != KeyEvent.ACTION_DOWN) return false

        val steps = sanitizeSteps(configuredSteps)
        val dbStep = (MAX_DB - MIN_DB) / steps.toFloat()
        return when (keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> {
                currentNormalizedStep = (currentNormalizedStep + 1).coerceAtMost(steps)
                dacPreampGainDb = (MIN_DB + currentNormalizedStep * dbStep).coerceIn(MIN_DB, MAX_DB)
                onDacGainChanged?.invoke(dacPreampGainDb)
                true
            }
            KeyEvent.KEYCODE_VOLUME_DOWN -> {
                currentNormalizedStep = (currentNormalizedStep - 1).coerceAtLeast(0)
                dacPreampGainDb = (MIN_DB + currentNormalizedStep * dbStep).coerceIn(MIN_DB, MAX_DB)
                onDacGainChanged?.invoke(dacPreampGainDb)
                true
            }
            else -> false
        }
    }

    fun applyNormalizedStep(step: Int) {
        val steps = sanitizeSteps(configuredSteps)
        val dbStep = (MAX_DB - MIN_DB) / steps.toFloat()
        currentNormalizedStep = step.coerceIn(0, steps)
        dacPreampGainDb = (MIN_DB + currentNormalizedStep * dbStep).coerceIn(MIN_DB, MAX_DB)
        onDacGainChanged?.invoke(dacPreampGainDb)
    }

    fun createVolumeProvider(maxSteps: Int = configuredSteps): androidx.media.VolumeProviderCompat {
        val safeMax = sanitizeSteps(maxSteps)
        setVolumeSteps(safeMax)
        return object : androidx.media.VolumeProviderCompat(VOLUME_CONTROL_ABSOLUTE, safeMax, currentNormalizedStep) {
            override fun onAdjustVolume(direction: Int) {
                if (direction == 0) return
                val next = (currentNormalizedStep + direction.coerceIn(-1, 1)).coerceIn(0, safeMax)
                applyNormalizedStep(next)
                currentVolume = currentNormalizedStep
            }

            override fun onSetVolumeTo(volume: Int) {
                applyNormalizedStep(volume)
                currentVolume = currentNormalizedStep
            }
        }
    }
}
