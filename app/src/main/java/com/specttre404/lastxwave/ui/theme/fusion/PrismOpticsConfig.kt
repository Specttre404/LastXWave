package com.specttre404.lastxwave.ui.theme.fusion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape

enum class GlassPerformanceMode(
    val id: String,
    val algoLabel: String,
    val blurScale: Float,
    val animateBokeh: Boolean,
    val chromaticStrengthScale: Float,
) {
    ULTRA_QUALITY("ultra", "Ultra Optics", 1.25f, true, 1.20f),
    BALANCED("balanced", "Balanced 120Hz", 1.0f, true, 1.0f),
    BATTERY_SAVER("battery_saver", "Chill Saver", 0.45f, false, 0.0f);

    fun toHazePerformanceMode(): HazePerformanceMode = when (this) {
        ULTRA_QUALITY -> HazePerformanceMode.Quality
        BALANCED -> HazePerformanceMode.Balanced
        BATTERY_SAVER -> HazePerformanceMode.Performance
    }

    companion object {
        fun fromId(id: String?): GlassPerformanceMode =
            entries.firstOrNull { it.id == id } ?: BALANCED
    }
}

enum class PrismCornerScale(
    val id: String,
    val algoLabel: String,
    val multiplier: Float,
) {
    SHARP("sharp", "Crisp Edge", 0.55f),
    BALANCED("balanced", "Balanced", 1.0f),
    PLUSH("plush", "Plush Curve", 1.35f);

    fun scaledDp(baseDp: Float): Float = (baseDp * multiplier).coerceIn(2f, 48f)

    companion object {
        fun fromId(id: String?): PrismCornerScale =
            entries.firstOrNull { it.id == id } ?: BALANCED
    }
}

enum class UiDensityMode(
    val id: String,
    val algoLabel: String,
    val rowVerticalPaddingDp: Float,
) {
    COMPACT("compact", "Compact Stack", 6f),
    COZY("cozy", "Cozy Air", 10f);

    companion object {
        fun fromId(id: String?): UiDensityMode =
            entries.firstOrNull { it.id == id } ?: COZY
    }
}

enum class CodecPillStyle(
    val id: String,
    val algoLabel: String,
) {
    FULL("full", "Full Rig"),
    CODEC_ONLY("codec_only", "Codec Only"),
    NETWORK_ONLY("network_only", "Link Only"),
    HIDDEN("hidden", "Minimal");

    companion object {
        fun fromId(id: String?): CodecPillStyle =
            entries.firstOrNull { it.id == id } ?: FULL
    }
}

val LocalGlassPerformanceMode = compositionLocalOf { GlassPerformanceMode.BALANCED }
val LocalPrismCornerScale = staticCompositionLocalOf { PrismCornerScale.BALANCED }
val LocalUiDensityMode = staticCompositionLocalOf { UiDensityMode.COZY }
val LocalCodecPillStyle = staticCompositionLocalOf { CodecPillStyle.FULL }
val LocalPrismShadowsEnabled = compositionLocalOf { true }
val LocalPrismAmbientBackdropEnabled = compositionLocalOf { true }

/**
 * Single-pass Trinity Blur radius helper driven by material preset & tint slider (0f..1f).
 * Returns 0f for Solid tier or full-tint opaque surfaces.
 */
object PrismOpticsConfig {
    fun trinityBlurDp(
        preset: PrismMaterialPreset,
        tintBalance: Float,
        baseBlurDp: Float = 12f,
    ): Float {
        if (preset == PrismMaterialPreset.SOLID || tintBalance >= 0.92f) return 0f
        val scale = when (preset) {
            PrismMaterialPreset.REALISTIC -> 1.15f
            PrismMaterialPreset.NATURAL -> 0.95f
            PrismMaterialPreset.SOFT -> 0.72f
            PrismMaterialPreset.SOLID -> 0f
        }
        return (baseBlurDp * scale * (1f - tintBalance.coerceIn(0f, 1f) * 0.45f)).coerceIn(0f, 24f)
    }
}

/**
 * Returns a Trinity Blur [ContinuousRoundedCornerShape] squircle scaled by [scale].
 */
fun prismCornerShape(
    baseDp: Dp,
    scale: PrismCornerScale = PrismCornerScale.BALANCED,
    smoothing: Float = 1f,
): Shape = ContinuousRoundedCornerShape(
    size = scale.scaledDp(baseDp.value).dp,
    smoothing = smoothing.coerceIn(0f, 1f),
)

@Composable
fun rememberPrismCornerShape(
    baseDp: Dp,
    smoothing: Float = 1f,
): Shape {
    val scale = LocalPrismCornerScale.current
    return androidx.compose.runtime.remember(baseDp, scale, smoothing) {
        prismCornerShape(baseDp, scale, smoothing)
    }
}
