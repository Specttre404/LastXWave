package com.specttre404.lastxwave.ui.theme.fusion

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
import com.specttre404.lastxwave.ui.common.ExpressiveHaptics
import com.specttre404.lastxwave.ui.theme.LocalDisplayOptics
import com.specttre404.lastxwave.ui.theme.LocalIsDarkTheme
import com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled
import com.specttre404.lastxwave.ui.theme.LocalReducedMotion
import org.intellij.lang.annotations.Language
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Zero-allocation ring buffer storing active non-consuming touch ripples for the
 * global 120/240Hz Harmonious Prism caustic renderer.
 * Caps simultaneous ripples at [MAX_ACTIVE_RIPPLES] and throttles drag trails so
 * scrolling or swiping never floods the ring buffer.
 */
class PrismTouchController {
    val capacity: Int = MAX_ACTIVE_RIPPLES

    private val xs = FloatArray(MAX_ACTIVE_RIPPLES)
    private val ys = FloatArray(MAX_ACTIVE_RIPPLES)
    private val startNanos = LongArray(MAX_ACTIVE_RIPPLES)
    private val intensities = FloatArray(MAX_ACTIVE_RIPPLES)
    private var writeIndex = 0
    private var lastDownHapticMs = 0L
    private var hasLastTouch = false
    private var lastRecordedX = 0f
    private var lastRecordedY = 0f
    private var lastRecordedNanos = 0L

    var revision by mutableIntStateOf(0)
        private set

    fun recordTouch(
        x: Float,
        y: Float,
        nowNanos: Long = System.nanoTime(),
        intensity: Float = 1.0f,
        isDrag: Boolean = false,
    ): Boolean {
        if (!x.isFinite() || !y.isFinite()) return false
        if (isDrag && hasLastTouch) {
            val dtNanos = nowNanos - lastRecordedNanos
            val dx = x - lastRecordedX
            val dy = y - lastRecordedY
            val distSq = dx * dx + dy * dy
            if (dtNanos < DRAG_MIN_INTERVAL_NANOS || distSq < DRAG_MIN_DISTANCE_PX * DRAG_MIN_DISTANCE_PX) {
                return false
            }
        }
        val idx = writeIndex
        xs[idx] = x
        ys[idx] = y
        startNanos[idx] = nowNanos
        intensities[idx] = intensity.coerceIn(0.2f, 1.4f)
        writeIndex = (idx + 1) % MAX_ACTIVE_RIPPLES
        hasLastTouch = true
        lastRecordedX = x
        lastRecordedY = y
        lastRecordedNanos = nowNanos
        revision++
        return true
    }

    fun clear() {
        var cleared = false
        for (i in 0 until MAX_ACTIVE_RIPPLES) {
            if (startNanos[i] != 0L) {
                startNanos[i] = 0L
                cleared = true
            }
        }
        hasLastTouch = false
        if (cleared) revision++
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
        for (i in 0 until MAX_ACTIVE_RIPPLES) {
            val start = startNanos[i]
            if (start != 0L) {
                val elapsed = nowNanos - start
                if (elapsed in 0L until RIPPLE_DURATION_NANOS) {
                    return true
                }
            }
        }
        return false
    }

    companion object {
        const val MAX_ACTIVE_RIPPLES = 3
        const val MAX_RIPPLES = MAX_ACTIVE_RIPPLES
        const val RIPPLE_DURATION_NANOS = 520_000_000L
        const val DRAG_MIN_INTERVAL_NANOS = 110_000_000L
        const val DRAG_MIN_DISTANCE_PX = 72f
    }
}

val LocalPrismTouchController = staticCompositionLocalOf<PrismTouchController?> { null }
val LocalPrismReflectionsEnabled = compositionLocalOf { true }
val LocalTouchCausticRipplesEnabled = compositionLocalOf { true }
val LocalFullPlayerExpanded = compositionLocalOf { false }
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

private val RIPPLE_STROKE_OUTER = Stroke(width = 3.2f)
private val RIPPLE_STROKE_MID = Stroke(width = 2.0f)
private val RIPPLE_STROKE_FINE = Stroke(width = 1.3f)

/**
 * 100% zero-allocation ripple pass: uses pre-clamped Srgb tints, concentric
 * soft-alpha drawCircle fills, and cached Stroke instances (zero shaders/lists per frame).
 */
