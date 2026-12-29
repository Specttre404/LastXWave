package com.lastwave.app.ui.player

import kotlinx.coroutines.CancellationException

import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import com.lastwave.app.ui.theme.LocalIsDarkTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.platform.LocalView
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SyncDisabled
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import com.lastwave.app.ui.theme.fusion.LiquidGlassSurface
import com.lastwave.app.ui.theme.fusion.liquidGlassChrome
import com.lastwave.app.ui.theme.fusion.liquidGlassContainerColor
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lastwave.app.data.local.LyricsAnimation
import com.lastwave.app.data.lyrics.LyricLine
import com.lastwave.app.data.lyrics.isRtlText
import com.lastwave.app.playback.MusicPlayer
import com.lastwave.app.playback.MusicPlayerState
import com.lastwave.app.playback.PlaybackProgressState
import com.lastwave.app.ui.common.ExpressiveInlineLoadingIndicator
import com.lastwave.app.ui.theme.fusion.ExpressiveMotion
import com.lastwave.app.ui.theme.fusion.LocalLiquidGlass
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive

sealed interface LyricsUiState {
    data object Idle : LyricsUiState
    data object Loading : LyricsUiState
    data class Success(
        val lines: List<LyricLine>,
        val isSynced: Boolean,
        val isWordSynced: Boolean = false,
        val plainLyrics: String? = null,
        val isInstrumental: Boolean = false,
        val source: String? = null,
    ) : LyricsUiState {
        val isRtl: Boolean get() = lines.any { it.isRtl } || isRtlText(plainLyrics)
    }
    data object Empty : LyricsUiState
    data class Error(val message: String) : LyricsUiState
}

internal object LyricsSafety {
    const val LYRIC_VOCAL_LEAD_MS = 150L

    fun safeTargetIndex(activeIndex: Int, size: Int): Int? {
        if (size <= 0 || activeIndex !in 0 until size) return null
        return activeIndex.coerceIn(0, size - 1)
    }

    fun safeSeekPositionMs(lineTimeMs: Long, durationMs: Long): Long {
        if (durationMs <= 0L) return 0L
        return lineTimeMs.coerceIn(0L, durationMs)
    }
}

