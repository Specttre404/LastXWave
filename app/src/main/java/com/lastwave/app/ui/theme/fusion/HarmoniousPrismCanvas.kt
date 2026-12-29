package com.lastwave.app.ui.theme.fusion

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import com.lastwave.app.ui.common.ExpressiveHaptics
import com.lastwave.app.ui.theme.LocalIsDarkTheme
import com.lastwave.app.ui.theme.LocalPitchBlackOled
import com.lastwave.app.ui.theme.LocalReducedMotion
import kotlinx.coroutines.launch
import org.intellij.lang.annotations.Language
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

object HarmoniousPrismMath {

    private const val TAU = (Math.PI * 2.0).toFloat()

    /**
     * Smoothly elevates muted palette saturation/vibrance via RGB ↔ HSL while clamping
     * every channel strictly inside `[0f, 1f]` and preserving alpha verbatim.
     */
    fun boostVividChroma(color: Color, vibrance: Float = 1.28f): Color {
        val r = color.red.coerceIn(0f, 1f)
        val g = color.green.coerceIn(0f, 1f)
        val b = color.blue.coerceIn(0f, 1f)

        val maxC = maxOf(r, g, b)
        val minC = minOf(r, g, b)
        val delta = maxC - minC
        val l = (maxC + minC) * 0.5f

        if (delta < 0.0001f) {
            return Color(r, g, b, color.alpha.coerceIn(0f, 1f))
        }

        val s = if (l > 0.5f) {
            delta / (2f - maxC - minC).coerceAtLeast(0.0001f)
        } else {
            delta / (maxC + minC).coerceAtLeast(0.0001f)
        }

        val h = when (maxC) {
            r -> ((g - b) / delta + if (g < b) 6f else 0f) / 6f
            g -> ((b - r) / delta + 2f) / 6f
            else -> ((r - g) / delta + 4f) / 6f
        }

        val boost = vibrance.coerceIn(0.5f, 2.0f)
        // Smooth saturation boost favors muted tones without crushing already vivid hues
        val boostedS = (s + (1f - s) * s * (boost - 1f) * 1.4f + (boost - 1f) * 0.08f).coerceIn(0f, 1f)
        val boostedL = (l + (0.5f - l) * 0.08f).coerceIn(0.08f, 0.92f)

        return hslToColor(h, boostedS, boostedL, color.alpha.coerceIn(0f, 1f))
    }

    private fun hslToColor(h: Float, s: Float, l: Float, alpha: Float): Color {
        val c = (1f - abs(2f * l - 1f)) * s
        val h6 = (h % 1f + 1f) % 1f * 6f
        val x = c * (1f - abs(h6 % 2f - 1f))
        val m = l - c * 0.5f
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
        )
    }

    /**
     * Deterministic Lissajous ambient bokeh orbit coordinates guaranteed finite.
     */
    fun computeBokehOrbit(
        index: Int,
        phaseRad: Float,
        width: Float,
        height: Float,
    ): Pair<Float, Float> {
        val safeW = if (width.isFinite() && width > 0f) width else 1f
        val safeH = if (height.isFinite() && height > 0f) height else 1f
        val safeP = if (phaseRad.isFinite()) phaseRad else 0f

        val seed = index * 1.618034f
        val fx = 0.55f + (index % 3) * 0.22f
        val fy = 0.42f + (index % 4) * 0.19f
        val anchorX = 0.15f + ((index * 0.37f) % 0.70f)
        val anchorY = 0.12f + ((index * 0.29f) % 0.76f)
        val ampX = 0.16f + (index % 3) * 0.05f
        val ampY = 0.13f + ((index + 1) % 3) * 0.05f

        val nx = (anchorX + ampX * sin(safeP * fx + seed * TAU)).coerceIn(-0.15f, 1.15f)
        val ny = (anchorY + ampY * cos(safeP * fy + seed * 2.3f)).coerceIn(-0.15f, 1.15f)
        return (nx * safeW) to (ny * safeH)
    }
}

@Language("AGSL")
private const val PRISM_DITHER_AGSL = """
    uniform float2 iResolution;
    half4 main(float2 fragCoord) {
        // Triangular-PDF blue-noise approximation to eliminate 8-bit OLED banding on 10/12-bit panels
        float n1 = fract(52.9829189 * fract(dot(fragCoord, float2(0.06711056, 0.00583715))));
        float n2 = fract(52.9829189 * fract(dot(fragCoord + float2(17.0, 29.0), float2(0.06711056, 0.00583715))));
        float dither = (n1 + n2 - 1.0) * (1.2 / 255.0);
        return half4(half(dither), half(dither), half(dither), half(0.0));
    }
"""

private const val BOKEH_ORB_COUNT = 9

