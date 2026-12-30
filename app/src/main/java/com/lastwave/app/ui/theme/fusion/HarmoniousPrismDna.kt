package com.lastwave.app.ui.theme.fusion

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

@Immutable
data class PrismOsPillar(
    val id: String,
    val osName: String,
    val canaryChannel: String,
    val designLanguage: String,
    val weightPercent: Int,
    val algoRole: String,
    val ownedSubsystem: String,
    val swatchHex: Long,
)

/**
 * Canonical 9-OS Harmonious Prism Blend Registry (strictly 100%).
 * Migrated to verified December 30, 2026 Canary / Nightly / Dev channels.
 */
object HarmoniousPrismBlendRegistry {

    val pillars: List<PrismOsPillar> = listOf(
        PrismOsPillar(
            id = "ANDROID_18_M3E",
            osName = "Android 18 Beta 2 & Canary 2612",
            canaryChannel = "API 38 / ZP11.261120.006",
            designLanguage = "Material 3 Expressive",
            weightPercent = 22,
            algoRole = "Structural spine & spring physics",
            ownedSubsystem = "Spatial vs. Effects springs, 35-shape morph, Nav 3 Shared-Axis, Google Sans Flex, API 38 output switcher & value-lock safety",
            swatchHex = 0xFF3DDC84,
        ),
        PrismOsPillar(
            id = "IOS_27_LIQUID_GLASS",
            osName = "iOS 27.4 Dev Beta 1 v2 & macOS Golden Gate 27.4 Beta",
            canaryChannel = "24D5036l",
            designLanguage = "Liquid Glass",
            weightPercent = 20,
            algoRole = "Primary optical refraction core",
            ownedSubsystem = "Concentric corner nesting, uniform high-contrast refraction, continuous Clear-to-Tinted slider & 1px specular rims",
            swatchHex = 0xFF00D8EE,
        ),
        PrismOsPillar(
            id = "ORIGINOS_7_TRANSLUCENT",
            osName = "OriginOS 7",
            canaryChannel = "Dec 2026 Wave",
            designLanguage = "Dynamic Translucent Material & Fluid Motion",
            weightPercent = 14,
            algoRole = "Calibrated frost tiers & GPU fling offload",
            ownedSubsystem = "Crystal Realistic / Prism Natural / Velvet Soft tiers, water-droplet merge, Light in Motion & fling-freeze offload",
            swatchHex = 0xFF38BDF8,
        ),
        PrismOsPillar(
            id = "ONE_UI_95_GLASS",
            osName = "One UI 9.5 Beta 3 + Hotfix",
            canaryChannel = "Beta 3 Hotfix",
            designLanguage = "One UI 9 / 9.5",
            weightPercent = 11,
            algoRole = "Bottom-weighted ergonomics & contrast",
            ownedSubsystem = "One-handed floating tab bars, glass button outlines, 4-step opacity discipline, dark scrims & album-tinted WavySeekBar",
            swatchHex = 0xFF60A5FA,
        ),
        PrismOsPillar(
            id = "COLOROS_17_LIVING_FLOW",
            osName = "ColorOS 17",
            canaryChannel = "Dec 29 Unified OPPO / OnePlus / realme",
            designLanguage = "Living Flow Design",
            weightPercent = 9,
            algoRole = "Interruptible velocity & laminar morph",
            ownedSubsystem = "Luminous Rendering & Laminar Flow velocity handoff, direction-aware elastic press scale & mini-to-full morph",
            swatchHex = 0xFF14B881,
        ),
        PrismOsPillar(
            id = "NOTHING_OS_5_LUCENT",
            osName = "Nothing OS 5.0",
            canaryChannel = "Open Beta (Beta Hub V2.0) + Dec 16",
            designLanguage = "Lucent + Geist / Gooey / Micrographics",
            weightPercent = 8,
            algoRole = "Anti-slop hairline & OLED counterweight",
            ownedSubsystem = "0.75dp architectural hairlines, tabular monospace telemetry, micrographic Stage meters & #000000 Stealth OLED",
            swatchHex = 0xFFE2E8F0,
        ),
        PrismOsPillar(
            id = "HYPEROS_4_SOFT_LIGHT",
            osName = "HyperOS 4",
            canaryChannel = "Pilot/Beta 4.0.1.0.XPAINXM",
            designLanguage = "Effortless Aesthetics (Soft Light Glass)",
            weightPercent = 6,
            algoRole = "Breathing ambient color & soft trails",
            ownedSubsystem = "Tap-to-glow / drag-to-flow light trails, content-adaptive transparency & variable clock typography",
            swatchHex = 0xFFF59E0B,
        ),
        PrismOsPillar(
            id = "MAGICOS_11_CAPSULE",
            osName = "MagicOS 11",
            canaryChannel = "Open Beta Wave 3 + Global (12 dev)",
            designLanguage = "Liquid Glass Interface & Evolved Magic Capsule",
            weightPercent = 5,
            algoRole = "Adaptive signal-path capsule pill",
            ownedSubsystem = "Luminous & Hummingbird floating codec/link capsule pill & crisp detached context sheets",
            swatchHex = 0xFF94A3B8,
        ),
        PrismOsPillar(
            id = "HARMONYOS_7_SPATIAL",
            osName = "HarmonyOS 7",
            canaryChannel = "7.0.0 / Dev Beta API 26",
            designLanguage = "Harmony Design",
            weightPercent = 5,
            algoRole = "Touch-origin caustic ripples & bloom",
            ownedSubsystem = "ArkGraphics 2D/3D spatial light bloom & pointer-origin caustic ripples on sliders, faders & transport controls",
            swatchHex = 0xFF2DD4BF,
        ),
    )