@Composable
fun LyricsPanel(
    state: MusicPlayerState,
    player: MusicPlayer,
    lyricsState: LyricsUiState,
    progressState: StateFlow<PlaybackProgressState>? = null,
    lyricsAnimation: LyricsAnimation = LyricsAnimation.APPLE_FLUID,
    wavySeekbarEnabled: Boolean = true,
    showTranslation: Boolean = true,
    showPhonetic: Boolean = true,
    onToggleTranslation: (() -> Unit)? = null,
    onTogglePhonetic: (() -> Unit)? = null,
    onRetry: () -> Unit = {},
    onToggleFullscreen: (() -> Unit)? = null,
    isFullscreen: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val track = state.current ?: return
    val liquidGlass = LocalLiquidGlass.current
    val view = LocalView.current

    // High-frequency live progress stream
    val progress by (progressState ?: player.progressState).collectAsStateWithLifecycle(
        initialValue = PlaybackProgressState(positionMs = state.positionMs, durationMs = state.durationMs),
    )

    // High-precision frame-level monotonic position clock for 60/120fps bit-perfect vocal sync
    var smoothedPositionMs by remember(track.videoId) { mutableLongStateOf(progress.positionMs) }
    var basePositionMs by remember(track.videoId) { mutableLongStateOf(progress.positionMs) }
    var lastSyncTime by remember(track.videoId) { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var manualSyncOffsetMs by remember(track.videoId) { mutableLongStateOf(0L) }
    val effectivePositionMs = (smoothedPositionMs + manualSyncOffsetMs).coerceAtLeast(0L)

    LaunchedEffect(progress.positionMs, state.isPlaying) {
        basePositionMs = progress.positionMs
        lastSyncTime = SystemClock.elapsedRealtime()
        smoothedPositionMs = progress.positionMs
    }

    LaunchedEffect(state.isPlaying, state.isBuffering, state.speed) {
        if (!state.isPlaying || state.isBuffering) return@LaunchedEffect
        while (isActive) {
            withFrameMillis {
                val elapsed = ((SystemClock.elapsedRealtime() - lastSyncTime) * state.speed).toLong()
                val dur = progress.durationMs.takeIf { it > 0 } ?: state.durationMs.takeIf { it > 0 } ?: Long.MAX_VALUE
                smoothedPositionMs = (basePositionMs + elapsed).coerceIn(0L, dur)
            }
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
    ) {
        // Weighted layout only: deliberately no card, background, border, or shadow.
        AnimatedContent(
            targetState = lyricsState,
            transitionSpec = {
                (fadeIn(tween(ExpressiveMotion.Quick)) +
                    androidx.compose.animation.scaleIn(ExpressiveMotion.spatialSpring(), initialScale = 0.96f)) togetherWith
                    (fadeOut(tween(ExpressiveMotion.Quick)) +
                        androidx.compose.animation.scaleOut(tween(ExpressiveMotion.Quick), targetScale = 0.96f))
            },
            label = "lyricsStateContent",
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) { targetState ->
            when (targetState) {
                    is LyricsUiState.Loading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                ExpressiveInlineLoadingIndicator(
                                    size = 42.dp,
                                    strokeWidth = 3.5.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    "Finding lyrics…",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    is LyricsUiState.Empty, is LyricsUiState.Error -> {
                        EmptyLyricsView(
                            isInstrumental = false,
                            onRetry = onRetry,
                        )
                    }

                    is LyricsUiState.Success -> {
                        if (targetState.isInstrumental) {
                            EmptyLyricsView(
                                isInstrumental = true,
                                onRetry = onRetry,
                            )
                        } else if (targetState.isSynced && targetState.lines.isNotEmpty()) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                LazyRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .statusBarsPadding()
                                        .padding(top = 12.dp, start = 16.dp, end = 16.dp, bottom = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    item {
                                        Surface(
                                            onClick = {
                                                com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                                                manualSyncOffsetMs = when (manualSyncOffsetMs) {
                                                    0L -> 100L
                                                    100L -> 200L
                                                    200L -> 300L
                                                    300L -> 500L
                                                    500L -> -100L
                                                    -100L -> -200L
                                                    -200L -> -300L
                                                    -300L -> -500L
                                                    else -> 0L
                                                }
                                            },
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        ) {
                                            Text(
                                                text = if (manualSyncOffsetMs == 0L) "SYNC • 0ms" else "SYNC • ${if (manualSyncOffsetMs > 0) "+" else ""}${manualSyncOffsetMs}ms",
                                                style = com.lastwave.app.ui.theme.TabularNumericStyle,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            )
                                        }
                                    }
                                    item {
                                        Surface(
                                            onClick = {
                                                com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                                                onTogglePhonetic?.invoke()
                                            },
                                            shape = CircleShape,
                                            color = if (showPhonetic) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = if (showPhonetic) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        ) {
                                            Text(
                                                text = "Romaji",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            )
                                        }
                                    }
                                    item {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        ) {
                                            Text(
                                                text = lyricsAnimation.title,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            )
                                        }
                                    }
                                }

                                when (lyricsAnimation) {
                                    com.lastwave.app.data.local.LyricsAnimation.CONSTELLATIONS -> {
                                        ConstellationsLyricsView(
                                            lines = targetState.lines,
                                            currentPositionMs = effectivePositionMs,
                                            isPlaying = state.isPlaying,
                                            onSeek = { lineTimeMs ->
                                                val totalDurationMs = if (progress.durationMs > 0) progress.durationMs else state.durationMs
                                                val safeMs = LyricsSafety.safeSeekPositionMs(lineTimeMs, totalDurationMs)
                                                player.seekTo(safeMs)
                                            },
                                            modifier = Modifier.weight(1f).fillMaxWidth(),
                                        )
                                    }
                                    com.lastwave.app.data.local.LyricsAnimation.INK_PATH -> {
                                        InkPathLyricsView(
                                            lines = targetState.lines,
                                            currentPositionMs = effectivePositionMs,
                                            isPlaying = state.isPlaying,
                                            onSeek = { lineTimeMs ->
                                                val totalDurationMs = if (progress.durationMs > 0) progress.durationMs else state.durationMs
                                                val safeMs = LyricsSafety.safeSeekPositionMs(lineTimeMs, totalDurationMs)
                                                player.seekTo(safeMs)
                                            },
                                            modifier = Modifier.weight(1f).fillMaxWidth(),
                                        )
                                    }
                                    else -> {
                                        SyncedLyricsList(
                                            lines = targetState.lines,
                                            currentPositionMs = effectivePositionMs,
                                            isPlaying = state.isPlaying,
                                            onSeek = { lineTimeMs ->
                                                val totalDurationMs = if (progress.durationMs > 0) progress.durationMs else state.durationMs
                                                val safeMs = LyricsSafety.safeSeekPositionMs(lineTimeMs, totalDurationMs)
                                                player.seekTo(safeMs)
                                            },
                                            animationStyle = lyricsAnimation,
                                            liquidGlass = liquidGlass,
                                            showPhonetic = showPhonetic,
                                            showTranslation = showTranslation,
                                            modifier = Modifier.weight(1f).fillMaxWidth(),
                                        )
                                    }
                                }
                            }
                        } else if (!targetState.plainLyrics.isNullOrBlank()) {
                            PlainLyricsView(
                                plainLyrics = targetState.plainLyrics,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            EmptyLyricsView(
                                isInstrumental = false,
                                onRetry = onRetry,
                            )
                        }
                    }

                    is LyricsUiState.Idle -> {
                        Box(Modifier.fillMaxSize())
                    }
            }
        }

        // Transparent playback controls; no separate player-bar container.
        var showLyricCardSheet by remember { mutableStateOf(false) }

        if (showLyricCardSheet) {
            val (lines, plain) = when (lyricsState) {
                is LyricsUiState.Success -> lyricsState.lines to lyricsState.plainLyrics
                else -> emptyList<LyricLine>() to null
            }
            LyricCardSheet(
                lyricsLines = lines,
                plainLyrics = plain,
                songTitle = track.title,
                artistName = track.artist,
                artworkUrl = track.artworkUrl,
                forceDark = true,
                onDismiss = { showLyricCardSheet = false },
            )
        }

        val isAetherMode = lyricsAnimation == com.lastwave.app.data.local.LyricsAnimation.CONSTELLATIONS ||
            lyricsAnimation == com.lastwave.app.data.local.LyricsAnimation.INK_PATH
        LyricsPlaybackControls(
            state = state,
            currentPositionMs = smoothedPositionMs,
            totalDurationMs = if (progress.durationMs > 0) progress.durationMs else state.durationMs,
            player = player,
            wavySeekbarEnabled = wavySeekbarEnabled,
            onToggleFullscreen = onToggleFullscreen,
            onOpenLyricCard = { showLyricCardSheet = true },
            isFullscreen = isFullscreen,
            forceLightControlIcons = isAetherMode,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp, top = 6.dp),
        )
    }
}

