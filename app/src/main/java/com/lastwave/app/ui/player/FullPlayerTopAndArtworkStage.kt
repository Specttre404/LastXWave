@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.lastwave.app.ui.player

import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lastwave.app.data.local.PlayerCoverStyle
import com.lastwave.app.data.local.PlayerStyle
import com.lastwave.app.playback.MusicPlayer
import com.lastwave.app.playback.MusicPlayerState
import com.lastwave.app.playback.PlayableTrack
import com.lastwave.app.ui.common.ExpressiveIconSizes
import com.lastwave.app.ui.common.SegmentPosition
import com.lastwave.app.ui.common.adaptiveContentWidth
import com.lastwave.app.ui.common.rememberMagneticSegmentShape
import com.lastwave.app.ui.theme.LocalIsDarkTheme
import com.lastwave.app.ui.theme.MicroBadgeStyle
import com.lastwave.app.ui.theme.SectionKickerStyle
import com.lastwave.app.ui.theme.fusion.ExpressiveMotion
import com.lastwave.app.ui.theme.fusion.LiquidGlassPreset
import com.lastwave.app.ui.theme.fusion.LocalLiquidGlass
import com.lastwave.app.ui.theme.fusion.expressivePressScale
import com.lastwave.app.ui.theme.fusion.liquidGlassChrome
import com.lastwave.app.ui.theme.fusion.liquidGlassContainerColor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal fun formatCodecTelemetryPill(
    state: MusicPlayerState,
    style: com.lastwave.app.ui.theme.fusion.CodecPillStyle,
): String? {
    if (style == com.lastwave.app.ui.theme.fusion.CodecPillStyle.HIDDEN) return null
    val trackUrl = state.current?.playbackUrl.orEmpty()
    val isLocal = trackUrl.startsWith("/") || trackUrl.startsWith("file://") || trackUrl.startsWith("content://")
    val linkBadge = if (isLocal) "Offline Stash" else "Direct Stream"
    val codecBadge = qualityLabel(state)
    return when (style) {
        com.lastwave.app.ui.theme.fusion.CodecPillStyle.FULL -> "$codecBadge • $linkBadge"
        com.lastwave.app.ui.theme.fusion.CodecPillStyle.CODEC_ONLY -> codecBadge
        com.lastwave.app.ui.theme.fusion.CodecPillStyle.NETWORK_ONLY -> linkBadge
        com.lastwave.app.ui.theme.fusion.CodecPillStyle.HIDDEN -> null
    }
}

