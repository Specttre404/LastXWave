package com.specttre404.lastxwave.playback.haptics

import android.content.Context
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BassHapticDriver @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val vibrator: Vibrator? by lazy {
        val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vibratorManager?.defaultVibrator
    }

    @Volatile
    var enabled: Boolean = false

    @Volatile
    var intensity: Float = 0.7f

    @Volatile
    private var lastPulseMs: Long = 0L

    init {
        instance = this
    }

    @Suppress("MissingPermission")
    fun processLowFrequencyTransient(energyLevel: Float, enabled: Boolean = this.enabled) {
        val isEnabled = enabled || this.enabled
        if (!isEnabled || energyLevel <= 0.42f) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastPulseMs < 110L) return
        lastPulseMs = now
        vibrator?.let { v ->
            if (v.hasVibrator()) {
                val scaled = (energyLevel * intensity.coerceIn(0.2f, 1.0f) * 255f).toInt().coerceIn(20, 255)
                val durationMs = if (energyLevel > 0.78f) 28L else 18L
                val effect = VibrationEffect.createOneShot(durationMs, scaled)
                v.vibrate(effect)
            }
        }
    }

    companion object {
        @Volatile
        var instance: BassHapticDriver? = null

        fun getInstance(context: Context): BassHapticDriver {
            return instance ?: synchronized(this) {
                instance ?: BassHapticDriver(context.applicationContext).also { instance = it }
            }
        }
    }
}