@Composable
fun HarmoniousPrismBackdrop(
    primaryColor: Color,
    secondaryColor: Color,
    tertiaryColor: Color = primaryColor,
    isPlaying: Boolean,
    interactiveTouch: Boolean = true,
    drawBaseBackground: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val isPitchBlack = LocalPitchBlackOled.current
    if (isPitchBlack) {
        Box(modifier = modifier.fillMaxSize().background(Color.Black))
        return
    }

    val isDark = LocalIsDarkTheme.current
    val isReducedMotion = LocalReducedMotion.current
    val isBackdropFrozen = LocalBackdropFrozen.current
    val isScreenOn = rememberIsScreenOn()
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    val vividPrimary = remember(primaryColor) { HarmoniousPrismMath.boostVividChroma(primaryColor, 1.32f) }
    val vividSecondary = remember(secondaryColor) { HarmoniousPrismMath.boostVividChroma(secondaryColor, 1.28f) }
    val vividTertiary = remember(tertiaryColor) { HarmoniousPrismMath.boostVividChroma(tertiaryColor, 1.25f) }
    val orbColors = remember(vividPrimary, vividSecondary, vividTertiary) {
        arrayOf(vividPrimary, vividSecondary, vividTertiary)
    }

    // 240Hz zero-alloc draw-phase clock paused when screen off, reduced motion, or fling-frozen
    var phaseRad by remember { mutableFloatStateOf(0f) }
    val shouldAnimate = isPlaying && isScreenOn && !isReducedMotion && !isBackdropFrozen

    LaunchedEffect(shouldAnimate) {
        if (!shouldAnimate) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            val frameNanos = withFrameNanos { it }
            if (lastNanos == 0L) {
                lastNanos = frameNanos
                continue
            }
            val dtSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNanos = frameNanos
            phaseRad = (phaseRad + dtSec * 0.42f) % (Math.PI.toFloat() * 200f)
        }
    }

    // Touch-reactive prism caustic burst state
    var touchOrigin by remember { mutableStateOf(Offset.Unspecified) }
    val rippleProgress = remember { Animatable(1f) }
    val lensAlpha = remember { Animatable(0f) }

    val ditherShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && AgslShaderEngine.isAgslSupported()) {
            runCatching { RuntimeShader(PRISM_DITHER_AGSL) }.getOrNull()
        } else null
    }
    val ditherBrush = remember(ditherShader) {
        if (ditherShader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { ShaderBrush(ditherShader) }.getOrNull()
        } else null
    }

    val baseBg = if (isDark) Color(0xFF070A12) else Color(0xFFF3F6FC)

    val touchModifier = if (interactiveTouch && !isReducedMotion) {
        Modifier.pointerInput(view) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                touchOrigin = down.position
                ExpressiveHaptics.prismPulse(view)
                scope.launch {
                    rippleProgress.snapTo(0f)
                    rippleProgress.animateTo(1f, tween(920, easing = FastOutSlowInEasing))
                }
                scope.launch {
                    lensAlpha.snapTo(1f)
                    lensAlpha.animateTo(0f, tween(1100, easing = FastOutSlowInEasing))
                }
                do {
                    val event = awaitPointerEvent()
                    val active = event.changes.firstOrNull()
                    if (active != null && active.pressed) {
                        touchOrigin = active.position
                    }
                } while (event.changes.any { it.pressed })
            }
        }
    } else {
        Modifier
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .then(if (drawBaseBackground) Modifier.background(baseBg) else Modifier)
            .then(touchModifier),
    ) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f || !w.isFinite() || !h.isFinite()) return@Canvas

        val p = phaseRad
        val maxDim = maxOf(w, h)

        // Depth-parallax ambient bokeh layers (0..2 far wash, 3..5 mid bloom, 6..8 near glow)
        for (i in 0 until BOKEH_ORB_COUNT) {
            val depth = i / 3 // 0 = far, 1 = mid, 2 = near
            val speedScale = when (depth) {
                0 -> 0.55f
                1 -> 1.0f
                else -> 1.45f
            }
            val (bx, by) = HarmoniousPrismMath.computeBokehOrbit(i, p * speedScale, w, h)
            val radius = when (depth) {
                0 -> maxDim * (0.48f + (i % 2) * 0.08f)
                1 -> maxDim * (0.29f + (i % 3) * 0.05f)
                else -> maxDim * (0.14f + (i % 3) * 0.04f)
            }
            val alpha = when {
                isDark && depth == 0 -> 0.34f
                isDark && depth == 1 -> 0.24f
                isDark -> 0.16f
                depth == 0 -> 0.22f
                depth == 1 -> 0.15f
                else -> 0.10f
            }
            val orbColor = orbColors[i % orbColors.size]
            val center = Offset(bx, by)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(orbColor.copy(alpha = alpha), orbColor.copy(alpha = 0f)),
                    center = center,
                    radius = maxOf(1f, radius),
                ),
                center = center,
                radius = maxOf(1f, radius),
            )
        }

        // Interactive expanding prismatic caustic rings + specular lens bloom
        val origin = touchOrigin
        val rp = rippleProgress.value
        val la = lensAlpha.value
        if (origin != Offset.Unspecified && la > 0.01f) {
            val bloomRadius = maxOf(1f, maxDim * 0.28f * (0.65f + rp * 0.55f))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = (if (isDark) 0.20f else 0.32f) * la),
                        vividPrimary.copy(alpha = 0.18f * la),
                        vividSecondary.copy(alpha = 0f),
                    ),
                    center = origin,
                    radius = bloomRadius,
                ),
                center = origin,
                radius = bloomRadius,
                blendMode = BlendMode.SrcOver,
            )

            val ringRadius1 = maxOf(1f, maxDim * 0.42f * rp)
            val ringRadius2 = maxOf(1f, maxDim * 0.32f * rp)
            drawCircle(
                color = vividPrimary.copy(alpha = 0.34f * (1f - rp)),
                radius = ringRadius1,
                center = origin,
                style = Stroke(width = 3.5f * (1f - rp * 0.6f)),
            )
            drawCircle(
                color = vividSecondary.copy(alpha = 0.28f * (1f - rp)),
                radius = ringRadius2,
                center = origin,
                style = Stroke(width = 2.0f * (1f - rp * 0.6f)),
            )
        }

        // 12-bit anti-banding AGSL triangular-PDF dither pass (API 33+)
        if (ditherShader != null && ditherBrush != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ditherShader.setFloatUniform("iResolution", w, h)
            drawRect(brush = ditherBrush)
        }
    }
}
