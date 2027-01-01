package com.specttre404.lastxwave.ui.common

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

/**
 * 7-pattern hardware haptic vocabulary using Android `VibrationEffect.Composition`:
 * `tap`, `tick`, `detent`, `select`, `toggle`, `success`, `warning`
 * (with backward-compatible aliases `confirm`, `thud`, `reject`, `prismPulse`).
 */
object ExpressiveHaptics {

    enum class Pattern(val id: String) {
        TAP("tap"),
        TICK("tick"),
        DETENT("detent"),
        SELECT("select"),
        TOGGLE("toggle"),
        SUCCESS("success"),
        WARNING("warning"),
    }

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
                            val vm = appCtx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                            vm?.defaultVibrator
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

    private fun isReducedMotionEnabled(context: Context): Boolean = runCatching {
        android.provider.Settings.Global.getFloat(
            context.contentResolver,
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    }.getOrDefault(false)

    private fun playComposition(
        context: Context,
        steps: List<Pair<Int, Float>>,
        fallbackDurationMs: Long,
        fallbackAmplitude: Int,
        waveformTimings: LongArray? = null,
        waveformAmplitudes: IntArray? = null,
    ): Boolean {
        if (isReducedMotionEnabled(context)) return true
        val vibrator = resolveVibrator(context) ?: return false
        if (!hasVibratorHardware) return false

        hapticExecutor.execute {
            runCatching {
                var effect: VibrationEffect? = null
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && steps.isNotEmpty()) {
                    val allSupported = steps.all { (p, _) -> isPrimitiveSupported(vibrator, p) }
                    if (allSupported) {
                        val comp = VibrationEffect.startComposition()
                        steps.forEachIndexed { idx, (primitive, scale) ->
                            comp.addPrimitive(primitive, scale.coerceIn(0.1f, 1.0f), if (idx == 0) 0 else 42)
                        }
                        effect = comp.compose()
                    }
                }
                if (effect == null) {
                    effect = when {
                        waveformTimings != null && waveformAmplitudes != null && hasAmplitudeControlHardware ->
                            VibrationEffect.createWaveform(waveformTimings, waveformAmplitudes, -1)
                        hasAmplitudeControlHardware ->
                            VibrationEffect.createOneShot(fallbackDurationMs, fallbackAmplitude.coerceIn(1, 255))
                        else ->
                            VibrationEffect.createOneShot(fallbackDurationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val attrs = VibrationAttributes.Builder()
                        .setUsage(VibrationAttributes.USAGE_TOUCH)
                        .build()
                    vibrator.vibrate(effect, attrs)
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(effect)
                }
            }
        }
        return true
    }

    fun play(view: View, pattern: Pattern) {
        when (pattern) {
            Pattern.TAP -> tap(view)
            Pattern.TICK -> tick(view)
            Pattern.DETENT -> detent(view)
            Pattern.SELECT -> select(view)
            Pattern.TOGGLE -> toggle(view)
            Pattern.SUCCESS -> success(view)
            Pattern.WARNING -> warning(view)
        }
    }

    fun tap(view: View) {
        val steps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            listOf(VibrationEffect.Composition.PRIMITIVE_CLICK to 0.45f)
        } else emptyList()
        if (!playComposition(view.context, steps, 12L, 140)) {
            runCatching { view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK) }
        }
    }

    fun tick(view: View) {
        val steps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            listOf(VibrationEffect.Composition.PRIMITIVE_LOW_TICK to 0.65f)
        } else emptyList()
        if (!playComposition(view.context, steps, 14L, 180)) {
            runCatching { view.performHapticFeedback(HapticFeedbackConstants.SEGMENT_FREQUENT_TICK) }
        }
    }

    fun tick(context: Context) {
        val steps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            listOf(VibrationEffect.Composition.PRIMITIVE_LOW_TICK to 0.65f)
        } else emptyList()
        playComposition(context, steps, 14L, 180)
    }

    fun detent(view: View) {
        val steps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            listOf(VibrationEffect.Composition.PRIMITIVE_TICK to 0.85f)
        } else emptyList()
        if (!playComposition(view.context, steps, 18L, 210)) {
            runCatching { view.performHapticFeedback(HapticFeedbackConstants.SEGMENT_TICK) }
        }
    }

    fun select(view: View) {
        val steps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            listOf(VibrationEffect.Composition.PRIMITIVE_CLICK to 0.72f)
        } else emptyList()
        if (!playComposition(view.context, steps, 20L, 220)) {
            runCatching { view.performHapticFeedback(HapticFeedbackConstants.CONFIRM) }
        }
    }

    fun toggle(view: View) {
        val steps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            listOf(
                VibrationEffect.Composition.PRIMITIVE_LOW_TICK to 0.55f,
                VibrationEffect.Composition.PRIMITIVE_CLICK to 0.80f,
            )
        } else emptyList()
        if (!playComposition(view.context, steps, 22L, 225, longArrayOf(0, 12, 34, 16), intArrayOf(0, 160, 0, 220))) {
            runCatching { view.performHapticFeedback(HapticFeedbackConstants.TOGGLE_ON) }
        }
    }

    fun success(view: View) {
        val steps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            listOf(
                VibrationEffect.Composition.PRIMITIVE_TICK to 0.60f,
                VibrationEffect.Composition.PRIMITIVE_QUICK_RISE to 0.95f,
            )
        } else emptyList()
        if (!playComposition(view.context, steps, 28L, 240, longArrayOf(0, 14, 38, 22), intArrayOf(0, 180, 0, 245))) {
            runCatching { view.performHapticFeedback(HapticFeedbackConstants.CONFIRM) }
        }
    }

    fun warning(view: View) {
        val steps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            listOf(
                VibrationEffect.Composition.PRIMITIVE_SLOW_RISE to 0.85f,
                VibrationEffect.Composition.PRIMITIVE_THUD to 0.95f,
            )
        } else emptyList()
        if (!playComposition(view.context, steps, 36L, 245, longArrayOf(0, 20, 44, 24), intArrayOf(0, 210, 0, 245))) {
            runCatching { view.performHapticFeedback(HapticFeedbackConstants.REJECT) }
        }
    }

    // Backward-compatible semantic aliases
    fun confirm(view: View) = select(view)
    fun confirm(context: Context) {
        val steps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            listOf(VibrationEffect.Composition.PRIMITIVE_CLICK to 0.72f)
        } else emptyList()
        playComposition(context, steps, 20L, 220)
    }

    fun thud(view: View) {
        val steps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            listOf(VibrationEffect.Composition.PRIMITIVE_THUD to 0.92f)
        } else emptyList()
        if (!playComposition(view.context, steps, 30L, 248)) {
            runCatching { view.performHapticFeedback(HapticFeedbackConstants.GESTURE_END) }
        }
    }

    fun thud(context: Context) {
        val steps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            listOf(VibrationEffect.Composition.PRIMITIVE_THUD to 0.92f)
        } else emptyList()
        playComposition(context, steps, 30L, 248)
    }

    fun reject(view: View) = warning(view)
    fun reject(context: Context) {
        val steps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            listOf(
                VibrationEffect.Composition.PRIMITIVE_SLOW_RISE to 0.85f,
                VibrationEffect.Composition.PRIMITIVE_THUD to 0.95f,
            )
        } else emptyList()
        playComposition(context, steps, 36L, 245, longArrayOf(0, 20, 44, 24), intArrayOf(0, 210, 0, 245))
    }

    fun prismPulse(view: View) = tick(view)
}
