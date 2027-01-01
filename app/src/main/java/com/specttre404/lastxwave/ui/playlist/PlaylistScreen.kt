package com.specttre404.lastxwave.ui.playlist

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import com.specttre404.lastxwave.ui.theme.fusion.expressivePressScale
import com.specttre404.lastxwave.ui.theme.fusion.expressiveStaggeredEntrance
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.foundation.background
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.specttre404.lastxwave.data.generate.GeneratedTrack
import com.specttre404.lastxwave.data.playlist.SavedPlaylist
import com.specttre404.lastxwave.data.playlist.LIKED_SONGS_MODE
import com.specttre404.lastxwave.data.playlist.isYouTubeOnly
import com.specttre404.lastxwave.playback.toPlayableTrack
import com.specttre404.lastxwave.ui.common.ArtworkImage
import com.specttre404.lastxwave.ui.common.ExpressiveHeader
import com.specttre404.lastxwave.ui.common.PlaylistCover
import com.specttre404.lastxwave.ui.common.TrackContextMenuSheet
import com.specttre404.lastxwave.ui.common.TrackMenuCapabilities
import com.specttre404.lastxwave.ui.common.TrackMenuTarget
import com.specttre404.lastxwave.ui.common.adaptiveContentWidth
import com.specttre404.lastxwave.ui.shell.FloatingNavDefaults
import com.specttre404.lastxwave.ui.theme.ExpressivePillShape
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Faithful port of playlist.js's saved-playlists screen (§4): card list
 * backed by Room via PlaylistViewModel, expand/collapse with lazy track
 * rendering, the "just generated" regenerate bar, export bottom sheet
 * (CSV/M3U), Generate Similar, and delete — plus the shared track context
 * menu (§1.7) with Copy + Delete Scrobble enabled (this screen's full
 * capability set, matching the original's playlist.js menu exactly).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistScreen(
    onOpenPlaylist: (Long) -> Unit = {},
    viewModel: PlaylistViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val misc by viewModel.misc.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val musicPlayer = com.specttre404.lastxwave.ui.player.LocalMusicPlayer.current
    val playbackState by musicPlayer.chromeState.collectAsStateWithLifecycle()
    val addToPlaylist = com.specttre404.lastxwave.ui.player.LocalAddToPlaylist.current
    var coverEditorPlaylistId by remember { mutableStateOf<Long?>(null) }
    var coverPickerPlaylistId by remember { mutableStateOf<Long?>(null) }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val playlistId = coverPickerPlaylistId
        if (uri != null && playlistId != null) {
            val _ = runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            viewModel.setCustomCover(playlistId, uri.toString())
        }
        coverPickerPlaylistId = null
    }

    // Re-reads from Room whenever this tab regains visibility — this is how
    // a playlist just saved by Generate shows up here without polling.
    LifecycleResumeEffect(Unit) {
        viewModel.load()
        onPauseOrDispose { }
    }

    var menuTarget by remember { mutableStateOf<Pair<Long, GeneratedTrack>?>(null) }
    var showSmartCrateSheet by remember { mutableStateOf(false) }

    val isPitchBlack = com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled.current
    val isGlassPlaylist = com.specttre404.lastxwave.ui.theme.fusion.LocalLiquidGlass.current
    val isDarkPlaylist = com.specttre404.lastxwave.ui.theme.LocalIsDarkTheme.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                when {
                    isPitchBlack -> Color.Black
                    isGlassPlaylist -> MaterialTheme.colorScheme.background.copy(alpha = if (isDarkPlaylist) 0.54f else 0.62f)
                    else -> MaterialTheme.colorScheme.background
                },
            ),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .adaptiveContentWidth(maxWidth = 860.dp)
                .align(Alignment.TopCenter),
        ) {
            var sortMenuExpanded by remember { mutableStateOf(false) }
            ExpressiveHeader(
                title = "Crates",
                subtitle = if (state.playlists.any { it.isYouTubeOnly && it.remoteTrackCount == null }) {
                    "${state.playlists.size} Crates"
                } else {
                    "${state.playlists.size} Crates \u00b7 ${state.playlists.sumOf { it.remoteTrackCount ?: it.tracks.size }} Bops"
                },
                actions = {
                    IconButton(
                        onClick = viewModel::scanLocalDeviceAudio,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(Icons.Filled.AudioFile, contentDescription = "Scan local device audio", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(
                        onClick = viewModel::openCreateDialog,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Create custom playlist")
                    }
                    IconButton(
                        onClick = { showSmartCrateSheet = true },
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = "Smart Crate Builder", tint = MaterialTheme.colorScheme.primary)
                    }
                    Box {
                        Surface(
                            onClick = { sortMenuExpanded = true },
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            tonalElevation = 1.dp,
                            modifier = Modifier.heightIn(min = 34.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Sort,
                                    contentDescription = "Sort playlists",
                                    modifier = Modifier.size(15.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "Sort",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false },
                            shape = RoundedCornerShape(22.dp),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            tonalElevation = 4.dp,
                            shadowElevation = 10.dp,
                            modifier = Modifier.padding(vertical = 4.dp),
                        ) {
                            DropdownMenuItem(text = { Text("Newest first") }, onClick = { viewModel.setSortMode(PlaylistSortMode.DATE_DESC); sortMenuExpanded = false })
                            DropdownMenuItem(text = { Text("Oldest first") }, onClick = { viewModel.setSortMode(PlaylistSortMode.DATE_ASC); sortMenuExpanded = false })
                            DropdownMenuItem(text = { Text("Name") }, onClick = { viewModel.setSortMode(PlaylistSortMode.NAME); sortMenuExpanded = false })
                            DropdownMenuItem(text = { Text("Track count") }, onClick = { viewModel.setSortMode(PlaylistSortMode.TRACK_COUNT); sortMenuExpanded = false })
                        }
                    }
                },
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            ) {
                val visiblePlaylists = remember(state.playlists) {
                    state.playlists.filterNot { pl ->
                        pl.title.equals("Titan", ignoreCase = true) ||
                        pl.title.contains("Titan", ignoreCase = true) ||
                        pl.title.contains("Episodes for Later", ignoreCase = true) ||
                        pl.title.contains("Podcast", ignoreCase = true) ||
                        pl.title.equals("Serene Reverie", ignoreCase = true) ||
                        pl.title.contains("Serene Reverie", ignoreCase = true)
                    }
                }
                val pinnedPlaylists = remember(visiblePlaylists, misc.pinnedCrateIds) {
                    val pinnedIds = misc.pinnedCrateIds.toSet()
                    visiblePlaylists.filter { it.isPinned || it.id.toString() in pinnedIds }.take(com.specttre404.lastxwave.data.local.LibraryOrganizationHelpers.MAX_PINNED_CRATES)
                }

                when {
                    state.isLoading && state.playlists.isEmpty() && !state.isGenerating -> LoadingState()
                    state.playlists.isEmpty() && !state.isGenerating -> EmptyState()
                    else -> LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = FloatingNavDefaults.contentBottomPadding()),
                        verticalArrangement = Arrangement.spacedBy(com.specttre404.lastxwave.ui.common.GroupGap),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (state.isGenerating) {
                            item(key = "generationProgress", contentType = "generationProgress") {
                                com.specttre404.lastxwave.ui.common.GenerationProgressCard(message = state.generatingMessage)
                            }
                        }

                        item(key = "smart_dynamic_crates_rail") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                                Text("Live Smart Crates", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(com.specttre404.lastxwave.data.local.SmartCratePreset.entries, key = { "smart_${it.id}" }) { preset ->
                                        val smartCandidates = remember(state.playlists, preset) {
                                            val all = state.playlists.flatMap { pl ->
                                                pl.tracks.map { tr ->
                                                    com.specttre404.lastxwave.data.local.SmartCrateTrackCandidate(
                                                        key = tr.key,
                                                        title = tr.name,
                                                        artist = tr.artist,
                                                        album = tr.album.orEmpty(),
                                                        artworkUrl = tr.artworkUrl,
                                                        formatBadge = "",
                                                        isLocalOrDownloaded = false,
                                                        bitDepth = 16,
                                                        sampleRateHz = 44_100,
                                                        durationMs = 0L,
                                                        playCount = 0,
                                                        playCountLast30d = 0,
                                                        addedAtMs = System.currentTimeMillis(),
                                                    )
                                                }
                                            }
                                            com.specttre404.lastxwave.data.local.SmartCrateRuleEngine.evaluateSmartCrate(preset, all)
                                        }
                                        Surface(
                                            shape = com.specttre404.lastxwave.ui.theme.fusion.rememberPrismCornerShape(20.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                                            onClick = {
                                                android.widget.Toast.makeText(
                                                    context,
                                                    "${preset.title}: ${smartCandidates.size} bops locked",
                                                    android.widget.Toast.LENGTH_SHORT,
                                                ).show()
                                            },
                                        ) {
                                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                                Text(preset.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                                Text(
                                                    "${smartCandidates.size} bops · ${preset.subtitle}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (pinnedPlaylists.isNotEmpty()) {
                            item(key = "pinned_top4_crates") {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                                    Text("Top ${pinnedPlaylists.size} Pinned Crates", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        items(pinnedPlaylists, key = { "pin_${it.id}" }) { crate ->
                                            Surface(
                                                shape = com.specttre404.lastxwave.ui.theme.fusion.rememberPrismCornerShape(20.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                                onClick = {
                                                    val enabledScopes = if (misc.vaultLockCratesEnabled) {
                                                        setOf(com.specttre404.lastxwave.security.VaultLockScope.PRIVATE_CRATES)
                                                    } else emptySet()
                                                    val unlocked = com.specttre404.lastxwave.security.VaultBiometricLock.isScopeUnlocked(
                                                        scope = com.specttre404.lastxwave.security.VaultLockScope.PRIVATE_CRATES,
                                                        enabledScopes = enabledScopes,
                                                    )
                                                    val hostActivity = context as? android.app.Activity
                                                    if (!unlocked && hostActivity != null) {
                                                        com.specttre404.lastxwave.security.VaultBiometricLock.authenticate(
                                                            activity = hostActivity,
                                                            scope = com.specttre404.lastxwave.security.VaultLockScope.PRIVATE_CRATES,
                                                            title = "Open Pinned Vault Crate",
                                                            subtitle = "Verify to peek inside ${crate.title}",
                                                            onSuccess = { onOpenPlaylist(crate.id) },
                                                            onError = { msg -> android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show() },
                                                        )
                                                    } else {
                                                        onOpenPlaylist(crate.id)
                                                    }
                                                },
                                                modifier = Modifier.width(156.dp),
                                            ) {
                                                Column(Modifier.padding(12.dp)) {
                                                    Text(crate.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                                    Text("${crate.remoteTrackCount ?: crate.tracks.size} bops", style = com.specttre404.lastxwave.ui.theme.TabularNumericStyle, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "smart_playlists") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                                Text("Smart Auto-Playlists", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    val smarts = listOf(
                                        listOf(-101L, "Top 50 Most Played", "Most played tracks", androidx.compose.material.icons.Icons.AutoMirrored.Filled.TrendingUp),
                                        listOf(-102L, "Recently Added", "Last 30 days", Icons.Filled.History),
                                        listOf(-103L, "Forgotten Favorites", "Unplayed in >60 days", Icons.Filled.AutoAwesome),
                                        listOf(-104L, "Hi-Res Lossless Only", "24-bit / 96kHz FLAC", Icons.Filled.HighQuality),
                                    )
                                    items(smarts) { item ->
                                        val id = item[0] as Long
                                        val title = item[1] as String
                                        val sub = item[2] as String
                                        val icon = item[3] as androidx.compose.ui.graphics.vector.ImageVector
                                        Surface(
                                            shape = RoundedCornerShape(24.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                                            onClick = { onOpenPlaylist(id) },
                                            modifier = Modifier.width(170.dp),
                                        ) {
                                            Column(Modifier.padding(14.dp)) {
                                                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                Spacer(Modifier.height(8.dp))
                                                Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                                                Text(sub, style = com.specttre404.lastxwave.ui.theme.TabularNumericStyle, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (state.justSavedBannerVisible) {
                            item(key = "banner") {
                                LaunchedEffect(state.justSavedBannerVisible) {
                                    kotlinx.coroutines.delay(3000)
                                    viewModel.dismissJustSavedBanner()
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        "Playlist saved!",
                                        modifier = Modifier.padding(14.dp),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                        }

                        if (misc.compactFourColumnGrid) {
                            items(visiblePlaylists.chunked(4), key = { chunk -> chunk.joinToString("_") { it.id.toString() } }) { chunk ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().animateItem(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    for (playlist in chunk) {
                                        CompactPlaylistCard(
                                            playlist = playlist,
                                            isPlaying = playbackState.isPlaying && playbackState.sourceLabel == playlist.title,
                                            pitchBlackMonochrome = misc.pitchBlackMonochrome,
                                            onClick = { onOpenPlaylist(playlist.id) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    if (chunk.size < 4) {
                                        Spacer(Modifier.weight((4 - chunk.size).toFloat()))
                                    }
                                }
                            }
                        } else {
                            itemsIndexed(visiblePlaylists, key = { index, playlist -> "${playlist.id}_$index" }) { index, playlist ->
                                val isNewest = playlist.id == state.newestId
                                Box(Modifier.animateItem().expressiveStaggeredEntrance(index)) {
                                    PlaylistCard(
                                        playlist = playlist,
                                        isNewest = isNewest,
                                        position = com.specttre404.lastxwave.ui.common.groupPositionFor(index, visiblePlaylists.size),
                                        isRegenerating = state.regeneratingId == playlist.id,
                                        currentTrack = playbackState.current,
                                        isPlaying = playbackState.isPlaying,
                                        playbackSource = playbackState.sourceLabel,
                                        pitchBlackMonochrome = misc.pitchBlackMonochrome,
                                        onClick = { onOpenPlaylist(playlist.id) },
                                        onExport = { viewModel.openExportSheet(playlist.id) },
                                        onRename = { viewModel.requestRename(playlist.id) },
                                        onEditCover = { coverEditorPlaylistId = playlist.id },
                                        onTogglePin = { viewModel.togglePinned(playlist.id) },
                                        onRegenerate = {
                                            viewModel.regenerate(playlist.id) { newId ->
                                                onOpenPlaylist(newId)
                                            }
                                        },
                                        onDelete = { viewModel.requestDelete(playlist.id) },
                                        onMakeLocal = { viewModel.makeLocal(playlist.id) },
                                        onPlay = {
                                            musicPlayer.playQueue(
                                                playlist.tracks.map(GeneratedTrack::toPlayableTrack),
                                                startIndex = 0,
                                                sourceLabel = playlist.title,
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        state.toastMessage?.let { msg ->
            LaunchedEffect(msg) {
                kotlinx.coroutines.delay(3000)
                viewModel.dismissToast()
            }
            Surface(
                shape = ExpressivePillShape,
                color = MaterialTheme.colorScheme.inverseSurface,
                modifier = Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = FloatingNavDefaults.contentBottomPadding() + 12.dp),
            ) {
                Text(msg, color = MaterialTheme.colorScheme.inverseOnSurface, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
            }
        }
    }

    if (showSmartCrateSheet) {
        SmartCrateSheet(
            onCreateCrate = { title, criteria ->
                viewModel.buildAndSaveSmartCrate(title, criteria)
            },
            onDismiss = { showSmartCrateSheet = false },
        )
    }

    // ── Export bottom sheet (§4.6) ──
    state.exportSheetForPlaylistId?.let { id ->
        ExportBottomSheet(
            onDismiss = viewModel::dismissExportSheet,
            onSaveCsv = { viewModel.exportSave(id, ExportFormat.CSV) },
            onSaveM3u = { viewModel.exportSave(id, ExportFormat.M3U) },
            onShareCsv = { viewModel.exportShare(id, ExportFormat.CSV) },
            onShareM3u = { viewModel.exportShare(id, ExportFormat.M3U) },
        )
    }

    // ── Delete confirm dialog ──
    if (state.deleteConfirmForPlaylistId != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissDeleteConfirm,
            title = { Text("Delete playlist?") },
            text = { Text("This can't be undone.") },
            confirmButton = { TextButton(onClick = viewModel::confirmDelete) { Text("Nuke") } },
            dismissButton = { TextButton(onClick = viewModel::dismissDeleteConfirm) { Text("Bail") } },
        )
    }

    // ── Delete-scrobble authorization-required dialog ──
    if (state.createDialogVisible) {
        var title by remember(state.createDialogVisible) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = viewModel::dismissCreateDialog,
            title = { Text("Create custom playlist") },
            text = {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Playlist name") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.createCustomPlaylist(title) }, enabled = title.isNotBlank()) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = viewModel::dismissCreateDialog) { Text("Bail") } },
        )
    }

    state.renamePlaylistId?.let { playlistId ->
        val playlist = state.playlists.firstOrNull { it.id == playlistId }
        var title by remember(playlistId) { mutableStateOf(playlist?.title.orEmpty()) }
        AlertDialog(
            onDismissRequest = viewModel::dismissRename,
            title = { Text("Rename crate") },
            text = {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Crate name") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.renamePlaylist(title) }, enabled = title.isNotBlank()) { Text("Rename") }
            },
            dismissButton = { TextButton(onClick = viewModel::dismissRename) { Text("Bail") } },
        )
    }

    coverEditorPlaylistId?.let { playlistId ->
        state.playlists.firstOrNull { it.id == playlistId }?.let { playlist ->
            AlertDialog(
                onDismissRequest = { coverEditorPlaylistId = null },
                title = { Text("Crate cover") },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        PlaylistCover(playlist = playlist, modifier = Modifier.size(132.dp), cornerRadius = 26.dp)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            if (playlist.customCoverUri.isNullOrBlank()) {
                                "Auto-art pulls the cover from your first bop with artwork tags."
                            } else {
                                "Custom cover locked onto this crate."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            coverPickerPlaylistId = playlist.id
                            coverEditorPlaylistId = null
                            coverPicker.launch(arrayOf("image/*"))
                        },
                    ) {
                        Text(if (playlist.customCoverUri.isNullOrBlank()) "Choose image" else "Change image")
                    }
                },
                dismissButton = {
                    Row {
                        if (!playlist.customCoverUri.isNullOrBlank()) {
                            TextButton(
                                onClick = {
                                    viewModel.setCustomCover(playlist.id, null)
                                    coverEditorPlaylistId = null
                                },
                            ) { Text("Use automatic") }
                        }
                        TextButton(onClick = { coverEditorPlaylistId = null }) { Text("Lock In") }
                    }
                },
            )
        }
    }

    if (state.deleteScrobbleAuthRequired) {
        AlertDialog(
            onDismissRequest = viewModel::dismissDeleteScrobbleAuthRequired,
            title = { Text("Not Available") },
            text = { Text("Deleting scrobbles needs a Last.fm session key, which this sign-in method (API key + username) doesn't obtain.") },
            confirmButton = { TextButton(onClick = viewModel::dismissDeleteScrobbleAuthRequired) { Text("OK") } },
        )
    }

    // ── Shared track context menu (§1.7) ──
    menuTarget?.let { (playlistId, track) ->
        TrackContextMenuSheet(
            target = TrackMenuTarget.Track(track.name, track.artist, track.url),
            capabilities = TrackMenuCapabilities(showCopyActions = true, showDeleteScrobble = true),
            playbackSourceLabel = state.playlists.firstOrNull { it.id == playlistId }?.title ?: "Playlists",
            onDismiss = { menuTarget = null },
            onDeleteScrobble = { name, artist -> viewModel.deleteScrobble(name, artist) },
            onRefreshArtwork = { viewModel.refreshArtwork(track.name, track.artist) },
        )
    }
}

@Composable
private fun CountPill(text: String) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier.heightIn(min = 34.dp),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxHeight()) {
            Text(
                text,
                style = com.specttre404.lastxwave.ui.theme.TabularNumericStyle.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun LoadingState() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        com.specttre404.lastxwave.ui.common.ExpressiveLoadingIndicator()
    }
}

@Composable
private fun EmptyState() {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(shape = ExpressivePillShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(96.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(40.dp))
                }
            }
            Spacer(Modifier.height(14.dp))
            Text("No crates cooked yet", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(6.dp))
            Text(
                "Cook a fresh crate or yank public stacks over from Spotify, Apple Music, or YouTube Music",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun CompactPlaylistCard(
    playlist: SavedPlaylist,
    isPlaying: Boolean,
    pitchBlackMonochrome: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isDark = com.specttre404.lastxwave.ui.theme.LocalIsDarkTheme.current
    val effectivePitchBlack = pitchBlackMonochrome && isDark

    Surface(
        onClick = {
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
            onClick()
        },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(16.dp),
        color = if (effectivePitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (effectivePitchBlack) Color.White else MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (playlist.isPinned) {
                MaterialTheme.colorScheme.primary
            } else if (effectivePitchBlack) {
                Color.White.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f)
            },
        ),
        modifier = modifier.expressivePressScale(interactionSource),
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(modifier = Modifier.aspectRatio(1f).fillMaxWidth()) {
                PlaylistCover(playlist = playlist, modifier = Modifier.fillMaxSize(), cornerRadius = 12.dp)
                if (isPlaying) {
                    com.specttre404.lastxwave.ui.player.PlayingWaveBars(
                        isPlaying = isPlaying,
                        modifier = Modifier.align(Alignment.BottomStart).padding(4.dp).size(20.dp, 14.dp),
                    )
                }
                if (playlist.isPinned) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(20.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Filled.PushPin,
                                contentDescription = "Pinned",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = playlist.title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            com.specttre404.lastxwave.ui.common.RollingMetricBadge(
                value = "${playlist.remoteTrackCount ?: playlist.tracks.size} trk",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun PlaylistCard(
    playlist: SavedPlaylist,
    isNewest: Boolean,
    position: com.specttre404.lastxwave.ui.common.GroupPosition,
    isRegenerating: Boolean,
    currentTrack: com.specttre404.lastxwave.playback.PlayableTrack?,
    isPlaying: Boolean,
    playbackSource: String,
    pitchBlackMonochrome: Boolean = false,
    onClick: () -> Unit,
    onExport: () -> Unit,
    onRename: () -> Unit,
    onEditCover: () -> Unit,
    onTogglePin: () -> Unit,
    onRegenerate: () -> Unit,
    onDelete: () -> Unit,
    onMakeLocal: () -> Unit,
    onPlay: () -> Unit,
) {
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val isThisPlaylistPlaying = isPlaying && playbackSource == playlist.title
    var menuExpanded by remember { mutableStateOf(false) }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    // Hoisted above the tracks-empty branch: remember calls must run
    // unconditionally so slot-table positions stay stable when YTM sync
    // flips tracks between empty and non-empty.
    val playInteractionSource = remember { MutableInteractionSource() }
    val isPlayPressed by playInteractionSource.collectIsPressedAsState()
    val playScale by animateFloatAsState(
        targetValue = if (isPlayPressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "playScale",
    )
    val cardScale by animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "cardPress",
    )
    val isDark = com.specttre404.lastxwave.ui.theme.LocalIsDarkTheme.current
    val effectivePitchBlack = pitchBlackMonochrome && isDark
    val cardBackground by animateColorAsState(
        targetValue = when {
            effectivePitchBlack -> Color.Black
            isThisPlaylistPlaying -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = tween(350),
        label = "cardBg",
    )

    Card(
        shape = com.specttre404.lastxwave.ui.common.groupShape(position),
        colors = CardDefaults.cardColors(
            containerColor = cardBackground,
            contentColor = if (effectivePitchBlack) Color.White else MaterialTheme.colorScheme.onSurface,
        ),
        border = BorderStroke(
            width = 1.dp,
            color = when {
                playlist.isPinned -> MaterialTheme.colorScheme.primary
                effectivePitchBlack -> Color.White.copy(alpha = 0.35f)
                else -> Color.Transparent
            },
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                        onClick()
                    },
                    onLongClick = {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                        clipboard.setText(androidx.compose.ui.text.AnnotatedString(playlist.title))
                    },
                )
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(60.dp)) {
                PlaylistCover(playlist = playlist, modifier = Modifier.fillMaxSize(), cornerRadius = 14.dp)
                if (isThisPlaylistPlaying) {
                    com.specttre404.lastxwave.ui.player.PlayingWaveBars(
                        isPlaying = isThisPlaylistPlaying,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp).size(24.dp, 18.dp),
                    )
                }
                if (isRegenerating) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.62f),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            com.specttre404.lastxwave.ui.common.ExpressiveInlineLoadingIndicator(
                                size = 26.dp,
                                color = androidx.compose.ui.graphics.Color.White,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        playlist.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (playlist.isPinned) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            Icons.Filled.PushPin,
                            contentDescription = "Pinned",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    if (playlist.isYouTubeOnly) {
                        "YouTube Music • ${playlist.remoteTrackCount?.let { "$it tracks" } ?: "Connected account"}"
                    } else {
                        "${playlist.tracks.size} tracks \u00b7 ${formatDate(playlist.createdAtMillis)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Quick play button
            if (playlist.tracks.isNotEmpty()) {
                Surface(
                    onClick = onPlay,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    interactionSource = playInteractionSource,
                    modifier = Modifier
                        .size(38.dp)
                        .graphicsLayer {
                            scaleX = playScale
                            scaleY = playScale
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Filled.PlayArrow,
                            contentDescription = "Play playlist",
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Spacer(Modifier.width(4.dp))
            }

            // More options menu
            Box {
                IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Filled.MoreVert,
                        contentDescription = "Playlist options",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    shape = RoundedCornerShape(22.dp),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 4.dp,
                    shadowElevation = 10.dp,
                ) {
                    DropdownMenuItem(
                        text = { Text(if (playlist.isPinned) "Unpin" else "Pin") },
                        leadingIcon = { Icon(Icons.Filled.PushPin, contentDescription = null) },
                        onClick = { onTogglePin(); menuExpanded = false },
                    )
                    if (playlist.isYouTubeOnly) {
                        DropdownMenuItem(
                            text = { Text("Make available locally") },
                            leadingIcon = { Icon(Icons.Filled.BookmarkAdd, contentDescription = null) },
                            onClick = { onMakeLocal(); menuExpanded = false },
                        )
                    } else {
                        if (playlist.mode != LIKED_SONGS_MODE) {
                            DropdownMenuItem(
                                text = { Text(if (isRegenerating) "Regenerating…" else "Regenerate") },
                                leadingIcon = { Icon(Icons.Filled.Refresh, contentDescription = null) },
                                enabled = !isRegenerating,
                                onClick = { onRegenerate(); menuExpanded = false },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Change cover") },
                            leadingIcon = { Icon(Icons.Filled.PhotoLibrary, contentDescription = null) },
                            onClick = { onEditCover(); menuExpanded = false },
                        )
                        if (playlist.mode != LIKED_SONGS_MODE) {
                            DropdownMenuItem(
                                text = { Text("Rename") },
                                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                                onClick = { onRename(); menuExpanded = false },
                            )
                        }
                    }
                    if (!playlist.isYouTubeOnly) {
                        DropdownMenuItem(
                            text = { Text("Export") },
                            leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null) },
                            onClick = { onExport(); menuExpanded = false },
                        )
                    }
                    if (!playlist.isYouTubeOnly) {
                        DropdownMenuItem(
                            text = { Text("Nuke", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                            onClick = { onDelete(); menuExpanded = false },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExportBottomSheet(
    onDismiss: () -> Unit,
    onSaveCsv: () -> Unit,
    onSaveM3u: () -> Unit,
    onShareCsv: () -> Unit,
    onShareM3u: () -> Unit,
) {
    var selected by remember { mutableStateOf(ExportFormat.CSV) }
    val sheetState = rememberModalBottomSheetState()

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.padding(20.dp)) {
            Text("Export Crate", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(10.dp))

            FormatOptionRow(
                title = "CSV",
                description = "Spreadsheet-ready bop sheet",
                selected = selected == ExportFormat.CSV,
                onClick = { selected = ExportFormat.CSV },
            )
            Spacer(Modifier.height(8.dp))
            FormatOptionRow(
                title = "M3U",
                description = "Universal deck crate file",
                selected = selected == ExportFormat.M3U,
                onClick = { selected = ExportFormat.M3U },
            )

            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Bail") }
                TextButton(
                    onClick = { if (selected == ExportFormat.CSV) onSaveCsv() else onSaveM3u() },
                    modifier = Modifier.weight(1f),
                ) { Text("Stash") }
                TextButton(
                    onClick = { if (selected == ExportFormat.CSV) onShareCsv() else onShareM3u() },
                    modifier = Modifier.weight(1f),
                ) { Text("Drop") }
            }
        }
    }
}

@Composable
private fun FormatOptionRow(title: String, description: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(14.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun formatDate(millis: Long): String =
    SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(millis))

