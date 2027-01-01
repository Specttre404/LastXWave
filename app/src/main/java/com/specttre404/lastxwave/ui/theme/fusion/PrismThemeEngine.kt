package com.specttre404.lastxwave.ui.theme.fusion

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.specttre404.lastxwave.ui.theme.ContrastUtils
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 5-State Orthogonal Surface Tone replacing binary Light/Dark everywhere.
 */
enum class PrismSurfaceTone(
    val storageValue: String,
    val algoLabel: String,
    val subtitle: String,
) {
    SYSTEM("system", "System", "Tracks Android uiMode automatically"),
    SOLAR_SCHEDULE("solar_schedule", "Solar Schedule", "Local sunrise & sunset hours, zero GPS"),
    TINTED_LIGHT("tinted_light", "Tinted Light", "Hue-infused paper surface (L=0.968)"),
    TINTED_CHARCOAL("tinted_charcoal", "Tinted Charcoal", "Hue-infused charcoal night (L=0.140)"),
    OBSIDIAN_OLED("obsidian_oled", "Obsidian OLED", "Pure #000000 void + #09090B tonal cards");

    companion object {
        /** Safe DataStore migration from legacy binary theme strings. */
        fun fromStorage(value: String?): PrismSurfaceTone = when (value?.lowercase()) {
            "light", "tinted_light" -> TINTED_LIGHT
            "dark", "tinted_charcoal" -> TINTED_CHARCOAL
            "solar", "solar_schedule" -> SOLAR_SCHEDULE
            "oled", "obsidian_oled" -> OBSIDIAN_OLED
            else -> SYSTEM
        }
    }
}

/**
 * Independent hue-safe Eye-Comfort Warmth modifier (3400K amber shift, exempts album art).
 */
enum class EyeComfortMode(
    val storageValue: String,
    val algoLabel: String,
) {
    OFF("off", "Off"),
    AUTO("auto", "Auto"),
    WARM("warm", "Warm 3400K");

    companion object {
        fun fromStorage(value: String?): EyeComfortMode =
            entries.firstOrNull { it.storageValue == value?.lowercase() } ?: OFF
    }
}

/**
 * Theme Park seed source.
 */
enum class PrismSeedMode(
    val storageValue: String,
    val algoLabel: String,
) {
    ALBUM_ART("album_art", "Album Art"),
    CUSTOM_HUE("custom_hue", "Custom Hue");

    companion object {
        fun fromStorage(value: String?): PrismSeedMode =
            entries.firstOrNull { it.storageValue == value?.lowercase() } ?: ALBUM_ART
    }
}

/**
 * 4-tier OriginOS material preset synced with the continuous Liquid Glass tint slider.
 */
enum class PrismMaterialPreset(
    val id: String,
    val algoLabel: String,
    val tintSliderValue: Float,
) {
    REALISTIC("realistic", "Realistic", 0.22f),
    NATURAL("natural", "Natural", 0.42f),
    SOFT("soft", "Soft", 0.68f),
    SOLID("solid", "Solid", 1.00f);

    companion object {
        fun fromTintSlider(tint: Float): PrismMaterialPreset = when {
            tint >= 0.85f -> SOLID
            tint >= 0.56f -> SOFT
            tint >= 0.30f -> NATURAL
            else -> REALISTIC
        }

        fun fromId(id: String?): PrismMaterialPreset =
            entries.firstOrNull { it.id == id?.lowercase() } ?: NATURAL
    }
}

/**
 * Layer 1 Non-Collision Surface Contract: borderless 4-step tonal ladder + split accent.
 */
@Immutable
data class PrismSurfacePalette(
    val tone: PrismSurfaceTone,
    val isDark: Boolean,
    val isOled: Boolean,
    val monochrome: Boolean,
    val eyeComfortActive: Boolean,
    val dotMatrixEnabled: Boolean,
    val bg: Color,
    val s1: Color,
    val s2: Color,
    val s3: Color,
    val ink: Color,
    val inkMuted: Color,
    val inkSubtle: Color,
    val accentFill: Color,
    val onAccent: Color,
    val accentInk: Color,
    val specularRim: Color,
    val shadowAlpha: Float,
)

