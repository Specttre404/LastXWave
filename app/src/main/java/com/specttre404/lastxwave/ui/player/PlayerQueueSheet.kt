@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.specttre404.lastxwave.ui.player

import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.platform.LocalConfiguration
import com.specttre404.lastxwave.playback.haptics.BassHapticDriver
import com.specttre404.lastxwave.ui.player.spatial.SpatialPanningPuckView
import com.specttre404.lastxwave.ui.visualizer.OrbitalParticleSphereView
import android.content.Intent
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.specttre404.lastxwave.ui.common.PredictiveBackScreen
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import com.specttre404.lastxwave.ui.common.adaptiveContentWidth
import com.specttre404.lastxwave.ui.common.isTabletOrWideScreen
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import com.specttre404.lastxwave.ui.common.SegmentPosition
import com.specttre404.lastxwave.ui.common.rememberMagneticSegmentShape
import com.specttre404.lastxwave.ui.common.ExpressiveIconSizes
import com.specttre404.lastxwave.ui.theme.MicroBadgeStyle
import com.specttre404.lastxwave.ui.theme.SectionKickerStyle
import com.specttre404.lastxwave.ui.theme.TabularNumericStyle
import com.specttre404.lastxwave.ui.theme.PlayerTitleStyle
import com.specttre404.lastxwave.ui.theme.PlayerArtistStyle
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.zIndex
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.Share
import kotlin.math.roundToInt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.palette.graphics.Palette
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.toBitmap
import androidx.media3.common.Player
import com.specttre404.lastxwave.data.generate.GeneratedTrack
import com.specttre404.lastxwave.data.lyrics.LyricsRepository
import com.specttre404.lastxwave.data.lyrics.LyricsResult
import com.specttre404.lastxwave.data.playlist.PlaylistRepository
import com.specttre404.lastxwave.data.playlist.SavedPlaylist
import com.specttre404.lastxwave.data.playlist.LIKED_SONGS_MODE
import com.specttre404.lastxwave.data.local.LyricsAnimation
import com.specttre404.lastxwave.data.local.LyricsUiVersion
import com.specttre404.lastxwave.playback.MusicPlayer
import com.specttre404.lastxwave.playback.MusicPlayerState
import com.specttre404.lastxwave.playback.PlaybackChromeState
import com.specttre404.lastxwave.playback.PlaybackProgressState
import com.specttre404.lastxwave.playback.PlayableTrack
import kotlinx.coroutines.isActive
import com.specttre404.lastxwave.ui.common.ArtworkImage
import com.specttre404.lastxwave.ui.common.ExpressiveInlineLoadingIndicator
import com.specttre404.lastxwave.ui.theme.fusion.ExpressiveMotion
import com.specttre404.lastxwave.ui.common.PlaylistCover
import com.specttre404.lastxwave.ui.common.TrackContextMenuSheet
import com.specttre404.lastxwave.ui.common.TrackMenuCapabilities
import com.specttre404.lastxwave.ui.common.TrackMenuTarget
import com.specttre404.lastxwave.ui.theme.fusion.expressivePressScale
import com.specttre404.lastxwave.ui.theme.fusion.rememberIsScreenOn
import com.specttre404.lastxwave.ui.theme.fusion.LocalLiquidGlass
import com.specttre404.lastxwave.ui.theme.fusion.LiquidGlassSurface
import com.specttre404.lastxwave.ui.theme.fusion.liquidGlassChrome
import com.specttre404.lastxwave.ui.theme.fusion.liquidGlassContainerColor
import com.specttre404.lastxwave.ui.theme.fusion.liquidGlassSource
import com.specttre404.lastxwave.ui.theme.fusion.LocalLiquidGlassBackdrop
import com.specttre404.lastxwave.ui.theme.fusion.LocalLiquidGlassOverlayBackdrop
import com.specttre404.lastxwave.ui.theme.fusion.LiquidGlassPreset
import com.specttre404.lastxwave.ui.theme.fusion.BackdropBlur
import com.specttre404.lastxwave.util.runCatchingCancellable
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.math.abs



