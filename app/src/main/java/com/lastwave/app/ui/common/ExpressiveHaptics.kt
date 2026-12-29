package com.lastwave.app.ui.common

import android.content.Context
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

object ExpressiveHaptics {

    private val hapticExecutor = Executors.newSingleThreadExecutor()
    @Volatile private var cachedVibrator: Vibrator? = null
    @Volatile private var vibratorInitialized = false
    @Volatile private var hasVibratorHardware = false
    @Volatile private var hasAmplitudeControlHardware = false
    private val primitiveSupportMap = ConcurrentHashMap<Int, Boolean>()

    private fun resolveVibrator(context: Context): Vibrator? {
        if (!vibratorInitialized) {
            synchronized(this) {
                if (!vibratorInitialized) {
                    val appCtx = context.applicationContext ?: context
                    val vibrator = runCatching {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            val vibratorManager = appCtx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                            vibratorManager?.defaultVibrator
                        } else {
                            @Suppress("DEPRECATION")
                            appCtx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                        }
                    }.getOrNull()
                    cachedVibrator = vibrator
                    hasVibratorHardware = vibrator?.hasVibrator() == true
                    hasAmplitudeControlHardware = runCatching { vibrator?.hasAmplitudeControl() == true }.getOrDefault(false)
                    vibratorInitialized = true
                }
            }
        }
        return cachedVibrator
    }

    private fun isPrimitiveSupported(vibrator: Vibrator, primitive: Int): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        return primitiveSupportMap.computeIfAbsent(primitive) {
            runCatching { vibrator.areAllPrimitivesSupported(primitive) }.getOrDefault(false)
        }
    }

    private fun isReducedMotionEnabled(context: Context): Boolean {
        return runCatching {
            android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }

    private fun playVibration(
        context: Context,
        primitiveConstant: Int?,
        durationMs: Long,
        amplitude: Int,
        waveformTimings: LongArray? = null,
        waveformAmplitudes: IntArray? = null,
    ): Boolean {
        if (isReducedMotionEnabled(context)) return true
        val vibrator = resolveVibrator(context) ?: return false
        if (!hasVibratorHardware) return false

        hapticExecutor.execute {
            runCatching {
                var effect: VibrationEffect? = null

                // Tier 1: Composition primitives (Android 11+ / API 30+)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && primitiveConstant != null) {
                    if (isPrimitiveSupported(vibrator, primitiveConstant)) {
                        effect = VibrationEffect.startComposition()
                            .addPrimitive(primitiveConstant, (amplitude / 255f).coerceIn(0.1f, 1.0f))
                            .compose()
                    }
                }

                // Tier 2: Predefined / Waveform / Amplitude
                if (effect == null) {
                    if (waveformTimings != null && waveformAmplitudes != null) {
                        if (hasAmplitudeControlHardware) {
                            effect = VibrationEffect.createWaveform(waveformTimings, waveformAmplitudes, -1)
                        }
                    } else if (hasAmplitudeControlHardware) {
                        effect = VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255))
                    }
                }

                // Tier 3: Default amplitude fallback
                if (effect == null) {
                    effect = VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val attributes = VibrationAttributes.Builder()
                        .setUsage(VibrationAttributes.USAGE_TOUCH)
                        .build()
                    vibrator.vibrate(effect, attributes)
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(effect)
                }
            }
        }
        return true
    }

    fun tick(view: View) {
        val primitive = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) VibrationEffect.Composition.PRIMITIVE_LOW_TICK else null
        val handled = playVibration(view.context, primitive, durationMs = 16L, amplitude = 190)
        if (!handled) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    view.performHapticFeedback(HapticFeedbackConstants.SEGMENT_FREQUENT_TICK, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING)
                } else {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING)
                }
            }
        }
    }

    fun tick(context: Context) {
        val primitive = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) VibrationEffect.Composition.PRIMITIVE_LOW_TICK else null
        playVibration(context, primitive, durationMs = 16L, amplitude = 190)
    }

    fun confirm(view: View) {
        val primitive = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) VibrationEffect.Composition.PRIMITIVE_CLICK else null
        val handled = playVibration(view.context, primitive, durationMs = 24L, amplitude = 235)
        if (!handled) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    view.performHapticFeedback(HapticFeedbackConstants.CONFIRM, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING)
                } else {
                    view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING)
                }
            }
        }
    }

    fun confirm(context: Context) {
        val primitive = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) VibrationEffect.Composition.PRIMITIVE_CLICK else null
        playVibration(context, primitive, durationMs = 24L, amplitude = 235)
    }

    fun thud(view: View) {
        val primitive = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) VibrationEffect.Composition.PRIMITIVE_THUD else null
        val handled = playVibration(view.context, primitive, durationMs = 32L, amplitude = 255)
        if (!handled) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    view.performHapticFeedback(HapticFeedbackConstants.GESTURE_END, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING)
                } else {
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING)
                }
            }
        }
    }

    fun thud(context: Context) {
        val primitive = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) VibrationEffect.Composition.PRIMITIVE_THUD else null
        playVibration(context, primitive, durationMs = 32L, amplitude = 255)
    }

    fun reject(view: View) {
        val primitive = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) VibrationEffect.Composition.PRIMITIVE_SLOW_RISE else null
        val handled = playVibration(
            context = view.context,
            primitiveConstant = primitive,
            durationMs = 35L,
            amplitude = 220,
            waveformTimings = longArrayOf(0, 18, 40, 22),
            waveformAmplitudes = intArrayOf(0, 190, 0, 220),
        )
        if (!handled) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    view.performHapticFeedback(HapticFeedbackConstants.REJECT, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING)
                } else {
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING)
                }
            }
        }
    }

    /** Soft liquid-prism tactile feedback for interactive caustic touch bursts and slider detents. */
    fun prismPulse(view: View) {
        if (isReducedMotionEnabled(view.context)) return
        val primitive = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            VibrationEffect.Composition.PRIMITIVE_TICK
        } else null
        val handled = playVibration(view.context, primitive, durationMs = 14L, amplitude = 155)
        if (!handled) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    view.performHapticFeedback(HapticFeedbackConstants.SEGMENT_FREQUENT_TICK)
                } else {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                }
            }
        }
    }

    fun reject(context: Context) {
        val primitive = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) VibrationEffect.Composition.PRIMITIVE_SLOW_RISE else null
        playVibration(
            context = context,
            primitiveConstant = primitive,
            durationMs = 35L,
            amplitude = 220,
            waveformTimings = longArrayOf(0, 18, 40, 22),
            waveformAmplitudes = intArrayOf(0, 190, 0, 220),
        )
    }
}