private fun drawPrismRipples(
    drawScope: androidx.compose.ui.graphics.drawscope.DrawScope,
    controller: PrismTouchController?,
    nowNanos: Long,
    primarySrgb: Color,
    secondarySrgb: Color,
    whiteSrgb: Color,
    isDark: Boolean,
    maxDim: Float,
    alphaMultiplier: Float,
) {
    if (controller == null) return
    val baseFillPeak = if (isDark) 0.11f else 0.14f

    for (i in 0 until controller.capacity) {
        val start = controller.rippleStartNanos(i)
        if (start == 0L) continue
        val elapsed = nowNanos - start
        if (elapsed < 0L || elapsed >= PrismTouchController.RIPPLE_DURATION_NANOS) continue
        val t = (elapsed.toFloat() / PrismTouchController.RIPPLE_DURATION_NANOS.toFloat()).coerceIn(0f, 1f)
        val inv = 1f - t
        val easeOut = 1f - inv * inv * inv
        val fade = inv * inv * controller.rippleIntensity(i) * alphaMultiplier
        if (fade <= 0.004f) continue
        val origin = Offset(controller.rippleX(i), controller.rippleY(i))

        val outerFillRadius = maxOf(1f, maxDim * 0.22f * (0.36f + easeOut * 0.64f))
        val innerFillRadius = outerFillRadius * 0.54f
        drawScope.drawCircle(
            color = primarySrgb.copy(alpha = baseFillPeak * 0.72f * fade),
            radius = outerFillRadius,
            center = origin,
        )
        drawScope.drawCircle(
            color = whiteSrgb.copy(alpha = baseFillPeak * fade),
            radius = innerFillRadius,
            center = origin,
        )

        val ringRadiusOuter = maxOf(1f, maxDim * 0.34f * easeOut)
        val ringRadiusMid = maxOf(1f, maxDim * 0.24f * easeOut)
        val ringRadiusFine = maxOf(1f, maxDim * 0.14f * easeOut)
        drawScope.drawCircle(
            color = primarySrgb.copy(alpha = 0.38f * fade),
            radius = ringRadiusOuter,
            center = origin,
            style = if (t < 0.45f) RIPPLE_STROKE_OUTER else RIPPLE_STROKE_MID,
        )
        drawScope.drawCircle(
            color = secondarySrgb.copy(alpha = 0.30f * fade),
            radius = ringRadiusMid,
            center = origin,
            style = RIPPLE_STROKE_MID,
        )
        drawScope.drawCircle(
            color = whiteSrgb.copy(alpha = 0.24f * fade),
            radius = ringRadiusFine,
            center = origin,
            style = RIPPLE_STROKE_FINE,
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
    drawRipples: Boolean = true,
) {
    val isPitchBlack = LocalPitchBlackOled.current
    if (isPitchBlack) return

    val isDark = LocalIsDarkTheme.current
    val isReducedMotion = LocalReducedMotion.current
    val isBackdropFrozen = LocalBackdropFrozen.current
    val isFullPlayerExpanded = LocalFullPlayerExpanded.current
    val ripplesEnabled = LocalTouchCausticRipplesEnabled.current
    val perfMode = LocalGlassPerformanceMode.current
    val isScreenOn = rememberIsScreenOn()
    val displayOptics = LocalDisplayOptics.current
    val supportsHdr = displayOptics.supportsHdr && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
    val touchController = LocalPrismTouchController.current
    val effectiveDrawRipples = drawRipples &&
        ripplesEnabled &&
        !isFullPlayerExpanded &&
        !isReducedMotion &&
        perfMode != GlassPerformanceMode.BATTERY_SAVER
    val touchRev = if (effectiveDrawRipples) (touchController?.revision ?: 0) else 0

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
    val primaryRippleSrgb = remember(vividPrimary) { vividPrimary.toClampedSrgb() }
    val secondaryRippleSrgb = remember(vividSecondary) { vividSecondary.toClampedSrgb() }
    val whiteRippleSrgb = remember { Color.White.toClampedSrgb() }

    var phaseRad by remember { mutableFloatStateOf(0f) }
    var frameNanosState by remember { mutableLongStateOf(0L) }
    val ambientAnimate = isScreenOn && !isReducedMotion && !isBackdropFrozen && !isFullPlayerExpanded && perfMode.animateBokeh

    LaunchedEffect(ambientAnimate, effectiveDrawRipples, touchRev) {
        val now0 = System.nanoTime()
        frameNanosState = now0
        val ripplesRunning0 = effectiveDrawRipples && touchController != null && touchController.hasActiveRipples(now0)
        if (!ambientAnimate && !ripplesRunning0) {
            return@LaunchedEffect
        }
        var lastNanos = 0L
        while (true) {
            val frameNanos = withFrameNanos { it }
            val monoNow = System.nanoTime()
            frameNanosState = monoNow
            if (lastNanos == 0L) {
                lastNanos = frameNanos
                continue
            }
            val dtSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNanos = frameNanos
            if (ambientAnimate) {
                phaseRad = (phaseRad + dtSec * 0.26f) % (Math.PI.toFloat() * 200f)
            }
            if (!ambientAnimate && (!effectiveDrawRipples || touchController == null || !touchController.hasActiveRipples(monoNow))) {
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

        if (effectiveDrawRipples) {
            drawPrismRipples(
                drawScope = this,
                controller = touchController,
                nowNanos = frameNanosState,
                primarySrgb = primaryRippleSrgb,
                secondarySrgb = secondaryRippleSrgb,
                whiteSrgb = whiteRippleSrgb,
                isDark = isDark,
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
    val ripplesEnabled = LocalTouchCausticRipplesEnabled.current
    val perfMode = LocalGlassPerformanceMode.current
    val isScreenOn = rememberIsScreenOn()
    val displayOptics = LocalDisplayOptics.current
    val supportsHdr = displayOptics.supportsHdr && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
    val view = LocalView.current

    val globalTouchController = LocalPrismTouchController.current
    val localTouchController = remember { PrismTouchController() }
    val activeController = globalTouchController ?: localTouchController
    val effectiveDrawRipples = interactiveTouch &&
        ripplesEnabled &&
        !isReducedMotion &&
        perfMode != GlassPerformanceMode.BATTERY_SAVER
    val touchRev = if (effectiveDrawRipples) activeController.revision else 0

    val accentIntensity = LocalAccentIntensity.current.coerceIn(0.55f, 1.45f)
    val vividPrimary = remember(primaryColor, accentIntensity) { HarmoniousPrismMath.boostVividChroma(primaryColor, (1.32f * accentIntensity).coerceIn(0.6f, 1.9f)) }
    val vividSecondary = remember(secondaryColor, accentIntensity) { HarmoniousPrismMath.boostVividChroma(secondaryColor, (1.28f * accentIntensity).coerceIn(0.6f, 1.9f)) }
    val vividTertiary = remember(tertiaryColor, accentIntensity) { HarmoniousPrismMath.boostVividChroma(tertiaryColor, (1.25f * accentIntensity).coerceIn(0.6f, 1.9f)) }
    val orbColors = remember(vividPrimary, vividSecondary, vividTertiary) {
        arrayOf(vividPrimary, vividSecondary, vividTertiary)
    }
    val primaryRippleSrgb = remember(vividPrimary) { vividPrimary.toClampedSrgb() }
    val secondaryRippleSrgb = remember(vividSecondary) { vividSecondary.toClampedSrgb() }
    val whiteRippleSrgb = remember { Color.White.toClampedSrgb() }

    // 120/240Hz draw-phase clock paused immediately when idle, screen off, reduced motion, or fling-frozen
    var phaseRad by remember { mutableFloatStateOf(0f) }
    var frameNanosState by remember { mutableLongStateOf(0L) }
    val shouldAnimate = isPlaying && isScreenOn && !isReducedMotion && !isBackdropFrozen && perfMode.animateBokeh

    LaunchedEffect(shouldAnimate, effectiveDrawRipples, touchRev) {
        val now0 = System.nanoTime()
        frameNanosState = now0
        val ripplesRunning0 = effectiveDrawRipples && activeController.hasActiveRipples(now0)
        if (!shouldAnimate && !ripplesRunning0) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            val frameNanos = withFrameNanos { it }
            val monoNow = System.nanoTime()
            frameNanosState = monoNow
            if (lastNanos == 0L) {
                lastNanos = frameNanos
                continue
            }
            val dtSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNanos = frameNanos
            if (shouldAnimate) {
                phaseRad = (phaseRad + dtSec * 0.42f) % (Math.PI.toFloat() * 200f)
            }
            if (!shouldAnimate && (!effectiveDrawRipples || !activeController.hasActiveRipples(monoNow))) {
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
    val touchModifier = if (effectiveDrawRipples && globalTouchController == null) {
        Modifier.pointerInput(localTouchController, view, isBackdropFrozen) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (isBackdropFrozen) continue
                    val change = event.changes.firstOrNull() ?: continue
                    val nowNanos = System.nanoTime()
                    if (change.pressed && !change.previousPressed) {
                        localTouchController.recordTouch(change.position.x, change.position.y, nowNanos, 1.0f, isDrag = false)
                        if (localTouchController.shouldFireHaptic(nowNanos / 1_000_000L)) {
                            ExpressiveHaptics.prismPulse(view)
                        }
                    } else if (change.pressed && change.position != change.previousPosition) {
                        localTouchController.recordTouch(change.position.x, change.position.y, nowNanos, 0.55f, isDrag = true)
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

        // Zero-alloc expanding concentric caustic rings (strict Srgb, cached strokes)
        if (effectiveDrawRipples) {
            drawPrismRipples(
                drawScope = this,
                controller = activeController,
                nowNanos = frameNanosState,
                primarySrgb = primaryRippleSrgb,
                secondarySrgb = secondaryRippleSrgb,
                whiteSrgb = whiteRippleSrgb,
                isDark = isDark,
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
