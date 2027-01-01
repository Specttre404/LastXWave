package com.specttre404.lastxwave.ui.player

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.specttre404.lastxwave.ui.common.ExpressiveHaptics
import com.specttre404.lastxwave.ui.theme.LocalReducedMotion
import com.specttre404.lastxwave.ui.theme.fusion.LocalPrismSurfacePalette
import com.specttre404.lastxwave.ui.theme.fusion.PrismMotionTokens
import com.specttre404.lastxwave.ui.theme.fusion.rememberIsScreenOn
import com.specttre404.lastxwave.ui.theme.fusion.toClampedSrgb
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * All 9 official OS Canary / Nightly / Dev player seekbar styles.
 */
enum class PrismSeekbarStyle(
    val id: String,
    val shortCode: String,
    val title: String,
    val description: String,
) {
    ANDROID_18_M3E(
        id = "android_18_m3e",
        shortCode = "A18_M3E",
        title = "Android 18 M3E Wavy",
        description = "Traveling sine wave while playing (flattens on pause) with tall pill thumb.",
    ),
    IOS_27_LIQUID_GLASS(
        id = "ios_27_liquid_glass",
        shortCode = "iOS27_Glass",
        title = "iOS 27 Liquid Glass",
        description = "Sleek translucent track expanding into a refractive frosted pill while scrubbing.",
    ),
    NOTHING_OS_5(
        id = "nothing_os_5",
        shortCode = "Nothing5_Dots",
        title = "Nothing OS 5 Dot Matrix",
        description = "Uniform circular dot track with hairline needle thumb and tnum readout.",
    ),
    ONE_UI_9_5(
        id = "one_ui_9_5",
        shortCode = "OneUI95_Pill",
        title = "One UI 9.5 Thick Capsule",
        description = "Ergonomic rounded capsule bar with buffered underlay and pill knob.",
    ),
    ORIGIN_OS_7(
        id = "origin_os_7",
        shortCode = "Origin7_Droplet",
        title = "OriginOS 7 Fluid Droplet",
        description = "Translucent track with elastic droplet thumb stretching along drag direction.",
    ),
    HYPER_OS_4_1(
        id = "hyper_os_4_1",
        shortCode = "Hyper41_Glow",
        title = "HyperOS 4.1 Soft Glow",
        description = "Soft-lit adaptive track with radial touch-glow aura following scrub position.",
    ),
    COLOR_OS_17(
        id = "color_os_17",
        shortCode = "Color17_Wave",
        title = "ColorOS 17 Living Flow",
        description = "Deterministic rhythmic vertical bar-waveform ribbon with elastic recoil.",
    ),
    MAGIC_OS_11(
        id = "magic_os_11",
        shortCode = "Magic11_Capsule",
        title = "MagicOS 11 Luminous Bar",
        description = "Double-bevel capsule track with specular top catchlight and glowing orb thumb.",
    ),
    HARMONY_OS_7(
        id = "harmony_os_7",
        shortCode = "Harmony7_3D",
        title = "HarmonyOS 7 Spatial 3D",
        description = "Recessed 3D groove with luminous fill and calibrated thumb micro-light halo.",
    );

    companion object {
        fun fromId(id: String?): PrismSeekbarStyle = when (id?.lowercase()) {
            "android_18_m3e", "wavy_fluid" -> ANDROID_18_M3E
            "ios_27_liquid_glass" -> IOS_27_LIQUID_GLASS
            "nothing_os_5", "segmented_dash" -> NOTHING_OS_5
            "one_ui_9_5" -> ONE_UI_9_5
            "origin_os_7" -> ORIGIN_OS_7
            "hyper_os_4_1" -> HYPER_OS_4_1
            "color_os_17", "nuvia_waveform", "studio_console" -> COLOR_OS_17
            "magic_os_11" -> MAGIC_OS_11
            "harmony_os_7" -> HARMONY_OS_7
            else -> ANDROID_18_M3E
        }

        fun fromName(name: String?): PrismSeekbarStyle =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: fromId(name)
    }
}