@Composable
private fun SyncedLyricsList(
    lines: List<LyricLine>,
    currentPositionMs: Long,
    isPlaying: Boolean,
    onSeek: (Long) -> Unit,
    animationStyle: LyricsAnimation,
    liquidGlass: Boolean,
    showPhonetic: Boolean = true,
    showTranslation: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    var userScrolledTime by remember { mutableLongStateOf(0L) }

    val isOverallRtl = remember(lines) {
        val meaningfulLines = lines.filter { it.text.isNotBlank() && it.text != "♪" }
        if (meaningfulLines.isEmpty()) false
        else meaningfulLines.count { it.isRtl } > meaningfulLines.size / 2
    }

    // Active line detection: Exact millisecond vocal onset matching with 150ms lead
    val activeIndex by remember(lines, currentPositionMs) {
        androidx.compose.runtime.derivedStateOf {
            lines.indexOfLast { it.timeMs <= currentPositionMs + LyricsSafety.LYRIC_VOCAL_LEAD_MS }
        }
    }

    var isAutoScrollPaused by remember(lines) { mutableStateOf(false) }

    val isUserDragging by listState.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(isUserDragging) {
        if (isUserDragging) {
            userScrolledTime = System.currentTimeMillis()
            isAutoScrollPaused = true
        }
    }

    LaunchedEffect(activeIndex, isPlaying, isAutoScrollPaused) {
        if (!isAutoScrollPaused && lines.isNotEmpty() && activeIndex in lines.indices) {
            val safeIndex = LyricsSafety.safeTargetIndex(activeIndex, lines.size) ?: return@LaunchedEffect
            val scrollOffset = when (animationStyle) {
                LyricsAnimation.CINEMATIC_BLUR -> -190
                else -> -180
            }
            try {
                listState.animateScrollToItem(
                    index = safeIndex,
                    scrollOffset = scrollOffset,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            }
        }
    }

    Box(modifier = modifier) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    val fadeHeight = 42.dp.toPx()
                    if (fadeHeight > 0f) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.08f to Color.Black,
                                0.92f to Color.Black,
                                1f to Color.Transparent,
                            ),
                            blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
                        )
                    }
                },
        contentPadding = PaddingValues(
            top = 40.dp,
            bottom = 130.dp,
            start = 12.dp,
            end = 12.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(
            when (animationStyle) {
                LyricsAnimation.CARD_POP -> 16.dp
                else -> 18.dp
            },
        ),
    ) {
        itemsIndexed(lines, key = { index, line -> "$index:${line.timeMs}" }) { index, line ->
            val isActive = index == activeIndex
            val isPast = activeIndex >= 0 && index < activeIndex
            val distance = kotlin.math.abs(index - activeIndex)
            val isLineRtl = remember(line, isOverallRtl) {
                line.isRtl || (isOverallRtl && (line.text.isBlank() || line.text == "♪"))
            }

            // Each profile gets a distinct motion signature. These targets only
            // change when focus changes (except the short onset pulse below), so
            // off-screen/inactive rows never run a permanent animation loop.
            val scaleTarget = when (animationStyle) {
                LyricsAnimation.APPLE_FLUID -> if (isActive) 1.085f else if (distance == 1) 0.99f else 0.975f
                LyricsAnimation.KINETIC_SLIDE -> if (isActive) 1.045f else if (isPast) 0.99f else 0.975f
                LyricsAnimation.CINEMATIC_BLUR -> if (isActive) 1.065f else if (distance == 1) 0.96f else 0.93f
                LyricsAnimation.CARD_POP -> if (isActive) 1.065f else 0.985f
                else -> if (isActive) 1.06f else 0.98f
            }

            val scaleSpec: AnimationSpec<Float> = when (animationStyle) {
                LyricsAnimation.APPLE_FLUID -> spring(
                    dampingRatio = 0.74f,
                    stiffness = Spring.StiffnessMediumLow,
                )
                LyricsAnimation.CARD_POP -> spring(
                    dampingRatio = 0.68f,
                    stiffness = Spring.StiffnessMedium,
                )
                else -> spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium,
                )
            }

            val scale by animateFloatAsState(
                targetValue = scaleTarget,
                animationSpec = scaleSpec,
                label = "lyricScale_$index",
            )

            val onsetElapsedMs = (currentPositionMs - line.timeMs).coerceAtLeast(0L)
            val onsetPhase = (onsetElapsedMs / 520f).coerceIn(0f, 1f)
            val onsetWave = if (isActive && isPlaying && onsetPhase < 1f) {
                kotlin.math.sin(Math.PI.toFloat() * onsetPhase)
            } else 0f
            val pulseScale = when (animationStyle) {
                LyricsAnimation.APPLE_FLUID -> 1f + 0.014f * onsetWave
                else -> 1f
            }

            val rawTranslationXTarget = when (animationStyle) {
                LyricsAnimation.APPLE_FLUID -> when {
                    isActive -> 4f
                    isPast -> 0f
                    else -> -5f
                }
                LyricsAnimation.KINETIC_SLIDE -> when {
                    isActive -> 0f
                    isPast -> 12f
                    else -> -24f
                }
                else -> 0f
            }
            val translationXTarget = if (isLineRtl) -rawTranslationXTarget else rawTranslationXTarget
            val translationX by animateFloatAsState(
                targetValue = translationXTarget,
                animationSpec = when (animationStyle) {
                    LyricsAnimation.KINETIC_SLIDE -> spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
                    LyricsAnimation.APPLE_FLUID -> spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)
                    else -> spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
                },
                label = "lyricTransX_$index",
            )

            val translationYTarget = when (animationStyle) {
                LyricsAnimation.APPLE_FLUID -> when {
                    isActive -> -2f
                    isPast -> -1f
                    else -> 3f
                }
                LyricsAnimation.KINETIC_SLIDE -> if (isActive) -1f else 1f
                LyricsAnimation.CINEMATIC_BLUR -> when {
                    isActive -> 0f
                    isPast -> -10f
                    else -> 10f
                }
                LyricsAnimation.CARD_POP -> if (isActive) -4f else 2f
                else -> 0f
            }
            val translationY by animateFloatAsState(
                targetValue = translationYTarget,
                animationSpec = when (animationStyle) {
                    LyricsAnimation.CINEMATIC_BLUR -> spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessLow)
                    LyricsAnimation.CARD_POP -> spring(dampingRatio = 0.70f, stiffness = Spring.StiffnessMediumLow)
                    else -> spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium)
                },
                label = "lyricTransY_$index",
            )

            val rawRotationTarget = when (animationStyle) {
                LyricsAnimation.KINETIC_SLIDE -> when {
                    isActive -> 0f
                    isPast -> 0.35f
                    else -> -0.65f
                }
                LyricsAnimation.CARD_POP -> when {
                    isActive -> 0f
                    isPast -> -0.35f
                    else -> 0.55f
                }
                else -> 0f
            }
            val rotationTarget = if (isLineRtl) -rawRotationTarget else rawRotationTarget
            val rotation by animateFloatAsState(
                targetValue = rotationTarget,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                label = "lyricRotation_$index",
            )
            val depthRotationTarget = when (animationStyle) {
                LyricsAnimation.CINEMATIC_BLUR -> when {
                    isActive -> 0f
                    isPast -> -1.25f
                    else -> 1.25f
                }
                LyricsAnimation.CARD_POP -> when {
                    isActive -> 0f
                    isPast -> -0.6f
                    else -> 0.8f
                }
                else -> 0f
            }
            val depthRotation by animateFloatAsState(
                targetValue = depthRotationTarget,
                animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
                label = "lyricDepth_$index",
            )

            // Alpha Floor
            val alphaTarget = when (animationStyle) {
                LyricsAnimation.APPLE_FLUID -> if (isActive) 1f else if (distance == 1) 0.66f else if (isPast) 0.48f else 0.48f
                LyricsAnimation.KINETIC_SLIDE -> if (isActive) 1f else if (isPast) 0.48f else 0.48f
                LyricsAnimation.CINEMATIC_BLUR -> if (isActive) 1f else if (distance <= 1) 0.60f else 0.40f
                LyricsAnimation.CARD_POP -> if (isActive) 1f else if (isPast) 0.56f else 0.48f
                else -> if (isActive) 1f else 0.48f
            }
            val alpha by animateFloatAsState(
                targetValue = alphaTarget,
                animationSpec = tween(160),
                label = "lyricAlpha_$index",
            )

            val isDarkTheme = LocalIsDarkTheme.current
            val isPitchBlackLyrics = com.lastwave.app.ui.theme.LocalPitchBlackOled.current
            val supportsHdrLyrics = com.lastwave.app.ui.theme.LocalDisplayOptics.current.supportsHdr && !isPitchBlackLyrics
            val interactiveColor = com.lastwave.app.ui.theme.fusion.HarmoniousPrismMath.extendedLuminanceColor(
                base = MaterialTheme.colorScheme.primary,
                headroomBoost = 1.38f,
                supportsHdr = supportsHdrLyrics,
            )
            val textColor by animateColorAsState(
                targetValue = if (isActive) {
                    val rawActive = when {
                        liquidGlass -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                    if (supportsHdrLyrics && isDarkTheme) {
                        com.lastwave.app.ui.theme.fusion.HarmoniousPrismMath.extendedLuminanceColor(
                            base = rawActive,
                            headroomBoost = 1.32f,
                            supportsHdr = true,
                        )
                    } else {
                        rawActive
                    }
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                animationSpec = tween(140),
                label = "lyricColor_$index",
            )

            val isSinger2 = remember(line.text) {
                val t = line.text.lowercase()
                t.startsWith("[singer 2]:") || t.contains("[Singer 2]:") || t.startsWith("[2]:") || t.startsWith("v:2") || t.contains("(singer 2)")
            }
            val lineLayoutDirection = if (isLineRtl || isSinger2) LayoutDirection.Rtl else LayoutDirection.Ltr
            val blurDp = when {
                animationStyle != LyricsAnimation.CINEMATIC_BLUR -> 0.dp
                isActive -> 0.dp
                distance == 1 -> 2.5.dp
                else -> 5.dp
            }
            CompositionLocalProvider(LocalLayoutDirection provides lineLayoutDirection) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            scaleX = scale * pulseScale
                            scaleY = scale * pulseScale
                            this.alpha = alpha
                            this.translationX = translationX * density
                            this.translationY = translationY * density
                            rotationZ = rotation
                            rotationX = depthRotation
                            if (depthRotation != 0f) cameraDistance = 24f * density
                        }
                        .then(
                            if (blurDp > 0.dp && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                Modifier.blur(blurDp)
                            } else Modifier
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            isAutoScrollPaused = false
                            onSeek(line.timeMs)
                        }
                        .then(
                            if (animationStyle == LyricsAnimation.CARD_POP && isActive) {
                                Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDarkTheme) 0.28f else 0.42f))
                                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                                    .padding(16.dp)
                            } else {
                                Modifier.padding(
                                    horizontal = if (animationStyle == LyricsAnimation.CARD_POP) 16.dp else 12.dp,
                                    vertical = if (isActive) 10.dp else 8.dp,
                                )
                            }
                        ),
                ) {
                    if (animationStyle == LyricsAnimation.KINETIC_SLIDE && isActive) {
                        Box(
                            modifier = Modifier
                                .size(3.dp, 28.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.primary)
                                .align(Alignment.CenterStart),
                        )
                    }
                    val fontStyle = if (isActive) {
                        MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = if (animationStyle == LyricsAnimation.APPLE_FLUID) FontWeight.Black else FontWeight.ExtraBold,
                            letterSpacing = (-0.3).sp,
                            lineHeight = if (animationStyle == LyricsAnimation.APPLE_FLUID) 38.sp else 34.sp,
                        )
                    } else {
                        MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 30.sp,
                        )
                    }

                    val romaji = remember(line.text, line.transliteration) {
                        com.lastwave.app.data.lyrics.OfflineRomanizer.sanitizeTransliteration(line.text, line.transliteration)
                    }

                    Column {
                        WordByWordLyricLine(
                            line = line,
                            currentPositionMs = currentPositionMs,
                            isActive = isActive,
                            activeColor = textColor,
                            inactiveColor = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface,
                            liquidGlass = liquidGlass,
                            accentColor = interactiveColor,
                            animationStyle = animationStyle,
                            fontStyle = fontStyle,
                            isRtl = isLineRtl,
                        )
                        if (showPhonetic && !romaji.isNullOrBlank()) {
                            Spacer(Modifier.height(2.dp))
                            val romajiColor = when {
                                isActive && animationStyle == LyricsAnimation.CARD_POP -> if (isDarkTheme) Color.White.copy(alpha = 0.82f) else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                isActive -> MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.60f)
                            }
                            Text(
                                text = romaji,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.sp,
                                ),
                                color = romajiColor,
                            )
                        }
                    }
                }
            }
        }
    }

        AnimatedVisibility(
            visible = isAutoScrollPaused && activeIndex in lines.indices,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it }),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 20.dp),
        ) {
            Surface(
                onClick = {
                    isAutoScrollPaused = false
                },
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(
                        "Resume auto-scroll",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordByWordLyricLine(
    line: LyricLine,
    currentPositionMs: Long,
    isActive: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    liquidGlass: Boolean,
    accentColor: Color,
    animationStyle: LyricsAnimation,
    fontStyle: TextStyle,
    isRtl: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val lineLayoutDirection = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides lineLayoutDirection) {
        if (!line.hasSyllables || !isActive) {
            Column(
                modifier = modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start,
            ) {
                Text(
                    text = line.text.ifBlank { "♪" },
                    style = fontStyle,
                    color = if (isActive) activeColor else inactiveColor,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.fillMaxWidth(),
                )
                val safeTranslit = remember(line.text, line.transliteration) {
                    com.lastwave.app.data.lyrics.OfflineRomanizer.sanitizeTransliteration(line.text, line.transliteration)
                }
                if (!safeTranslit.isNullOrBlank() && isActive) {
                    val transliterationRtl = isRtlText(safeTranslit)
                    CompositionLocalProvider(
                        LocalLayoutDirection provides if (transliterationRtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
                    ) {
                        Text(
                            text = safeTranslit,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.2.sp,
                            ),
                            color = activeColor.copy(alpha = 0.72f),
                            textAlign = TextAlign.Start,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 3.dp),
                        )
                    }
                }
            }
            return@CompositionLocalProvider
        }

        Column(
            modifier = modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Start,
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.Start,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth(),
            ) {
                // Providers store each word trimmed — without a visual
                // separator FlowRow renders "Allthatglittersisgold". The
                // space is display-only (no timing change). Skip it for
                // spaceless (CJK) lines and when a provider already kept
                // spacing (e.g. Kugou KRC trailing spaces).
                val needsSpacing = line.text.contains(' ') || line.text.contains('\u00A0')
                line.syllables.forEachIndexed { sIndex, syllable ->
                    val sylStart = syllable.timeMs
                    val sylEnd = syllable.timeMs + syllable.durationMs
                    val isSyllableActive = currentPositionMs in sylStart until sylEnd
                    val isSyllablePast = currentPositionMs >= sylEnd
                    val nextSyllable = line.syllables.getOrNull(sIndex + 1)
                    val separator = if (needsSpacing &&
                        sIndex < line.syllables.lastIndex &&
                        !syllable.text.endsWith(' ') &&
                        !syllable.text.endsWith('\u00A0') &&
                        (nextSyllable == null || (!nextSyllable.text.startsWith(' ') && !nextSyllable.text.startsWith('\u00A0')))
                    ) " " else ""
                    val displayText = syllable.text + separator

                    val sylScaleTarget = if (isSyllableActive) {
                        when (animationStyle) {
                            LyricsAnimation.APPLE_FLUID -> 1.08f
                            LyricsAnimation.KINETIC_SLIDE -> 1.07f
                            LyricsAnimation.CINEMATIC_BLUR -> 1.05f
                            LyricsAnimation.CARD_POP -> 1.07f
                            else -> 1.06f
                        }
                    } else 1f
                    val sylScale by animateFloatAsState(
                        targetValue = sylScaleTarget,
                        animationSpec = when (animationStyle) {
                            LyricsAnimation.APPLE_FLUID -> spring(
                                dampingRatio = 0.72f,
                                stiffness = Spring.StiffnessMediumLow,
                            )
                            else -> spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
                        },
                        label = "sylScale_${sIndex}",
                    )

                    val sylLiftTarget = if (isSyllableActive) {
                        when (animationStyle) {
                            LyricsAnimation.CARD_POP -> -3f
                            LyricsAnimation.APPLE_FLUID, LyricsAnimation.KINETIC_SLIDE -> -2f
                            LyricsAnimation.CINEMATIC_BLUR -> -1f
                            else -> -2f
                        }
                    } else 0f
                    val sylLift by animateFloatAsState(
                        targetValue = sylLiftTarget,
                        animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMediumLow),
                        label = "sylLift_${sIndex}",
                    )

                    val sylAlphaTarget = when {
                        isSyllableActive -> 1f
                        isSyllablePast -> 0.96f
                        else -> when (animationStyle) {
                            LyricsAnimation.CINEMATIC_BLUR -> 0.28f
                            else -> 0.40f
                        }
                    }
                    val sylAlpha by animateFloatAsState(
                        targetValue = sylAlphaTarget,
                        animationSpec = tween(60),
                        label = "sylAlpha_${sIndex}",
                    )

                    val sylColor by animateColorAsState(
                        targetValue = when {
                            isSyllableActive -> if (liquidGlass) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                accentColor
                            }
                            isSyllablePast -> activeColor
                            else -> inactiveColor.copy(alpha = 0.40f)
                        },
                        animationSpec = tween(80),
                        label = "sylColor_${sIndex}",
                    )

                    Text(
                        text = displayText,
                        style = fontStyle,
                        color = sylColor,
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = sylScale
                                scaleY = sylScale
                                translationY = sylLift * density
                                alpha = sylAlpha
                            },
                    )
                }
            }

            val safeTranslitActive = remember(line.text, line.transliteration) {
                com.lastwave.app.data.lyrics.OfflineRomanizer.sanitizeTransliteration(line.text, line.transliteration)
            }
            if (!safeTranslitActive.isNullOrBlank()) {
                val transliterationRtl = isRtlText(safeTranslitActive)
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (transliterationRtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
                ) {
                    Text(
                        text = safeTranslitActive,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.2.sp,
                        ),
                        color = activeColor.copy(alpha = 0.76f),
                        textAlign = TextAlign.Start,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PlainLyricsView(
    plainLyrics: String,
    modifier: Modifier = Modifier,
) {
    val isRtl = remember(plainLyrics) { isRtlText(plainLyrics) }
    val layoutDirection = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        val scrollState = rememberScrollState()
        Column(
            modifier = modifier
                .verticalScroll(scrollState)
                .padding(top = 24.dp, bottom = 90.dp, start = 16.dp, end = 16.dp),
        ) {
            Row(
                modifier = Modifier.padding(bottom = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    Icons.Filled.SyncDisabled,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    "Lyrics not time-synced",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(
                text = plainLyrics,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 19.sp,
                    lineHeight = 32.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.1.sp,
                ),
                textAlign = TextAlign.Start,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.94f),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun EmptyLyricsView(
    isInstrumental: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(horizontal = 32.dp),
        ) {
            Icon(
                imageVector = if (isInstrumental) Icons.Filled.MusicOff else Icons.Filled.Lyrics,
                contentDescription = null,
                modifier = Modifier.size(42.dp),
                tint = MaterialTheme.colorScheme.primary,
            )

            Text(
                text = if (isInstrumental) "Instrumental Vibe" else "Ghost town — zero lyrics yet",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
                text = if (isInstrumental) {
                    "This track has no vocal lyrics."
                } else {
                    "No synced lyrics found for this track."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            if (!isInstrumental) {
                Spacer(Modifier.height(6.dp))
                TextButton(
                    onClick = onRetry,
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Try again")
                }
            }
        }
    }
}

@Composable
private fun LyricsPlaybackControls(
    state: MusicPlayerState,
    currentPositionMs: Long,
    totalDurationMs: Long,
    player: MusicPlayer,
    wavySeekbarEnabled: Boolean = true,
    onToggleFullscreen: (() -> Unit)? = null,
    onOpenLyricCard: (() -> Unit)? = null,
    isFullscreen: Boolean = false,
    forceLightControlIcons: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val isDarkOrOled = forceLightControlIcons || LocalIsDarkTheme.current || com.lastwave.app.ui.theme.LocalPitchBlackOled.current
    val controlIconTint = if (isDarkOrOled) Color.White else MaterialTheme.colorScheme.onSurface
    // This Column performs layout only. It intentionally draws no container.
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (onToggleFullscreen != null || onOpenLyricCard != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onOpenLyricCard != null) {
                    val shareInteraction = remember { MutableInteractionSource() }
                    val isSharePressed by shareInteraction.collectIsPressedAsState()
                    val shareScale by animateFloatAsState(
                        targetValue = if (isSharePressed) 0.82f else 1.0f,
                        animationSpec = ExpressiveMotion.spatialSpring(),
                        label = "shareCardScale",
                    )
                    LiquidGlassSurface(
                        glassModifier = Modifier.liquidGlassChrome(CircleShape, LocalLiquidGlass.current),
                        onClick = onOpenLyricCard,
                        interactionSource = shareInteraction,
                        shape = CircleShape,
                        color = liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.40f)),
                        contentColor = MaterialTheme.colorScheme.primary,
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .size(46.dp)
                            .graphicsLayer {
                                scaleX = shareScale
                                scaleY = shareScale
                            },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Filled.FormatQuote,
                                contentDescription = "Share Lyric Card",
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                }

                if (onToggleFullscreen != null) {
                    val playerInteraction = remember { MutableInteractionSource() }
                    val isPlayerPressed by playerInteraction.collectIsPressedAsState()
                    val playerScale by animateFloatAsState(
                        targetValue = if (isPlayerPressed) 0.82f else 1.0f,
                        animationSpec = ExpressiveMotion.spatialSpring(),
                        label = "playerTabScale",
                    )
                    LiquidGlassSurface(
                        glassModifier = Modifier.liquidGlassChrome(CircleShape, LocalLiquidGlass.current),
                        onClick = onToggleFullscreen,
                        interactionSource = playerInteraction,
                        shape = CircleShape,
                        color = liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.40f)),
                        contentColor = MaterialTheme.colorScheme.primary,
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .size(46.dp)
                            .graphicsLayer {
                                scaleX = playerScale
                                scaleY = playerScale
                            },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                                contentDescription = if (isFullscreen) "Exit fullscreen lyrics" else "Fullscreen lyrics",
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }
            }
        }

        if (isFullscreen) return@Column

        var dragging by remember { mutableStateOf(false) }
        var dragValue by remember { mutableFloatStateOf(0f) }
        val end = totalDurationMs.coerceAtLeast(1).toFloat()
        val shown = if (dragging) dragValue else currentPositionMs.coerceIn(0, totalDurationMs.coerceAtLeast(0)).toFloat()

        if (wavySeekbarEnabled) {
            WavySeekBar(
                positionMs = currentPositionMs,
                durationMs = totalDurationMs,
                isPlaying = state.isPlaying,
                onSeek = player::seekTo,
                isTranslucent = false,
                trackKey = state.current?.let { it.videoId ?: "${it.artist}|${it.title}" },
                showTimeLabels = false,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            PlayerProgressSlider(
                value = shown.coerceIn(0f, end),
                onValueChange = { dragging = true; dragValue = it },
                onValueChangeFinished = { player.seekTo(dragValue.toLong()); dragging = false },
                valueRange = 0f..end,
                enabled = totalDurationMs > 0,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                formatTime(shown.toLong()),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.94f),
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        com.lastwave.app.ui.common.ExpressiveHaptics.thud(view)
                        player.previous()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .liquidGlassChrome(CircleShape, LocalLiquidGlass.current)
                        .clip(CircleShape)
                        .background(liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.40f))),
                ) {
                    Icon(
                        com.lastwave.app.ui.common.LastXWaveIcons.SkipPrevious,
                        "Previous",
                        Modifier.size(24.dp),
                        tint = controlIconTint,
                    )
                }

                LiquidGlassSurface(
                    glassModifier = Modifier.liquidGlassChrome(CircleShape, LocalLiquidGlass.current),
                    onClick = {
                        com.lastwave.app.ui.common.ExpressiveHaptics.confirm(view)
                        player.togglePlayPause()
                    },
                    shape = CircleShape,
                    color = liquidGlassContainerColor(MaterialTheme.colorScheme.primary.copy(alpha = 0.90f)),
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    modifier = Modifier.size(56.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (state.isBuffering) {
                            ExpressiveInlineLoadingIndicator(
                                size = 22.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.5.dp,
                            )
                        } else {
                            AnimatedPlayPauseIcon(
                                isPlaying = state.isPlaying,
                                modifier = Modifier.size(28.dp),
                                tint = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                }

                IconButton(
                    onClick = {
                        com.lastwave.app.ui.common.ExpressiveHaptics.thud(view)
                        player.next()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .liquidGlassChrome(CircleShape, LocalLiquidGlass.current)
                        .clip(CircleShape)
                        .background(liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.40f))),
                ) {
                    Icon(
                        com.lastwave.app.ui.common.LastXWaveIcons.SkipNext,
                        "Next",
                        Modifier.size(24.dp),
                        tint = controlIconTint,
                    )
                }
            }

            Text(
                "−${formatTime((totalDurationMs - shown.toLong()).coerceAtLeast(0))}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.94f),
            )
        }
    }
}
