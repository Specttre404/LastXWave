package com.lastwave.app.ui.theme.fusion

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import com.lastwave.app.ui.common.ExpressiveHaptics
import com.lastwave.app.ui.theme.LocalDisplayOptics
import com.lastwave.app.ui.theme.LocalIsDarkTheme
import com.lastwave.app.ui.theme.LocalPitchBlackOled
import com.lastwave.app.ui.theme.LocalReducedMotion
import org.intellij.lang.annotations.Language
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Zero-allocation ring buffer storing active non-consuming touch ripples for the
 * global 240Hz Harmonious Prism caustic renderer.
 */
class PrismTouchController {
    val capacity: Int = MAX_RIPPLES

    private val xs = FloatArray(MAX_RIPPLES)
    private val ys = FloatArray(MAX_RIPPLES)
    private val startNanos = LongArray(MAX_RIPPLES)
    private val intensities = FloatArray(MAX_RIPPLES)
    private var writeIndex = 0
    private var lastDownHapticMs = 0L

    var revision by mutableIntStateOf(0)
        private set

    fun recordTouch(x: Float, y: Float, nowNanos: Long = System.nanoTime(), intensity: Float = 1.0f) {
        if (!x.isFinite() || !y.isFinite()) return
        val idx = writeIndex
        xs[idx] = x
        ys[idx] = y
        startNanos[idx] = nowNanos
        intensities[idx] = intensity.coerceIn(0.2f, 1.4f)
        writeIndex = (idx + 1) % MAX_RIPPLES
        revision++
    }

    fun shouldFireHaptic(nowMs: Long): Boolean {
        if (nowMs - lastDownHapticMs < 85L) return false
        lastDownHapticMs = nowMs
        return true
    }

    fun rippleX(index: Int): Float = xs[index]
    fun rippleY(index: Int): Float = ys[index]
    fun rippleStartNanos(index: Int): Long = startNanos[index]
    fun rippleIntensity(index: Int): Float = intensities[index]

    fun hasActiveRipples(nowNanos: Long): Boolean {
        for (i in 0 until MAX_RIPPLES) {
            val start = startNanos[i]
            if (start != 0L && (nowNanos - start) in 0L until RIPPLE_DURATION_NANOS) {
                return true
            }
        }
        return false
    }

    companion object {
        const val MAX_RIPPLES = 6
        const val RIPPLE_DURATION_NANOS = 950_000_000L
    }
}

val LocalPrismTouchController = staticCompositionLocalOf<PrismTouchController?> { null }
val LocalPrismReflectionsEnabled = compositionLocalOf { true }
val LocalPrismBokehDensity = compositionLocalOf { 0.75f }
val LocalAccentIntensity = compositionLocalOf { 1.0f }

/**
 * Adds a subtle colored ambient artwork glow beneath featured album covers and hero
 * cards while dropping strictly to zero emission in Stealth OLED mode.
 */