@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun QueuePanel(
    state: MusicPlayerState,
    player: MusicPlayer,
    modifier: Modifier = Modifier,
    onSaveQueueAsCrate: ((String) -> Unit)? = null,
) {
    val listState = rememberLazyListState()
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val context = LocalContext.current
    var draggingIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var showHistoryTab by remember { mutableStateOf(false) }
    var multiSelectMode by remember { mutableStateOf(false) }
    var selectedQueueIndices by remember { mutableStateOf(emptySet<Int>()) }
    val sessionHistory by player.sessionHistory.collectAsStateWithLifecycle()
    val lastCleared by player.lastClearedUpcoming.collectAsStateWithLifecycle()
    val lastDedupedCount by player.lastDedupedCount.collectAsStateWithLifecycle()
    var showDedupedToast by remember { mutableStateOf(false) }

    LaunchedEffect(lastDedupedCount) {
        if (lastDedupedCount > 0 && showDedupedToast) {
            android.widget.Toast.makeText(
                context,
                "Ghosted $lastDedupedCount duplicate ${if (lastDedupedCount == 1) "bop" else "bops"}",
                android.widget.Toast.LENGTH_SHORT,
            ).show()
            showDedupedToast = false
        }
    }

    // Stable keys so animateItem() can animate moves instead of treating
    // every shifted row as a new item. Duplicates get occurrence suffixes.
    val queueKeys = remember(state.queue) {
        val counts = mutableMapOf<String, Int>()
        state.queue.map { item ->
            val base = item.videoId ?: item.playbackUrl
                ?: "${item.artist}|${item.title}|${item.album}"
            val n = counts.getOrDefault(base, 0)
            counts[base] = n + 1
            "$base#$n"
        }
    }
    // Abort a stale drag if the queue itself changes underneath us
    // (track ended, clear-upcoming, fresh playQueue, …).
    LaunchedEffect(state.queue.size) {
        if (draggingIndex >= state.queue.size) {
            draggingIndex = -1
            dragOffsetY = 0f
        }
    }

    Column(
        modifier = modifier.background(Color(0xE6080B14)),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Up next", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                Text(
                    if (showHistoryTab) {
                        "${sessionHistory.size} spun bops this session"
                    } else if (state.isEndlessQueue) {
                        "Endless bops · #${state.currentIndex.coerceAtLeast(0) + 1} spinning"
                    } else {
                        "${state.queue.size} bops · #${state.currentIndex.coerceAtLeast(0) + 1} spinning"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFCBD5E1),
                )
                if (!showHistoryTab && state.queue.size > 1) {
                    Text(
                        stringResource(com.specttre404.lastxwave.R.string.queue_rearrange_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8),
                    )
                }
            }
            if (!showHistoryTab && state.queue.isNotEmpty()) {
                Surface(
                    onClick = {
                        com.specttre404.lastxwave.ui.common.ExpressiveHaptics.tick(view)
                        val activeSeed = state.current
                        if (activeSeed != null) {
                            player.play(activeSeed, startRadio = true)
                            android.widget.Toast.makeText(context, "Infinite Radio sparked", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (state.isEndlessQueue) MaterialTheme.colorScheme.primaryContainer else Color.White.copy(alpha = 0.14f),
                    contentColor = if (state.isEndlessQueue) MaterialTheme.colorScheme.onPrimaryContainer else Color.White,
                    modifier = Modifier.height(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                        Text(if (state.isEndlessQueue) "Radio On" else "Radio", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.width(6.dp))
                Surface(
                    onClick = {
                        com.specttre404.lastxwave.ui.common.ExpressiveHaptics.tick(view)
                        multiSelectMode = !multiSelectMode
                        if (!multiSelectMode) selectedQueueIndices = emptySet()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (multiSelectMode) MaterialTheme.colorScheme.primaryContainer else Color.White.copy(alpha = 0.14f),
                    contentColor = if (multiSelectMode) MaterialTheme.colorScheme.onPrimaryContainer else Color.White,
                    modifier = Modifier.height(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                        Text(if (multiSelectMode) "Picking" else "Pick", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.width(6.dp))
            }
            if (!showHistoryTab && state.queue.size > state.currentIndex + 2) {
                Surface(
                    onClick = {
                        com.specttre404.lastxwave.ui.common.ExpressiveHaptics.tick(view)
                        showDedupedToast = true
                        player.deduplicateUpcomingQueue()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    contentColor = Color.White,
                    modifier = Modifier.height(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                        Text("Dedupe", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.width(6.dp))
            }
            if (!showHistoryTab && state.queue.isNotEmpty() && onSaveQueueAsCrate != null) {
                IconButton(
                    onClick = { onSaveQueueAsCrate("Queue Crate (${state.queue.size})") },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, "Save Queue as Crate", tint = Color.White)
                }
                Spacer(Modifier.width(6.dp))
            }
            if (!showHistoryTab) {
                IconButton(
                    onClick = {
                        com.specttre404.lastxwave.ui.common.ExpressiveHaptics.tick(view)
                        player.clearUpcoming()
                    },
                    enabled = state.currentIndex >= 0 && state.currentIndex + 1 < state.queue.size,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.14f)),
                ) {
                    Icon(Icons.Filled.ClearAll, "Clear upcoming songs", tint = Color.White)
                }
            }
        }

        // Up Next / Spun History segmented pill switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val pills = listOf(false to "Up Next (${state.queue.size})", true to "Spun History (${sessionHistory.size})")
            pills.forEach { (isHist, label) ->
                val selected = showHistoryTab == isHist
                Surface(
                    onClick = {
                        com.specttre404.lastxwave.ui.common.ExpressiveHaptics.tick(view)
                        showHistoryTab = isHist
                    },
                    shape = CircleShape,
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.White.copy(alpha = 0.10f),
                    contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.weight(1f).height(34.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                    }
                }
            }
        }

        // Wave 1 Queue Tuning ("Up Next") chips
        if (!showHistoryTab && state.queue.size > state.currentIndex + 2) {
            var activeTuningChip by remember { mutableStateOf<com.specttre404.lastxwave.data.generate.QueueTuningChip?>(null) }
            com.specttre404.lastxwave.ui.common.QueueTuningChipsRow(
                activeChip = activeTuningChip,
                onSelectChip = { chip ->
                    com.specttre404.lastxwave.ui.common.ExpressiveHaptics.tick(view)
                    activeTuningChip = chip
                    val candidates = state.queue.mapIndexed { idx, t ->
                        com.specttre404.lastxwave.data.generate.FlowTrackCandidate(
                            payload = idx,
                            key = t.videoId ?: "${t.artist}|${t.title}|$idx",
                            isUnofficial = com.specttre404.lastxwave.data.local.UnofficialCatalogClassifier.isUnofficial(
                                com.specttre404.lastxwave.data.local.UnofficialCatalogClassifier.classify(t.title, t.album.orEmpty()),
                            ),
                        )
                    }
                    val targetOrder = com.specttre404.lastxwave.data.generate.FlowMoodEngine.tuneUpcomingQueue(
                        queue = candidates,
                        currentIndex = state.currentIndex,
                        chip = chip,
                        shuffleSeed = (System.currentTimeMillis() and 0x7FFFFFFF).toInt(),
                    )
                    val curOrder = state.queue.indices.toMutableList()
                    for (dst in (state.currentIndex + 1) until targetOrder.size) {
                        val wantedOrig = targetOrder[dst]
                        val src = curOrder.indexOf(wantedOrig)
                        if (src > dst) {
                            player.moveQueueItem(src, dst)
                            val moved = curOrder.removeAt(src)
                            curOrder.add(dst, moved)
                        }
                    }
                },
            )
        }

        // Animated Undo Clear Banner
        AnimatedVisibility(visible = !showHistoryTab && lastCleared.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Ghosted ${lastCleared.size} upcoming ${if (lastCleared.size == 1) "bop" else "bops"}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = {
                            com.specttre404.lastxwave.ui.common.ExpressiveHaptics.confirm(view)
                            player.undoClearUpcoming()
                        },
                    ) {
                        Text("Undo", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        if (showHistoryTab) {
            if (sessionHistory.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Zero spun bops yet — queue up a track to build your session history",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFCBD5E1),
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    itemsIndexed(sessionHistory, key = { idx, item -> "hist_${item.videoId ?: item.title}_$idx" }) { _, item ->
                        LiquidGlassSurface(
                            glassModifier = Modifier.liquidGlassChrome(RoundedCornerShape(20.dp), LocalLiquidGlass.current),
                            onClick = { player.play(item, sourceLabel = "Spun History") },
                            shape = RoundedCornerShape(20.dp),
                            color = liquidGlassContainerColor(Color(0xD9121726)),
                            contentColor = Color.White,
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PlayerArtwork(item, Modifier.size(46.dp), 12.dp)
                                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                    Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = Color.White)
                                    Text(item.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = Color(0xFFCBD5E1))
                                }
                                Surface(
                                    onClick = {
                                        com.specttre404.lastxwave.ui.common.ExpressiveHaptics.tick(view)
                                        player.addToQueue(item)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.White.copy(alpha = 0.14f),
                                ) {
                                    Text("Re-Queue", style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(12.dp)) }
                }
            }
            return@Column
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            itemsIndexed(state.queue, key = { index, _ -> queueKeys.getOrNull(index) ?: index.toString() }) { index, item ->
                val isCurrent = index == state.currentIndex
                val isDragging = index == draggingIndex
                val isPicked = index in selectedQueueIndices
                val stableKey = queueKeys.getOrNull(index) ?: index.toString()
                LiquidGlassSurface(
                    glassModifier = Modifier.liquidGlassChrome(RoundedCornerShape(20.dp), LocalLiquidGlass.current),
                    onClick = {
                        if (multiSelectMode) {
                            selectedQueueIndices = if (isPicked) selectedQueueIndices - index else selectedQueueIndices + index
                        } else {
                            player.seekToQueueItem(index)
                        }
                    },
                    shape = RoundedCornerShape(20.dp),
                    color = liquidGlassContainerColor(
                        if (isPicked) MaterialTheme.colorScheme.tertiaryContainer
                        else if (isCurrent) MaterialTheme.colorScheme.primaryContainer
                        else Color(0xD9121726),
                    ),
                    contentColor = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer else Color.White,
                    modifier = Modifier
                        .animateItem()
                        .zIndex(if (isDragging) 1f else 0f)
                        .graphicsLayer {
                            translationY = if (isDragging) dragOffsetY else 0f
                            shadowElevation = if (isDragging) 18f else 0f
                            val s = if (isDragging) 1.025f else 1f
                            scaleX = s
                            scaleY = s
                            alpha = if (isDragging) 0.96f else 1f
                        },
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.size(50.dp)) {
                            PlayerArtwork(item, Modifier.fillMaxSize(), 13.dp)
                            if (isCurrent) {
                                PlayingWaveBars(
                                    isPlaying = state.isPlaying,
                                    modifier = Modifier.align(Alignment.BottomEnd).padding(2.dp).size(22.dp, 16.dp),
                                )
                            }
                        }
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(
                                item.title,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer else Color.White,
                            )
                            Text(
                                item.artist,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.76f)
                                else Color(0xFFCBD5E1),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            Icons.Filled.DragHandle,
                            stringResource(com.specttre404.lastxwave.R.string.queue_drag_hint),
                            tint = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer else Color.White.copy(alpha = if (isDragging) 1f else 0.78f),
                            modifier = Modifier
                                .padding(start = 4.dp)
                                .size(40.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isDragging) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                    else Color.White.copy(alpha = 0.12f),
                                )
                                .padding(8.dp)
                                .pointerInput(stableKey) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            draggingIndex = index
                                            dragOffsetY = 0f
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        },
                                        onDragEnd = {
                                            draggingIndex = -1
                                            dragOffsetY = 0f
                                        },
                                        onDragCancel = {
                                            draggingIndex = -1
                                            dragOffsetY = 0f
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            val source = draggingIndex
                                            if (source < 0) return@detectDragGesturesAfterLongPress
                                            dragOffsetY += dragAmount.y
                                            val layoutInfo = listState.layoutInfo
                                            val draggedInfo = layoutInfo.visibleItemsInfo
                                                .firstOrNull { it.index == source }
                                                ?: return@detectDragGesturesAfterLongPress
                                            val draggedCenter = draggedInfo.offset + draggedInfo.size / 2 + dragOffsetY.toInt()
                                            val target = layoutInfo.visibleItemsInfo.firstOrNull { info ->
                                                info.index != source &&
                                                    info.index in state.queue.indices &&
                                                    draggedCenter in info.offset..(info.offset + info.size)
                                            }?.index
                                            if (target != null && target != source) {
                                                player.moveQueueItem(source, target)
                                                // Keep the row glued under the finger across
                                                // the layout shift caused by the move.
                                                val targetInfo = layoutInfo.visibleItemsInfo
                                                    .firstOrNull { it.index == target }
                                                if (targetInfo != null) {
                                                    dragOffsetY += (draggedInfo.offset - targetInfo.offset).toFloat()
                                                }
                                                draggingIndex = target
                                                haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                                            }
                                            // Edge auto-scroll while dragging.
                                            val viewportStart = layoutInfo.viewportStartOffset
                                            val viewportEnd = layoutInfo.viewportEndOffset
                                            val edgeZone = 180
                                            when {
                                                draggedCenter < viewportStart + edgeZone ->
                                                    scope.launch { listState.scrollBy(-28f) }
                                                draggedCenter > viewportEnd - edgeZone ->
                                                    scope.launch { listState.scrollBy(28f) }
                                            }
                                        },
                                    )
                                },
                        )
                        IconButton(
                            onClick = { player.removeQueueItem(index) },
                            modifier = Modifier
                                .padding(start = 4.dp)
                                .size(40.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.08f)
                                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                                ),
                        ) {
                            Icon(Icons.Filled.DeleteOutline, "Remove from queue", modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
        com.specttre404.lastxwave.ui.common.MultiSelectActionBar(
            selectedCount = selectedQueueIndices.size,
            allSelected = state.queue.isNotEmpty() && selectedQueueIndices.size == state.queue.size,
            onToggleSelectAll = {
                selectedQueueIndices = if (selectedQueueIndices.size == state.queue.size) emptySet() else state.queue.indices.toSet()
            },
            onClear = {
                selectedQueueIndices = emptySet()
                multiSelectMode = false
            },
            onDedupe = {
                showDedupedToast = true
                player.deduplicateUpcomingQueue()
                selectedQueueIndices = emptySet()
                multiSelectMode = false
            },
            onMoveToCrate = if (onSaveQueueAsCrate != null) {
                {
                    onSaveQueueAsCrate("Picked Crate (${selectedQueueIndices.size})")
                    selectedQueueIndices = emptySet()
                    multiSelectMode = false
                }
            } else null,
            onGhost = {
                selectedQueueIndices.sortedDescending().forEach { idx ->
                    if (idx in state.queue.indices) player.removeQueueItem(idx)
                }
                selectedQueueIndices = emptySet()
                multiSelectMode = false
            },
        )
    }
}

