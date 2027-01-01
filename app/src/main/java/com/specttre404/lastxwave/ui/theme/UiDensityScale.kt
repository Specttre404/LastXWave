package com.specttre404.lastxwave.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Calibrated 5-stop UI Density Scale (`0.85f..1.16f`).
 * Counter-tempers fontScale slightly at extremes so chips, Mini Player,
 * nav bars, and Full Player dock stay balanced without clipping.
 */
enum class UiDensityPreset(
    val scale: Float,
    val algoLabel: String,
    val description: String,
) {
    ULTRA_TIGHT(0.86f, "Ultra Compact", "Maximum crate & telemetry density"),
    CRISP_TIGHT(0.93f, "Tight Grid", "Snug cards without crowding touch targets"),
    NATIVE_1X(1.00f, "Native 1.0×", "Baseline Android hardware calibration"),
    PLUSH_COMFORT(1.08f, "Plush Comfort", "Extra breathing room & thumb spacing"),
    STUDIO_MAX(1.16f, "Max Presence", "Large legible controls for desks & mounts");

    companion object {
        const val MIN_SCALE = 0.85f
        const val MAX_SCALE = 1.16f

        fun nearestTo(rawScale: Float): UiDensityPreset {
            val safe = rawScale.takeIf { it.isFinite() }?.coerceIn(MIN_SCALE, MAX_SCALE) ?: 1.0f
            return entries.minByOrNull { kotlin.math.abs(it.scale - safe) } ?: NATIVE_1X
        }
    }
}

val LocalUiDensityScale = staticCompositionLocalOf { 1.0f }

/**
 * Returns `(scaledDensity, temperedFontScale)` clamped safely for Compose `Density`.
 */
fun computeScaledDensity(
    baseDensity: Float,
    baseFontScale: Float,
    userScale: Float,
): Pair<Float, Float> {
    val safeBaseDensity = if (baseDensity.isFinite() && baseDensity > 0f) baseDensity else 1.0f
    val safeBaseFont = if (baseFontScale.isFinite() && baseFontScale > 0f) baseFontScale else 1.0f
    val safeScale = if (userScale.isFinite()) {
        userScale.coerceIn(UiDensityPreset.MIN_SCALE, UiDensityPreset.MAX_SCALE)
    } else {
        1.0f
    }
    val scaledDensity = (safeBaseDensity * safeScale).coerceIn(0.5f, 8.0f)
    val temperedFont = (safeBaseFont * (1f + (safeScale - 1f) * 0.35f)).coerceIn(0.85f, 1.30f)
    return scaledDensity to temperedFont
}
