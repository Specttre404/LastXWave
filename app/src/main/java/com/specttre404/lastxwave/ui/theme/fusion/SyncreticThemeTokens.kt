package com.specttre404.lastxwave.ui.theme.fusion

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Harmonic Glass v1.0 — 9-System Syncretic Theme Engine
 * 240Hz zero-allocation 32-bit float AGSL ambient lighting matrix
 * Wide-Gamut HDR & 9-OS Weighted Matrix (Sum == 100%):
 * 1. Android 18 / Material 3 Expressive: 28% (Core Spine: components, dynamic HCT tonal palettes, shape morphs, Nav3)
 * 2. iOS 27.4 Liquid Glass: 17% (Selective .hazeGlass() optical refraction on floating chrome)
 * 3. One UI 9.5: 12% (Thumb-zone ergonomics: top 35% glanceable, bottom 65% reachable)
 * 4. ColorOS 17: 11% (Interruptible 240Hz spring physics, swipe gestures, 3-tier USAGE_TOUCH haptics)
 * 5. Nothing OS 5.0: 10% (Instrument telemetry, #000000 Pitch-Black OLED, tabular numerals)
 * 6. HarmonyOS 7.1: 8% (Audio- & artwork-reactive 32-bit float AGSL ambient light field)
 * 7. HyperOS 4.1: 5% (3-tier glass legibility contrast scrims & chromatic ambient shadows)
 * 8. OriginOS 7: 5% (Concentric corner geometry, comfort typography, optical lyrics blur)
 * 9. MagicOS 11: 4% (Directional 1dp HDR-ready luminous glass rims & anti-banding micro-grain texture)
 * Total = 28 + 17 + 12 + 11 + 10 + 8 + 5 + 5 + 4 = 100%
 */

@Immutable
data class SyncreticOsWeight(
    val name: String,
    val weightPercent: Float,
)

object SyncreticThemeTokens {
    const val DESIGN_LANGUAGE_NAME = "Harmonic Glass"
    const val TARGET_FRAME_RATE_HZ = 240
    const val FRAME_BUDGET_MS = 4.16f

    val OsPillars: List<SyncreticOsWeight> = listOf(
        SyncreticOsWeight("Android 18 / Material 3 Expressive", 28.0f),
        SyncreticOsWeight("iOS 27.4 Liquid Glass", 17.0f),
        SyncreticOsWeight("One UI 9.5 Ergonomics", 12.0f),
        SyncreticOsWeight("ColorOS 17 Living Flow", 11.0f),
        SyncreticOsWeight("Nothing OS 5.0 Monochrome", 10.0f),
        SyncreticOsWeight("HarmonyOS 7.1 Light Field", 8.0f),
        SyncreticOsWeight("HyperOS 4.1 Scrims & Shadows", 5.0f),
        SyncreticOsWeight("OriginOS 7 Concentric Geometry", 5.0f),
        SyncreticOsWeight("MagicOS 11 Luminous Rim", 4.0f),
    )

    fun totalWeightSum(): Float = OsPillars.sumOf { it.weightPercent.toDouble() }.toFloat()

    fun concentricRadius(outerDp: Dp, paddingDp: Dp): Dp = (outerDp - paddingDp).coerceAtLeast(4.dp)

    fun harmonicScrimAlphas(isDark: Boolean, isPitchBlack: Boolean): Triple<Float, Float, Float> = when {
        isPitchBlack -> Triple(0.0f, 0.0f, 0.0f)
        isDark -> Triple(0.68f, 0.42f, 0.18f)
        else -> Triple(0.82f, 0.58f, 0.28f)
    }

    fun harmonicShadowColor(vibrantColor: Color, isPitchBlackOled: Boolean): Color {
        if (isPitchBlackOled) return Color.Transparent
        return vibrantColor.copy(alpha = 0.24f)
    }
}

/**
 * 6-layer Atomic Optics Profile (MagicOS 11 / iOS 27.4 / HyperOS 4.1).
 */
@Immutable
data class AtomicOpticsProfile(
    val blurRadiusDp: Dp,
    val tintAlpha: Float,
    val rimSpecularAlpha: Float,
    val refractionStrength: Float,
    val diffuseLightAlpha: Float,
    val grainAlpha: Float,
)

/**
 * Translucent material style preset (OriginOS 7 inspired).
 */
@Immutable
enum class TranslucentMaterialStyle(val id: String, val title: String, val description: String) {
    REALISTIC("realistic", "Realistic", "High-fidelity physical refraction & specular sheen") {
        override fun opticsProfile(clarity: Float, tintBalance: Float): AtomicOpticsProfile {
            val c = clarity.coerceIn(0f, 1f)
            val t = tintBalance.coerceIn(0f, 1f)
            return AtomicOpticsProfile(
                blurRadiusDp = (16.dp * (1f - c * 0.4f)),
                tintAlpha = (0.20f + t * 0.35f),
                rimSpecularAlpha = 0.48f,
                refractionStrength = 0.65f,
                diffuseLightAlpha = 0.18f,
                grainAlpha = 0.04f,
            )
        }
    },
    NATURAL("natural", "Natural", "Balanced ambient diffusion with subtle depth") {
        override fun opticsProfile(clarity: Float, tintBalance: Float): AtomicOpticsProfile {
            val c = clarity.coerceIn(0f, 1f)
            val t = tintBalance.coerceIn(0f, 1f)
            return AtomicOpticsProfile(
                blurRadiusDp = (20.dp * (1f - c * 0.3f)),
                tintAlpha = (0.15f + t * 0.30f),
                rimSpecularAlpha = 0.32f,
                refractionStrength = 0.45f,
                diffuseLightAlpha = 0.12f,
                grainAlpha = 0.02f,
            )
        }
    },
    SOFT("soft", "Soft", "Ultra-smooth Gaussian blur & low-contrast glass tint") {
        override fun opticsProfile(clarity: Float, tintBalance: Float): AtomicOpticsProfile {
            val c = clarity.coerceIn(0f, 1f)
            val t = tintBalance.coerceIn(0f, 1f)
            return AtomicOpticsProfile(
                blurRadiusDp = (24.dp * (1f - c * 0.2f)),
                tintAlpha = (0.10f + t * 0.25f),
                rimSpecularAlpha = 0.20f,
                refractionStrength = 0.25f,
                diffuseLightAlpha = 0.08f,
                grainAlpha = 0.00f,
            )
        }
    };

    abstract fun opticsProfile(clarity: Float, tintBalance: Float): AtomicOpticsProfile

    companion object {
        fun fromId(id: String?): TranslucentMaterialStyle =
            entries.firstOrNull { it.id == id } ?: NATURAL
    }
}

/**
 * Result of Harmony Light Sensing computation (HarmonyOS 26.0.1 - 100% offline local sensing).
 */
@Immutable
data class LightSensingResult(
    val specularCatchlightAlpha: Float,
    val borderContrastAlpha: Float,
    val foregroundColor: Color,
    val backgroundColor: Color,
)

/**
 * Smart Light Sensing helper (HarmonyOS 26.0.1 - 100% offline local sensing).
 * Derives optimal specular rim alpha, border contrast, and foreground legibility from artwork/surface luminance.
 */
object SmartLightSensing {
    fun compute(luminance: Float, isDark: Boolean, isPitchBlack: Boolean = false): LightSensingResult {
        val lum = luminance.coerceIn(0f, 1f)
        if (isPitchBlack) {
            return LightSensingResult(
                specularCatchlightAlpha = 0.0f,
                borderContrastAlpha = 0.90f,
                foregroundColor = Color(0xFFFFFFFF),
                backgroundColor = Color(0xFF000000),
            )
        }
        val catchlight = if (isDark) {
            (0.48f - lum * 0.28f).coerceIn(0.12f, 0.55f)
        } else {
            (0.88f - lum * 0.38f).coerceIn(0.35f, 0.95f)
        }
        val borderContrast = if (isDark) {
            (0.35f + lum * 0.35f).coerceIn(0.20f, 0.70f)
        } else {
            (0.25f + lum * 0.25f).coerceIn(0.15f, 0.60f)
        }
        val fg = if (isDark) {
            if (lum > 0.72f) Color(0xFF0D121F) else Color(0xFFFFFFFF)
        } else {
            if (lum < 0.28f) Color(0xFFFFFFFF) else Color(0xFF0F172A)
        }
        val bg = if (isDark) Color(0xFF0D121F) else Color(0xFFF8FAFC)

        return LightSensingResult(
            specularCatchlightAlpha = catchlight,
            borderContrastAlpha = borderContrast,
            foregroundColor = fg,
            backgroundColor = bg,
        )
    }

    fun computeRimAlpha(luminance: Float, isDark: Boolean): Float =
        compute(luminance, isDark).specularCatchlightAlpha

    fun computeForegroundContrast(luminance: Float, isDark: Boolean): Color =
        compute(luminance, isDark).foregroundColor
}