    fun totalBlendPercent(): Int = pillars.sumOf { it.weightPercent }

    fun pillarById(id: String): PrismOsPillar? = pillars.firstOrNull { it.id == id }
}

/**
 * Mathematical concentric corner nesting (`iOS 27.4 Liquid Glass` 20% pillar).
 */
fun concentricCornerDp(
    outerRadiusDp: Float,
    insetPaddingDp: Float,
    minRadiusDp: Float = 8f,
): Float = (outerRadiusDp - insetPaddingDp).coerceAtLeast(minRadiusDp)

enum class PrismMaterialTier(
    val id: String,
    val algoLabel: String,
    val blurMultiplier: Float,
    val rimAlphaBoost: Float,
    val refractionScale: Float,
    val outlineWidthDp: Float,
) {
    CRYSTAL_REALISTIC("crystal", "Crystal Realistic", 0.78f, 1.25f, 1.15f, 0.90f),
    PRISM_NATURAL("prism", "Prism Natural", 1.00f, 1.00f, 0.90f, 0.85f),
    VELVET_SOFT("velvet", "Velvet Soft", 1.30f, 0.78f, 0.65f, 0.80f),
    LUCENT_HAIRLINE("lucent", "Lucent Hairline", 0.55f, 0.92f, 0.35f, 0.75f);

    companion object {
        fun fromTranslucentStyle(style: TranslucentMaterialStyle): PrismMaterialTier = when (style) {
            TranslucentMaterialStyle.REALISTIC -> CRYSTAL_REALISTIC
            TranslucentMaterialStyle.NATURAL -> PRISM_NATURAL
            TranslucentMaterialStyle.SOFT -> VELVET_SOFT
        }
    }
}

@Immutable
data class PrismMaterialOptics(
    val blurDp: Float,
    val tintColor: Color,
    val backgroundColor: Color,
    val outlineColor: Color,
    val outlineWidthDp: Float,
    val rimSpecularAlpha: Float,
    val chromaticStrength: Float,
)

/**
 * Unified 4-tier optical calibration (`OriginOS 7` 14% + `Nothing OS 5` 8% + `HyperOS 4` 6%).
 * Guarantees clamped sRGB output so Haze/Canvas never mix incompatible ColorSpaces.
 */
fun resolveTranslucentMaterialOptics(
    tier: PrismMaterialTier,
    clarity: Float,
    tintBalance: Float,
    isDark: Boolean,
    accentColor: Color = Color(0xFF00D8EE),
): PrismMaterialOptics {
    val safeClarity = clarity.coerceIn(0f, 1f)
    val safeTint = tintBalance.coerceIn(0f, 1f)
    val blurDp = ((28f - safeClarity * 22f) * tier.blurMultiplier).coerceIn(4f, 34f)
    val baseNeutral = if (isDark) Color(0xFF090D14) else Color(0xFFF4F7FB)
    val blendWeight = (safeTint * if (isDark) 0.56f else 0.46f).coerceIn(0f, 0.62f)
    val tinted = lerp(baseNeutral, accentColor.toClampedSrgb(), blendWeight)
    val surfaceAlpha = when (tier) {
        PrismMaterialTier.LUCENT_HAIRLINE -> if (isDark) 0.78f - safeClarity * 0.16f else 0.86f - safeClarity * 0.14f
        else -> if (isDark) 0.54f - safeClarity * 0.28f else 0.74f - safeClarity * 0.28f
    }.coerceIn(0.20f, 0.88f)
    val rimAlpha = ((if (isDark) 0.34f else 0.52f) * tier.rimAlphaBoost * (0.65f + safeClarity * 0.35f))
        .coerceIn(0.14f, 1.0f)
    val outlineAlpha = when (tier) {
        PrismMaterialTier.LUCENT_HAIRLINE -> if (isDark) 0.34f else 0.22f
        else -> if (isDark) 0.26f else 0.14f
    }
    val outlineBase = if (isDark) Color.White else Color(0xFF0D141C)
    return PrismMaterialOptics(
        blurDp = blurDp,
        tintColor = tinted.copy(alpha = surfaceAlpha).toClampedSrgb(),
        backgroundColor = tinted.copy(alpha = (surfaceAlpha * 0.70f).coerceIn(0.12f, 0.75f)).toClampedSrgb(),
        outlineColor = outlineBase.copy(alpha = outlineAlpha).toClampedSrgb(),
        outlineWidthDp = tier.outlineWidthDp,
        rimSpecularAlpha = rimAlpha,
        chromaticStrength = (0.35f + (1f - safeClarity) * 0.35f) * tier.refractionScale,
    )
}

/**
 * Calibrated motion tokens (`Android 18 M3E` 22% + `ColorOS 17 Living Flow` 9%).
 */
object PrismMotionTokens {
    const val ElasticPressScale = 0.965f
    const val TransportPressScale = 0.90f

    fun <T> spatialExpressive(reducedMotion: Boolean = false) = spring<T>(
        dampingRatio = if (reducedMotion) Spring.DampingRatioNoBouncy else 0.72f,
        stiffness = if (reducedMotion) Spring.StiffnessHigh else 360f,
    )

    fun <T> effectsSnappy(reducedMotion: Boolean = false) = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = if (reducedMotion) Spring.StiffnessHigh else 620f,
    )
}
