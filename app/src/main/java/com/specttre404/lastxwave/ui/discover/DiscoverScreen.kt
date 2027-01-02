package com.specttre404.lastxwave.ui.discover

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.specttre404.lastxwave.data.generate.GeneratedTrack
import com.specttre404.lastxwave.playback.toPlayableTrack
import com.specttre404.lastxwave.ui.common.ArtworkImage
import com.specttre404.lastxwave.ui.common.ExpressiveHeader
import com.specttre404.lastxwave.ui.theme.fusion.ExpressiveMotion
import com.specttre404.lastxwave.ui.common.GroupGap
import com.specttre404.lastxwave.ui.common.GroupPosition
import com.specttre404.lastxwave.ui.common.HeaderActionIcon
import com.specttre404.lastxwave.ui.common.safeDrawingBottomPadding
import com.specttre404.lastxwave.ui.common.safeHorizontalContentPadding
import com.specttre404.lastxwave.ui.common.adaptiveContentWidth
import com.specttre404.lastxwave.ui.common.TrackContextMenuSheet
import com.specttre404.lastxwave.ui.common.TrackMenuCapabilities
import com.specttre404.lastxwave.ui.common.TrackMenuTarget
import com.specttre404.lastxwave.ui.common.groupShape
import com.specttre404.lastxwave.ui.theme.fusion.expressiveStaggeredEntrance
import com.specttre404.lastxwave.ui.theme.fusion.expressivePressScale
import com.specttre404.lastxwave.ui.player.LocalMiniPlayerScrollClearance
import com.specttre404.lastxwave.ui.shell.FloatingNavDefaults
import com.specttre404.lastxwave.ui.player.LocalMusicPlayer
import com.specttre404.lastxwave.ui.theme.ExpressivePillShape

@Composable
private fun shimmerBrush(): Brush {
    val isReducedMotion = com.specttre404.lastxwave.ui.theme.LocalReducedMotion.current
    val base = MaterialTheme.colorScheme.surfaceContainerHighest
    val highlight = androidx.compose.ui.graphics.lerp(base, MaterialTheme.colorScheme.primary, 0.22f)
    if (isReducedMotion) {
        return Brush.linearGradient(
            colors = listOf(base.copy(alpha = 0.50f), highlight.copy(alpha = 0.50f)),
        )
    }
    val shimmerColors = listOf(
        base.copy(alpha = 0.35f),
        highlight.copy(alpha = 0.85f),
        base.copy(alpha = 0.35f),
    )
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateAnim by transition.animateFloat(
        initialValue = -400f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 2200
                -400f at 0 using LinearEasing
                -400f at 500 using LinearEasing
                1200f at 2000 using LinearEasing
                1200f at 2200
            },
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmerAnim",
    )
    return Brush.linearGradient(
        colors = shimmerColors,
        start = Offset(translateAnim - 300f, translateAnim - 300f),
        end = Offset(translateAnim, translateAnim),
    )
}