@Composable
fun Modifier.coloredAmbientArtworkShadow(
    color: Color,
    isPitchBlack: Boolean = LocalPitchBlackOled.current,
    enabled: Boolean = true,
): Modifier {
    if (isPitchBlack || !enabled) return this
    val vivid = HarmoniousPrismMath.boostVividChroma(color, 1.24f)
    return this.then(
        Modifier.background(
            brush = safeRadialGradient(
                colors = listOf(vivid.copy(alpha = 0.28f), Color.Transparent),
            ),
        ),
    )
}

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
        val boostedS = (s + (1f - s) * s * (boost - 1f) * 1.4f + (boost - 1f) * 0.08f).coerceIn(0f, 1f)
        val boostedL = (l + (0.5f - l) * 0.08f).coerceIn(0.08f, 0.92f)

        return hslToColor(h, boostedS, boostedL, color.alpha.coerceIn(0f, 1f))
    }

    /**
     * Produces true Extended-Luminance HDR specular colors (`> 1.0f` in `ColorSpaces.ExtendedSrgb`)
     * on capable displays, falling back cleanly to clamped `ColorSpaces.Srgb` otherwise.
     */
    fun extendedLuminanceColor(
        base: Color,
        headroomBoost: Float = 1.42f,
        supportsHdr: Boolean,
    ): Color {
        val safeBoost = headroomBoost.coerceIn(1.0f, 1.6f)
        val srgbBase = if (base.colorSpace.isSrgb) base else base.convert(ColorSpaces.Srgb)
        val a = srgbBase.alpha.coerceIn(0f, 1f)
        return if (supportsHdr) {
            Color(
                red = (srgbBase.red * safeBoost).coerceIn(0f, 1.55f),
                green = (srgbBase.green * safeBoost).coerceIn(0f, 1.55f),
                blue = (srgbBase.blue * safeBoost).coerceIn(0f, 1.55f),
                alpha = a,
                colorSpace = ColorSpaces.ExtendedSrgb,
            )
        } else {
            Color(
                red = srgbBase.red.coerceIn(0f, 1f),
                green = srgbBase.green.coerceIn(0f, 1f),
                blue = srgbBase.blue.coerceIn(0f, 1f),
                alpha = a,
                colorSpace = ColorSpaces.Srgb,
            )
        }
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
private const val AMBIENT_ORB_COUNT = 6

private fun drawPrismRipples(
    drawScope: androidx.compose.ui.graphics.drawscope.DrawScope,
    controller: PrismTouchController?,
    nowNanos: Long,
    vividPrimary: Color,
    vividSecondary: Color,
    isDark: Boolean,
    supportsHdr: Boolean,
    maxDim: Float,
    alphaMultiplier: Float,
) {
    if (controller == null) return
    val specularBase = HarmoniousPrismMath.extendedLuminanceColor(Color.White, 1.48f, supportsHdr)
    val ringPrimary = HarmoniousPrismMath.extendedLuminanceColor(vividPrimary, 1.38f, supportsHdr)
    val ringSecondary = HarmoniousPrismMath.extendedLuminanceColor(vividSecondary, 1.32f, supportsHdr)

    for (i in 0 until controller.capacity) {
        val start = controller.rippleStartNanos(i)
        if (start == 0L) continue
        val elapsed = nowNanos - start
        if (elapsed < 0L || elapsed >= PrismTouchController.RIPPLE_DURATION_NANOS) continue
        val t = (elapsed.toFloat() / PrismTouchController.RIPPLE_DURATION_NANOS.toFloat()).coerceIn(0f, 1f)
        val easeOut = 1f - (1f - t) * (1f - t) * (1f - t)
        val fade = (1f - t) * controller.rippleIntensity(i) * alphaMultiplier
        val origin = Offset(controller.rippleX(i), controller.rippleY(i))

        val bloomRadius = maxOf(1f, maxDim * 0.24f * (0.55f + easeOut * 0.50f))
        drawScope.drawCircle(
            brush = safeRadialGradient(
                colors = listOf(
                    specularBase.copy(alpha = (if (isDark) 0.26f else 0.34f) * fade),
                    ringPrimary.copy(alpha = 0.22f * fade),
                    ringSecondary.copy(alpha = 0f),
                ),
                center = origin,
                radius = bloomRadius,
            ),
            center = origin,
            radius = bloomRadius,
            blendMode = BlendMode.SrcOver,
        )

        val ringRadius1 = maxOf(1f, maxDim * 0.38f * easeOut)
        val ringRadius2 = maxOf(1f, maxDim * 0.27f * easeOut)
        drawScope.drawCircle(
            color = ringPrimary.copy(alpha = 0.42f * fade),
            radius = ringRadius1,
            center = origin,
            style = Stroke(width = 3.5f * (1f - easeOut * 0.6f)),
        )
        drawScope.drawCircle(
            color = ringSecondary.copy(alpha = 0.34f * fade),
            radius = ringRadius2,
            center = origin,
            style = Stroke(width = 2.0f * (1f - easeOut * 0.6f)),
        )
    }
}

/**
 * Lightweight app-wide Harmonious Prism ambient bokeh & non-consuming touch caustic layer.
 * Mounts behind tab content in MainShell and inside standalone screens without stealing input.
 */
@Composable
fun HarmoniousPrismAppAmbientLayer(
    modifier: Modifier = Modifier,
) {
    val isPitchBlack = LocalPitchBlackOled.current
    if (isPitchBlack) return

    val isDark = LocalIsDarkTheme.current
    val isReducedMotion = LocalReducedMotion.current
    val isBackdropFrozen = LocalBackdropFrozen.current
    val isScreenOn = rememberIsScreenOn()
    val displayOptics = LocalDisplayOptics.current
    val supportsHdr = displayOptics.supportsHdr && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
    val touchController = LocalPrismTouchController.current
    val touchRev = touchController?.revision ?: 0

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    val accentIntensity = LocalAccentIntensity.current.coerceIn(0.55f, 1.45f)
    val vividPrimary = remember(primary, accentIntensity) { HarmoniousPrismMath.boostVividChroma(primary, (1.28f * accentIntensity).coerceIn(0.6f, 1.85f)) }
    val vividSecondary = remember(secondary, accentIntensity) { HarmoniousPrismMath.boostVividChroma(secondary, (1.25f * accentIntensity).coerceIn(0.6f, 1.85f)) }
    val vividTertiary = remember(tertiary, accentIntensity) { HarmoniousPrismMath.boostVividChroma(tertiary, (1.22f * accentIntensity).coerceIn(0.6f, 1.85f)) }
    val orbColors = remember(vividPrimary, vividSecondary, vividTertiary) {
        arrayOf(vividPrimary, vividSecondary, vividTertiary)
    }

    var phaseRad by remember { mutableFloatStateOf(0f) }
    var frameNanosState by remember { mutableLongStateOf(0L) }
    val perfMode = LocalGlassPerformanceMode.current
    val ambientAnimate = isScreenOn && !isReducedMotion && !isBackdropFrozen && perfMode.animateBokeh

    LaunchedEffect(ambientAnimate, touchRev) {
        val now0 = System.nanoTime()
        frameNanosState = now0
        if (!ambientAnimate && (touchController == null || !touchController.hasActiveRipples(now0))) {
            return@LaunchedEffect
        }
        var lastNanos = 0L
        while (true) {
            val frameNanos = withFrameNanos { it }
            frameNanosState = System.nanoTime()
            if (lastNanos == 0L) {
                lastNanos = frameNanos
                continue
            }
            val dtSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNanos = frameNanos
            if (ambientAnimate) {
                phaseRad = (phaseRad + dtSec * 0.26f) % (Math.PI.toFloat() * 200f)
            }
            if (!ambientAnimate && (touchController == null || !touchController.hasActiveRipples(frameNanosState))) {
                break
            }
        }
    }

    val bokehDensity = LocalPrismBokehDensity.current.coerceIn(0.2f, 1.0f)
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f || !w.isFinite() || !h.isFinite()) return@Canvas
        val p = phaseRad
        val maxDim = maxOf(w, h)

        for (i in 0 until AMBIENT_ORB_COUNT) {
            val depth = i / 2
            val speedScale = 0.55f + depth * 0.35f
            val (bx, by) = HarmoniousPrismMath.computeBokehOrbit(i + 1, p * speedScale, w, h)
            val radius = maxDim * (0.30f + (i % 3) * 0.08f)
            val alpha = bokehDensity * when {
                isDark && depth == 0 -> 0.24f
                isDark && depth == 1 -> 0.18f
                isDark -> 0.12f
                depth == 0 -> 0.18f
                depth == 1 -> 0.13f
                else -> 0.09f
            }
            val coreColor = HarmoniousPrismMath.extendedLuminanceColor(
                base = orbColors[i % orbColors.size],
                headroomBoost = if (depth == 2) 1.38f else 1.22f,
                supportsHdr = supportsHdr,
            )
            val center = Offset(bx, by)
            drawCircle(
                brush = safeRadialGradient(
                    colors = listOf(coreColor.copy(alpha = alpha), coreColor.copy(alpha = 0f)),
                    center = center,
                    radius = maxOf(1f, radius),
                ),
                center = center,
                radius = maxOf(1f, radius),
            )
        }

        if (!isReducedMotion) {
            drawPrismRipples(
                drawScope = this,
                controller = touchController,
                nowNanos = frameNanosState,
                vividPrimary = vividPrimary,
                vividSecondary = vividSecondary,
                isDark = isDark,
                supportsHdr = supportsHdr,
                maxDim = maxDim,
                alphaMultiplier = 0.85f,
            )
        }
    }
}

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
    val displayOptics = LocalDisplayOptics.current
    val supportsHdr = displayOptics.supportsHdr && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
    val view = LocalView.current

    val globalTouchController = LocalPrismTouchController.current
    val localTouchController = remember { PrismTouchController() }
    val activeController = globalTouchController ?: localTouchController
    val touchRev = activeController.revision

    val accentIntensity = LocalAccentIntensity.current.coerceIn(0.55f, 1.45f)
    val vividPrimary = remember(primaryColor, accentIntensity) { HarmoniousPrismMath.boostVividChroma(primaryColor, (1.32f * accentIntensity).coerceIn(0.6f, 1.9f)) }
    val vividSecondary = remember(secondaryColor, accentIntensity) { HarmoniousPrismMath.boostVividChroma(secondaryColor, (1.28f * accentIntensity).coerceIn(0.6f, 1.9f)) }
    val vividTertiary = remember(tertiaryColor, accentIntensity) { HarmoniousPrismMath.boostVividChroma(tertiaryColor, (1.25f * accentIntensity).coerceIn(0.6f, 1.9f)) }
    val orbColors = remember(vividPrimary, vividSecondary, vividTertiary) {
        arrayOf(vividPrimary, vividSecondary, vividTertiary)
    }

    // 240Hz zero-alloc draw-phase clock paused when screen off, reduced motion, or fling-frozen
    var phaseRad by remember { mutableFloatStateOf(0f) }
    var frameNanosState by remember { mutableLongStateOf(0L) }
    val shouldAnimate = isPlaying && isScreenOn && !isReducedMotion && !isBackdropFrozen

    LaunchedEffect(shouldAnimate, touchRev) {
        val now0 = System.nanoTime()
        frameNanosState = now0
        if (!shouldAnimate && !activeController.hasActiveRipples(now0)) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            val frameNanos = withFrameNanos { it }
            frameNanosState = System.nanoTime()
            if (lastNanos == 0L) {
                lastNanos = frameNanos
                continue
            }
            val dtSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNanos = frameNanos
            if (shouldAnimate) {
                phaseRad = (phaseRad + dtSec * 0.42f) % (Math.PI.toFloat() * 200f)
            }
            if (!shouldAnimate && !activeController.hasActiveRipples(frameNanosState)) {
                break
            }
        }
    }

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

    // Non-consuming PointerEventPass.Initial fallback when no global touch controller is present
    val touchModifier = if (interactiveTouch && !isReducedMotion && globalTouchController == null) {
        Modifier.pointerInput(localTouchController, view) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull() ?: continue
                    val nowNanos = System.nanoTime()
                    if (change.pressed && !change.previousPressed) {
                        localTouchController.recordTouch(change.position.x, change.position.y, nowNanos, 1.0f)
                        if (localTouchController.shouldFireHaptic(nowNanos / 1_000_000L)) {
                            ExpressiveHaptics.prismPulse(view)
                        }
                    } else if (change.pressed && change.position != change.previousPosition) {
                        localTouchController.recordTouch(change.position.x, change.position.y, nowNanos, 0.55f)
                    }
                }
            }
        }
    } else {
        Modifier
    }

    val fullBokehDensity = LocalPrismBokehDensity.current.coerceIn(0.2f, 1.0f)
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
            val alpha = fullBokehDensity * when {
                isDark && depth == 0 -> 0.36f
                isDark && depth == 1 -> 0.26f
                isDark -> 0.19f
                depth == 0 -> 0.24f
                depth == 1 -> 0.17f
                else -> 0.12f
            }
            val rawOrbColor = orbColors[i % orbColors.size]
            val coreColor = HarmoniousPrismMath.extendedLuminanceColor(
                base = rawOrbColor,
                headroomBoost = if (depth == 2) 1.48f else 1.24f,
                supportsHdr = supportsHdr,
            )
            val center = Offset(bx, by)
            drawCircle(
                brush = safeRadialGradient(
                    colors = listOf(coreColor.copy(alpha = alpha), rawOrbColor.copy(alpha = 0f)),
                    center = center,
                    radius = maxOf(1f, radius),
                ),
                center = center,
                radius = maxOf(1f, radius),
            )
        }

        // Interactive expanding prismatic caustic rings + extended-luminance specular lens bloom
        if (interactiveTouch && !isReducedMotion) {
            drawPrismRipples(
                drawScope = this,
                controller = activeController,
                nowNanos = frameNanosState,
                vividPrimary = vividPrimary,
                vividSecondary = vividSecondary,
                isDark = isDark,
                supportsHdr = supportsHdr,
                maxDim = maxDim,
                alphaMultiplier = 1.0f,
            )
        }

        // 12-bit anti-banding AGSL triangular-PDF dither pass (API 33+)
        if (ditherShader != null && ditherBrush != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ditherShader.setFloatUniform("iResolution", w, h)
            drawRect(brush = ditherBrush)
        }
    }
}
