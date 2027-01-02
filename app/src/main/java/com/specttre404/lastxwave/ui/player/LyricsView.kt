package com.specttre404.lastxwave.ui.player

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
import com.specttre404.lastxwave.ui.theme.LocalIsDarkTheme
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import com.specttre404.lastxwave.data.lyrics.LocalLyricsParserAndEditor
import com.specttre404.lastxwave.data.lyrics.LyricsEnhancements
import com.specttre404.lastxwave.data.metadata.ScopedStorageTagWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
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
import com.specttre404.lastxwave.ui.theme.fusion.LiquidGlassSurface
import com.specttre404.lastxwave.ui.theme.fusion.liquidGlassChrome
import com.specttre404.lastxwave.ui.theme.fusion.liquidGlassContainerColor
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
import com.specttre404.lastxwave.data.local.LyricsAnimation
import com.specttre404.lastxwave.data.lyrics.LyricLine
import com.specttre404.lastxwave.data.lyrics.isRtlText
import com.specttre404.lastxwave.playback.MusicPlayer
import com.specttre404.lastxwave.playback.MusicPlayerState
import com.specttre404.lastxwave.playback.PlaybackProgressState
import com.specttre404.lastxwave.ui.common.ExpressiveInlineLoadingIndicator
import com.specttre404.lastxwave.ui.theme.fusion.ExpressiveMotion
import com.specttre404.lastxwave.ui.theme.fusion.LocalLiquidGlass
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

    fun safeSeekPositionMs(lineTimeMs: Long, durationMs: Long, manualOffsetMs: Long = 0L): Long {
        if (durationMs <= 0L) return 0L
        return LyricsEnhancements.computeSeekPositionWithOffset(lineTimeMs, manualOffsetMs, durationMs)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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
    savedSyncOffsetsJson: String = "",
    lyricsFontSizeScale: Float = 1.0f,
    lyricsFontWeight: String = "bold",
    lyricsAlignment: String = "center",
    lyricsBlurInactiveLines: Boolean = false,
    onSaveSyncOffset: (trackId: String, offsetMs: Long) -> Unit = { _, _ -> },
    onUpdateLyricsStyle: (sizeScale: Float, weight: String, align: String, blurInactive: Boolean) -> Unit = { _, _, _, _ -> },
    onOverrideLyrics: (LyricsUiState.Success) -> Unit = {},
    onToggleTranslation: (() -> Unit)? = null,
    onTogglePhonetic: (() -> Unit)? = null,
    onRetry: () -> Unit = {},
    onToggleFullscreen: (() -> Unit)? = null,
    isFullscreen: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val track = state.current ?: return
    val trackKey = track.videoId ?: "${track.artist}|${track.title}"
    val liquidGlass = LocalLiquidGlass.current
    val view = LocalView.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val savedOffsetForTrack = remember(trackKey, savedSyncOffsetsJson) {
        LyricsEnhancements.decodeSyncOffsets(savedSyncOffsetsJson)[trackKey] ?: 0L
    }

    // High-frequency live progress stream
    val progress by (progressState ?: player.progressState).collectAsStateWithLifecycle(
        initialValue = PlaybackProgressState(positionMs = state.positionMs, durationMs = state.durationMs),
    )

    // High-precision frame-level monotonic position clock for 60/120fps bit-perfect vocal sync
    var smoothedPositionMs by remember(track.videoId) { mutableLongStateOf(progress.positionMs) }
    var basePositionMs by remember(track.videoId) { mutableLongStateOf(progress.positionMs) }
    var lastSyncTime by remember(track.videoId) { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var manualSyncOffsetMs by remember(trackKey, savedOffsetForTrack) { mutableLongStateOf(savedOffsetForTrack) }
    val effectivePositionMs = (smoothedPositionMs + manualSyncOffsetMs).coerceAtLeast(0L)

    var showStyleSheet by remember { mutableStateOf(false) }
    var showEditSheet by remember { mutableStateOf(false) }
    var selectedLineIndices by remember(trackKey) { mutableStateOf(emptySet<Int>()) }
    var preselectedCardLines by remember { mutableStateOf<List<String>>(emptyList()) }
    var showLyricCardSheet by remember { mutableStateOf(false) }

    val localLyricsPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val parsed = withContext(Dispatchers.IO) {
                    LocalLyricsParserAndEditor.importFromUri(context, uri, trackKey)
                }
                if (parsed.isNotEmpty()) {
                    val lyricLines = parsed.map { p ->
                        LyricLine(
                            timeMs = p.timestampMs,
                            durationMs = ((p.endMs ?: p.timestampMs) - p.timestampMs).coerceAtLeast(0L),
                            text = p.text,
                        )
                    }
                    onOverrideLyrics(
                        LyricsUiState.Success(
                            lines = lyricLines,
                            isSynced = lyricLines.any { it.timeMs > 0L },
                            isWordSynced = false,
                            plainLyrics = lyricLines.joinToString("\n") { it.text },
                            source = "Local File",
                        ),
                    )
                    android.widget.Toast.makeText(context, "Loaded ${lyricLines.size} local lyric lines", android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    android.widget.Toast.makeText(context, "Couldn't read .lrc / .ttml lines", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    LaunchedEffect(trackKey) {
        val cached = withContext(Dispatchers.IO) {
            LocalLyricsParserAndEditor.loadCustomLyrics(context, trackKey)
        }
        if (cached.isNotEmpty()) {
            val lyricLines = cached.map { p ->
                LyricLine(
                    timeMs = p.timestampMs,
                    durationMs = ((p.endMs ?: p.timestampMs) - p.timestampMs).coerceAtLeast(0L),
                    text = p.text,
                )
            }
            onOverrideLyrics(
                LyricsUiState.Success(
                    lines = lyricLines,
                    isSynced = lyricLines.any { it.timeMs > 0L },
                    plainLyrics = lyricLines.joinToString("\n") { it.text },
                    source = "Local Edit",
                ),
            )
        }
    }

    LaunchedEffect(progress.positionMs, state.isPlaying) {
        basePositionMs = progress.positionMs
        lastSyncTime = SystemClock.elapsedRealtime()
        smoothedPositionMs = progress.positionMs
    }

    val reducedMotionClock = com.specttre404.lastxwave.ui.theme.LocalReducedMotion.current
    LaunchedEffect(state.isPlaying, state.isBuffering, state.speed, reducedMotionClock) {
        if (!state.isPlaying || state.isBuffering || reducedMotionClock) return@LaunchedEffect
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
                                        .padding(top = 6.dp, start = 16.dp, end = 16.dp, bottom = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    item {
                                        Surface(
                                            onClick = {
                                                com.specttre404.lastxwave.ui.common.ExpressiveHaptics.tick(view)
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
                                                onSaveSyncOffset(trackKey, manualSyncOffsetMs)
                                            },
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        ) {
                                            Text(
                                                text = if (manualSyncOffsetMs == 0L) "SYNC • 0ms" else "SYNC • ${if (manualSyncOffsetMs > 0) "+" else ""}${manualSyncOffsetMs}ms",
                                                style = com.specttre404.lastxwave.ui.theme.TabularNumericStyle,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            )
                                        }
                                    }
                                    item {
                                        Surface(
                                            onClick = {
                                                com.specttre404.lastxwave.ui.common.ExpressiveHaptics.tick(view)
                                                showStyleSheet = true
                                            },
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = MaterialTheme.colorScheme.onSurface,
                                        ) {
                                            Text(
                                                text = "Style",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            )
                                        }
                                    }
                                    item {
                                        Surface(
                                            onClick = {
                                                com.specttre404.lastxwave.ui.common.ExpressiveHaptics.tick(view)
                                                localLyricsPicker.launch(arrayOf("*/*"))
                                            },
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = MaterialTheme.colorScheme.onSurface,
                                        ) {
                                            Text(
                                                text = "Import",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            )
                                        }
                                    }
                                    item {
                                        Surface(
                                            onClick = {
                                                com.specttre404.lastxwave.ui.common.ExpressiveHaptics.tick(view)
                                                showEditSheet = true
                                            },
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = MaterialTheme.colorScheme.onSurface,
                                        ) {
                                            Text(
                                                text = "Edit",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            )
                                        }
                                    }
                                    item {
                                        Surface(
                                            onClick = {
                                                com.specttre404.lastxwave.ui.common.ExpressiveHaptics.tick(view)
                                                onTogglePhonetic?.invoke()
                                            },
                                            shape = CircleShape,
                                            color = if (showPhonetic) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = if (showPhonetic) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        ) {
                                            Text(
                                                text = "Romanize",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false,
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
                                                text = "Fluid Karaoke",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            )
                                        }
                                    }
                                }

                                when (lyricsAnimation) {
                                    com.specttre404.lastxwave.data.local.LyricsAnimation.CONSTELLATIONS -> {
                                        ConstellationsLyricsView(
                                            lines = targetState.lines,
                                            currentPositionMs = effectivePositionMs,
                                            isPlaying = state.isPlaying,
                                            onSeek = { lineTimeMs ->
                                                val totalDurationMs = if (progress.durationMs > 0) progress.durationMs else state.durationMs
                                                val safeMs = LyricsSafety.safeSeekPositionMs(lineTimeMs, totalDurationMs, manualSyncOffsetMs)
                                                com.specttre404.lastxwave.ui.common.ExpressiveHaptics.detent(view)
                                                player.seekTo(safeMs)
                                            },
                                            modifier = Modifier.weight(1f).fillMaxWidth(),
                                        )
                                    }
                                    com.specttre404.lastxwave.data.local.LyricsAnimation.INK_PATH -> {
                                        InkPathLyricsView(
                                            lines = targetState.lines,
                                            currentPositionMs = effectivePositionMs,
                                            isPlaying = state.isPlaying,
                                            onSeek = { lineTimeMs ->
                                                val totalDurationMs = if (progress.durationMs > 0) progress.durationMs else state.durationMs
                                                val safeMs = LyricsSafety.safeSeekPositionMs(lineTimeMs, totalDurationMs, manualSyncOffsetMs)
                                                com.specttre404.lastxwave.ui.common.ExpressiveHaptics.detent(view)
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
                                                val safeMs = LyricsSafety.safeSeekPositionMs(lineTimeMs, totalDurationMs, manualSyncOffsetMs)
                                                com.specttre404.lastxwave.ui.common.ExpressiveHaptics.detent(view)
                                                player.seekTo(safeMs)
                                            },
                                            animationStyle = lyricsAnimation,
                                            liquidGlass = liquidGlass,
                                            showPhonetic = showPhonetic,
                                            showTranslation = showTranslation,
                                            fontSizeScale = lyricsFontSizeScale,
                                            fontWeightName = lyricsFontWeight,
                                            alignmentName = lyricsAlignment,
                                            blurInactiveLines = lyricsBlurInactiveLines,
                                            selectedIndices = selectedLineIndices,
                                            onToggleSelectLine = { idx ->
                                                com.specttre404.lastxwave.ui.common.ExpressiveHaptics.tick(view)
                                                selectedLineIndices = when {
                                                    idx in selectedLineIndices -> selectedLineIndices - idx
                                                    selectedLineIndices.size < 6 -> selectedLineIndices + idx
                                                    else -> selectedLineIndices
                                                }
                                            },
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

        // Multi-line selection floating action bar
        AnimatedVisibility(visible = selectedLineIndices.isNotEmpty() && lyricsState is LyricsUiState.Success) {
            val activeLines = (lyricsState as? LyricsUiState.Success)?.lines.orEmpty()
            val chosenTexts = selectedLineIndices.sorted().mapNotNull { activeLines.getOrNull(it)?.text?.takeIf { t -> t.isNotBlank() && t != "♪" } }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${selectedLineIndices.size}/6", style = com.specttre404.lastxwave.ui.theme.TabularNumericStyle, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = {
                            if (chosenTexts.isNotEmpty()) {
                                clipboard.setText(AnnotatedString(chosenTexts.joinToString("\n")))
                                android.widget.Toast.makeText(context, "Copied ${chosenTexts.size} lines", android.widget.Toast.LENGTH_SHORT).show()
                            }
                            selectedLineIndices = emptySet()
                        }) { Text("Copy") }
                        TextButton(onClick = {
                            preselectedCardLines = chosenTexts
                            selectedLineIndices = emptySet()
                            showLyricCardSheet = true
                        }) { Text("Cook Card", fontWeight = FontWeight.Bold) }
                        TextButton(onClick = { selectedLineIndices = emptySet() }) { Text("Bail") }
                    }
                }
            }
        }

        // Transparent playback controls; no separate player-bar container.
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
                initialSelectedLines = preselectedCardLines,
                onDismiss = {
                    showLyricCardSheet = false
                    preselectedCardLines = emptyList()
                },
            )
        }

        if (showStyleSheet) {
            LyricsStyleBottomSheet(
                songTitle = track.title,
                artistName = track.artist,
                durationSec = (state.durationMs / 1000.0).coerceAtLeast(0.0),
                sizeScale = lyricsFontSizeScale,
                weightName = lyricsFontWeight,
                alignmentName = lyricsAlignment,
                blurInactive = lyricsBlurInactiveLines,
                syncOffsetMs = manualSyncOffsetMs,
                onUpdate = onUpdateLyricsStyle,
                onApplyLrclibCandidate = { cand ->
                    val raw = cand.syncedLyrics ?: cand.plainLyrics.orEmpty()
                    val dual = LyricsEnhancements.parseDualLanguageLrc(raw)
                    val mapped = if (dual.isNotEmpty()) {
                        dual.map { d ->
                            LyricLine(
                                timeMs = d.timestampMs,
                                text = d.primaryText,
                                transliteration = d.secondaryText,
                            )
                        }
                    } else {
                        raw.lines().filter { it.isNotBlank() }.map { line ->
                            LyricLine(timeMs = 0L, text = line.trim())
                        }
                    }
                    onOverrideLyrics(
                        LyricsUiState.Success(
                            lines = mapped,
                            plainLyrics = cand.plainLyrics,
                            isSynced = cand.isSynced,
                            source = "LRCLIB Swap",
                        ),
                    )
                },
                onNudgeOffset = { delta ->
                    val next = (manualSyncOffsetMs + delta).coerceIn(LyricsEnhancements.MIN_OFFSET_MS, LyricsEnhancements.MAX_OFFSET_MS)
                    manualSyncOffsetMs = next
                    onSaveSyncOffset(trackKey, next)
                },
                onResetOffset = {
                    manualSyncOffsetMs = 0L
                    onSaveSyncOffset(trackKey, 0L)
                },
                onDismiss = { showStyleSheet = false },
            )
        }

        if (showEditSheet) {
            val initialLrc = remember(lyricsState) {
                when (lyricsState) {
                    is LyricsUiState.Success -> if (lyricsState.lines.isNotEmpty()) {
                        LocalLyricsParserAndEditor.serializeToLrc(
                            lyricsState.lines.map { l ->
                                com.specttre404.lastxwave.data.lyrics.ParsedLyricLine(
                                    timestampMs = l.timeMs,
                                    text = l.text,
                                    endMs = if (l.durationMs > 0L) l.timeMs + l.durationMs else null,
                                )
                            },
                        )
                    } else lyricsState.plainLyrics.orEmpty()
                    else -> ""
                }
            }
            LocalLyricsEditorSheet(
                initialText = initialLrc,
                localAudioPath = track.playbackUrl?.takeIf { it.startsWith("/") || it.startsWith("file://") }?.removePrefix("file://"),
                trackTitle = track.title,
                trackArtist = track.artist,
                onSaveLocal = { rawText ->
                    scope.launch {
                        val parsed = withContext(Dispatchers.IO) {
                            val items = LocalLyricsParserAndEditor.parseAny(rawText, "manual.lrc")
                            LocalLyricsParserAndEditor.saveCustomLyrics(context, trackKey, items)
                            items
                        }
                        if (parsed.isNotEmpty()) {
                            val lyricLines = parsed.map { p ->
                                LyricLine(
                                    timeMs = p.timestampMs,
                                    durationMs = ((p.endMs ?: p.timestampMs) - p.timestampMs).coerceAtLeast(0L),
                                    text = p.text,
                                )
                            }
                            onOverrideLyrics(
                                LyricsUiState.Success(
                                    lines = lyricLines,
                                    isSynced = lyricLines.any { it.timeMs > 0L },
                                    plainLyrics = lyricLines.joinToString("\n") { it.text },
                                    source = "Local Edit",
                                ),
                            )
                            android.widget.Toast.makeText(context, "Saved local lyrics", android.widget.Toast.LENGTH_SHORT).show()
                        }
                        showEditSheet = false
                    }
                },
                onEmbedTags = { rawText, filePath ->
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) {
                            ScopedStorageTagWriter.writeTagsToFile(
                                file = File(filePath),
                                title = track.title,
                                artist = track.artist,
                                album = track.album,
                                syncedLyrics = rawText,
                            )
                        }
                        android.widget.Toast.makeText(
                            context,
                            if (ok) "Embedded lyrics straight into file tags" else "Couldn't write tags on this file",
                            android.widget.Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
                onDismiss = { showEditSheet = false },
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
            forceLightControlIcons = false,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp, top = 6.dp),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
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
    fontSizeScale: Float = 1.0f,
    fontWeightName: String = "bold",
    alignmentName: String = "center",
    blurInactiveLines: Boolean = false,
    selectedIndices: Set<Int> = emptySet(),
    onToggleSelectLine: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val preferredTextAlign = when (alignmentName.lowercase()) {
        "start", "left" -> TextAlign.Start
        "end", "right" -> TextAlign.End
        else -> TextAlign.Center
    }
    val preferredWeight = when (fontWeightName.lowercase()) {
        "regular", "normal" -> FontWeight.Normal
        "medium" -> FontWeight.Medium
        "black" -> FontWeight.Black
        else -> FontWeight.Bold
    }
    val listState = rememberLazyListState()
    var userScrolledTime by remember { mutableLongStateOf(0L) }

    val isOverallRtl = remember(lines) {
        val meaningfulLines = lines.filter { it.text.isNotBlank() && it.text != "♪" }
        if (meaningfulLines.isEmpty()) false
        else meaningfulLines.count { it.isRtl } > meaningfulLines.size / 2
    }

    // Synchronous romanization pre-computation eliminates late 300ms pop-in on track load
    val precomputedRomanized = remember(lines) {
        com.specttre404.lastxwave.data.lyrics.OfflineRomanizer.precomputeBatch(lines.map { it.text })
    }
    // Active line detection: exact millisecond vocal onset matching with 150ms lead
    val activeIndex = remember(lines, currentPositionMs) {
        lines.indexOfLast { it.timeMs <= currentPositionMs + LyricsSafety.LYRIC_VOCAL_LEAD_MS }
    }

    var isAutoScrollPaused by remember(lines) { mutableStateOf(false) }

    val isUserDragging by listState.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(isUserDragging) {
        if (isUserDragging) {
            userScrolledTime = System.currentTimeMillis()
            isAutoScrollPaused = true
        }
    }
    LaunchedEffect(isAutoScrollPaused, userScrolledTime, isUserDragging) {
        if (isAutoScrollPaused && !isUserDragging && userScrolledTime > 0L) {
            delay(3_500L)
            isAutoScrollPaused = false
        }
    }

    LaunchedEffect(activeIndex, isPlaying, isAutoScrollPaused, animationStyle) {
        if (!isAutoScrollPaused && lines.isNotEmpty() && activeIndex in lines.indices) {
            val safeIndex = LyricsSafety.safeTargetIndex(activeIndex, lines.size) ?: return@LaunchedEffect
            val viewportH = listState.layoutInfo.viewportSize.height
            val centerBias = when (animationStyle) {
                LyricsAnimation.CINEMATIC_BLUR -> (viewportH * 0.36f).toInt()
                LyricsAnimation.CARD_POP -> (viewportH * 0.34f).toInt()
                else -> (viewportH * 0.32f).toInt()
            }
            val scrollOffset = if (viewportH > 0) -centerBias else -180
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
                            brush = com.specttre404.lastxwave.ui.theme.fusion.safeVerticalGradient(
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

            // High-readability alpha floor (>= 0.68f across all 5 surface tones)
            val alphaTarget = when (animationStyle) {
                LyricsAnimation.APPLE_FLUID -> if (isActive) 1f else if (distance == 1) 0.78f else 0.68f
                LyricsAnimation.KINETIC_SLIDE -> if (isActive) 1f else 0.68f
                LyricsAnimation.CINEMATIC_BLUR -> if (isActive) 1f else if (distance <= 1) 0.76f else 0.68f
                LyricsAnimation.CARD_POP -> if (isActive) 1f else if (isPast) 0.74f else 0.68f
                else -> if (isActive) 1f else 0.68f
            }
            val alpha by animateFloatAsState(
                targetValue = alphaTarget,
                animationSpec = tween(160),
                label = "lyricAlpha_$index",
            )

            val lyricsPalette = com.specttre404.lastxwave.ui.theme.fusion.LocalPrismSurfacePalette.current
            val isDarkTheme = lyricsPalette.isDark
            val interactiveColor = lyricsPalette.accentInk
            val textColor by animateColorAsState(
                targetValue = if (isActive) lyricsPalette.ink else lyricsPalette.inkMuted,
                animationSpec = tween(140),
                label = "lyricColor_$index",
            )

            val isSinger2 = remember(line.text) {
                val t = line.text.lowercase()
                t.startsWith("[singer 2]:") || t.contains("[Singer 2]:") || t.startsWith("[2]:") || t.startsWith("v:2") || t.contains("(singer 2)")
            }
            val lineLayoutDirection = if (isLineRtl || isSinger2) LayoutDirection.Rtl else LayoutDirection.Ltr
            val blurDp = when {
                isActive -> 0.dp
                blurInactiveLines -> if (distance == 1) 1.5.dp else 4.dp
                animationStyle == LyricsAnimation.CINEMATIC_BLUR -> if (distance == 1) 2.5.dp else 5.dp
                else -> 0.dp
            }
            val isSelectedLine = index in selectedIndices
            val nextLineTimeMs = lines.getOrNull(index + 1)?.timeMs ?: -1L
            val showBreakDots = nextLineTimeMs > line.timeMs &&
                LyricsEnhancements.isInstrumentalBreak(line.timeMs, nextLineTimeMs) &&
                currentPositionMs in (line.timeMs + 1_200L) until (nextLineTimeMs - 200L)
            val isReducedMotion = com.specttre404.lastxwave.ui.theme.LocalReducedMotion.current
            val glassPerfMode = com.specttre404.lastxwave.ui.theme.fusion.LocalGlassPerformanceMode.current
            val skipLyricBlur = isReducedMotion || glassPerfMode == com.specttre404.lastxwave.ui.theme.fusion.GlassPerformanceMode.BATTERY_SAVER
            CompositionLocalProvider(LocalLayoutDirection provides lineLayoutDirection) {
                Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            scaleX = scale * pulseScale
                            scaleY = scale * pulseScale
                            this.alpha = if (isSelectedLine) 1f else alpha
                            this.translationX = translationX * density
                            this.translationY = translationY * density
                            rotationZ = rotation
                            rotationX = depthRotation
                            if (depthRotation != 0f) cameraDistance = 24f * density
                        }
                        .then(
                            if (blurDp > 0.dp && !isSelectedLine && !skipLyricBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                Modifier.blur(blurDp)
                            } else Modifier
                        )
                        .then(
                            if (isSelectedLine) {
                                Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.34f))
                                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                            } else Modifier
                        )
                        .combinedClickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                if (selectedIndices.isNotEmpty()) {
                                    onToggleSelectLine(index)
                                } else {
                                    isAutoScrollPaused = false
                                    onSeek(line.timeMs)
                                }
                            },
                            onLongClick = { onToggleSelectLine(index) },
                        )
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
                    val lineDirection = remember(line.text) {
                        LyricsEnhancements.detectLineDirection(line.text)
                    }
                    val fontStyle = if (isActive) {
                        MaterialTheme.typography.headlineSmall.copy(
                            fontSize = (24f * fontSizeScale).sp,
                            fontWeight = if (animationStyle == LyricsAnimation.APPLE_FLUID && preferredWeight == FontWeight.Bold) FontWeight.Black else preferredWeight,
                            letterSpacing = (-0.3).sp,
                            lineHeight = ((if (animationStyle == LyricsAnimation.APPLE_FLUID) 38f else 34f) * fontSizeScale).sp,
                            textDirection = lineDirection,
                        )
                    } else {
                        MaterialTheme.typography.titleLarge.copy(
                            fontSize = (20f * fontSizeScale).sp,
                            fontWeight = if (preferredWeight == FontWeight.Black) FontWeight.Bold else FontWeight.SemiBold,
                            lineHeight = (30f * fontSizeScale).sp,
                            textDirection = lineDirection,
                        )
                    }

                    val romaji = remember(line.text, line.transliteration, precomputedRomanized) {
                        if (!line.transliteration.isNullOrBlank()) {
                            com.specttre404.lastxwave.data.lyrics.OfflineRomanizer.sanitizeTransliteration(line.text, line.transliteration)
                        } else {
                            precomputedRomanized[line.text.trim()]
                        }
                    }

                    Column {
                        WordByWordLyricLine(
                            line = line,
                            currentPositionMs = currentPositionMs,
                            isActive = isActive,
                            activeColor = textColor,
                            inactiveColor = lyricsPalette.ink,
                            liquidGlass = liquidGlass,
                            accentColor = interactiveColor,
                            animationStyle = animationStyle,
                            fontStyle = fontStyle,
                            isRtl = isLineRtl,
                            textAlign = preferredTextAlign,
                            nextLineTimeMs = nextLineTimeMs,
                        )
                        if (showPhonetic && !romaji.isNullOrBlank()) {
                            Spacer(Modifier.height(2.dp))
                            val romajiColor = when {
                                isActive && animationStyle == LyricsAnimation.CARD_POP -> if (isDarkTheme) Color.White.copy(alpha = 0.82f) else lyricsPalette.ink.copy(alpha = 0.90f)
                                isActive -> lyricsPalette.ink.copy(alpha = 0.90f)
                                else -> lyricsPalette.ink.copy(alpha = 0.72f)
                            }
                            Text(
                                text = romaji,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.sp,
                                ),
                                textAlign = preferredTextAlign,
                                color = romajiColor,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
                if (showBreakDots) {
                    InstrumentalBreakDots(isPlaying = isPlaying, modifier = Modifier.padding(top = 6.dp, bottom = 2.dp))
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
    textAlign: TextAlign = TextAlign.Start,
    nextLineTimeMs: Long = -1L,
    modifier: Modifier = Modifier,
) {
    val lineLayoutDirection = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides lineLayoutDirection) {
        if (!line.hasSyllables || !isActive) {
            Column(
                modifier = modifier.fillMaxWidth(),
                horizontalAlignment = when (textAlign) {
                    TextAlign.Center -> Alignment.CenterHorizontally
                    TextAlign.End -> Alignment.End
                    else -> Alignment.Start
                },
            ) {
                val safeLineEnd = if (nextLineTimeMs > line.timeMs) nextLineTimeMs else line.timeMs + 3_500L
                val lineProg = if (isActive) {
                    LyricsEnhancements.computeLyricLineProgress(currentPositionMs, line.timeMs, safeLineEnd)
                } else 0f
                val activeDisplayText = if (isActive && line.text.isNotBlank() && animationStyle != LyricsAnimation.CARD_POP) {
                    val words = remember(line.text) { line.text.split(" ").filter { it.isNotBlank() } }
                    val wp = remember(words, lineProg) { LyricsEnhancements.computeActiveWordProgress(words, lineProg) }
                    androidx.compose.ui.text.buildAnnotatedString {
                        words.forEachIndexed { wi, w ->
                            if (wi > 0) append(" ")
                            val wColor = when {
                                wi < wp.activeWordIndex -> activeColor
                                wi == wp.activeWordIndex -> if (animationStyle == LyricsAnimation.APPLE_FLUID || animationStyle == LyricsAnimation.KINETIC_SLIDE) accentColor else activeColor
                                else -> activeColor.copy(alpha = if (animationStyle == LyricsAnimation.CINEMATIC_BLUR) 0.42f else 0.56f)
                            }
                            pushStyle(androidx.compose.ui.text.SpanStyle(color = wColor))
                            append(w)
                            pop()
                        }
                    }
                } else null
                if (activeDisplayText != null) {
                    Text(
                        text = activeDisplayText,
                        style = fontStyle,
                        textAlign = textAlign,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Text(
                        text = line.text.ifBlank { "♪" },
                        style = fontStyle,
                        color = if (isActive) activeColor else inactiveColor,
                        textAlign = textAlign,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                val safeTranslit = remember(line.text, line.transliteration) {
                    com.specttre404.lastxwave.data.lyrics.OfflineRomanizer.sanitizeTransliteration(line.text, line.transliteration)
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
                            isSyllableActive -> accentColor
                            isSyllablePast -> activeColor
                            else -> inactiveColor.copy(alpha = 0.48f)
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
                com.specttre404.lastxwave.data.lyrics.OfflineRomanizer.sanitizeTransliteration(line.text, line.transliteration)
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
    val controlsPalette = com.specttre404.lastxwave.ui.theme.fusion.LocalPrismSurfacePalette.current
    val controlIconTint = if (forceLightControlIcons) Color.White else controlsPalette.ink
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
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        com.specttre404.lastxwave.ui.common.ExpressiveHaptics.tick(view)
                        player.toggleShuffle()
                    },
                    modifier = Modifier.size(36.dp),
                ) {
                    com.specttre404.lastxwave.ui.common.PrismTransportIcon(
                        resId = com.specttre404.lastxwave.ui.common.PrismTransportIcons.shuffleRes,
                        contentDescription = "Shuffle",
                        tint = if (state.shuffleEnabled) MaterialTheme.colorScheme.primary else controlIconTint.copy(alpha = 0.65f),
                        activeDot = state.shuffleEnabled,
                        activeOutline = state.shuffleEnabled,
                        modifier = Modifier.size(28.dp),
                    )
                }

                IconButton(
                    onClick = {
                        com.specttre404.lastxwave.ui.common.ExpressiveHaptics.thud(view)
                        player.previous()
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .liquidGlassChrome(CircleShape, LocalLiquidGlass.current)
                        .clip(CircleShape)
                        .background(liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.40f))),
                ) {
                    com.specttre404.lastxwave.ui.common.PrismTransportIcon(
                        resId = com.specttre404.lastxwave.ui.common.PrismTransportIcons.skipPreviousRes,
                        contentDescription = "Previous",
                        tint = controlIconTint,
                        modifier = Modifier.size(22.dp),
                    )
                }

                LiquidGlassSurface(
                    glassModifier = Modifier.liquidGlassChrome(CircleShape, LocalLiquidGlass.current),
                    onClick = {
                        com.specttre404.lastxwave.ui.common.ExpressiveHaptics.confirm(view)
                        player.togglePlayPause()
                    },
                    shape = CircleShape,
                    color = liquidGlassContainerColor(MaterialTheme.colorScheme.primary.copy(alpha = 0.90f)),
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    modifier = Modifier.size(54.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (state.isBuffering) {
                            ExpressiveInlineLoadingIndicator(
                                size = 22.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.5.dp,
                            )
                        } else {
                            com.specttre404.lastxwave.ui.common.PrismAnimatedPlayPauseIcon(
                                isPlaying = state.isPlaying,
                                modifier = Modifier.size(26.dp),
                                tint = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                }

                IconButton(
                    onClick = {
                        com.specttre404.lastxwave.ui.common.ExpressiveHaptics.thud(view)
                        player.next()
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .liquidGlassChrome(CircleShape, LocalLiquidGlass.current)
                        .clip(CircleShape)
                        .background(liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.40f))),
                ) {
                    com.specttre404.lastxwave.ui.common.PrismTransportIcon(
                        resId = com.specttre404.lastxwave.ui.common.PrismTransportIcons.skipNextRes,
                        contentDescription = "Next",
                        tint = controlIconTint,
                        modifier = Modifier.size(22.dp),
                    )
                }

                val isRepeatOneLyrics = state.repeatMode == androidx.media3.common.Player.REPEAT_MODE_ONE
                val isRepeatActiveLyrics = state.repeatMode != androidx.media3.common.Player.REPEAT_MODE_OFF
                IconButton(
                    onClick = {
                        com.specttre404.lastxwave.ui.common.ExpressiveHaptics.tick(view)
                        player.cycleRepeatMode()
                    },
                    modifier = Modifier.size(36.dp),
                ) {
                    com.specttre404.lastxwave.ui.common.PrismTransportIcon(
                        resId = if (isRepeatOneLyrics) com.specttre404.lastxwave.ui.common.PrismTransportIcons.repeatOneRes else com.specttre404.lastxwave.ui.common.PrismTransportIcons.repeatAllRes,
                        contentDescription = "Repeat",
                        tint = if (isRepeatActiveLyrics) MaterialTheme.colorScheme.primary else controlIconTint.copy(alpha = 0.65f),
                        activeDot = isRepeatActiveLyrics,
                        activeOutline = isRepeatActiveLyrics,
                        modifier = Modifier.size(28.dp),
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

@Composable
private fun InstrumentalBreakDots(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        while (isActive) {
            withFrameMillis { ms ->
                phase = (ms % 1800L) / 1800f
            }
        }
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(3) { i ->
            val wave = kotlin.math.sin(((phase + i * 0.22f) % 1f) * Math.PI.toFloat() * 2f)
            val dotAlpha = if (isPlaying) (0.35f + 0.55f * ((wave + 1f) * 0.5f)) else 0.45f
            val dotScale = if (isPlaying) (0.85f + 0.30f * ((wave + 1f) * 0.5f)) else 0.9f
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .graphicsLayer {
                        alpha = dotAlpha
                        scaleX = dotScale
                        scaleY = dotScale
                    }
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LyricsStyleBottomSheet(
    songTitle: String,
    artistName: String,
    durationSec: Double,
    sizeScale: Float,
    weightName: String,
    alignmentName: String,
    blurInactive: Boolean,
    syncOffsetMs: Long,
    onUpdate: (Float, String, String, Boolean) -> Unit,
    onApplyLrclibCandidate: (com.specttre404.lastxwave.data.lyrics.LrclibCandidate) -> Unit,
    onNudgeOffset: (Long) -> Unit,
    onResetOffset: () -> Unit,
    onDismiss: () -> Unit,
) {
    var localSize by remember(sizeScale) { mutableFloatStateOf(sizeScale) }
    var localWeight by remember(weightName) { mutableStateOf(weightName) }
    var localAlign by remember(alignmentName) { mutableStateOf(alignmentName) }
    var localBlur by remember(blurInactive) { mutableStateOf(blurInactive) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("AETHER Lyrics Style", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Text Scale (${"%.2f".format(localSize)}x)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Slider(
                value = localSize,
                onValueChange = {
                    localSize = it
                    onUpdate(localSize, localWeight, localAlign, localBlur)
                },
                valueRange = 0.85f..1.35f,
            )
            Text("Font Weight", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            val weights = listOf("regular" to "Regular", "medium" to "Medium", "bold" to "Bold", "black" to "Black")
            com.specttre404.lastxwave.ui.theme.fusion.ExpressiveConnectedButtonGroup(
                items = weights.map { (id, lbl) -> lbl to (localWeight == id) },
                onSelect = { idx ->
                    localWeight = weights[idx].first
                    onUpdate(localSize, localWeight, localAlign, localBlur)
                },
            )
            Text("Line Alignment", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            val aligns = listOf("start" to "Start", "center" to "Center", "end" to "End")
            com.specttre404.lastxwave.ui.theme.fusion.ExpressiveConnectedButtonGroup(
                items = aligns.map { (id, lbl) -> lbl to (localAlign == id) },
                onSelect = { idx ->
                    localAlign = aligns[idx].first
                    onUpdate(localSize, localWeight, localAlign, localBlur)
                },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Blur Inactive Lines", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("Keeps the active lyric razor-sharp while softening surrounding lines", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = localBlur,
                    onCheckedChange = {
                        localBlur = it
                        onUpdate(localSize, localWeight, localAlign, localBlur)
                    },
                )
            }
            Text("Per-Track Sync Nudge (${if (syncOffsetMs > 0) "+" else ""}${syncOffsetMs}ms)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { onNudgeOffset(-100L) }, modifier = Modifier.weight(1f)) { Text("-100ms") }
                OutlinedButton(onClick = onResetOffset, modifier = Modifier.weight(1f)) { Text("0ms") }
                OutlinedButton(onClick = { onNudgeOffset(100L) }, modifier = Modifier.weight(1f)) { Text("+100ms") }
            }
            var showLrclibSwapper by remember { mutableStateOf(false) }
            val swapperContext = androidx.compose.ui.platform.LocalContext.current
            val swapperScope = androidx.compose.runtime.rememberCoroutineScope()
            var swapCandidates by remember { mutableStateOf<List<com.specttre404.lastxwave.data.lyrics.LrclibCandidate>>(emptyList()) }
            var swapLoading by remember { mutableStateOf(false) }
            OutlinedButton(
                onClick = {
                    showLrclibSwapper = !showLrclibSwapper
                    if (showLrclibSwapper && swapCandidates.isEmpty()) {
                        swapLoading = true
                        swapperScope.launch {
                            val client = okhttp3.OkHttpClient.Builder()
                                .dns(com.specttre404.lastxwave.network.PrivacyDnsAndProxy.dynamicDns)
                                .proxySelector(com.specttre404.lastxwave.network.PrivacyDnsAndProxy.dynamicProxySelector)
                                .build()
                            swapCandidates = com.specttre404.lastxwave.data.lyrics.LrclibMatchSwapper.searchTopCandidates(
                                okHttpClient = client,
                                title = songTitle,
                                artist = artistName,
                                targetDurationSec = durationSec,
                            )
                            swapLoading = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (showLrclibSwapper) "Hide LRCLIB Swapper" else "Swap LRCLIB Match")
            }
            if (showLrclibSwapper) {
                if (swapLoading) {
                    Text("Hunting top 5 sync matches...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else if (swapCandidates.isEmpty()) {
                    Text("No alternate LRCLIB matches ready — pull a track or tweak offset above.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    swapCandidates.forEach { cand ->
                        Surface(
                            onClick = {
                                onApplyLrclibCandidate(cand)
                                android.widget.Toast.makeText(swapperContext, "Pinned: ${cand.trackName}", android.widget.Toast.LENGTH_SHORT).show()
                                showLrclibSwapper = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(10.dp)) {
                                Text("${cand.trackName} — ${cand.artistName}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "${if (cand.isSynced) "Synced" else "Plain"} · ${cand.duration.toInt()}s${cand.albumName?.let { " · $it" }.orEmpty()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LocalLyricsEditorSheet(
    initialText: String,
    localAudioPath: String?,
    trackTitle: String,
    trackArtist: String,
    onSaveLocal: (String) -> Unit,
    onEmbedTags: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember(initialText) { mutableStateOf(initialText) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Edit Local Lyrics • $trackTitle", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Drop [mm:ss.xx] timestamps or plain lines for $trackArtist", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier.fillMaxWidth().height(220.dp),
                placeholder = { Text("[00:12.00] Drop your synced lines right here") },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                androidx.compose.material3.Button(
                    onClick = { onSaveLocal(draft) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Stash Local")
                }
                if (localAudioPath != null && File(localAudioPath).exists()) {
                    OutlinedButton(
                        onClick = { onEmbedTags(draft, localAudioPath) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Embed Tags")
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
