package com.specttre404.lastxwave.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.specttre404.lastxwave.data.local.SeekbarStyle
import com.specttre404.lastxwave.playback.PlaybackChromeState
import com.specttre404.lastxwave.ui.common.ArtworkImage
import com.specttre404.lastxwave.ui.common.ExpressiveHaptics
import com.specttre404.lastxwave.ui.common.PrismAnimatedLikeIcon
import com.specttre404.lastxwave.ui.common.PrismAnimatedPlayPauseIcon
import com.specttre404.lastxwave.ui.common.PrismTransportIcons
import com.specttre404.lastxwave.ui.theme.PlayerArtistStyle
import com.specttre404.lastxwave.ui.theme.PlayerTitleStyle
import com.specttre404.lastxwave.ui.theme.fusion.LiquidGlassPreset
import com.specttre404.lastxwave.ui.theme.fusion.LocalLiquidGlass
import com.specttre404.lastxwave.ui.theme.fusion.LocalLiquidGlassOverlayBackdrop
import com.specttre404.lastxwave.ui.theme.fusion.LocalPrismSurfacePalette
import com.specttre404.lastxwave.ui.theme.fusion.PrismMotionTokens
import com.specttre404.lastxwave.ui.theme.fusion.concentricCornerDp
import com.specttre404.lastxwave.ui.theme.fusion.expressivePressScale
import com.specttre404.lastxwave.ui.theme.fusion.liquidGlassChrome
import com.specttre404.lastxwave.ui.theme.fusion.rememberExpressiveMorphShape
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Detached floating frosted Harmonious Prism Mini-Player:
 * - `12.dp` horizontal inset above floating nav capsule
 * - Concentric `20.dp` corner radius (inner thumbnail `12.dp`)
 * - Single `1.dp` top specular hairline (0dp inner border soup)
 * - Tier-1 tinted glass (single optical blur layer on floating chrome)
 * - Horizontal swipe left/right to skip with ColorOS 17 elastic recoil
 */
