package com.lastwave.app.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.sin
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.lastwave.app.ui.theme.fusion.expressivePressScale
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lastwave.app.ui.common.LastXWaveIcons
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lastwave.app.playback.PlaybackChromeState
import com.lastwave.app.ui.common.ArtworkImage
import com.lastwave.app.ui.theme.fusion.LocalLiquidGlass
import com.lastwave.app.ui.theme.fusion.liquidGlassChrome
import com.lastwave.app.ui.theme.fusion.liquidGlassContainerColor
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val MiniPlayerPillShape = RoundedCornerShape(28.dp)

@Composable
fun ExpressiveMiniPlayer(
    playbackState: PlaybackChromeState,
    onExpand: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    pitchBlackMonochrome: Boolean = false,
    seekbarStyle: com.lastwave.app.data.local.SeekbarStyle = com.lastwave.app.data.local.SeekbarStyle.WAVY_FLUID,
    disableSwipeToSkip: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val track = playbackState.current ?: return
    val liquidGlass = LocalLiquidGlass.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val isDark = com.lastwave.app.ui.theme.LocalIsDarkTheme.current

    // Dynamic HDR Accent Palette & WCAG Ink Contrast Detection
    val accentTone = MaterialTheme.colorScheme.primary
    val onAccentColor = com.lastwave.app.ui.theme.ContrastUtils.ensureContrast(
        com.lastwave.app.ui.theme.ContrastUtils.legibleTextColor(accentTone),
        accentTone,
    )

    // Gesture Drag Physics (density-scaled 72dp threshold; swipe left = Next, swipe right = Previous)
    var offsetX by remember { mutableFloatStateOf(0f) }
    val animatedOffsetX = remember { Animatable(0f) }
    val swipeThresholdPx = with(LocalDensity.current) { 72.dp.toPx() }
    val swipeVelocityThresholdPx = with(LocalDensity.current) { 360.dp.toPx() }

    // Screen State Throttling
    val isScreenOn by com.lastwave.app.ui.visualizer.VisualizerStateHolder.isScreenOn.collectAsStateWithLifecycle()
    val isReducedMotion = com.lastwave.app.ui.theme.LocalReducedMotion.current
    val shouldAnimatePulse = playbackState.isPlaying && isScreenOn && !isReducedMotion
    val infiniteTransition = rememberInfiniteTransition(label = "miniplayer_physics")

    val pulseScaleState = if (shouldAnimatePulse) {
        infiniteTransition.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "ambient_pulse",
        )
    } else {
        remember { mutableFloatStateOf(1f) }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .offset { IntOffset((offsetX + animatedOffsetX.value).roundToInt(), 0) }
            .draggable(
                orientation = Orientation.Horizontal,
                enabled = !disableSwipeToSkip,
                state = rememberDraggableState { delta ->
                    offsetX += delta * 0.75f
                },
                onDragStopped = { velocity ->
                    scope.launch {
                        if (offsetX < -swipeThresholdPx || velocity < -swipeVelocityThresholdPx) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onNext()
                        } else if (offsetX > swipeThresholdPx || velocity > swipeVelocityThresholdPx) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onPrevious()
                        }
                        animatedOffsetX.snapTo(offsetX)
                        offsetX = 0f
                        animatedOffsetX.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(stiffness = 500f, dampingRatio = 0.65f),
                        )
                    }
                },
            ),
    ) {
        // Ambient Bloom Under-Halo (HDR Glow)
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    scaleX = pulseScaleState.value
                    scaleY = pulseScaleState.value
                    alpha = if (isDark) 0.35f else 0.22f
                },
        ) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentTone.copy(alpha = 0.55f), accentTone.copy(alpha = 0f)),
                    center = Offset(size.width * 0.25f, size.height * 0.5f),
                    radius = maxOf(1f, size.width * 0.45f),
                ),
            )
        }

        val playPauseShape = com.lastwave.app.ui.theme.fusion.rememberExpressiveMorphShape(playbackState.isPlaying)

        val effectivePitchBlack = pitchBlackMonochrome && isDark

        val containerColor = when {
            effectivePitchBlack -> Color.Black
            liquidGlass && isDark -> Color(0x520C1220)
            liquidGlass -> Color(0x88F4F7FC)
            isDark -> Color(0xF2101522)
            else -> Color(0xF7F4F7FC)
        }

        val borderStroke = when {
            effectivePitchBlack -> androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
            liquidGlass && isDark -> androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
            liquidGlass -> androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.65f))
            isDark -> androidx.compose.foundation.BorderStroke(1.dp, accentTone.copy(alpha = 0.28f))
            else -> androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        }

        val miniPillShape = com.lastwave.app.ui.theme.fusion.rememberPrismCornerShape(28.dp)
        val miniBackdrop = com.lastwave.app.ui.theme.fusion.LocalLiquidGlassOverlayBackdrop.current
        val chromeModifier = if (effectivePitchBlack) {
            Modifier
        } else {
            Modifier.liquidGlassChrome(
                shape = miniPillShape,
                enabled = liquidGlass,
                preset = com.lastwave.app.ui.theme.fusion.LiquidGlassPreset.MiniPlayer,
                backdrop = miniBackdrop,
            )
        }

        val surfaceColor = when {
            effectivePitchBlack -> Color.Black
            liquidGlass && miniBackdrop != null -> Color.Transparent
            liquidGlass -> containerColor
            else -> liquidGlassContainerColor(containerColor)
        }

    val view = androidx.compose.ui.platform.LocalView.current

    // Frosted Specular Liquid Glass Surface
    Surface(
        shape = miniPillShape,
        color = surfaceColor,
        border = borderStroke,
        tonalElevation = if (effectivePitchBlack) 0.dp else 6.dp,
        shadowElevation = if (effectivePitchBlack) 0.dp else 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .then(chromeModifier)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                    onExpand()
                },
            ),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Artwork container with Harmonic Glass concentric inner geometry
                val innerCornerRadius = com.lastwave.app.ui.theme.fusion.SyncreticThemeTokens.concentricRadius(28.dp, 14.dp)
                val innerArtworkShape = RoundedCornerShape(innerCornerRadius)
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .shadow(6.dp, innerArtworkShape)
                        .clip(innerArtworkShape),
                ) {
                    ArtworkImage(
                        name = track.title,
                        artist = track.artist,
                        embeddedUrl = track.artworkUrl,
                        fallbackIcon = Icons.Filled.MusicNote,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (playbackState.isPlaying) {
                        PlayingWaveBars(
                            isPlaying = playbackState.isPlaying,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(2.dp)
                                .size(20.dp, 14.dp),
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                // Title & Artist
                val useLightInk = isDark
                val titleColor = if (useLightInk) Color(0xFFF8FAFC) else Color(0xFF0F172A)
                val artistColor = if (useLightInk) Color(0xFF94A3B8) else Color(0xFF475569)
                val iconTint = if (useLightInk) Color(0xFFF8FAFC).copy(alpha = 0.88f) else Color(0xFF0F172A).copy(alpha = 0.88f)

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = track.title,
                        style = com.lastwave.app.ui.theme.PlayerTitleStyle.copy(
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                        ),
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = track.artist,
                        style = com.lastwave.app.ui.theme.PlayerArtistStyle.copy(
                            fontSize = 13.sp,
                            lineHeight = 17.sp,
                        ),
                        color = artistColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Transport Actions
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val prevSource = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = {
                            com.lastwave.app.ui.common.ExpressiveHaptics.thud(view)
                            onPrevious()
                        },
                        interactionSource = prevSource,
                        modifier = Modifier.size(36.dp).expressivePressScale(prevSource),
                    ) {
                        com.lastwave.app.ui.common.PrismTransportIcon(
                            resId = com.lastwave.app.ui.common.PrismTransportIcons.skipPreviousRes,
                            contentDescription = "Previous",
                            tint = iconTint,
                            modifier = Modifier.size(com.lastwave.app.ui.common.ExpressiveIconSizes.Action),
                        )
                    }

                    // Luminance-Adaptive Play/Pause FAB
                    val playSource = remember { MutableInteractionSource() }
                    Surface(
                        onClick = {
                            com.lastwave.app.ui.common.ExpressiveHaptics.confirm(view)
                            onPlayPause()
                        },
                        interactionSource = playSource,
                        shape = playPauseShape,
                        color = accentTone,
                        shadowElevation = 4.dp,
                        modifier = Modifier.size(42.dp).expressivePressScale(playSource),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            com.lastwave.app.ui.common.PrismAnimatedPlayPauseIcon(
                                isPlaying = playbackState.isPlaying,
                                tint = onAccentColor,
                                iconSize = com.lastwave.app.ui.common.ExpressiveIconSizes.Nav,
                            )
                        }
                    }

                    val nextSource = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = {
                            com.lastwave.app.ui.common.ExpressiveHaptics.thud(view)
                            onNext()
                        },
                        interactionSource = nextSource,
                        modifier = Modifier.size(36.dp).expressivePressScale(nextSource),
                    ) {
                        com.lastwave.app.ui.common.PrismTransportIcon(
                            resId = com.lastwave.app.ui.common.PrismTransportIcons.skipNextRes,
                            contentDescription = "Next",
                            tint = iconTint,
                            modifier = Modifier.size(com.lastwave.app.ui.common.ExpressiveIconSizes.Action),
                        )
                    }
                }
            }

                // 2.5dp Live Micro-Progress Bar (Isolated Component)
                MiniPlayerMicroProgressBar(
                    accentTone = accentTone,
                    isPlaying = playbackState.isPlaying,
                    seekbarStyle = seekbarStyle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .align(Alignment.BottomCenter),
                )
            }
        }
    }
}