@Composable
fun DiscoverScreen(onBack: (() -> Unit)? = null, viewModel: DiscoverViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val musicPlayer = LocalMusicPlayer.current
    val playbackState by musicPlayer.chromeState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    var menuTrack by remember { mutableStateOf<GeneratedTrack?>(null) }
    var selectedMood by remember { mutableStateOf<com.specttre404.lastxwave.data.generate.MoodActivityPill?>(null) }
    var showFlowTuner by remember { mutableStateOf(false) }
    var flowTunerState by remember { mutableStateOf(com.specttre404.lastxwave.data.generate.FlowTunerState()) }
    val playbackQueue = remember(state.tracks) { state.tracks.map(GeneratedTrack::toPlayableTrack) }
    val playFromDiscover: (GeneratedTrack) -> Unit = { track ->
        val index = state.tracks.indexOfFirst { it.key == track.key }.coerceAtLeast(0)
        musicPlayer.playDiscoverQueue(playbackQueue, index)
    }

    val shouldLoadMore by remember(listState, state.tracks.size) {
        derivedStateOf {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= state.tracks.size - 3
        }
    }
    LaunchedEffect(shouldLoadMore, state.tracks.size) {
        if (shouldLoadMore && !state.isLoading && !state.isLoadingMore && !state.endReached && state.tracks.isNotEmpty()) viewModel.loadMore()
    }

    val isPitchBlackDiscover = com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled.current
    val isGlassDiscover = com.specttre404.lastxwave.ui.theme.fusion.LocalLiquidGlass.current
    val isDarkDiscover = com.specttre404.lastxwave.ui.theme.LocalIsDarkTheme.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                when {
                    isPitchBlackDiscover -> Color.Black
                    isGlassDiscover -> MaterialTheme.colorScheme.background.copy(alpha = if (isDarkDiscover) 0.54f else 0.62f)
                    else -> MaterialTheme.colorScheme.background
                },
            ),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (!com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled.current) {
            com.specttre404.lastxwave.ui.theme.fusion.HarmoniousPrismAppAmbientLayer(
                modifier = Modifier.fillMaxSize(),
            )
        }
        Column(
            Modifier
                .fillMaxSize()
                .adaptiveContentWidth(maxWidth = 860.dp),
        ) {
            ExpressiveHeader(
                title = "Discover Radar",
                subtitle = if (state.isYtConnected) {
                    "Fresh bops, algo-proof scouting"
                } else {
                    "Fresh bops, zero snoops"
                },
            onBack = onBack,
            actions = {
                HeaderActionIcon(Icons.Filled.Tune, "Flow Tuner") { showFlowTuner = true }
                HeaderActionIcon(Icons.Filled.BookmarkAdd, "Save as playlist", viewModel::saveAsPlaylist)
                HeaderActionIcon(Icons.Filled.Shuffle, "Shuffle Recommendations", viewModel::surpriseMe)
            },
        )
        com.specttre404.lastxwave.ui.common.MoodActivityPillStrip(
            selectedMood = selectedMood,
            onSelectMood = { next ->
                selectedMood = next
                if (next != null) {
                    val ranked = com.specttre404.lastxwave.data.generate.FlowMoodEngine.rankForFlow(
                        candidates = state.tracks.map { t ->
                            com.specttre404.lastxwave.data.generate.FlowTrackCandidate(
                                payload = t.toPlayableTrack(),
                                key = t.key,
                                isUnofficial = com.specttre404.lastxwave.data.local.UnofficialCatalogClassifier.isUnofficial(
                                    com.specttre404.lastxwave.data.local.UnofficialCatalogClassifier.classify(t.name, t.album.orEmpty()),
                                ),
                            )
                        },
                        tuner = flowTunerState,
                        mood = next,
                    )
                    if (ranked.isNotEmpty()) musicPlayer.playDiscoverQueue(ranked, 0)
                }
            },
        )
        if (showFlowTuner) {
            com.specttre404.lastxwave.ui.common.FlowTunerSheet(
                state = flowTunerState,
                onUpdate = { flowTunerState = it },
                onApply = {
                    val ranked = com.specttre404.lastxwave.data.generate.FlowMoodEngine.rankForFlow(
                        candidates = state.tracks.map { t ->
                            com.specttre404.lastxwave.data.generate.FlowTrackCandidate(
                                payload = t.toPlayableTrack(),
                                key = t.key,
                                isUnofficial = com.specttre404.lastxwave.data.local.UnofficialCatalogClassifier.isUnofficial(
                                    com.specttre404.lastxwave.data.local.UnofficialCatalogClassifier.classify(t.name, t.album.orEmpty()),
                                ),
                            )
                        },
                        tuner = flowTunerState,
                        mood = selectedMood,
                    )
                    if (ranked.isNotEmpty()) musicPlayer.playDiscoverQueue(ranked, 0)
                },
                onDismiss = { showFlowTuner = false },
            )
        }

        Box(Modifier.fillMaxSize().safeHorizontalContentPadding()) {
            val bottomPadding = FloatingNavDefaults.contentBottomPadding() + 16.dp
            Crossfade(
                targetState = state.isLoading && state.tracks.isEmpty(),
                animationSpec = tween(ExpressiveMotion.Standard, easing = FastOutSlowInEasing),
                label = "discoverState",
            ) { isLoading ->
                if (isLoading) {
                    val shimmer = shimmerBrush()
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 16.dp,
                            bottom = bottomPadding,
                        ),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        items(10) { index ->
                            SkeletonCard(
                                brush = shimmer,
                                position = when (index) {
                                    0 -> GroupPosition.TOP
                                    9 -> GroupPosition.BOTTOM
                                    else -> GroupPosition.MIDDLE
                                },
                                titleWidthFraction = listOf(0.62f, 0.48f, 0.7f, 0.55f)[index % 4],
                                subtitleWidthFraction = listOf(0.4f, 0.3f, 0.45f, 0.35f)[index % 4],
                            )
                        }
                    }
                } else when {
                    state.error != null && state.tracks.isEmpty() -> Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Something went wrong", style = MaterialTheme.typography.titleMedium)
                            Text(state.error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            TextButton(onClick = viewModel::loadInitial) { Text("Run Again") }
                        }
                    }
                    state.tracks.isEmpty() -> Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("No recommendations yet", style = MaterialTheme.typography.titleMedium)
                            Text("Listen to more music on Last.fm, then pull to refresh.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    else -> LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = bottomPadding,
                        ),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier,
                    ) {
                        if (state.tracks.size >= 3) {
                            item(key = "discover_parallax_spotlight") {
                                val spotlightItems = remember(state.tracks) {
                                    state.tracks.take(8).map { t ->
                                        com.specttre404.lastxwave.ui.common.ParallaxCoverItem(
                                            id = t.key,
                                            title = t.name,
                                            subtitle = t.artist,
                                            artworkUrl = t.artworkUrl,
                                        )
                                    }
                                }
                                Column(modifier = Modifier.padding(bottom = 12.dp)) {
                                    Text(
                                        text = "Fresh radar cuts",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(bottom = 4.dp),
                                    )
                                    com.specttre404.lastxwave.ui.common.PrismParallaxCoverFlow(
                                        items = spotlightItems,
                                        cardWidth = 156.dp,
                                        cardHeight = 156.dp,
                                        onItemClick = { idx, _ ->
                                            state.tracks.getOrNull(idx)?.let(playFromDiscover)
                                        },
                                    )
                                }
                            }
                        }
                        itemsIndexed(
                            state.tracks,
                            key = { _, t -> t.key },
                            contentType = { _, _ -> "discover_track" },
                        ) { index, track ->
                            val position = if (index == 0) GroupPosition.TOP else GroupPosition.MIDDLE
                            val isPlayingThisSong = playbackState.isPlaying &&
                                playbackState.current?.title.equals(track.name, ignoreCase = true) &&
                                playbackState.current?.artist.equals(track.artist, ignoreCase = true)

                            DiscoverCard(
                                track = track,
                                position = position,
                                isPlaying = isPlayingThisSong,
                                onPlay = { playFromDiscover(track) },
                                onMenu = { menuTrack = track },
                                modifier = Modifier.expressiveStaggeredEntrance(index),
                            )
                        }
                        if (state.isLoadingMore) {
                            item(key = "loading_more", contentType = "loading") {
                                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                    com.specttre404.lastxwave.ui.common.ExpressiveInlineLoadingIndicator()
                                }
                            }
                        }
                    }
                }
            }
        }

        state.saveResultMessage?.let { msg ->
            LaunchedEffect(msg) {
                kotlinx.coroutines.delay(3000)
                viewModel.dismissSaveResult()
            }
            Surface(shape = ExpressivePillShape, color = MaterialTheme.colorScheme.inverseSurface, modifier = Modifier.padding(16.dp)) {
                Text(msg, color = MaterialTheme.colorScheme.inverseOnSurface, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
            }
        }
    }
    }

    menuTrack?.let { track ->
        TrackContextMenuSheet(
            target = TrackMenuTarget.Track(track.name, track.artist, track.url),
            capabilities = TrackMenuCapabilities(showCopyActions = true, showDeleteScrobble = true),
            onPlayInLastWave = { playFromDiscover(track) },
            onDismiss = { menuTrack = null },
        )
    }
}