val LocalPrismSurfacePalette = staticCompositionLocalOf {
    PrismThemeEngine.buildPalette(
        tone = PrismSurfaceTone.TINTED_CHARCOAL,
        systemIsDark = true,
        seedHueDeg = 188f,
        tintChroma = 0.55f,
        monochrome = false,
        eyeComfortMode = EyeComfortMode.OFF,
        dotMatrixEnabled = false,
        hourOfDay = 21,
    )
}

val LocalPrismSurfaceTone = compositionLocalOf { PrismSurfaceTone.SYSTEM }
val LocalPrismDotMatrix = compositionLocalOf { false }
val LocalPrismEyeComfortActive = compositionLocalOf { false }
val LocalPrismCapsuleRadiusDp = compositionLocalOf { 24f }

object PrismThemeEngine {

    const val TRIO_PRECISION = 45
    const val TRIO_OPTICAL = 30
    const val TRIO_MOTION = 25

    val INK_LIGHT = Color(0xFFFFFFFF)
    val INK_DARK = Color(0xFF09090B)
    val OLED_BLACK = Color(0xFF000000)
    val OLED_CARD = Color(0xFF09090B)
    private val WARM_AMBER_TARGET = Color(0xFFFFD6A1)

    fun currentLocalHour(): Int = runCatching {
        Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    }.getOrDefault(12)

    fun isNightHour(hourOfDay: Int, sunriseHour: Int = 6, sunsetHour: Int = 19): Boolean {
        val h = ((hourOfDay % 24) + 24) % 24
        val sr = sunriseHour.coerceIn(0, 12)
        val ss = sunsetHour.coerceIn(13, 23)
        return h < sr || h >= ss
    }

    fun resolveEffectiveIsDark(
        tone: PrismSurfaceTone,
        systemIsDark: Boolean,
        hourOfDay: Int = currentLocalHour(),
        sunriseHour: Int = 6,
        sunsetHour: Int = 19,
    ): Boolean = when (tone) {
        PrismSurfaceTone.SYSTEM -> systemIsDark
        PrismSurfaceTone.SOLAR_SCHEDULE -> isNightHour(hourOfDay, sunriseHour, sunsetHour)
        PrismSurfaceTone.TINTED_LIGHT -> false
        PrismSurfaceTone.TINTED_CHARCOAL -> true
        PrismSurfaceTone.OBSIDIAN_OLED -> true
    }

    fun isEyeComfortActive(
        mode: EyeComfortMode,
        hourOfDay: Int = currentLocalHour(),
        sunriseHour: Int = 6,
        sunsetHour: Int = 19,
    ): Boolean = when (mode) {
        EyeComfortMode.OFF -> false
        EyeComfortMode.WARM -> true
        EyeComfortMode.AUTO -> isNightHour(hourOfDay, sunriseHour, sunsetHour)
    }

    /**
     * Hue-safe warmth shift toward 3400K amber.
     * In OLED mode, pure #000000 background pixels remain strictly untouched (#000000)
     * while foreground ink shifts toward warm alabaster. Never applied to album art.
     */
    fun applyEyeComfortWarmth(
        color: Color,
        active: Boolean,
        isOledBackground: Boolean = false,
        strength: Float = 0.16f,
    ): Color {
        if (!active) return color.toClampedSrgb()
        if (isOledBackground) return OLED_BLACK
        val c = color.toClampedSrgb()
        val s = strength.coerceIn(0f, 0.30f)
        val r = (c.red * (1f - s) + (c.red * 0.99f + WARM_AMBER_TARGET.red * 0.08f) * s).coerceIn(0f, 1f)
        val g = (c.green * (1f - s) + (c.green * 0.93f + WARM_AMBER_TARGET.green * 0.05f) * s).coerceIn(0f, 1f)
        val b = (c.blue * (1f - s) + (c.blue * 0.78f) * s).coerceIn(0f, 1f)
        return Color(r, g, b, c.alpha, ColorSpaces.Srgb)
    }

    /**
     * Split-Accent Fill Contract: picks #FFFFFF vs #09090B maximizing WCAG contrast ratio.
     * Guarantees >= 4.5:1 even on bright yellow, lime, or cyan album art seeds.
     */
    fun computeOnAccent(accentFill: Color): Color {
        val fill = accentFill.toClampedSrgb()
        val whiteRatio = ContrastUtils.contrastRatio(INK_LIGHT, fill)
        val darkRatio = ContrastUtils.contrastRatio(INK_DARK, fill)
        return if (darkRatio >= whiteRatio) INK_DARK else INK_LIGHT
    }

