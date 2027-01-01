package com.specttre404.lastxwave.ui.theme.fusion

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
 * Canonical 2027 Harmonious Prism Trio & 9-OS Metadata Registry (strictly 100%).
 * Trio profile: 45% Precision / 30% Optical / 25% Motion.
 * Metadata weights: 21/13/11/17/9/4/14/7/4 = 100%.
 */
object HarmoniousPrismBlendRegistry {

    const val TRIO_PRECISION_PERCENT = 45
    const val TRIO_OPTICAL_PERCENT = 30
    const val TRIO_MOTION_PERCENT = 25

    val pillars: List<PrismOsPillar> = listOf(
        PrismOsPillar(
            id = "ANDROID_18_M3E",
            osName = "Android 18 Beta 2 & Canary 2612",
            canaryChannel = "API 38 / ZP11.261120.006",
            designLanguage = "Material 3 Expressive",
            weightPercent = 21,
            algoRole = "Precision spine, tonal ladder & wavy track",
            ownedSubsystem = "4-step tonal surfaces, split accent contrast, Nav 3 Shared-Axis, tabular monospace & M3E wavy seekbar",
            swatchHex = 0xFF3DDC84,
        ),
        PrismOsPillar(
            id = "ONE_UI_95_GLASS",
            osName = "One UI 9.5 Beta 3 + Hotfix",
            canaryChannel = "Beta 3 Hotfix",
            designLanguage = "One UI 9 / 9.5",
            weightPercent = 13,
            algoRole = "Bottom-third thumb-zone ergonomics",
            ownedSubsystem = "Bottom-weighted transport dock, reachable sheets, search capsule & thick capsule seekbar",
            swatchHex = 0xFF60A5FA,
        ),
        PrismOsPillar(
            id = "NOTHING_OS_5_LUCENT",
            osName = "Nothing OS 5.0",
            canaryChannel = "Open Beta (Beta Hub V2.0)",
            designLanguage = "Lucent + Dot Matrix",
            weightPercent = 11,
            algoRole = "Monochrome modifier & dot-matrix telemetry",
            ownedSubsystem = "Chroma=0 monochrome mode, optional header/telemetry dot matrix, Obsidian #000 OLED & dot seekbar",
            swatchHex = 0xFFE2E8F0,
        ),
        PrismOsPillar(
            id = "IOS_27_LIQUID_GLASS",
            osName = "iOS 27.4 Dev Beta 1 & macOS 27.4",
            canaryChannel = "24D5036l",
            designLanguage = "Liquid Glass",
            weightPercent = 17,
            algoRole = "Selective floating-chrome optical refraction",
            ownedSubsystem = "Max 1 blur layer/pixel on detached Mini-Player/nav/sheets, concentric radii & tactile glass seekbar",
            swatchHex = 0xFF00D8EE,
        ),
        PrismOsPillar(
            id = "ORIGINOS_7_TRANSLUCENT",
            osName = "OriginOS 7",
            canaryChannel = "Dec 2026 Wave",
            designLanguage = "Dynamic Translucent Material",
            weightPercent = 9,
            algoRole = "4-tier tint material preset & fluid droplet",
            ownedSubsystem = "Realistic / Natural / Soft / Solid tint slider sync, fling-freeze offload & elastic droplet seekbar",
            swatchHex = 0xFF38BDF8,
        ),
        PrismOsPillar(
            id = "MAGICOS_11_CAPSULE",
            osName = "MagicOS 11",
            canaryChannel = "Open Beta Wave 3",
            designLanguage = "Liquid Glass Capsule",
            weightPercent = 4,
            algoRole = "Atomic telemetry capsule & luminous bar",
            ownedSubsystem = "Single-line lossless telemetry pill, floating capsule geometry & double-bevel seekbar",
            swatchHex = 0xFF94A3B8,
        ),
        PrismOsPillar(
            id = "COLOROS_17_LIVING_FLOW",
            osName = "ColorOS 17",
            canaryChannel = "Unified Living Flow",
            weightPercent = 14,
            designLanguage = "Living Flow Design",
            algoRole = "240Hz spring recoil & swipe-to-skip",
            ownedSubsystem = "0.972 elastic press recoil, directional swipe-to-skip, shared element morph & living waveform seekbar",
            swatchHex = 0xFF14B881,
        ),
        PrismOsPillar(
            id = "HYPEROS_4_SOFT_LIGHT",
            osName = "HyperOS 4",
            canaryChannel = "Beta 4.0.1.0",
            designLanguage = "Soft Light Aesthetics",
            weightPercent = 7,
            algoRole = "Event-driven tap-to-glow & drag-to-flow",
            ownedSubsystem = "Zero-idle-GPU light reactions, static ambient backdrop crossfade & glow-aura seekbar",
            swatchHex = 0xFFF59E0B,
        ),
        PrismOsPillar(
            id = "HARMONYOS_7_SPATIAL",
            osName = "HarmonyOS 7",
            canaryChannel = "7.0.0 / Dev Beta API 26",
            designLanguage = "Harmony Design",
            weightPercent = 4,
            algoRole = "3D shadows, top specular rim & micro-light",
            ownedSubsystem = "Calibrated light shadows, dark/OLED specular rim, thumb micro-light & 3D groove seekbar",
            swatchHex = 0xFF2DD4BF,
        ),
    )

