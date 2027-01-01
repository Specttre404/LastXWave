package com.specttre404.lastxwave.playback

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.PowerManager
import android.os.SystemClock
import kotlin.math.sqrt

/**
 * Lifecycle-safe sensor helper for Sleep Timer shake-to-extend (+5 min) and
 * face-down / pocket auto-pause. Listeners are registered strictly while
 * active and enabled, guaranteeing 0% idle battery drain.
 */
class SleepTimerSensorController(
    context: Context,
    private val onShakeExtend: () -> Unit,
    private val onFaceDownPause: () -> Unit,
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    private val accelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val proxSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_PROXIMITY)

    private var accelRegistered = false
    private var proxRegistered = false
    private var shakeActive = false
    private var faceDownActive = false

    private var lastShakeTriggerMs = 0L
    private var lastFaceDownTriggerMs = 0L
    private var latestZAccel = 0f
    private var latestNearProx = false

    fun updateRegistration(
        sleepTimerActive: Boolean,
        shakeToExtendEnabled: Boolean,
        isPlaying: Boolean,
        pauseOnFaceDownEnabled: Boolean,
    ) {
        shakeActive = sleepTimerActive && shakeToExtendEnabled
        faceDownActive = isPlaying && pauseOnFaceDownEnabled

        val needAccel = shakeActive || faceDownActive
        val needProx = faceDownActive

        if (needAccel && !accelRegistered && accelSensor != null) {
            sensorManager?.registerListener(this, accelSensor, SensorManager.SENSOR_DELAY_NORMAL)
            accelRegistered = true
        } else if (!needAccel && accelRegistered) {
            sensorManager?.unregisterListener(this, accelSensor)
            accelRegistered = false
        }

        if (needProx && !proxRegistered && proxSensor != null) {
            sensorManager?.registerListener(this, proxSensor, SensorManager.SENSOR_DELAY_NORMAL)
            proxRegistered = true
        } else if (!needProx && proxRegistered) {
            sensorManager?.unregisterListener(this, proxSensor)
            proxRegistered = false
        }
    }

    fun release() {
        if (accelRegistered || proxRegistered) {
            val _ = runCatching { sensorManager?.unregisterListener(this) }
            accelRegistered = false
            proxRegistered = false
        }
        shakeActive = false
        faceDownActive = false
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        val nowMs = SystemClock.elapsedRealtime()
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                val x = event.values.getOrElse(0) { 0f }
                val y = event.values.getOrElse(1) { 0f }
                val z = event.values.getOrElse(2) { 0f }
                latestZAccel = z
                val gForce = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
                if (shakeActive && isShakeTriggered(gForce, nowMs, lastShakeTriggerMs)) {
                    lastShakeTriggerMs = nowMs
                    onShakeExtend()
                }
                if (faceDownActive && nowMs - lastFaceDownTriggerMs >= FACE_DOWN_DEBOUNCE_MS) {
                    val isScreenOff = powerManager?.isInteractive == false
                    if (isFaceDownPocket(latestZAccel, latestNearProx && isScreenOff)) {
                        lastFaceDownTriggerMs = nowMs
                        onFaceDownPause()
                    }
                }
            }
            Sensor.TYPE_PROXIMITY -> {
                val dist = event.values.getOrElse(0) { Float.MAX_VALUE }
                val maxRange = proxSensor?.maximumRange ?: 5f
                latestNearProx = dist < maxRange.coerceAtMost(5f)
                if (faceDownActive && nowMs - lastFaceDownTriggerMs >= FACE_DOWN_DEBOUNCE_MS) {
                    val isScreenOff = powerManager?.isInteractive == false
                    if (isFaceDownPocket(latestZAccel, latestNearProx && isScreenOff)) {
                        lastFaceDownTriggerMs = nowMs
                        onFaceDownPause()
                    }
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    companion object {
        const val SHAKE_THRESHOLD_G = 2.35f
        const val SHAKE_DEBOUNCE_MS = 2_500L
        const val FACE_DOWN_Z_THRESHOLD = -8.2f
        const val FACE_DOWN_DEBOUNCE_MS = 2_000L

        fun isShakeTriggered(accelG: Float, nowMs: Long, lastTriggerMs: Long): Boolean {
            if (!accelG.isFinite() || accelG < SHAKE_THRESHOLD_G) return false
            if (lastTriggerMs > 0L && (nowMs - lastTriggerMs) < SHAKE_DEBOUNCE_MS) return false
            return true
        }

        fun isFaceDownPocket(zAccel: Float, isNearProximity: Boolean): Boolean {
            return (zAccel.isFinite() && zAccel < FACE_DOWN_Z_THRESHOLD) || isNearProximity
        }
    }
}
