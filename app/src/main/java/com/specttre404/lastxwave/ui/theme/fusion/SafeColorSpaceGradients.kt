package com.specttre404.lastxwave.ui.theme.fusion

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.colorspace.ColorSpace
import androidx.compose.ui.graphics.colorspace.ColorSpaces

/**
 * Resolves a single shared [ColorSpace] for all gradient stops so Android's
 * `Shader.detectColorSpace` never throws `IllegalArgumentException: All colors
 * must be in the same ColorSpace!`.
 *
 * Uses [ColorSpaces.ExtendedSrgb] whenever any stop uses extended/wide gamut,
 * preserving HDR headroom (> 1.0f) while converting `Srgb` stops such as
 * `Color.Transparent`, `Color.White`, and `Color.Black` into the same space.
 */
fun resolveSharedColorSpace(colors: List<Color>): ColorSpace {
    if (colors.isEmpty()) return ColorSpaces.Srgb
    val firstSpace = colors[0].colorSpace
    var allSame = true
    var needsExtended = !firstSpace.isSrgb
    for (i in 1 until colors.size) {
        val space = colors[i].colorSpace
        if (space != firstSpace) allSame = false
        if (!space.isSrgb) needsExtended = true
    }
    if (allSame) return firstSpace
    return if (needsExtended) ColorSpaces.ExtendedSrgb else firstSpace
}

/**
 * Harmonizes every color in [colors] into one shared [ColorSpace].
 * Fast-path returns [colors] untouched when all stops already match.
 */
fun harmonizeGradientColors(colors: List<Color>): List<Color> {
    if (colors.size <= 1) return colors
    val targetSpace = resolveSharedColorSpace(colors)
    var allMatch = true
    for (i in colors.indices) {
        if (colors[i].colorSpace != targetSpace) {
            allMatch = false
            break
        }
    }
    if (allMatch) return colors
    return colors.map { color ->
        if (color.colorSpace == targetSpace) color else color.convert(targetSpace)
    }
}

/**
 * Harmonizes color stops (`fraction to Color`) into one shared [ColorSpace] while
 * preserving stop positions verbatim.
 */
fun harmonizeColorStops(vararg stops: Pair<Float, Color>): Array<Pair<Float, Color>> {
    if (stops.size <= 1) return arrayOf(*stops)
    val targetSpace = resolveSharedColorSpace(stops.map { it.second })
    var allMatch = true
    for (i in stops.indices) {
        if (stops[i].second.colorSpace != targetSpace) {
            allMatch = false
            break
        }
    }
    if (allMatch) return arrayOf(*stops)
    return Array(stops.size) { i ->
        val (pos, color) = stops[i]
        val converted = if (color.colorSpace == targetSpace) color else color.convert(targetSpace)
        pos to converted
    }
}

/**
 * Converts any color (including `ExtendedSrgb` or `DisplayP3`) into strictly clamped
 * `[0f, 1f]` `ColorSpaces.Srgb` for safe handoff to third-party APIs (Haze, Material3).
 */
fun Color.toClampedSrgb(): Color {
    if (colorSpace == ColorSpaces.Srgb) return this
    val converted = runCatching { convert(ColorSpaces.Srgb) }.getOrDefault(this)
    return Color(
        red = converted.red.coerceIn(0f, 1f),
        green = converted.green.coerceIn(0f, 1f),
        blue = converted.blue.coerceIn(0f, 1f),
        alpha = converted.alpha.coerceIn(0f, 1f),
        colorSpace = ColorSpaces.Srgb,
    )
}

fun safeLinearGradient(
    colors: List<Color>,
    start: Offset = Offset.Zero,
    end: Offset = Offset.Infinite,
    tileMode: TileMode = TileMode.Clamp,
): Brush = Brush.linearGradient(
    colors = harmonizeGradientColors(colors),
    start = start,
    end = end,
    tileMode = tileMode,
)

fun safeLinearGradient(
    vararg colorStops: Pair<Float, Color>,
    start: Offset = Offset.Zero,
    end: Offset = Offset.Infinite,
    tileMode: TileMode = TileMode.Clamp,
): Brush = Brush.linearGradient(
    colorStops = harmonizeColorStops(*colorStops),
    start = start,
    end = end,
    tileMode = tileMode,
)

fun safeVerticalGradient(
    colors: List<Color>,
    startY: Float = 0.0f,
    endY: Float = Float.POSITIVE_INFINITY,
    tileMode: TileMode = TileMode.Clamp,
): Brush = Brush.verticalGradient(
    colors = harmonizeGradientColors(colors),
    startY = startY,
    endY = endY,
    tileMode = tileMode,
)

fun safeVerticalGradient(
    vararg colorStops: Pair<Float, Color>,
    startY: Float = 0.0f,
    endY: Float = Float.POSITIVE_INFINITY,
    tileMode: TileMode = TileMode.Clamp,
): Brush = Brush.verticalGradient(
    colorStops = harmonizeColorStops(*colorStops),
    startY = startY,
    endY = endY,
    tileMode = tileMode,
)

fun safeHorizontalGradient(
    colors: List<Color>,
    startX: Float = 0.0f,
    endX: Float = Float.POSITIVE_INFINITY,
    tileMode: TileMode = TileMode.Clamp,
): Brush = Brush.horizontalGradient(
    colors = harmonizeGradientColors(colors),
    startX = startX,
    endX = endX,
    tileMode = tileMode,
)

fun safeRadialGradient(
    colors: List<Color>,
    center: Offset = Offset.Unspecified,
    radius: Float = Float.POSITIVE_INFINITY,
    tileMode: TileMode = TileMode.Clamp,
): Brush = Brush.radialGradient(
    colors = harmonizeGradientColors(colors),
    center = center,
    radius = radius,
    tileMode = tileMode,
)