@Composable
private fun MiniPlayerMicroProgressBar(
    accentTone: Color,
    isPlaying: Boolean = false,
    seekbarStyle: com.lastwave.app.data.local.SeekbarStyle = com.lastwave.app.data.local.SeekbarStyle.WAVY_FLUID,
    modifier: Modifier = Modifier,
) {
    val musicPlayer = LocalMusicPlayer.current
    val progress by musicPlayer.progressState.collectAsStateWithLifecycle()
    val isPitchBlack = com.lastwave.app.ui.theme.LocalPitchBlackOled.current
    val isScreenOn by com.lastwave.app.ui.visualizer.VisualizerStateHolder.isScreenOn.collectAsStateWithLifecycle()
    val isReducedMotion = com.lastwave.app.ui.theme.LocalReducedMotion.current
    val shouldAnimateWave = isPlaying && seekbarStyle == com.lastwave.app.data.local.SeekbarStyle.WAVY_FLUID && isScreenOn && !isReducedMotion

    val phaseTransition = rememberInfiniteTransition(label = "micro_wave_phase")
    val phaseState = if (shouldAnimateWave) {
        phaseTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2 * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(2200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "microPhase",
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    val wavePath = remember { Path() }
    val progressFraction = (progress.positionMs.toFloat() / progress.durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
    val activeColor = if (isPitchBlack) Color.White else accentTone
    val trackColor = if (isPitchBlack) Color.White.copy(alpha = 0.15f) else accentTone.copy(alpha = 0.20f)

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val centerY = height / 2f
        val filledWidth = width * progressFraction

        if (width <= 0f || height <= 0f) return@Canvas

        when (seekbarStyle) {
            com.lastwave.app.data.local.SeekbarStyle.WAVY_FLUID -> {
                drawLine(
                    color = trackColor,
                    start = Offset(filledWidth, centerY),
                    end = Offset(width, centerY),
                    strokeWidth = height,
                    cap = StrokeCap.Round,
                )

                if (filledWidth > 0f) {
                    if (shouldAnimateWave) {
                        wavePath.reset()
                        var x = 0f
                        val step = 3.dp.toPx()
                        val currentPhase = phaseState.value
                        val wavePeriod = 24.dp.toPx()
                        val waveAmp = height * 0.8f
                        wavePath.moveTo(0f, centerY)
                        while (x <= filledWidth) {
                            val waveY = centerY + sin((x / wavePeriod) * 2 * Math.PI + currentPhase).toFloat() * waveAmp
                            wavePath.lineTo(x, waveY)
                            x += step
                        }
                        wavePath.lineTo(filledWidth, centerY)
                        drawPath(
                            path = wavePath,
                            color = activeColor,
                            style = Stroke(width = height, cap = StrokeCap.Round),
                        )
                    } else {
                        drawLine(
                            color = activeColor,
                            start = Offset(0f, centerY),
                            end = Offset(filledWidth, centerY),
                            strokeWidth = height,
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }

            com.lastwave.app.data.local.SeekbarStyle.SEGMENTED_DASH -> {
                val segmentCount = 24
                val gap = 2.dp.toPx()
                val totalGap = gap * (segmentCount - 1)
                val segmentWidth = (width - totalGap) / segmentCount

                for (i in 0 until segmentCount) {
                    val segLeft = i * (segmentWidth + gap)
                    val isFilled = (segLeft + segmentWidth / 2f) <= filledWidth
                    val color = if (isFilled) activeColor else trackColor
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(segLeft, 0f),
                        size = Size(segmentWidth, height),
                        cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
                    )
                }
            }

            else -> {
                val barCount = 36
                val gap = 2.dp.toPx()
                val totalGap = gap * (barCount - 1)
                val barWidth = (width - totalGap) / barCount

                for (i in 0 until barCount) {
                    val barX = i * (barWidth + gap)
                    val isFilled = (barX + barWidth / 2f) <= filledWidth
                    val color = if (isFilled) activeColor else trackColor
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(barX, 0f),
                        size = Size(barWidth, height),
                        cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
                    )
                }
            }
        }
    }
}
