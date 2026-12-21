package com.lastwave.app.ui.theme.fusion

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 9-System Syncretic Theme Engine balancing 9 mobile OS design pillars:
 * 1. Nothing OS 5.0 (Monochrome Minimalism): 11.12%
 * 2. MagicOS 11 (Dynamic Liquid Glass): 11.11%
 * 3. Material 3 Expressive (Android 18): 11.11%
 * 4. iOS 27.4 (Liquid Glass): 11.11%
 * 5. HarmonyOS 26.0.1 (Light Sensing): 11.11%
 * 6. ColorOS 17 (Living Flow Physics): 11.11%
 * 7. HyperOS 4.1 (Soft Light Glass): 11.11%
 * 8. OriginOS 7 (Dynamic Translucent): 11.11%
 * 9. One UI 9.5 (Ergonomic Ambient): 11.11%
 * Total = 8 x 11.11% + 11.12% = 100.00%
 */

@Immutable
data class SyncreticOsWeight(
    val name: String,
    val weightPercent: Float,
)

object SyncreticThemeTokens {
    val OsPillars: List<SyncreticOsWeight> = listOf(
        SyncreticOsWeight("Nothing OS 5.0 (Monochrome Minimalism)", 11.12f),
        SyncreticOsWeight("MagicOS 11 (Dynamic Liquid Glass)", 11.11f),
        SyncreticOsWeight("Material 3 Expressive (Android 18)", 11.11f),
        SyncreticOsWeight("iOS 27.4 (Liquid Glass)", 11.11f),
        SyncreticOsWeight("HarmonyOS 26.0.1 (Light Sensing)", 11.11f),
        SyncreticOsWeight("ColorOS 17 (Living Flow Physics)", 11.11f),
        SyncreticOsWeight("HyperOS 4.1 (Soft Light Glass)", 11.11f),
        SyncreticOsWeight("OriginOS 7 (Dynamic Translucent)", 11.11f),
        SyncreticOsWeight("One UI 9.5 (Ergonomic Ambient)", 11.11f),
    )

    fun totalWeightSum(): Float = OsPillars.sumOf { it.weightPercent.toDouble() }.toFloat()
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