    /**
     * Split-Accent Ink Contract: guarantees >= 4.5:1 contrast against [surfaceBg]
     * on every tone (Tinted Light, Tinted Charcoal, Obsidian OLED, Monochrome).
     */
    fun computeAccentInk(
        seedHueDeg: Float,
        seedChroma: Float,
        surfaceBg: Color,
        isDark: Boolean,
        monochrome: Boolean,
    ): Color {
        val bg = surfaceBg.toClampedSrgb()
        if (monochrome) {
            return if (isDark) Color(0xFFF4F4F6) else Color(0xFF09090B)
        }
        val sat = (seedChroma.coerceIn(0.25f, 0.92f) * 0.85f).coerceIn(0.25f, 0.88f)
        var lightness = if (isDark) 0.72f else 0.34f
        var candidate = hslToSrgb(seedHueDeg, sat, lightness)
        repeat(18) {
            if (ContrastUtils.contrastRatio(candidate, bg) >= 4.5f) return candidate
            lightness = if (isDark) (lightness + 0.03f).coerceAtMost(0.96f) else (lightness - 0.03f).coerceAtLeast(0.10f)
            candidate = hslToSrgb(seedHueDeg, sat, lightness)
        }
        return if (isDark) Color(0xFFF4F4F6) else Color(0xFF09090B)
    }

    fun buildPalette(
        tone: PrismSurfaceTone,
        systemIsDark: Boolean,
        seedHueDeg: Float,
        tintChroma: Float = 0.55f,
        monochrome: Boolean = false,
        eyeComfortMode: EyeComfortMode = EyeComfortMode.OFF,
        dotMatrixEnabled: Boolean = false,
        hourOfDay: Int = currentLocalHour(),
        sunriseHour: Int = 6,
        sunsetHour: Int = 19,
    ): PrismSurfacePalette {
        val isDark = resolveEffectiveIsDark(tone, systemIsDark, hourOfDay, sunriseHour, sunsetHour)
        val isOled = tone == PrismSurfaceTone.OBSIDIAN_OLED
        val safeHue = ((seedHueDeg % 360f) + 360f) % 360f
        val safeChroma = if (monochrome) 0f else tintChroma.coerceIn(0f, 1f)
        val comfortActive = isEyeComfortActive(eyeComfortMode, hourOfDay, sunriseHour, sunsetHour)

        val surfaceSat = if (monochrome || isOled) 0f else (0.04f + safeChroma * 0.14f).coerceIn(0f, 0.18f)

        val rawBg: Color
        val rawS1: Color
        val rawS2: Color
        val rawS3: Color
        val rawInk: Color
        val rawInkMuted: Color
        val rawInkSubtle: Color

        when {
            isOled -> {
                rawBg = OLED_BLACK
                rawS1 = OLED_CARD
                rawS2 = Color(0xFF141417)
                rawS3 = Color(0xFF1E1E24)
                rawInk = Color(0xFFF4F4F6)
                rawInkMuted = Color(0xFFA1A1AA)
                rawInkSubtle = Color(0xFF71717A)
            }
            isDark -> {
                // Tinted Charcoal L = 0.140 low-halation default night
                rawBg = hslToSrgb(safeHue, surfaceSat, 0.140f)
                rawS1 = hslToSrgb(safeHue, surfaceSat, 0.178f)
                rawS2 = hslToSrgb(safeHue, surfaceSat, 0.218f)
                rawS3 = hslToSrgb(safeHue, surfaceSat, 0.262f)
                rawInk = Color(0xFFF4F4F6)
                rawInkMuted = Color(0xFFC2C6D0)
                rawInkSubtle = Color(0xFF949AA8)
            }
            else -> {
                // Tinted Light L = 0.968 hue-infused paper
                rawBg = hslToSrgb(safeHue, surfaceSat, 0.968f)
                rawS1 = hslToSrgb(safeHue, surfaceSat, 0.938f)
                rawS2 = hslToSrgb(safeHue, surfaceSat, 0.902f)
                rawS3 = hslToSrgb(safeHue, surfaceSat, 0.860f)
                rawInk = Color(0xFF101318)
                rawInkMuted = Color(0xFF424854)
                rawInkSubtle = Color(0xFF5D6472)
            }
        }

        val bg = applyEyeComfortWarmth(rawBg, comfortActive, isOledBackground = isOled, strength = 0.14f)
        val s1 = applyEyeComfortWarmth(rawS1, comfortActive, isOledBackground = false, strength = if (isOled) 0.08f else 0.14f)
        val s2 = applyEyeComfortWarmth(rawS2, comfortActive, isOledBackground = false, strength = if (isOled) 0.08f else 0.14f)
        val s3 = applyEyeComfortWarmth(rawS3, comfortActive, isOledBackground = false, strength = if (isOled) 0.08f else 0.14f)
        val ink = applyEyeComfortWarmth(rawInk, comfortActive, isOledBackground = false, strength = if (isOled) 0.22f else 0.12f)
        val inkMuted = applyEyeComfortWarmth(rawInkMuted, comfortActive, isOledBackground = false, strength = 0.14f)
        val inkSubtle = applyEyeComfortWarmth(rawInkSubtle, comfortActive, isOledBackground = false, strength = 0.12f)

        val accentFill = if (monochrome) {
            if (isDark) applyEyeComfortWarmth(Color(0xFFF4F4F6), comfortActive, strength = 0.14f)
            else Color(0xFF09090B)
        } else {
            val fillSat = (0.48f + safeChroma * 0.42f).coerceIn(0.30f, 0.90f)
            val fillLight = if (isDark) 0.62f else 0.42f
            hslToSrgb(safeHue, fillSat, fillLight)
        }
        val onAccent = computeOnAccent(accentFill)
        val accentInk = computeAccentInk(safeHue, safeChroma, bg, isDark, monochrome)

        val specularRim = when {
            isOled -> Color.White.copy(alpha = 0.16f).toClampedSrgb()
            isDark -> Color.White.copy(alpha = 0.14f).toClampedSrgb()
            else -> Color.White.copy(alpha = 0.65f).toClampedSrgb()
        }

        return PrismSurfacePalette(
            tone = tone,
            isDark = isDark,
            isOled = isOled,
            monochrome = monochrome,
            eyeComfortActive = comfortActive,
            dotMatrixEnabled = dotMatrixEnabled,
            bg = bg,
            s1 = s1,
            s2 = s2,
            s3 = s3,
            ink = ink,
            inkMuted = inkMuted,
            inkSubtle = inkSubtle,
            accentFill = accentFill,
            onAccent = onAccent,
            accentInk = accentInk,
            specularRim = specularRim,
            shadowAlpha = if (isDark) 0f else 0.10f,
        )
    }