@Composable
fun ExpressiveMiniPlayer(
    playbackState: PlaybackChromeState,
    onExpand: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    isLiked: Boolean = false,
    onToggleLike: (() -> Unit)? = null,
    pitchBlackMonochrome: Boolean = false,
    @Suppress("UNUSED_PARAMETER") seekbarStyle: SeekbarStyle = PrismSeekbarStyle.ANDROID_18_M3E,
    disableSwipeToSkip: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val track = playbackState.current ?: return
    val palette = LocalPrismSurfacePalette.current
    val liquidGlass = LocalLiquidGlass.current
    val miniBackdrop = LocalLiquidGlassOverlayBackdrop.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    var offsetX by remember { mutableFloatStateOf(0f) }
    val animatedOffsetX = remember { Animatable(0f) }
    val swipeThresholdPx = with(LocalDensity.current) { 72.dp.toPx() }
    val swipeVelocityThresholdPx = with(LocalDensity.current) { 360.dp.toPx() }

    val isOled = pitchBlackMonochrome || palette.isOled
    val capsuleShape = RoundedCornerShape(20.dp)
    val thumbShape = RoundedCornerShape(concentricCornerDp(20f, 8f).dp)
    val playPauseShape = rememberExpressiveMorphShape(playbackState.isPlaying)

    val containerColor = when {
        isOled -> Color(0xFF09090B)
        liquidGlass && miniBackdrop != null -> Color.Transparent
        else -> palette.s1.copy(alpha = 0.94f)
    }

    val chromeMod = if (isOled) {
        Modifier
    } else {
        Modifier.liquidGlassChrome(
            shape = capsuleShape,
            enabled = liquidGlass,
            preset = LiquidGlassPreset.MiniPlayer,
            backdrop = miniBackdrop,
        )
    }

    val topHairline = palette.specularRim
    val recoilScale = 1f - (kotlin.math.abs(offsetX + animatedOffsetX.value) / (swipeThresholdPx * 10f)).coerceIn(0f, 0.03f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .offset { IntOffset((offsetX + animatedOffsetX.value).roundToInt(), 0) }
            .graphicsLayer {
                scaleX = recoilScale
                scaleY = recoilScale
            }
            .draggable(
                orientation = Orientation.Horizontal,
                enabled = !disableSwipeToSkip,
                state = rememberDraggableState { delta -> offsetX += delta * 0.78f },
                onDragStopped = { velocity ->
                    scope.launch {
                        if (offsetX < -swipeThresholdPx || velocity < -swipeVelocityThresholdPx) {
                            ExpressiveHaptics.detent(view)
                            onNext()
                        } else if (offsetX > swipeThresholdPx || velocity > swipeVelocityThresholdPx) {
                            ExpressiveHaptics.detent(view)
                            onPrevious()
                        }
                        animatedOffsetX.snapTo(offsetX)
                        offsetX = 0f
                        animatedOffsetX.animateTo(0f, PrismMotionTokens.spatialExpressive(false))
                    }
                },
            ),
    ) {
        Surface(
            shape = capsuleShape,
            color = containerColor,
            tonalElevation = 0.dp,
            shadowElevation = if (palette.isDark) 0.dp else 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .then(chromeMod)
                .drawWithContent {
                    drawContent()
                    // Single 1dp top specular hairline
                    drawLine(
                        color = topHairline,
                        start = Offset(20.dp.toPx(), 0.5.dp.toPx()),
                        end = Offset((size.width - 20.dp.toPx()).coerceAtLeast(20.dp.toPx()), 0.5.dp.toPx()),
                        strokeWidth = 1.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        ExpressiveHaptics.tap(view)
                        onExpand()
                    },
                ),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(thumbShape)
                            .background(palette.s2),
                    ) {
                        ArtworkImage(
                            name = track.title,
                            artist = track.artist,
                            embeddedUrl = track.artworkUrl,
                            fallbackIcon = Icons.Filled.MusicNote,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    Spacer(Modifier.width(12.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = track.title,
                            style = PlayerTitleStyle.copy(fontSize = 14.5.sp, lineHeight = 18.sp),
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.basicMarquee(iterations = 2),
                        )
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = track.artist,
                            style = PlayerArtistStyle.copy(fontSize = 12.5.sp, lineHeight = 16.sp),
                            color = palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (onToggleLike != null) {
                            val likeSource = remember { MutableInteractionSource() }
                            IconButton(
                                onClick = {
                                    if (!isLiked) ExpressiveHaptics.success(view) else ExpressiveHaptics.tap(view)
                                    onToggleLike()
                                },
                                interactionSource = likeSource,
                                modifier = Modifier.size(36.dp).expressivePressScale(likeSource),
                            ) {
                                PrismAnimatedLikeIcon(
                                    isLiked = isLiked,
                                    inactiveTint = palette.inkMuted,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }

                        val playSource = remember { MutableInteractionSource() }
                        Surface(
                            onClick = {
                                ExpressiveHaptics.select(view)
                                onPlayPause()
                            },
                            interactionSource = playSource,
                            shape = playPauseShape,
                            color = palette.accentFill,
                            contentColor = palette.onAccent,
                            modifier = Modifier.size(40.dp).expressivePressScale(playSource),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                PrismAnimatedPlayPauseIcon(
                                    isPlaying = playbackState.isPlaying,
                                    tint = palette.onAccent,
                                    iconSize = 20.dp,
                                )
                            }
                        }

                        val nextSource = remember { MutableInteractionSource() }
                        IconButton(
                            onClick = {
                                ExpressiveHaptics.detent(view)
                                onNext()
                            },
                            interactionSource = nextSource,
                            modifier = Modifier.size(38.dp).expressivePressScale(nextSource),
                        ) {
                            Icon(
                                painter = painterResource(PrismTransportIcons.skipNextRes),
                                contentDescription = "Next",
                                tint = palette.ink,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                }

                // 2dp glowing progress edge along capsule bottom
                MiniPlayerProgressEdge(
                    activeColor = palette.accentFill,
                    trackColor = palette.ink.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .padding(horizontal = 18.dp)
                        .align(Alignment.BottomCenter),
                )
            }
        }
    }
}

@Composable
private fun MiniPlayerProgressEdge(
    activeColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
) {
    val musicPlayer = LocalMusicPlayer.current
    val progress by musicPlayer.progressState.collectAsStateWithLifecycle()
    val frac = PrismSeekbarMath.progressFraction(progress.positionMs, progress.durationMs)
    Canvas(modifier = modifier) {
        val w = size.width
        val cy = size.height * 0.5f
        if (w <= 0f) return@Canvas
        drawLine(trackColor, Offset(0f, cy), Offset(w, cy), size.height, StrokeCap.Round)
        if (frac > 0f) {
            drawLine(activeColor, Offset(0f, cy), Offset(w * frac, cy), size.height, StrokeCap.Round)
        }
    }
}