@Composable
internal fun FullPlayerHeaderAndTabs(
    currentTab: FullPlayerTab,
    lyricsFullscreen: Boolean,
    pitchBlackMonochrome: Boolean,
    track: PlayableTrack,
    state: MusicPlayerState,
    verticalSwipeModifier: Modifier,
    onTabChange: (FullPlayerTab) -> Unit,
    onCollapse: () -> Unit,
    onOpenTrackMenu: () -> Unit,
) {
    if (!lyricsFullscreen) Box(
        Modifier
            .fillMaxWidth()
            .adaptiveContentWidth(maxWidth = 640.dp)
            .height(52.dp)
            .padding(horizontal = 20.dp)
            .then(verticalSwipeModifier),
    ) {
        val collapseSource = remember { MutableInteractionSource() }
        val isDarkBackdrop = LocalIsDarkTheme.current || pitchBlackMonochrome
        IconButton(
            onClick = {
                if (currentTab != FullPlayerTab.NOW_PLAYING) {
                    onTabChange(FullPlayerTab.NOW_PLAYING)
                } else {
                    onCollapse()
                }
            },
            interactionSource = collapseSource,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(44.dp)
                .expressivePressScale(collapseSource)
                .clip(CircleShape)
                .then(
                    if (pitchBlackMonochrome) {
                        Modifier
                            .background(Color.Black)
                            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                    } else {
                        Modifier
                            .liquidGlassChrome(CircleShape, LocalLiquidGlass.current, LiquidGlassPreset.FloatingControls)
                            .background(
                                liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.40f)),
                            )
                    }
                ),
        ) {
            Icon(
                imageVector = if (currentTab != FullPlayerTab.NOW_PLAYING) Icons.AutoMirrored.Rounded.ArrowBack else Icons.Rounded.KeyboardArrowDown,
                contentDescription = if (currentTab != FullPlayerTab.NOW_PLAYING) "Back to player" else "Minimize player",
                modifier = Modifier.size(ExpressiveIconSizes.Hero),
                tint = if (isDarkBackdrop) Color.White else MaterialTheme.colorScheme.onSurface,
            )
        }
        Column(
            Modifier.align(Alignment.Center).padding(horizontal = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                when (currentTab) {
                    FullPlayerTab.NOW_PLAYING -> "NOW PLAYING"
                    FullPlayerTab.LYRICS -> "LYRICS"
                    FullPlayerTab.QUEUE -> "PLAYING QUEUE"
                },
                style = SectionKickerStyle,
                color = if (isDarkBackdrop) Color.White else MaterialTheme.colorScheme.primary,
            )
            Text(
                if (currentTab == FullPlayerTab.LYRICS) {
                    "${track.title} • ${track.artist}"
                } else {
                    state.sourceLabel.takeIf { it.isNotBlank() } ?: "LastXWave"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (isDarkBackdrop) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val menuSource = remember { MutableInteractionSource() }
        IconButton(
            onClick = onOpenTrackMenu,
            interactionSource = menuSource,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(38.dp)
                .expressivePressScale(menuSource)
                .clip(CircleShape)
                .then(
                    if (pitchBlackMonochrome) {
                        Modifier
                            .background(Color.Black)
                            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                    } else {
                        Modifier
                            .liquidGlassChrome(CircleShape, LocalLiquidGlass.current, LiquidGlassPreset.FloatingControls)
                            .background(
                                liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.40f)),
                            )
                    }
                ),
        ) {
            Icon(
                Icons.Filled.MoreVert,
                "Song options",
                modifier = Modifier.size(20.dp),
                tint = Color.White,
            )
        }
    }

    if (!lyricsFullscreen) {
        Surface(
            shape = com.lastwave.app.ui.theme.fusion.rememberPrismCornerShape(24.dp),
            color = if (pitchBlackMonochrome) Color.Black else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.40f),
            border = BorderStroke(
                width = 1.dp,
                color = if (pitchBlackMonochrome) Color.White.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.15f),
            ),
            modifier = Modifier
                .padding(vertical = 4.dp)
                .height(38.dp),
        ) {
            Row(
                modifier = Modifier.padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val playerTabs = listOf(
                    Triple(FullPlayerTab.NOW_PLAYING, "Now Playing", Icons.Rounded.MusicNote),
                    Triple(FullPlayerTab.LYRICS, "Lyrics", Icons.Rounded.Lyrics),
                    Triple(FullPlayerTab.QUEUE, "Queue", Icons.AutoMirrored.Rounded.QueueMusic),
                )
                playerTabs.forEachIndexed { index, (tab, label, icon) ->
                    val selected = currentTab == tab
                    val segPos = when (index) {
                        0 -> SegmentPosition.Start
                        playerTabs.lastIndex -> SegmentPosition.End
                        else -> SegmentPosition.Middle
                    }
                    val shape = rememberMagneticSegmentShape(selected = selected, position = segPos)
                    val interactionSource = remember { MutableInteractionSource() }
                    Surface(
                        onClick = { onTabChange(tab) },
                        interactionSource = interactionSource,
                        shape = shape,
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else Color.White.copy(alpha = 0.80f),
                        modifier = Modifier
                            .expressivePressScale(interactionSource)
                            .height(32.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(icon, contentDescription = label, modifier = Modifier.size(ExpressiveIconSizes.Small))
                            Text(label, style = MicroBadgeStyle)
                        }
                    }
                }
            }
        }
    }

    if (!lyricsFullscreen) Spacer(Modifier.height(4.dp))
}