    fun toColorScheme(palette: PrismSurfacePalette): ColorScheme {
        val secondaryContainer = palette.s2
        val tertiary = if (palette.monochrome) palette.inkMuted else palette.accentInk
        return if (palette.isDark) {
            darkColorScheme(
                primary = palette.accentFill,
                onPrimary = palette.onAccent,
                primaryContainer = palette.s2,
                onPrimaryContainer = palette.ink,
                secondary = palette.accentInk,
                onSecondary = palette.onAccent,
                secondaryContainer = secondaryContainer,
                onSecondaryContainer = palette.ink,
                tertiary = tertiary,
                onTertiary = palette.onAccent,
                tertiaryContainer = palette.s3,
                onTertiaryContainer = palette.ink,
                background = palette.bg,
                onBackground = palette.ink,
                surface = palette.bg,
                onSurface = palette.ink,
                surfaceVariant = palette.s2,
                onSurfaceVariant = palette.inkMuted,
                surfaceContainerLowest = palette.bg,
                surfaceContainerLow = palette.s1,
                surfaceContainer = palette.s1,
                surfaceContainerHigh = palette.s2,
                surfaceContainerHighest = palette.s3,
                outline = palette.inkSubtle.copy(alpha = 0.45f),
                outlineVariant = Color.Transparent, // 0dp inner card border contract
                inverseSurface = palette.ink,
                inverseOnSurface = palette.bg,
                inversePrimary = palette.accentFill,
                scrim = Color.Black,
            )
        } else {
            lightColorScheme(
                primary = palette.accentFill,
                onPrimary = palette.onAccent,
                primaryContainer = palette.s2,
                onPrimaryContainer = palette.ink,
                secondary = palette.accentInk,
                onSecondary = palette.onAccent,
                secondaryContainer = secondaryContainer,
                onSecondaryContainer = palette.ink,
                tertiary = tertiary,
                onTertiary = palette.onAccent,
                tertiaryContainer = palette.s3,
                onTertiaryContainer = palette.ink,
                background = palette.bg,
                onBackground = palette.ink,
                surface = palette.bg,
                onSurface = palette.ink,
                surfaceVariant = palette.s2,
                onSurfaceVariant = palette.inkMuted,
                surfaceContainerLowest = palette.bg,
                surfaceContainerLow = palette.s1,
                surfaceContainer = palette.s1,
                surfaceContainerHigh = palette.s2,
                surfaceContainerHighest = palette.s3,
                outline = palette.inkSubtle.copy(alpha = 0.40f),
                outlineVariant = Color.Transparent, // 0dp inner card border contract
                inverseSurface = palette.ink,
                inverseOnSurface = palette.bg,
                inversePrimary = palette.accentFill,
                scrim = Color.Black,
            )
        }
    }