@Composable
private fun DiscoverCard(
    track: GeneratedTrack,
    position: GroupPosition,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    com.specttre404.lastxwave.ui.common.ExpressiveGroupTrackRow(
        title = track.name,
        subtitle = track.artist,
        position = position,
        isPlaying = isPlaying,
        onClick = onPlay,
        modifier = modifier.expressivePressScale(interactionSource),
        leading = {
            Box(modifier = Modifier.size(52.dp)) {
                ArtworkImage(
                    name = track.name,
                    artist = track.artist,
                    embeddedUrl = track.artworkUrl,
                    fallbackIcon = if (isPlaying) Icons.Filled.GraphicEq else Icons.Filled.MusicNote,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)),
                )
                if (isPlaying) {
                    com.specttre404.lastxwave.ui.player.PlayingWaveBars(
                        isPlaying = isPlaying,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(3.dp).size(24.dp, 18.dp),
                    )
                }
            }
        },
        trailing = { com.specttre404.lastxwave.ui.common.OverflowMenuButton(onClick = onMenu) },
    )
}

@Composable
private fun SkeletonCard(
    brush: Brush,
    position: GroupPosition = GroupPosition.SINGLE,
    titleWidthFraction: Float = 0.6f,
    subtitleWidthFraction: Float = 0.4f,
) {
    val isPitchBlack = com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled.current
    Card(
        shape = groupShape(position),
        colors = CardDefaults.cardColors(containerColor = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerHigh),
        border = if (isPitchBlack) androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).background(brush))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Box(Modifier.fillMaxWidth(titleWidthFraction).height(16.dp).clip(RoundedCornerShape(8.dp)).background(brush))
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth(subtitleWidthFraction).height(12.dp).clip(RoundedCornerShape(6.dp)).background(brush))
            }
        }
    }
}