@Composable
internal fun FullPlayerArtworkStage(
    track: PlayableTrack,
    state: MusicPlayerState,
    player: MusicPlayer,
    playerStyle: PlayerStyle,
    playerCoverStyle: PlayerCoverStyle,
    ambientColor: Color,
    ambientCompanion: Color,
    shownArtworkX: Float,
    swipeThreshold: Float,
    disableSwipeToChangeTrack: Boolean,
    doubleTapSeekSeconds: Int = 10,
    showRealtimeAudioMeters: Boolean = false,
    isReducedMotion: Boolean,
    artworkDragX: Float,
    onArtworkDragXChange: (Float) -> Unit,
    onDoubleTapLike: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val seekView = androidx.compose.ui.platform.LocalView.current
    val isPitchBlackMeters = com.lastwave.app.ui.theme.LocalPitchBlackOled.current
    val effectiveSeekSeconds = doubleTapSeekSeconds.coerceIn(5, 30)
    var seekOverlayDirection by remember(track.videoId, track.title) { mutableStateOf<SeekDirection?>(null) }
    var seekOverlaySeconds by remember(track.videoId, track.title) { mutableIntStateOf(0) }
    var lastTapTimestamp by remember(track.videoId, track.title) { mutableLongStateOf(0L) }
    var lastTapSide by remember(track.videoId, track.title) { mutableStateOf<SeekDirection?>(null) }
    var lastLikeTapTimestamp by remember(track.videoId, track.title) { mutableLongStateOf(0L) }
    var seekResetJob by remember(track.videoId, track.title) { mutableStateOf<Job?>(null) }
    val coroutineScope = rememberCoroutineScope()

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        val maxArtSize = when (playerStyle) {
            PlayerStyle.MINIMALIST -> 220.dp
            PlayerStyle.COMPACT_DOCK -> 260.dp
            PlayerStyle.IMMERSIVE_FULLSCREEN -> 420.dp
            else -> 360.dp
        }
        val artworkSize = (minOf(maxWidth, maxHeight) - 12.dp)
            .coerceAtLeast(0.dp)
            .coerceAtMost(maxArtSize)

        val glowAlpha by animateFloatAsState(
            targetValue = if (state.isPlaying) 0.70f else 0.35f,
            animationSpec = tween(600),
            label = "artworkGlowAlpha",
        )
        Box(
            modifier = Modifier
                .size(artworkSize + 32.dp)
                .graphicsLayer {
                    translationX = shownArtworkX * 0.7f
                    alpha = glowAlpha
                }
                .background(
                    Brush.radialGradient(
                        0.0f to ambientColor.copy(alpha = 0.55f),
                        0.50f to ambientCompanion.copy(alpha = 0.25f),
                        1.0f to ambientColor.copy(alpha = 0f),
                    ),
                    shape = CircleShape,
                ),
        )

        val artworkPlayingScale by animateFloatAsState(
            targetValue = if (state.isPlaying) 1.0f else 0.88f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
            label = "artworkPlayingScale",
        )

        val artworkCorner = when (playerStyle) {
            PlayerStyle.MINIMALIST -> 24.dp
            PlayerStyle.COMPACT_DOCK -> 20.dp
            PlayerStyle.IMMERSIVE_FULLSCREEN -> 36.dp
            else -> 28.dp
        }
        var currentDrag = artworkDragX
        Surface(
            shape = RoundedCornerShape(artworkCorner),
            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.88f),
            tonalElevation = 6.dp,
            shadowElevation = if (state.isPlaying) 28.dp else 12.dp,
            modifier = Modifier
                .size(artworkSize)
                .graphicsLayer {
                    scaleX = artworkPlayingScale
                    scaleY = artworkPlayingScale
                    translationX = shownArtworkX
                    rotationZ = shownArtworkX / 80f
                }
                .pointerInput(track.videoId, track.title) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var isDrag = false
                        val touchSlop = viewConfiguration.touchSlop
                        val initialX = down.position.x
                        val initialY = down.position.y

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break

                            if (!change.pressed) {
                                if (isDrag) {
                                    if (!disableSwipeToChangeTrack) {
                                        when {
                                            currentDrag < -swipeThreshold -> player.next()
                                            currentDrag > swipeThreshold -> player.previous()
                                        }
                                    }
                                    currentDrag = 0f
                                    onArtworkDragXChange(0f)
                                } else {
                                    val now = SystemClock.elapsedRealtime()
                                    val side = when {
                                        initialX < size.width * 0.34f -> SeekDirection.REWIND
                                        initialX > size.width * 0.66f -> SeekDirection.FORWARD
                                        else -> null
                                    }

                                    if (side == null) {
                                        lastTapSide = null
                                        lastTapTimestamp = 0L
                                        if (lastLikeTapTimestamp != 0L && now - lastLikeTapTimestamp < 450L) {
                                            lastLikeTapTimestamp = 0L
                                            onDoubleTapLike()
                                        } else {
                                            lastLikeTapTimestamp = now
                                        }
                                    } else {
                                        lastLikeTapTimestamp = 0L
                                        if (lastTapSide != side) {
                                            seekResetJob?.cancel()
                                            seekOverlayDirection = null
                                            lastTapSide = side
                                            lastTapTimestamp = now
                                        } else if (now - lastTapTimestamp < 450L) {
                                            val newSeconds = if (seekOverlayDirection == side) seekOverlaySeconds + effectiveSeekSeconds else effectiveSeekSeconds
                                            seekOverlaySeconds = newSeconds
                                            seekOverlayDirection = side
                                            lastTapTimestamp = now
                                            com.lastwave.app.ui.common.ExpressiveHaptics.tick(seekView)
                                            val stepMs = effectiveSeekSeconds * 1_000L
                                            val deltaMs = if (side == SeekDirection.FORWARD) stepMs else -stepMs
                                            val newPos = (player.state.value.positionMs + deltaMs).coerceIn(0L, player.state.value.durationMs.coerceAtLeast(0L))
                                            player.seekTo(newPos)

                                            seekResetJob?.cancel()
                                            seekResetJob = coroutineScope.launch {
                                                delay(650L)
                                                seekOverlayDirection = null
                                                lastTapSide = null
                                            }
                                        } else {
                                            lastTapTimestamp = now
                                            lastTapSide = side
                                            seekOverlayDirection = null
                                        }
                                    }
                                }
                                break
                            }

                            if (change.isConsumed) {
                                currentDrag = 0f
                                onArtworkDragXChange(0f)
                                lastLikeTapTimestamp = 0L
                                lastTapTimestamp = 0L
                                lastTapSide = null
                                break
                            }

                            val dx = change.position.x - initialX
                            val dy = change.position.y - initialY
                            if (!isDrag) {
                                if (kotlin.math.abs(dx) > touchSlop && kotlin.math.abs(dx) > kotlin.math.abs(dy)) {
                                    isDrag = true
                                    lastLikeTapTimestamp = 0L
                                    lastTapTimestamp = 0L
                                    lastTapSide = null
                                    change.consume()
                                }
                            } else {
                                change.consume()
                                currentDrag = dx
                                onArtworkDragXChange(dx)
                            }
                        }
                    }
                },
        ) {
            Box(Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = track.videoId ?: "${track.artist}|${track.title}",
                    transitionSpec = { ExpressiveMotion.fluidContentTransform(isReducedMotion) },
                    label = "playerArtworkTransition",
                ) { targetTrackKey ->
                    if (targetTrackKey.isNotEmpty()) {
                        PlayerArtwork(
                            track = track,
                            modifier = Modifier.fillMaxSize(),
                            corner = artworkCorner,
                            coverStyle = playerCoverStyle,
                            isPlaying = state.isPlaying,
                        )
                    }
                }

                AnimatedVisibility(
                    visible = seekOverlayDirection == SeekDirection.REWIND,
                    enter = fadeIn(tween(100)) + scaleIn(ExpressiveMotion.spatialSpring(), initialScale = 0.88f),
                    exit = fadeOut(tween(200)),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxHeight()
                        .fillMaxWidth(0.5f),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(topStart = 32.dp, bottomStart = 32.dp, topEnd = 120.dp, bottomEnd = 120.dp))
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        ambientColor.copy(alpha = 0.42f),
                                        Color.Black.copy(alpha = 0.62f),
                                    ),
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.22f),
                                modifier = Modifier.size(52.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Filled.FastRewind,
                                        contentDescription = "Seek rewind",
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "-${seekOverlaySeconds}s",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = seekOverlayDirection == SeekDirection.FORWARD,
                    enter = fadeIn(tween(100)) + scaleIn(ExpressiveMotion.spatialSpring(), initialScale = 0.88f),
                    exit = fadeOut(tween(200)),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .fillMaxWidth(0.5f),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(topEnd = 32.dp, bottomEnd = 32.dp, topStart = 120.dp, bottomStart = 120.dp))
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        ambientColor.copy(alpha = 0.42f),
                                        Color.Black.copy(alpha = 0.62f),
                                    ),
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.22f),
                                modifier = Modifier.size(52.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Filled.FastForward,
                                        contentDescription = "Seek forward",
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "+${seekOverlaySeconds}s",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                            )
                        }
                    }
                }
            }
        }

        val ghostModeActive by com.lastwave.app.security.GhostSessionPolicy.isGhostModeActive.collectAsStateWithLifecycle()
        if (ghostModeActive) {
            Surface(
                shape = CircleShape,
                color = if (isPitchBlackMeters) Color.Black else Color.Black.copy(alpha = 0.62f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.72f)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VisibilityOff,
                        contentDescription = "Ghost Mode active",
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = "Ghost Mode • No Logs",
                        style = MicroBadgeStyle,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }
        }

        if (showRealtimeAudioMeters) {
            RealtimeAudioMetersOverlay(
                isPlaying = state.isPlaying,
                pollMeters = player::getAudioMeters,
                compact = true,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .then(
                        if (isPitchBlackMeters) Modifier else Modifier.graphicsLayer { alpha = 0.94f },
                    ),
            )
        }
    }
}