    fun totalBlendPercent(): Int = pillars.sumOf { it.weightPercent }

    fun totalTrioPercent(): Int = TRIO_PRECISION_PERCENT + TRIO_OPTICAL_PERCENT + TRIO_MOTION_PERCENT

    fun pillarById(id: String): PrismOsPillar? = pillars.firstOrNull { it.id == id }
}

/**
 * Mathematical concentric corner nesting (`iOS 27.4 Liquid Glass` pillar).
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
    CRYSTAL_REALISTIC("crystal", "Realistic", 0.78f, 1.25f, 1.15f, 0.90f),
    PRISM_NATURAL("prism", "Natural", 1.00f, 1.00f, 0.90f, 0.85f),
    VELVET_SOFT("velvet", "Soft", 1.30f, 0.78f, 0.65f, 0.80f),
    LUCENT_HAIRLINE("lucent", "Solid", 0.0f, 0.92f, 0.0f, 0.75f);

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
 * Unified 4-tier optical calibration (`OriginOS 7` + `Nothing OS 5` + `HyperOS 4`).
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
    val blurDp = if (tier == PrismMaterialTier.LUCENT_HAIRLINE) {
        0f
    } else {
        ((28f - safeClarity * 22f) * tier.blurMultiplier).coerceIn(4f, 34f)
    }
    val baseNeutral = if (isDark) Color(0xFF090D14) else Color(0xFFF4F7FB)
    val blendWeight = (safeTint * if (isDark) 0.56f else 0.46f).coerceIn(0f, 0.62f)
    val tinted = lerp(baseNeutral, accentColor.toClampedSrgb(), blendWeight)
    val surfaceAlpha = when (tier) {
        PrismMaterialTier.LUCENT_HAIRLINE -> 0.98f
        else -> if (isDark) 0.54f - safeClarity * 0.28f else 0.74f - safeClarity * 0.28f
    }.coerceIn(0.20f, 0.98f)
    val rimAlpha = ((if (isDark) 0.34f else 0.52f) * tier.rimAlphaBoost * (0.65f + safeClarity * 0.35f))
        .coerceIn(0.14f, 1.0f)
    val outlineAlpha = when (tier) {
        PrismMaterialTier.LUCENT_HAIRLINE -> if (isDark) 0.22f else 0.16f
        else -> if (isDark) 0.20f else 0.12f
    }
    val outlineBase = if (isDark) Color.White else Color(0xFF0D141C)
    return PrismMaterialOptics(
        blurDp = blurDp,
        tintColor = tinted.copy(alpha = surfaceAlpha).toClampedSrgb(),
        backgroundColor = tinted.copy(alpha = (surfaceAlpha * 0.70f).coerceIn(0.12f, 0.94f)).toClampedSrgb(),
        outlineColor = outlineBase.copy(alpha = outlineAlpha).toClampedSrgb(),
        outlineWidthDp = tier.outlineWidthDp,
        rimSpecularAlpha = rimAlpha,
        chromaticStrength = (0.35f + (1f - safeClarity) * 0.35f) * tier.refractionScale,
    )
}

/**
 * Calibrated 240Hz motion tokens (`ColorOS 17` 14% + `Android 18 M3E` 21%).
 */
object PrismMotionTokens {
    const val ElasticPressScale = 0.972f
    const val TransportPressScale = 0.92f
    const val SpringDamping = 0.72f
    const val SpringStiffness = 850f

    fun <T> spatialExpressive(reducedMotion: Boolean = false) = spring<T>(
        dampingRatio = if (reducedMotion) Spring.DampingRatioNoBouncy else SpringDamping,
        stiffness = if (reducedMotion) Spring.StiffnessHigh else SpringStiffness,
    )

    fun <T> effectsSnappy(reducedMotion: Boolean = false) = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = if (reducedMotion) Spring.StiffnessHigh else SpringStiffness,
    )
}