object PrismSeekbarMath {
    fun clampProgress(fraction: Float): Float =
        if (fraction.isFinite()) fraction.coerceIn(0f, 1f) else 0f

    fun progressFraction(positionMs: Long, durationMs: Long): Float {
        if (durationMs <= 0L) return 0f
        return clampProgress((positionMs.coerceIn(0L, durationMs)).toDouble().div(durationMs.toDouble()).toFloat())
    }

    /** 10% discrete haptic bucket (`0..10`). */
    fun hapticBucketForFraction(fraction: Float): Int =
        (clampProgress(fraction) * 10f).toInt().coerceIn(0, 10)

    fun shouldFireTenPercentDetent(prevBucket: Int, nextFraction: Float): Boolean =
        hapticBucketForFraction(nextFraction) != prevBucket
}

private val TabularSeekTimeStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontFeatureSettings = "tnum, zero",
    fontSize = 11.5.sp,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = 0.2.sp,
)

@Composable
fun PrismSeekbar(
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    style: PrismSeekbarStyle = PrismSeekbarStyle.ANDROID_18_M3E,
    bufferedFraction: Float = 0f,
    trackKey: String? = null,
    showTimeLabels: Boolean = true,
    activeColor: Color? = null,
    secondaryColor: Color? = null,
    loopA: Long? = null,
    loopB: Long? = null,
    automixProgress: Float? = null,
) {
    val palette = LocalPrismSurfacePalette.current
    val view = LocalView.current
    val density = LocalDensity.current
    val isReducedMotion = LocalReducedMotion.current
    val isScreenOn = rememberIsScreenOn()

    var isDragging by remember(trackKey) { mutableStateOf(false) }
    var dragFraction by remember(trackKey) { mutableFloatStateOf(0f) }
    var dragVelocityDir by remember(trackKey) { mutableFloatStateOf(0f) }
    var lastHapticBucket by remember(trackKey) { mutableIntStateOf(-1) }

    val safeDuration = durationMs.coerceAtLeast(0L)
    val liveFraction = PrismSeekbarMath.progressFraction(positionMs, safeDuration)
    val shownFraction = if (isDragging) PrismSeekbarMath.clampProgress(dragFraction) else liveFraction
    val shownMs = (shownFraction * safeDuration).toLong().coerceIn(0L, safeDuration)
    val remainingMs = (safeDuration - shownMs).coerceAtLeast(0L)
    val safeBuffered = PrismSeekbarMath.clampProgress(bufferedFraction)

    val primary = (activeColor ?: palette.accentFill).toClampedSrgb()
    val secondary = (secondaryColor ?: palette.accentInk).toClampedSrgb()
    val inactiveTrack = palette.ink.copy(alpha = if (palette.isDark) 0.20f else 0.16f).toClampedSrgb()
    val bufferedTrack = palette.ink.copy(alpha = if (palette.isDark) 0.34f else 0.28f).toClampedSrgb()
    val rimColor = if (palette.isDark) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.85f)
    val timerColor = palette.inkMuted

    // Pause wave animations immediately when playback is paused (0% idle GPU)
    val animateWave = isPlaying && isScreenOn && !isReducedMotion &&
        (style == PrismSeekbarStyle.ANDROID_18_M3E || style == PrismSeekbarStyle.COLOR_OS_17)
    val infiniteTransition = rememberInfiniteTransition(label = "prismSeekWave")
    val phaseState = if (animateWave) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (PI * 2.0).toFloat(),
            animationSpec = infiniteRepeatable(tween(1900, easing = LinearEasing), RepeatMode.Restart),
            label = "seekPhase",
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    val waveAmpPx by animateFloatAsState(
        targetValue = with(density) {
            when {
                style != PrismSeekbarStyle.ANDROID_18_M3E -> 0f
                isPlaying && !isReducedMotion && !isDragging -> 4.6.dp.toPx()
                isPlaying && !isReducedMotion && isDragging -> 2.2.dp.toPx()
                else -> 0f
            }
        },
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
        label = "seekWaveAmp",
    )
    val scrubExpand by animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = PrismMotionTokens.spatialExpressive(isReducedMotion),
        label = "seekScrubExpand",
    )
    val trackHeightDp by animateDpAsState(
        targetValue = if (isDragging && style == PrismSeekbarStyle.IOS_27_LIQUID_GLASS) 14.dp else 5.dp,
        animationSpec = PrismMotionTokens.spatialExpressive(isReducedMotion),
        label = "iosGlassTrackH",
    )
    val wavePath = remember { Path() }
    val wavePeriodPx = with(density) { 26.dp.toPx() }
    val recoilScaleX by animateFloatAsState(
        targetValue = if (isDragging && style == PrismSeekbarStyle.COLOR_OS_17) 1.015f else 1f,
        animationSpec = PrismMotionTokens.spatialExpressive(isReducedMotion),
        label = "colorOsRecoil",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .graphicsLayer { scaleX = recoilScaleX }
                    .pointerInput(trackKey, safeDuration) {
                        detectTapGestures { offset ->
                            if (safeDuration <= 0L || size.width <= 0) return@detectTapGestures
                            val frac = PrismSeekbarMath.clampProgress(offset.x / size.width.toFloat())
                            ExpressiveHaptics.detent(view)
                            onSeek((frac * safeDuration).toLong().coerceIn(0L, safeDuration))
                        }
                    }
                    .pointerInput(trackKey, safeDuration) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                if (safeDuration <= 0L || size.width <= 0) return@detectHorizontalDragGestures
                                isDragging = true
                                val frac = PrismSeekbarMath.clampProgress(offset.x / size.width.toFloat())
                                dragFraction = frac
                                lastHapticBucket = PrismSeekbarMath.hapticBucketForFraction(frac)
                                ExpressiveHaptics.tick(view)
                            },
                            onDragCancel = {
                                isDragging = false
                                dragVelocityDir = 0f
                            },
                            onDragEnd = {
                                val targetMs = (PrismSeekbarMath.clampProgress(dragFraction) * safeDuration).toLong().coerceIn(0L, safeDuration)
                                isDragging = false
                                dragVelocityDir = 0f
                                ExpressiveHaptics.detent(view)
                                onSeek(targetMs)
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                if (safeDuration <= 0L || size.width <= 0) return@detectHorizontalDragGestures
                                val nextFrac = PrismSeekbarMath.clampProgress(change.position.x / size.width.toFloat())
                                dragVelocityDir = (dragAmount / 18f).coerceIn(-1f, 1f)
                                if (PrismSeekbarMath.shouldFireTenPercentDetent(lastHapticBucket, nextFrac)) {
                                    lastHapticBucket = PrismSeekbarMath.hapticBucketForFraction(nextFrac)
                                    ExpressiveHaptics.tick(view)
                                }
                                dragFraction = nextFrac
                            },
                        )
                    },
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = size.width
                    val h = size.height
                    if (w <= 1f || h <= 1f) return@Canvas
                    val cy = h * 0.5f
                    val thumbX = (shownFraction * w).coerceIn(0f, w)
                    val bufX = (safeBuffered * w).coerceIn(thumbX, w)

                    // Automix deck crossfade mode override
                    if (automixProgress != null) {
                        val puckX = PrismSeekbarMath.clampProgress(automixProgress) * w
                        drawLine(
                            brush = Brush.horizontalGradient(listOf(secondary, primary)),
                            start = Offset(0f, cy),
                            end = Offset(w, cy),
                            strokeWidth = 6.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                        drawCircle(color = palette.ink, radius = 8.dp.toPx(), center = Offset(puckX, cy))
                        return@Canvas
                    }

                    when (style) {
                        PrismSeekbarStyle.ANDROID_18_M3E -> {
                            val strokeW = 3.8.dp.toPx()
                            drawLine(
                                color = inactiveTrack,
                                start = Offset(thumbX, cy),
                                end = Offset(w, cy),
                                strokeWidth = strokeW,
                                cap = StrokeCap.Round,
                            )
                            if (safeBuffered > shownFraction) {
                                drawLine(
                                    color = bufferedTrack,
                                    start = Offset(thumbX, cy),
                                    end = Offset(bufX, cy),
                                    strokeWidth = strokeW,
                                    cap = StrokeCap.Round,
                                )
                            }
                            if (thumbX > 0f) {
                                wavePath.reset()
                                wavePath.moveTo(0f, cy)
                                val phase = phaseState.value
                                val step = 2.dp.toPx()
                                var x = 0f
                                while (x <= thumbX) {
                                    val edgeTaper = ((thumbX - x) / 14.dp.toPx()).coerceIn(0f, 1f)
                                    val y = cy + sin((x / wavePeriodPx) * 2.0 * PI + phase).toFloat() * waveAmpPx * edgeTaper
                                    wavePath.lineTo(x, y)
                                    x += step
                                }
                                wavePath.lineTo(thumbX, cy)
                                drawPath(
                                    path = wavePath,
                                    color = primary,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round),
                                )
                            }
                            // Tall vertical rounded pill thumb
                            val pillW = (4.5f + scrubExpand * 2.5f).dp.toPx()
                            val pillH = (18f + scrubExpand * 6f).dp.toPx()
                            drawRoundRect(
                                color = primary,
                                topLeft = Offset(thumbX - pillW * 0.5f, cy - pillH * 0.5f),
                                size = Size(pillW, pillH),
                                cornerRadius = CornerRadius(pillW * 0.5f, pillW * 0.5f),
                            )
                        }

                        PrismSeekbarStyle.IOS_27_LIQUID_GLASS -> {
                            val barH = trackHeightDp.toPx()
                            val r = CornerRadius(barH * 0.5f, barH * 0.5f)
                            drawRoundRect(
                                color = inactiveTrack,
                                topLeft = Offset(0f, cy - barH * 0.5f),
                                size = Size(w, barH),
                                cornerRadius = r,
                            )
                            if (thumbX > 1f) {
                                drawRoundRect(
                                    brush = Brush.horizontalGradient(listOf(primary.copy(alpha = 0.90f), secondary)),
                                    topLeft = Offset(0f, cy - barH * 0.5f),
                                    size = Size(thumbX, barH),
                                    cornerRadius = r,
                                )
                            }
                            // Specular top glass highlight while scrubbing
                            drawLine(
                                color = rimColor.copy(alpha = 0.35f + 0.45f * scrubExpand),
                                start = Offset(barH * 0.5f, cy - barH * 0.5f + 1.dp.toPx()),
                                end = Offset((w - barH * 0.5f).coerceAtLeast(barH), cy - barH * 0.5f + 1.dp.toPx()),
                                strokeWidth = 1.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                            val knobR = (6f + scrubExpand * 4.5f).dp.toPx()
                            drawCircle(color = Color.White, radius = knobR, center = Offset(thumbX, cy))
                            drawCircle(color = primary, radius = knobR, center = Offset(thumbX, cy), style = Stroke(1.5.dp.toPx()))
                        }

                        PrismSeekbarStyle.NOTHING_OS_5 -> {
                            val dotCount = 34
                            val spacing = w / (dotCount - 1).coerceAtLeast(1)
                            val dotR = 2.0.dp.toPx()
                            for (i in 0 until dotCount) {
                                val dx = i * spacing
                                val lit = dx <= thumbX
                                drawCircle(
                                    color = if (lit) palette.ink else inactiveTrack,
                                    radius = if (lit) dotR * 1.15f else dotR * 0.85f,
                                    center = Offset(dx, cy),
                                )
                            }
                            // Sharp vertical hairline needle
                            val needleH = (18f + scrubExpand * 8f).dp.toPx()
                            drawLine(
                                color = if (palette.monochrome) palette.ink else primary,
                                start = Offset(thumbX, cy - needleH * 0.5f),
                                end = Offset(thumbX, cy + needleH * 0.5f),
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }

                        PrismSeekbarStyle.ONE_UI_9_5 -> {
                            val barH = (10f + scrubExpand * 4f).dp.toPx()
                            val r = CornerRadius(barH * 0.5f, barH * 0.5f)
                            drawRoundRect(
                                color = inactiveTrack,
                                topLeft = Offset(0f, cy - barH * 0.5f),
                                size = Size(w, barH),
                                cornerRadius = r,
                            )
                            if (bufX > 0f && safeBuffered > shownFraction) {
                                drawRoundRect(
                                    color = bufferedTrack,
                                    topLeft = Offset(0f, cy - barH * 0.5f),
                                    size = Size(bufX, barH),
                                    cornerRadius = r,
                                )
                            }
                            if (thumbX > 0f) {
                                drawRoundRect(
                                    color = primary,
                                    topLeft = Offset(0f, cy - barH * 0.5f),
                                    size = Size(thumbX, barH),
                                    cornerRadius = r,
                                )
                            }
                            val knobW = (10f + scrubExpand * 4f).dp.toPx()
                            val knobH = (18f + scrubExpand * 4f).dp.toPx()
                            drawRoundRect(
                                color = palette.onAccent,
                                topLeft = Offset(thumbX - knobW * 0.5f, cy - knobH * 0.5f),
                                size = Size(knobW, knobH),
                                cornerRadius = CornerRadius(knobW * 0.5f, knobW * 0.5f),
                            )
                            drawRoundRect(
                                color = primary,
                                topLeft = Offset(thumbX - knobW * 0.5f, cy - knobH * 0.5f),
                                size = Size(knobW, knobH),
                                cornerRadius = CornerRadius(knobW * 0.5f, knobW * 0.5f),
                                style = Stroke(2.dp.toPx()),
                            )
                        }

                        PrismSeekbarStyle.ORIGIN_OS_7 -> {
                            val barH = 4.dp.toPx()
                            drawRoundRect(
                                color = inactiveTrack,
                                topLeft = Offset(0f, cy - barH * 0.5f),
                                size = Size(w, barH),
                                cornerRadius = CornerRadius(barH * 0.5f, barH * 0.5f),
                            )
                            if (thumbX > 0f) {
                                drawRoundRect(
                                    brush = Brush.horizontalGradient(listOf(primary, secondary)),
                                    topLeft = Offset(0f, cy - barH * 0.5f),
                                    size = Size(thumbX, barH),
                                    cornerRadius = CornerRadius(barH * 0.5f, barH * 0.5f),
                                )
                            }
                            // Elastic droplet stretches along drag direction
                            val stretch = abs(dragVelocityDir) * 6.dp.toPx() * scrubExpand
                            val dropW = (13f + scrubExpand * 4f).dp.toPx() + stretch
                            val dropH = (13f + scrubExpand * 2f).dp.toPx() - stretch * 0.25f
                            val dropLeft = thumbX - dropW * 0.5f + dragVelocityDir * 2.dp.toPx()
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(primary.copy(alpha = 0.35f + 0.25f * scrubExpand), Color.Transparent),
                                    center = Offset(thumbX, cy),
                                    radius = 20.dp.toPx(),
                                ),
                                radius = 20.dp.toPx(),
                                center = Offset(thumbX, cy),
                            )
                            drawRoundRect(
                                color = primary,
                                topLeft = Offset(dropLeft, cy - dropH * 0.5f),
                                size = Size(dropW, dropH),
                                cornerRadius = CornerRadius(dropH * 0.5f, dropH * 0.5f),
                            )
                        }

                        PrismSeekbarStyle.HYPER_OS_4_1 -> {
                            val barH = 5.dp.toPx()
                            drawRoundRect(
                                color = inactiveTrack,
                                topLeft = Offset(0f, cy - barH * 0.5f),
                                size = Size(w, barH),
                                cornerRadius = CornerRadius(barH * 0.5f, barH * 0.5f),
                            )
                            if (thumbX > 0f) {
                                drawRoundRect(
                                    brush = Brush.horizontalGradient(listOf(primary.copy(alpha = 0.85f), secondary)),
                                    topLeft = Offset(0f, cy - barH * 0.5f),
                                    size = Size(thumbX, barH),
                                    cornerRadius = CornerRadius(barH * 0.5f, barH * 0.5f),
                                )
                            }
                            // Event-driven radial touch-glow aura (zero burn when idle)
                            val auraR = (16f + scrubExpand * 18f).dp.toPx()
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        primary.copy(alpha = 0.22f + 0.42f * scrubExpand),
                                        secondary.copy(alpha = 0.12f * scrubExpand),
                                        Color.Transparent,
                                    ),
                                    center = Offset(thumbX, cy),
                                    radius = auraR,
                                ),
                                radius = auraR,
                                center = Offset(thumbX, cy),
                            )
                            drawCircle(
                                color = Color.White,
                                radius = (5.5f + scrubExpand * 2.5f).dp.toPx(),
                                center = Offset(thumbX, cy),
                            )
                        }

                        PrismSeekbarStyle.COLOR_OS_17 -> {
                            val barCount = 52
                            val gap = 2.dp.toPx()
                            val barW = ((w - gap * (barCount - 1)) / barCount).coerceAtLeast(1.5f)
                            val maxH = 26.dp.toPx()
                            val seedHash = (trackKey?.hashCode() ?: 404)
                            val phase = phaseState.value
                            for (i in 0 until barCount) {
                                val x = i * (barW + gap)
                                val played = (x + barW * 0.5f) <= thumbX
                                val det = abs(sin((seedHash + i * 19) * 0.37)).toFloat()
                                val env = 0.28f + 0.72f * (0.45f * det + 0.55f * abs(sin(i * 0.21f)))
                                val breath = if (animateWave && played) 0.90f + 0.10f * sin(phase + i * 0.35f) else 1f
                                val bh = (env * maxH * breath).coerceAtLeast(4.dp.toPx())
                                drawRoundRect(
                                    color = if (played) primary else inactiveTrack,
                                    topLeft = Offset(x, cy - bh * 0.5f),
                                    size = Size(barW, bh),
                                    cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f),
                                )
                            }
                            drawLine(
                                color = secondary,
                                start = Offset(thumbX, cy - maxH * 0.5f - 2.dp.toPx()),
                                end = Offset(thumbX, cy + maxH * 0.5f + 2.dp.toPx()),
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }

                        PrismSeekbarStyle.MAGIC_OS_11 -> {
                            val barH = 9.dp.toPx()
                            val r = CornerRadius(barH * 0.5f, barH * 0.5f)
                            // Double-bevel translucent capsule bar
                            drawRoundRect(
                                color = inactiveTrack,
                                topLeft = Offset(0f, cy - barH * 0.5f),
                                size = Size(w, barH),
                                cornerRadius = r,
                            )
                            drawRoundRect(
                                color = rimColor.copy(alpha = 0.22f),
                                topLeft = Offset(0f, cy - barH * 0.5f),
                                size = Size(w, barH),
                                cornerRadius = r,
                                style = Stroke(1.dp.toPx()),
                            )
                            if (thumbX > 0f) {
                                drawRoundRect(
                                    brush = Brush.horizontalGradient(listOf(primary, secondary)),
                                    topLeft = Offset(0f, cy - barH * 0.5f),
                                    size = Size(thumbX, barH),
                                    cornerRadius = r,
                                )
                            }
                            drawLine(
                                color = rimColor.copy(alpha = 0.55f),
                                start = Offset(barH * 0.5f, cy - barH * 0.5f + 1.5.dp.toPx()),
                                end = Offset((thumbX - barH * 0.3f).coerceAtLeast(barH * 0.5f), cy - barH * 0.5f + 1.5.dp.toPx()),
                                strokeWidth = 1.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                            val orbR = (6.5f + scrubExpand * 2.5f).dp.toPx()
                            drawCircle(color = primary.copy(alpha = 0.35f), radius = orbR + 4.dp.toPx(), center = Offset(thumbX, cy))
                            drawCircle(color = Color.White, radius = orbR, center = Offset(thumbX, cy))
                        }

                        PrismSeekbarStyle.HARMONY_OS_7 -> {
                            val barH = 7.dp.toPx()
                            val r = CornerRadius(barH * 0.5f, barH * 0.5f)
                            // Recessed 3D groove
                            drawRoundRect(
                                color = Color.Black.copy(alpha = if (palette.isDark) 0.52f else 0.14f),
                                topLeft = Offset(0f, cy - barH * 0.5f + 1.dp.toPx()),
                                size = Size(w, barH),
                                cornerRadius = r,
                            )
                            drawRoundRect(
                                color = inactiveTrack,
                                topLeft = Offset(0f, cy - barH * 0.5f),
                                size = Size(w, barH),
                                cornerRadius = r,
                            )
                            if (thumbX > 0f) {
                                drawRoundRect(
                                    brush = Brush.horizontalGradient(listOf(primary, secondary)),
                                    topLeft = Offset(0f, cy - barH * 0.5f),
                                    size = Size(thumbX, barH),
                                    cornerRadius = r,
                                )
                            }
                            drawRoundRect(
                                color = rimColor.copy(alpha = if (palette.isDark) 0.24f else 0.55f),
                                topLeft = Offset(0f, cy - barH * 0.5f),
                                size = Size(w, barH),
                                cornerRadius = r,
                                style = Stroke(0.8.dp.toPx()),
                            )
                            val knobR = (7f + scrubExpand * 2.5f).dp.toPx()
                            drawCircle(color = palette.ink, radius = knobR, center = Offset(thumbX, cy))
                            drawCircle(color = primary, radius = knobR, center = Offset(thumbX, cy), style = Stroke(1.8.dp.toPx()))
                        }
                    }

                    // A-B Loop markers
                    if (safeDuration > 0L) {
                        loopA?.let { aMs ->
                            val ax = PrismSeekbarMath.progressFraction(aMs, safeDuration) * w
                            drawLine(primary, Offset(ax, cy - 12.dp.toPx()), Offset(ax, cy + 12.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
                        }
                        loopB?.let { bMs ->
                            val bx = PrismSeekbarMath.progressFraction(bMs, safeDuration) * w
                            drawLine(Color(0xFFFF2E93), Offset(bx, cy - 12.dp.toPx()), Offset(bx, cy + 12.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
                        }
                    }

                    // HarmonyOS 7 thumb micro-light during active scrub (ALL 9 styles)
                    if (isDragging) {
                        val haloR = 22.dp.toPx()
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(primary.copy(alpha = 0.50f), primary.copy(alpha = 0f)),
                                center = Offset(thumbX, cy),
                                radius = haloR,
                            ),
                            radius = haloR,
                            center = Offset(thumbX, cy),
                        )
                    }
                }
            }

            if (showTimeLabels) {
                Spacer(Modifier.height(2.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(formatSeekTime(shownMs), style = TabularSeekTimeStyle, color = timerColor)
                    Text(
                        if (isDragging || style == PrismSeekbarStyle.NOTHING_OS_5) {
                            "${(shownFraction * 100f).toInt()}% • -${formatSeekTime(remainingMs)}"
                        } else {
                            "-${formatSeekTime(remainingMs)}"
                        },
                        style = TabularSeekTimeStyle,
                        color = if (isDragging) palette.accentInk else timerColor,
                    )
                }
            }
        }
    }
}

private fun formatSeekTime(ms: Long): String {
    val total = (ms.coerceAtLeast(0L) / 1000L)
    return "%d:%02d".format(total / 60L, total % 60L)
}
