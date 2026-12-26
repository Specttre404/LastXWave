package com.lastwave.app.ui.player

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import kotlin.math.TAU
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.lastwave.app.data.local.SeekbarStyle
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun WavySeekBar(
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    isTranslucent: Boolean = false,
    trackKey: String? = null,
    showTimeLabels: Boolean = true,
    seekbarStyle: SeekbarStyle = SeekbarStyle.WAVY_FLUID,
    ambientColor: Color? = null,
    activeColor: Color? = null,
    secondaryAccentColor: Color? = null,
    liquidGlass: Boolean = false,
    loopA: Long? = null,
    loopB: Long? = null,
    automixProgress: Float? = null,
) {
    val view = androidx.compose.ui.platform.LocalView.current
    val interactionSource = remember(trackKey) { MutableInteractionSource() }
    val dragging by interactionSource.collectIsDraggedAsState()
    var dragPositionMs by remember(trackKey) { mutableFloatStateOf(0f) }

    LaunchedEffect(dragging) {
        if (dragging) {
            com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
        }
    }

    val boundedDurationMs = durationMs.coerceAtLeast(0L)
    val boundedPositionMs = if (boundedDurationMs > 0L) {
        positionMs.coerceIn(0L, boundedDurationMs)
    } else {
        0L
    }
    val shownMs = if (dragging) {
        dragPositionMs.toLong().coerceIn(0L, boundedDurationMs)
    } else {
        boundedPositionMs
    }
    val shownFraction = if (boundedDurationMs > 0L) {
        (shownMs.toDouble() / boundedDurationMs.toDouble()).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }

    val srgbSpace = androidx.compose.ui.graphics.colorspace.ColorSpaces.Srgb
    val rawPrimary = (activeColor ?: ambientColor ?: MaterialTheme.colorScheme.primary).convert(srgbSpace)
    val rawSecondary = (secondaryAccentColor ?: MaterialTheme.colorScheme.secondary).convert(srgbSpace)

    val primaryColor = rawPrimary
    val secondaryColor = rawSecondary
    val inactiveColor = Color.White.copy(alpha = 0.22f)
    val textColor = Color(0xFFCBD5E1)

    val density = LocalDensity.current
    val isReducedMotion = com.lastwave.app.ui.theme.LocalReducedMotion.current
    val isScreenOn = com.lastwave.app.ui.theme.fusion.rememberIsScreenOn()
    val animateWave = isPlaying && !isReducedMotion && isScreenOn

    val infiniteTransition = rememberInfiniteTransition(label = "WaveAnimation")
    val phaseState = if (animateWave) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = TAU.toFloat(),
            animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing), repeatMode = RepeatMode.Restart),
            label = "Phase",
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }
    val activeWaveAmpPx = if (!isReducedMotion) {
        with(density) { if (animateWave && !dragging) 7.dp.toPx() else if (animateWave) 3.5.dp.toPx() else 0f }
    } else 0f
    val waveAmpPx by animateFloatAsState(
        targetValue = activeWaveAmpPx,
        animationSpec = spring(stiffness = 300f, dampingRatio = 0.7f),
        label = "waveAmplitude",
    )
    val thumbRadiusScale by animateFloatAsState(
        targetValue = if (dragging && !isReducedMotion) 1.4f else 1.0f,
        animationSpec = com.lastwave.app.ui.theme.fusion.ExpressiveGlassMotion.ScrubThumbSpring,
        label = "thumbScrubScale",
    )
    val wavePeriodPx = with(density) { 28.dp.toPx() }

    Column(modifier = modifier.fillMaxWidth()) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            val wavePath = remember { Path() }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val width = size.width
                    val height = size.height
                    val centerY = height / 2f
                    val thumbX = (shownFraction * width).coerceIn(0f, width)

                    if (automixProgress != null) {
                        val crossfadePuckX = (automixProgress.coerceIn(0f, 1f) * width)
                        val deckBrush = Brush.horizontalGradient(
                            colors = listOf(secondaryColor, primaryColor),
                            startX = 0f,
                            endX = width,
                        )
                        drawLine(
                            brush = deckBrush,
                            start = Offset(0f, centerY),
                            end = Offset(width, centerY),
                            strokeWidth = 6.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 9.dp.toPx(),
                            center = Offset(crossfadePuckX, centerY),
                        )
                        return@Canvas
                    }

                    if (boundedDurationMs > 0L) {
                        loopA?.let { aMs ->
                            val aX = (aMs.toFloat() / boundedDurationMs * width).coerceIn(0f, width)
                            drawLine(
                                color = primaryColor,
                                start = Offset(aX, centerY - 14.dp.toPx()),
                                end = Offset(aX, centerY + 14.dp.toPx()),
                                strokeWidth = 2.5.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                        loopB?.let { bMs ->
                            val bX = (bMs.toFloat() / boundedDurationMs * width).coerceIn(0f, width)
                            drawLine(
                                color = Color(0xFFFF2E93),
                                start = Offset(bX, centerY - 14.dp.toPx()),
                                end = Offset(bX, centerY + 14.dp.toPx()),
                                strokeWidth = 2.5.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                    }

                    when (seekbarStyle) {
                        SeekbarStyle.WAVY_FLUID -> {
                            val trackWidthPx = 4.dp.toPx()

                            // Inactive line
                            drawLine(
                                color = inactiveColor,
                                start = Offset(thumbX, centerY),
                                end = Offset(width, centerY),
                                strokeWidth = trackWidthPx,
                                cap = StrokeCap.Round,
                            )

                            // Active squiggly path
                            if (thumbX > 0f) {
                                wavePath.reset()
                                wavePath.moveTo(0f, centerY)
                                var x = 0f
                                val step = 2.dp.toPx()
                                val currentPhase = phaseState.value
                                while (x <= thumbX) {
                                    val waveY = centerY + sin((x / wavePeriodPx) * 2 * PI + currentPhase).toFloat() * waveAmpPx
                                    wavePath.lineTo(x, waveY)
                                    x += step
                                }
                                wavePath.lineTo(thumbX, centerY)

                                val activeBrush = Brush.horizontalGradient(
                                    colors = listOf(primaryColor, secondaryColor),
                                    startX = 0f,
                                    endX = thumbX,
                                )
                                drawPath(
                                    path = wavePath,
                                    brush = activeBrush,
                                    style = Stroke(width = trackWidthPx, cap = StrokeCap.Round),
                                )
                            }

                            // Glowing thumb
                            drawCircle(
                                color = primaryColor,
                                radius = 8.dp.toPx() * thumbRadiusScale,
                                center = Offset(thumbX, centerY),
                            )
                        }

                        SeekbarStyle.STUDIO_CONSOLE -> {
                            val barCount = 56
                            val gap = 2.dp.toPx()
                            val totalGap = gap * (barCount - 1)
                            val barWidth = (width - totalGap) / barCount
                            val maxBarHeight = 32.dp.toPx()

                            for (i in 0 until barCount) {
                                val seed = (trackKey?.hashCode() ?: 42) + i * 31
                                val sinVal = sin(i * 0.2) * 0.4 + 0.5
                                val hashVal = (kotlin.math.abs(seed) % 100) / 100.0
                                val amp = ((sinVal * 0.6 + hashVal * 0.4).toFloat() * 0.85f + 0.15f).coerceIn(0.15f, 1.0f)

                                val barX = i * (barWidth + gap)
                                val isPlayed = (barX + barWidth / 2f) <= thumbX
                                val breath = if (isPlaying && isPlayed) (0.92f + 0.08f * sin(phaseState.value + i * 0.45f).toFloat()) else 1.0f
                                val h = amp * maxBarHeight * breath
                                val barColor = if (isPlayed) primaryColor else inactiveColor

                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset(barX, centerY - h / 2f),
                                    size = Size(barWidth, h),
                                    cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
                                )
                            }

                            drawLine(
                                color = secondaryColor,
                                start = Offset(thumbX, centerY - maxBarHeight / 2f - 2.dp.toPx()),
                                end = Offset(thumbX, centerY + maxBarHeight / 2f + 2.dp.toPx()),
                                strokeWidth = 2.5.dp.toPx() * thumbRadiusScale,
                                cap = StrokeCap.Round,
                            )
                        }

                        SeekbarStyle.SEGMENTED_DASH -> {
                            val segmentCount = 32
                            val gap = 2.dp.toPx()
                            val totalGap = gap * (segmentCount - 1)
                            val segmentWidth = (width - totalGap) / segmentCount
                            val segHeight = 8.dp.toPx()

                            for (i in 0 until segmentCount) {
                                val segLeft = i * (segmentWidth + gap)
                                val isFilled = (segLeft + segmentWidth / 2f) <= thumbX
                                val breathAlpha = if (isPlaying && isFilled) (0.85f + 0.15f * sin(phaseState.value + i * 0.4f).toFloat()).coerceIn(0.6f, 1.0f) else 1.0f
                                val color = if (isFilled) primaryColor.copy(alpha = primaryColor.alpha * breathAlpha) else inactiveColor

                                drawRoundRect(
                                    color = color,
                                    topLeft = Offset(segLeft, centerY - segHeight / 2f),
                                    size = Size(segmentWidth, segHeight),
                                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                                )
                            }
                            drawCircle(
                                color = primaryColor,
                                radius = 8.dp.toPx() * thumbRadiusScale,
                                center = Offset(thumbX, centerY),
                            )
                        }

                        SeekbarStyle.NUVIA_WAVEFORM -> {
                            val barCount = 48
                            val gap = 3.dp.toPx()
                            val totalGap = gap * (barCount - 1)
                            val barWidth = (width - totalGap) / barCount
                            val maxBarHeight = 36.dp.toPx()
                            for (i in 0 until barCount) {
                                val barX = i * (barWidth + gap)
                                val isPlayed = (barX + barWidth / 2f) <= thumbX
                                val dynamicAmp = ((sin(i * 0.25 + phaseState.value) * 0.4 + 0.6).toFloat() * 0.85f).coerceIn(0.2f, 1f)
                                val h = dynamicAmp * maxBarHeight
                                val barBrush = if (isPlayed) {
                                    Brush.verticalGradient(listOf(primaryColor, secondaryColor))
                                } else {
                                    Brush.verticalGradient(listOf(inactiveColor, inactiveColor.copy(alpha = 0.1f)))
                                }
                                drawRoundRect(
                                    brush = barBrush,
                                    topLeft = Offset(barX, centerY - h / 2f),
                                    size = Size(barWidth, h),
                                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                                )
                            }
                            drawCircle(
                                color = primaryColor,
                                radius = 7.dp.toPx() * thumbRadiusScale,
                                center = Offset(thumbX, centerY),
                            )
                        }
                    }

                    if (dragging && automixProgress == null) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(primaryColor.copy(alpha = 0.50f), primaryColor.copy(alpha = 0f)),
                                center = Offset(thumbX, centerY),
                                radius = maxOf(1f, 24.dp.toPx()),
                            ),
                            radius = 24.dp.toPx(),
                            center = Offset(thumbX, centerY),
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 12.dp.toPx(),
                            center = Offset(thumbX, centerY),
                        )
                        drawCircle(
                            color = primaryColor,
                            radius = 12.dp.toPx(),
                            center = Offset(thumbX, centerY),
                            style = Stroke(width = 1.5.dp.toPx()),
                        )
                    }
                }

                Slider(
                    value = shownFraction,
                    onValueChange = { frac ->
                        dragPositionMs = frac * boundedDurationMs
                    },
                    onValueChangeFinished = {
                        onSeek(dragPositionMs.toLong().coerceIn(0L, boundedDurationMs))
                    },
                    interactionSource = interactionSource,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.Transparent,
                        activeTrackColor = Color.Transparent,
                        inactiveTrackColor = Color.Transparent,
                    ),
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(0f),
                )
            }

            if (showTimeLabels) {
                Spacer(Modifier.height(2.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        formatMs(shownMs),
                        style = com.lastwave.app.ui.theme.TabularNumericStyle,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                    )
                    Text(
                        formatMs(boundedDurationMs),
                        style = com.lastwave.app.ui.theme.TabularNumericStyle,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                    )
                }
            }
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}