    fun hslToSrgb(hDeg: Float, s: Float, l: Float, alpha: Float = 1f): Color {
        val h = ((hDeg % 360f) + 360f) % 360f / 360f
        val sat = s.coerceIn(0f, 1f)
        val lig = l.coerceIn(0f, 1f)
        if (sat == 0f) return Color(lig, lig, lig, alpha.coerceIn(0f, 1f), ColorSpaces.Srgb)
        val c = (1f - abs(2f * lig - 1f)) * sat
        val h6 = h * 6f
        val x = c * (1f - abs(h6 % 2f - 1f))
        val m = lig - c * 0.5f
        val (r1, g1, b1) = when {
            h6 < 1f -> Triple(c, x, 0f)
            h6 < 2f -> Triple(x, c, 0f)
            h6 < 3f -> Triple(0f, c, x)
            h6 < 4f -> Triple(0f, x, c)
            h6 < 5f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        return Color(
            red = (r1 + m).coerceIn(0f, 1f),
            green = (g1 + m).coerceIn(0f, 1f),
            blue = (b1 + m).coerceIn(0f, 1f),
            alpha = alpha.coerceIn(0f, 1f),
            colorSpace = ColorSpaces.Srgb,
        )
    }

    fun hueFromHex(hex: String, fallback: Float = 188f): Float {
        val clean = hex.removePrefix("#")
        if (clean.length < 6) return fallback
        val rgb = clean.take(6).toIntOrNull(16) ?: return fallback
        val r = ((rgb ushr 16) and 0xFF) / 255f
        val g = ((rgb ushr 8) and 0xFF) / 255f
        val b = (rgb and 0xFF) / 255f
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        if (max == min) return fallback
        val d = max - min
        val h = when (max) {
            r -> ((g - b) / d + (if (g < b) 6f else 0f))
            g -> ((b - r) / d + 2f)
            else -> ((r - g) / d + 4f)
        } / 6f
        return ((h * 360f) % 360f + 360f) % 360f
    }

    fun hexFromHue(hueDeg: Float, sat: Float = 0.78f, light: Float = 0.56f): String {
        val c = hslToSrgb(hueDeg, sat, light)
        return "#%02X%02X%02X".format(
            (c.red * 255f).roundToInt().coerceIn(0, 255),
            (c.green * 255f).roundToInt().coerceIn(0, 255),
            (c.blue * 255f).roundToInt().coerceIn(0, 255),
        )
    }
}

/**
 * Optional Nothing OS 5.0 subtle dot-matrix micro-grid scoped strictly to headers
 * & atomic telemetry readouts. Zero allocation on steady frames.
 */
fun Modifier.prismDotMatrix(
    enabled: Boolean,
    dotColor: Color,
    spacingDp: Dp = 6.dp,
    dotRadiusDp: Dp = 0.65.dp,
): Modifier {
    if (!enabled) return this
    val resolvedDot = dotColor.copy(alpha = (dotColor.alpha * 0.14f).coerceIn(0.03f, 0.22f)).toClampedSrgb()
    return drawBehind {
        val spacing = spacingDp.toPx().coerceAtLeast(4f)
        val radius = dotRadiusDp.toPx().coerceAtLeast(0.8f)
        var y = spacing * 0.5f
        while (y < size.height) {
            var x = spacing * 0.5f
            while (x < size.width) {
                drawCircle(color = resolvedDot, radius = radius, center = Offset(x, y))
                x += spacing
            }
            y += spacing
        }
    }
}
