package com.lastwave.app.ui.player

import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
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
import com.lastwave.app.ui.common.ExpressiveMotion
import com.lastwave.app.ui.theme.LiquidGlassSurface
import com.lastwave.app.ui.theme.LocalLiquidGlass
import com.lastwave.app.ui.theme.liquidGlassChrome
import com.lastwave.app.ui.theme.liquidGlassContainerColor
import kotlinx.coroutines.CancellationException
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
    onRetry: () -> Unit,
    onToggleFullscreen: (() -> Unit)? = null,
    isFullscreen: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val track = state.current ?: return
    val liquidGlass = LocalLiquidGlass.current

    // High-frequency live progress stream
    val progress by (progressState ?: player.progressState).collectAsStateWithLifecycle(
        initialValue = PlaybackProgressState(positionMs = state.positionMs, durationMs = state.durationMs),
    )

    // High-precision frame-level monotonic position clock for 60/120fps bit-perfect vocal sync
    var smoothedPositionMs by remember(track.videoId) { mutableLongStateOf(progress.positionMs) }
    var basePositionMs by remember(track.videoId) { mutableLongStateOf(progress.positionMs) }
    var lastSyncTime by remember(track.videoId) { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    LaunchedEffect(progress.positionMs, state.isPlaying) {
        basePositionMs = progress.positionMs
        lastSyncTime = SystemClock.elapsedRealtime()
        smoothedPositionMs = progress.positionMs
    }

    LaunchedEffect(state.isPlaying) {
        if (!state.isPlaying) {
            smoothedPositionMs = progress.positionMs
            return@LaunchedEffect
        }
        while (isActive) {
            withFrameMillis {
                val elapsed = SystemClock.elapsedRealtime() - lastSyncTime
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
                .fillMaxWidth()
                .weight(1f),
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
                        val totalDurationMs = if (progress.durationMs > 0) progress.durationMs else state.durationMs
                        SyncedLyricsList(
                            lines = targetState.lines,
                            currentPositionMs = smoothedPositionMs,
                            totalDurationMs = totalDurationMs,
                            isPlaying = state.isPlaying,
                            onSeek = { lineTimeMs ->
                                val safeMs = LyricsSafety.safeSeekPositionMs(lineTimeMs, totalDurationMs)
                                player.seekTo(safeMs)
                            },
                            animationStyle = lyricsAnimation,
                            liquidGlass = liquidGlass,
                            modifier = Modifier.fillMaxSize(),
                        )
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
                onDismiss = { showLyricCardSheet = false },
            )
        }

        LyricsPlaybackControls(
            state = state,
            currentPositionMs = smoothedPositionMs,
            totalDurationMs = if (progress.durationMs > 0) progress.durationMs else state.durationMs,
            player = player,
            wavySeekbarEnabled = wavySeekbarEnabled,
            onToggleFullscreen = onToggleFullscreen,
            onOpenLyricCard = { showLyricCardSheet = true },
            isFullscreen = isFullscreen,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp, top = 6.dp),
        )
    }
}

@Composable
private fun SyncedLyricsList(
    lines: List<LyricLine>,
    currentPositionMs: Long,
    totalDurationMs: Long,
    isPlaying: Boolean,
    onSeek: (Long) -> Unit,
    animationStyle: LyricsAnimation,
    liquidGlass: Boolean,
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

    if (listState.isScrollInProgress) {
        userScrolledTime = System.currentTimeMillis()
        isAutoScrollPaused = true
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
            modifier = Modifier.fillMaxSize(),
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

                val scaleTarget = when (animationStyle) {
                    LyricsAnimation.APPLE_FLUID -> if (isActive) 1.085f else if (distance == 1) 0.99f else 0.975f
                    LyricsAnimation.KINETIC_SLIDE -> if (isActive) 1.045f else if (isPast) 0.99f else 0.975f
                    LyricsAnimation.CINEMATIC_BLUR -> if (isActive) 1.065f else if (distance == 1) 0.96f else 0.93f
                    LyricsAnimation.CARD_POP -> if (isActive) 1.065f else 0.985f
                }

                val scaleSpec: AnimationSpec<Float> = when (animationStyle) {
                    LyricsAnimation.APPLE_FLUID -> spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMediumLow)
                    LyricsAnimation.CARD_POP -> spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium)
                    else -> spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
                }

                val scale by animateFloatAsState(targetValue = scaleTarget, animationSpec = scaleSpec, label = "lyricScale_$index")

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
                }
                val translationY by animateFloatAsState(
                    targetValue = translationYTarget,
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                    label = "lyricTransY_$index",
                )

                val depthRotationTarget = when (animationStyle) {
                    LyricsAnimation.CINEMATIC_BLUR -> when {
                        isActive -> 0f
                        isPast -> 1.8f
                        else -> -2.2f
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

                val alphaTarget = when (animationStyle) {
                    LyricsAnimation.APPLE_FLUID -> if (isActive) 1f else if (distance == 1) 0.64f else if (isPast) 0.50f else 0.43f
                    LyricsAnimation.KINETIC_SLIDE -> if (isActive) 1f else if (isPast) 0.54f else 0.42f
                    LyricsAnimation.CINEMATIC_BLUR -> if (isActive) 1f else if (distance <= 1) 0.58f else 0.28f
                    LyricsAnimation.CARD_POP -> if (isActive) 1f else if (isPast) 0.62f else 0.48f
                }
                val alpha by animateFloatAsState(
                    targetValue = alphaTarget,
                    animationSpec = tween(160),
                    label = "lyricAlpha_$index",
                )

                val interactiveColor = MaterialTheme.colorScheme.primary
                val textColor by animateColorAsState(
                    targetValue = if (isActive) {
                        when {
                            liquidGlass -> MaterialTheme.colorScheme.onSurface
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha)
                    },
                    animationSpec = tween(180),
                    label = "lyricTextColor_$index",
                )

                Surface(
                    onClick = {
                        isAutoScrollPaused = false
                        val safeMs = LyricsSafety.safeSeekPositionMs(line.timeMs, totalDurationMs)
                        onSeek(safeMs)
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            scaleX = scale * pulseScale
                            scaleY = scale * pulseScale
                            this.translationX = translationX
                            this.translationY = translationY
                            rotationX = depthRotation
                            this.alpha = alpha
                        }
                        .padding(
                            horizontal = if (animationStyle == LyricsAnimation.CARD_POP) 16.dp else 12.dp,
                            vertical = if (isActive) 10.dp else 8.dp,
                        ),
                ) {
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

                    WordByWordLyricLine(
                        line = line,
                        currentPositionMs = currentPositionMs,
                        isActive = isActive,
                        activeColor = textColor,
                        inactiveColor = MaterialTheme.colorScheme.onSurface,
                        liquidGlass = liquidGlass,
                        accentColor = interactiveColor,
                        animationStyle = animationStyle,
                        fontStyle = fontStyle,
                        isRtl = isLineRtl,
                    )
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
                    text = line.text,
                    style = fontStyle,
                    color = activeColor,
                    textAlign = if (isRtl) TextAlign.Right else TextAlign.Left,
                )
                if (!line.transliteration.isNullOrBlank()) {
                    Text(
                        text = line.transliteration,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = activeColor.copy(alpha = 0.72f),
                        ),
                        textAlign = if (isRtl) TextAlign.Right else TextAlign.Left,
                    )
                }
            }
        } else {
            Column(
                modifier = modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start,
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.Start,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    line.syllables.forEach { syllable ->
                        val wordOnset = syllable.timeMs
                        val wordEnd = wordOnset + syllable.durationMs
                        val isWordActive = currentPositionMs >= wordOnset
                        val wordProgress = if (currentPositionMs in wordOnset..wordEnd && syllable.durationMs > 0) {
                            ((currentPositionMs - wordOnset).toFloat() / syllable.durationMs.toFloat()).coerceIn(0f, 1f)
                        } else if (currentPositionMs > wordEnd) 1f else 0f

                        val wordColor = if (isWordActive) {
                            activeColor
                        } else {
                            inactiveColor.copy(alpha = 0.45f)
                        }

                        Text(
                            text = syllable.text,
                            style = fontStyle,
                            color = wordColor,
                            modifier = Modifier
                                .graphicsLayer {
                                    if (isWordActive && wordProgress < 1f) {
                                        val pulse = kotlin.math.sin(Math.PI * wordProgress).toFloat()
                                        scaleX = 1f + 0.04f * pulse
                                        scaleY = 1f + 0.04f * pulse
                                    }
                                }
                                .padding(end = 4.dp),
                        )
                    }
                }
                if (!line.transliteration.isNullOrBlank()) {
                    Text(
                        text = line.transliteration,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = activeColor.copy(alpha = 0.72f),
                        ),
                        textAlign = if (isRtl) TextAlign.Right else TextAlign.Left,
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
    Box(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
    ) {
        Text(
            text = plainLyrics,
            style = MaterialTheme.typography.bodyLarge.copy(
                lineHeight = 28.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun EmptyLyricsView(
    isInstrumental: Boolean,
    onRetry: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(24.dp),
        ) {
            Icon(
                imageVector = if (isInstrumental) Icons.Filled.MusicNote else Icons.Filled.SyncDisabled,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = if (isInstrumental) "Instrumental Track" else "No synced lyrics available",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!isInstrumental) {
                TextButton(onClick = onRetry) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Retry Search")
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
    wavySeekbarEnabled: Boolean,
    onToggleFullscreen: (() -> Unit)?,
    onOpenLyricCard: () -> Unit,
    isFullscreen: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(onClick = onOpenLyricCard) {
                    Icon(Icons.Filled.FormatQuote, contentDescription = "Share Lyric Card")
                }
                if (onToggleFullscreen != null) {
                    IconButton(onClick = onToggleFullscreen) {
                        Icon(
                            imageVector = if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                            contentDescription = "Toggle Fullscreen",
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                IconButton(onClick = { player.previous() }) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous Track")
                }
                IconButton(
                    onClick = {
                        if (state.isPlaying) player.pause() else player.resume()
                    },
                ) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Filled.MusicOff else Icons.Filled.Lyrics,
                        contentDescription = if (state.isPlaying) "Pause" else "Play",
                    )
                }
                IconButton(onClick = { player.next() }) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "Next Track")
                }
            }
        }
    }
}
