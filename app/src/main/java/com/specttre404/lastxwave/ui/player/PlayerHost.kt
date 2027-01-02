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

/** Tabs supported within the full-screen player view. */
enum class FullPlayerTab {
    /** Main Now Playing artwork, controls, and transport. */
    NOW_PLAYING,
    /** Synchronized & static lyrics display. */
    LYRICS,
    /** Up-next playing queue. */
    QUEUE
}

val LocalMusicPlayer = staticCompositionLocalOf<MusicPlayer> {
    error("MusicPlayer is only available inside PlayerHost")
}

val LocalAddToPlaylist = staticCompositionLocalOf<(PlayableTrack) -> Unit> {
    error("Add-to-playlist is only available inside PlayerHost")
}

val LocalExpandPlayer = staticCompositionLocalOf<() -> Unit> { {} }

/**
 * Extra list-end clearance needed while the collapsed player overlays a
 * screen. The Material 3 bar is about 86dp tall; 88dp clears it without
 * leaving a large empty band at the end of short lists.
 */
val LocalMiniPlayerScrollClearance = staticCompositionLocalOf { 0.dp }

/**
 * ViewModel managing state for the persistent music player, lyrics fetching,
 * playlist management, and audio presets.
 */
@HiltViewModel
class PlayerViewModel @Inject constructor(
    val player: MusicPlayer,
    private val playlistRepository: PlaylistRepository,
    private val lyricsRepository: LyricsRepository,
    private val settingsPreferences: com.specttre404.lastxwave.data.local.SettingsPreferences,
    val navigator: com.specttre404.lastxwave.ui.navigation.ArtistAlbumNavigator,
    val genreExplorer: com.specttre404.lastxwave.ui.genres.GenreExplorer,
    val mixLauncher: com.specttre404.lastxwave.ui.generate.MixLauncher,
    private val ytMusicLibraryManager: com.specttre404.lastxwave.data.ytmusic.YtMusicLibraryManager,
    private val likedSongsManager: com.specttre404.lastxwave.data.playlist.LikedSongsManager,
    private val scrobbleRepository: com.specttre404.lastxwave.data.repository.ScrobbleRepository,
    private val trackAudioPresetDao: com.specttre404.lastxwave.data.local.db.TrackAudioPresetDao,
    val aiMusicShield: com.specttre404.lastxwave.data.filter.AiMusicShield,
) : ViewModel() {
    val navEvents = navigator.events
    val state = player.state

    /** Saves a custom speed, pitch, and volume trim preset for a track. */
    fun saveTrackAudioPreset(trackKey: String, speed: Float, pitchSemitones: Float, volumeTrim: Float) {
        viewModelScope.launch(Dispatchers.IO) {
            trackAudioPresetDao.insertOrUpdate(
                com.specttre404.lastxwave.data.local.db.TrackAudioPresetEntity(
                    trackKey = trackKey,
                    speed = speed,
                    pitchSemitones = pitchSemitones,
                    volumeTrim = volumeTrim,
                    updatedAtMillis = System.currentTimeMillis(),
                )
            )
        }
    }

    /** Resets and removes any custom audio preset for a track. */
    fun resetTrackAudioPreset(trackKey: String) {
        viewModelScope.launch(Dispatchers.IO) {
            trackAudioPresetDao.deleteByTrackKey(trackKey)
        }
    }
    val chromeState = player.chromeState
    val progressState = player.progressState
    val fullPlayerState = player.state
        .map { it.copy(positionMs = 0L, bufferedPositionMs = 0L) }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, player.state.value.copy(positionMs = 0L, bufferedPositionMs = 0L))
    val settings: StateFlow<com.specttre404.lastxwave.data.local.MiscSettings> = settingsPreferences.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), com.specttre404.lastxwave.data.local.MiscSettings())
    private val _customPlaylists = MutableStateFlow<List<SavedPlaylist>>(emptyList())
    val customPlaylists = _customPlaylists.asStateFlow()
    private var customPlaylistsLoaded = false
    val likedTrackKeys = likedSongsManager.likedTrackKeys

    /** Opens the artist details page. */
    fun openArtist(name: String, browseId: String? = null) {
        navigator.openArtist(name, browseId)
    }

    /** Opens the album details page. */
    fun openAlbum(title: String, artist: String = "", browseId: String? = null) {
        navigator.openAlbum(title, artist, browseId)
    }

    /** Toggles the display of translated lyrics. */
    fun toggleLyricsTranslation() {
        viewModelScope.launch {
            settingsPreferences.setShowLyricsTranslation(!settings.value.showLyricsTranslation)
        }
    }

    /** Toggles the display of phonetic/romanized lyrics. */
    fun toggleLyricsPhonetic() {
        viewModelScope.launch {
            settingsPreferences.setShowLyricsPhonetic(!settings.value.showLyricsPhonetic)
        }
    }

    /** Persists double-tap artwork seek step in seconds. */
    fun setDoubleTapSeekSeconds(seconds: Int) {
        viewModelScope.launch {
            settingsPreferences.setDoubleTapSeekSeconds(seconds)
        }
    }

    /** Persists per-track lyric sync offset (ms) in LRU-500 JSON storage. */
    fun saveLyricSyncOffset(trackId: String, offsetMs: Long) {
        viewModelScope.launch {
            settingsPreferences.saveLyricSyncOffsetForTrack(trackId, offsetMs)
        }
    }

    /** Persists AETHER lyrics typography and inactive-line blur preferences. */
    fun updateLyricsStyle(sizeScale: Float, weight: String, align: String, blurInactive: Boolean) {
        viewModelScope.launch {
            settingsPreferences.setLyricsFontSizeScale(sizeScale)
            settingsPreferences.setLyricsFontWeight(weight)
            settingsPreferences.setLyricsAlignment(align)
            settingsPreferences.setLyricsBlurInactiveLines(blurInactive)
        }
    }

    /** Applies imported or manually edited local lyrics directly to the active player view. */
    fun applyCustomLyrics(custom: LyricsUiState.Success) {
        _lyricsState.value = custom
    }

    private val _lyricsState = MutableStateFlow<LyricsUiState>(LyricsUiState.Idle)
    val lyricsState = _lyricsState.asStateFlow()

    private var currentTrackLyricsKey: String? = null
    private var lyricsJob: Job? = null

    init {
        viewModelScope.launch {
            playlistRepository.changes.collect {
                if (customPlaylistsLoaded) refreshCustomPlaylists()
            }
        }
        viewModelScope.launch {
            ytMusicLibraryManager.playlists.collect {
                if (customPlaylistsLoaded) refreshCustomPlaylists()
            }
        }
        viewModelScope.launch {
            combine(
                player.chromeState.map { it.current }.distinctUntilChanged(),
                settingsPreferences.settings.map { it.wordByWordLyrics }.distinctUntilChanged(),
            ) { track, wordByWord -> track to wordByWord }.collect { (track, wordByWord) ->
                val key = track?.let { "${it.artist}|${it.title}|$wordByWord" }
                if (key != currentTrackLyricsKey) {
                    currentTrackLyricsKey = key
                    if (track != null) {
                        loadLyrics(track, forceRefresh = false)
                    } else {
                        lyricsJob?.cancel()
                        _lyricsState.value = LyricsUiState.Idle
                    }
                }
            }
        }
    }

    private suspend fun refreshCustomPlaylists() {
        try {
            _customPlaylists.value = (playlistRepository.getAll()
                .filter { it.mode == "custom" || it.mode == LIKED_SONGS_MODE }
                .sortedByDescending { it.mode == LIKED_SONGS_MODE } + ytMusicLibraryManager.playlists.value)
                .distinctBy { it.id }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            customPlaylistsLoaded = false
            android.util.Log.e("PlayerViewModel", "Couldn't refresh playlists", error)
        }
    }

    /** Prepares and loads custom playlists on demand. */
    fun prepareCustomPlaylists() {
        if (customPlaylistsLoaded) return
        customPlaylistsLoaded = true
        viewModelScope.launch { refreshCustomPlaylists() }
    }

    /** Loads lyrics for the given [track], optionally forcing a cache refresh. */
    fun loadLyrics(track: PlayableTrack, forceRefresh: Boolean = false) {
        lyricsJob?.cancel()
        lyricsJob = viewModelScope.launch {
            _lyricsState.value = LyricsUiState.Loading
            val durationSeconds = if (player.state.value.durationMs > 0) {
                (player.state.value.durationMs / 1000).toInt()
            } else null

            val result = try {
                lyricsRepository.getLyrics(
                    track.title, track.artist, track.album, durationSeconds, forceRefresh,
                    wordByWord = settingsPreferences.settings.first().wordByWordLyrics,
                    onPartialResult = { partial ->
                        withContext(Dispatchers.Main.immediate) {
                            coroutineContext.ensureActive()
                            publishLyrics(partial)
                        }
                    },
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                LyricsResult.Error(error.message ?: "Couldn't load lyrics")
            }
            coroutineContext.ensureActive()
            if (result is LyricsResult.Success || _lyricsState.value !is LyricsUiState.Success) {
                publishLyrics(result)
            }
        }
    }

    private fun publishLyrics(result: LyricsResult) {
        when (result) {
            is LyricsResult.Success -> {
                _lyricsState.value = LyricsUiState.Success(
                    lines = result.lines,
                    isSynced = result.isSynced,
                    isWordSynced = result.isWordSynced,
                    plainLyrics = result.plainLyrics,
                    isInstrumental = result.isInstrumental,
                    source = result.source,
                )
            }
            is LyricsResult.Empty -> {
                _lyricsState.value = LyricsUiState.Empty
            }
            is LyricsResult.Error -> {
                _lyricsState.value = LyricsUiState.Error(result.message)
            }
        }
    }

    /** Retries lyrics loading for the currently active track. */
    fun retryLyrics() {
        val track = player.state.value.current ?: return
        loadLyrics(track, forceRefresh = true)
    }

    /** Adds [track] to the specified [playlistIds], respecting [duplicatePlaylistIds]. */
    fun addToPlaylists(
        playlistIds: Set<Long>,
        duplicatePlaylistIds: Set<Long>,
        track: PlayableTrack,
    ) {
        if (playlistIds.isEmpty()) return
        viewModelScope.launch {
            runCatchingCancellable {
                val generatedTrack = track.toGeneratedTrack()
                var remoteChanged = false
                playlistIds.forEach { playlistId ->
                    val allowDuplicate = playlistId in duplicatePlaylistIds
                    if (playlistId < 0L) {
                        val added = ytMusicLibraryManager.addTrack(playlistId, generatedTrack, allowDuplicate)
                        remoteChanged = remoteChanged || added
                    } else {
                        playlistRepository.addTrack(
                            id = playlistId,
                            track = generatedTrack,
                            allowDuplicate = allowDuplicate,
                        )
                    }
                }
                if (remoteChanged) {
                    ytMusicLibraryManager.refresh()
                    refreshCustomPlaylists()
                }
            }
        }
    }

    /** Checks for duplicate track IDs across local and remote playlists. */
    suspend fun findDuplicatePlaylistIds(playlistIds: Set<Long>, track: PlayableTrack): Set<Long> {
        val generatedTrack = track.toGeneratedTrack()
        val localDuplicates = _customPlaylists.value
            .filter { playlist ->
                playlist.id in playlistIds &&
                    playlist.remotePlaylistId == null &&
                    playlist.tracks.any {
                        it.key == generatedTrack.key ||
                            (it.name.equals(generatedTrack.name, ignoreCase = true) && it.artist.equals(generatedTrack.artist, ignoreCase = true))
                    }
            }
            .mapTo(mutableSetOf(), SavedPlaylist::id)
        val remoteIds = playlistIds.filterTo(mutableSetOf()) { it < 0L }
        return localDuplicates + ytMusicLibraryManager.findDuplicatePlaylistIds(remoteIds, generatedTrack)
    }

    /** Checks for duplicate track IDs against cached playlist data. */
    suspend fun findCachedDuplicatePlaylistIds(playlistIds: Set<Long>, track: PlayableTrack): Set<Long> {
        val generatedTrack = track.toGeneratedTrack()
        val remoteIds = playlistIds.filterTo(mutableSetOf()) { it < 0L }
        return ytMusicLibraryManager.findCachedDuplicatePlaylistIds(remoteIds, generatedTrack)
    }

    /** Creates a new custom playlist with [title] and inserts [track]. */
    fun createPlaylistAndAdd(title: String, track: PlayableTrack) {
        if (title.isBlank()) return
        viewModelScope.launch {
            runCatchingCancellable {
                val playlist = playlistRepository.createCustom(title)
                playlistRepository.addTrack(playlist.id, track.toGeneratedTrack())
            }
        }
    }

    fun saveQueueAsCrate(queue: List<PlayableTrack>, crateTitle: String) {
        if (queue.isEmpty() || crateTitle.isBlank()) return
        viewModelScope.launch {
            runCatchingCancellable {
                val playlist = playlistRepository.createCustom(crateTitle.trim())
                queue.forEach { track ->
                    playlistRepository.addTrack(playlist.id, track.toGeneratedTrack())
                }
            }
        }
    }

    fun setBassHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsPreferences.setBassHapticsEnabled(enabled) }
    }

    fun setBassHapticsIntensity(intensity: Float) {
        viewModelScope.launch { settingsPreferences.setBassHapticsIntensity(intensity) }
    }

    fun setSleepTimerFadeOutEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsPreferences.setSleepTimerFadeOutEnabled(enabled) }
    }

    /** Toggles the liked state of [track]. */
    fun toggleLiked(track: PlayableTrack) {
        viewModelScope.launch {
            val loved = likedSongsManager.toggle(track.toGeneratedTrack())
            mirrorLastFmLove(track, loved)
        }
    }

    /** Explicitly marks [track] as liked. */
    fun like(track: PlayableTrack) {
        viewModelScope.launch {
            likedSongsManager.like(track.toGeneratedTrack())
            mirrorLastFmLove(track, loved = true)
        }
    }

    private suspend fun mirrorLastFmLove(track: PlayableTrack, loved: Boolean) {
        when (val result = scrobbleRepository.setTrackLoved(track.artist, track.title, loved)) {
            com.specttre404.lastxwave.data.repository.ScrobbleRepository.Result.Success,
            com.specttre404.lastxwave.data.repository.ScrobbleRepository.Result.NoSessionKey -> Unit
            is com.specttre404.lastxwave.data.repository.ScrobbleRepository.Result.Failed ->
                android.util.Log.w("PlayerViewModel", "Last.fm love sync failed: ${result.message}")
        }
    }
}

internal fun PlayableTrack.toGeneratedTrack() = com.specttre404.lastxwave.data.generate.GeneratedTrack(
    name = title,
    artist = artist,
    artworkUrl = artworkUrl,
    album = album,
    url = videoId?.let { "https://music.youtube.com/watch?v=$it" }.orEmpty(),
)

internal fun qualityLabel(state: MusicPlayerState): String = when {
    state.isLossless && state.bitDepth != null && state.samplingRateKHz != null -> {
        val rate = if (state.samplingRateKHz % 1.0 == 0.0) state.samplingRateKHz.toInt().toString()
        else "%.1f".format(state.samplingRateKHz)
        "FLAC • ${state.bitDepth}-bit / $rate kHz"
    }
    state.isLossless -> {
        val codec = state.audioCodec?.takeIf { it.isNotBlank() } ?: "FLAC"
        if (state.bitrateKbps != null && state.bitrateKbps > 0) "$codec • ${state.bitrateKbps} kbps" else "$codec • LOSSLESS"
    }
    state.audioCodec != null && state.bitrateKbps != null && state.bitrateKbps > 0 -> {
        "${state.audioCodec} • ${state.bitrateKbps} kbps"
    }
    state.audioCodec != null -> state.audioCodec
    state.bitrateKbps != null && state.bitrateKbps > 0 -> "${state.bitrateKbps} kbps"
    state.isBuffering -> "Loading…"
    else -> "AUDIO"
}


/** App-wide collapsed + maximized player layered over every navigation route. */
@Composable
fun PlayerHost(
    viewModel: PlayerViewModel = hiltViewModel(),
    hasBottomNavigation: Boolean = false,
    hideMiniPlayerByScroll: Boolean = false,
    onResetMiniPlayerScrollHide: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val state by viewModel.chromeState.collectAsStateWithLifecycle()
    val hostSettings by viewModel.settings.collectAsStateWithLifecycle()
    val hostLikedKeys by viewModel.likedTrackKeys.collectAsStateWithLifecycle()
    var expanded by rememberSaveable { mutableStateOf(false) }
    var currentTab by rememberSaveable { mutableStateOf(FullPlayerTab.NOW_PLAYING) }
    var playlistTrack by remember { mutableStateOf<PlayableTrack?>(null) }
    val requestAddToPlaylist = remember(viewModel) {
        { track: PlayableTrack ->
            viewModel.prepareCustomPlaylists()
            playlistTrack = track
        }
    }
    val trackKey = state.current?.let { it.videoId ?: "${it.artist}|${it.title}" }
    LaunchedEffect(trackKey) {
        onResetMiniPlayerScrollHide()
        val url = state.current?.artworkUrl
        if (!url.isNullOrBlank()) {
            val imageLoader = context.imageLoader
            val request = ImageRequest.Builder(context)
                .data(url)
                .crossfade(true)
                .build()
            imageLoader.enqueue(request)
        }
        if (trackKey == null) {
            expanded = false
            currentTab = FullPlayerTab.NOW_PLAYING
        }
    }
    LaunchedEffect(expanded) {
        if (!expanded) {
            currentTab = FullPlayerTab.NOW_PLAYING
        }
    }
    LaunchedEffect(Unit) {
        viewModel.navEvents.collect {
            expanded = false
            currentTab = FullPlayerTab.NOW_PLAYING
        }
    }
    LaunchedEffect(Unit) {
        viewModel.mixLauncher.requests.collect {
            expanded = false
            currentTab = FullPlayerTab.NOW_PLAYING
        }
    }
    LaunchedEffect(Unit) {
        viewModel.genreExplorer.pendingGenre.collect { genre ->
            if (genre != null) {
                expanded = false
                currentTab = FullPlayerTab.NOW_PLAYING
            }
        }
    }

    val showGlobalMiniPlayer = state.current != null && !expanded
    val shellBackdrop = remember { dev.chrisbanes.haze.HazeState() }

    CompositionLocalProvider(
        LocalMusicPlayer provides viewModel.player,
        LocalAddToPlaylist provides requestAddToPlaylist,
        LocalMiniPlayerScrollClearance provides if (showGlobalMiniPlayer) 96.dp else 0.dp,
        LocalExpandPlayer provides { expanded = true },
        LocalLiquidGlassOverlayBackdrop provides shellBackdrop,
        com.specttre404.lastxwave.ui.common.LocalTrackSwipePrefs provides com.specttre404.lastxwave.ui.common.TrackSwipePrefs(
            leftAction = com.specttre404.lastxwave.ui.common.TrackSwipeAction.fromId(hostSettings.trackSwipeLeftAction),
            rightAction = com.specttre404.lastxwave.ui.common.TrackSwipeAction.fromId(hostSettings.trackSwipeRightAction),
        ),
        com.specttre404.lastxwave.ui.common.LocalToggleLikeTrack provides { track -> viewModel.toggleLiked(track) },
    ) {
        Box(Modifier.fillMaxSize()) {
            var isPlayerCoverSettled by remember { mutableStateOf(false) }
            androidx.compose.runtime.LaunchedEffect(expanded, state.current != null) {
                if (expanded && state.current != null) {
                    kotlinx.coroutines.delay(260L)
                    isPlayerCoverSettled = true
                } else {
                    isPlayerCoverSettled = false
                }
            }
            val coveredByPlayer = isPlayerCoverSettled && expanded && state.current != null
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .liquidGlassSource(shellBackdrop)
                    .drawWithContent {
                        if (!coveredByPlayer) drawContent()
                    },
            ) {
                // Prevent descendants inside the captured source from self-sampling shellBackdrop
                // or double-drawing background tap caustic ripples behind the expanded Full Player.
                CompositionLocalProvider(
                    LocalLiquidGlassBackdrop provides null,
                    com.specttre404.lastxwave.ui.theme.fusion.LocalFullPlayerExpanded provides (expanded && state.current != null),
                ) {
                    content()
                }
            }
            AnimatedVisibility(
                visible = showGlobalMiniPlayer && !hideMiniPlayerByScroll,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        bottom = if (hasBottomNavigation) {
                            78.dp + com.specttre404.lastxwave.ui.common.safeDrawingBottomPadding()
                        } else {
                            12.dp + com.specttre404.lastxwave.ui.common.safeDrawingBottomPadding()
                        },
                    )
                    .padding(horizontal = 12.dp),
            ) {
                val miniTrack = state.current
                val miniLiked = miniTrack != null &&
                    "${miniTrack.title}|${miniTrack.artist}".lowercase() in hostLikedKeys
                ExpressiveMiniPlayer(
                    playbackState = state,
                    onExpand = { expanded = true },
                    onPlayPause = { viewModel.player.togglePlayPause() },
                    onNext = { viewModel.player.next() },
                    onPrevious = { viewModel.player.previous() },
                    isLiked = miniLiked,
                    onToggleLike = { miniTrack?.let(viewModel::toggleLiked) },
                    pitchBlackMonochrome = hostSettings.pitchBlackMonochrome,
                    seekbarStyle = hostSettings.seekbarStyle,
                    disableSwipeToSkip = hostSettings.disableSwipeToChangeTrack,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            AnimatedVisibility(
                visible = expanded && state.current != null,
                enter = slideInVertically(
                    animationSpec = ExpressiveMotion.smoothSpring(),
                    initialOffsetY = { it },
                ) + fadeIn(tween(180)),
                exit = slideOutVertically(
                    animationSpec = ExpressiveMotion.smoothSpring(),
                    targetOffsetY = { it },
                ) + fadeOut(tween(150)),
            ) {
                PredictiveBackScreen(
                    enabled = expanded && state.current != null,
                    onBack = {
                        if (currentTab != FullPlayerTab.NOW_PLAYING) {
                            currentTab = FullPlayerTab.NOW_PLAYING
                        } else {
                            expanded = false
                        }
                    },
                ) {
                    ExpandedPlayer(
                        viewModel = viewModel,
                        currentTab = currentTab,
                        onTabChange = { currentTab = it },
                        onRetryLyrics = viewModel::retryLyrics,
                        onCollapse = { expanded = false },
                        onOpenArtist = { artist ->
                            expanded = false
                            viewModel.openArtist(artist)
                        },
                    )
                }
            }
            playlistTrack?.let { track ->
                AddToPlaylistDialogHost(
                    viewModel = viewModel,
                    track = track,
                    onDismiss = { playlistTrack = null },
                    onAdd = { playlistIds, duplicatePlaylistIds ->
                        viewModel.addToPlaylists(playlistIds, duplicatePlaylistIds, track)
                        playlistTrack = null
                    },
                    onFindDuplicates = { playlistIds ->
                        viewModel.findDuplicatePlaylistIds(playlistIds, track)
                    },
                    onFindCachedDuplicates = { playlistIds ->
                        viewModel.findCachedDuplicatePlaylistIds(playlistIds, track)
                    },
                    onCreate = { title ->
                        viewModel.createPlaylistAndAdd(title, track)
                        playlistTrack = null
                    },
                )
            }
        }
    }
}

@Composable
private fun ExpandedPlayer(
    viewModel: PlayerViewModel,
    currentTab: FullPlayerTab,
    onTabChange: (FullPlayerTab) -> Unit,
    onRetryLyrics: () -> Unit,
    onCollapse: () -> Unit,
    onOpenArtist: (String) -> Unit,
) {
    val state by viewModel.fullPlayerState.collectAsStateWithLifecycle()
    val lyricsState by viewModel.lyricsState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val likedTrackKeys by viewModel.likedTrackKeys.collectAsStateWithLifecycle()
    val currentTrack = state.current
    val isLiked = currentTrack != null &&
        "${currentTrack.title}|${currentTrack.artist}".lowercase() in likedTrackKeys
    FullPlayer(
        viewModel = viewModel,
        state = state,
        progressState = viewModel.progressState,
        player = viewModel.player,
        lyricsState = lyricsState,
        lyricsUiVersion = settings.lyricsUiVersion,
        lyricsAnimation = settings.lyricsAnimation,
        wavySeekbarEnabled = settings.wavySeekbarEnabled,
        seekbarStyle = settings.seekbarStyle,
        playerCoverStyle = settings.playerCoverStyle,
        showLyricsTranslation = settings.showLyricsTranslation,
        showLyricsPhonetic = settings.showLyricsPhonetic,
        translucentMaterialStyle = settings.translucentMaterialStyle,
        glassTintBalance = settings.glassTintBalance,
        pitchBlackMonochrome = settings.pitchBlackMonochrome,
        ambientBriefEnabled = settings.ambientBriefEnabled,
        glassClarity = settings.glassClarity,
        disableDynamicPlayerColor = settings.disableDynamicPlayerColor,
        onToggleTranslation = viewModel::toggleLyricsTranslation,
        onTogglePhonetic = viewModel::toggleLyricsPhonetic,
        currentTab = currentTab,
        onTabChange = onTabChange,
        onRetryLyrics = onRetryLyrics,
        onCollapse = onCollapse,
        onOpenArtist = onOpenArtist,
        isLiked = isLiked,
        onToggleLiked = { currentTrack?.let(viewModel::toggleLiked) },
        onDoubleTapLike = { currentTrack?.let(viewModel::like) },
    )
}

@Composable
internal fun AnimatedPlayPauseIcon(isPlaying: Boolean, modifier: Modifier = Modifier, tint: Color = androidx.compose.material3.LocalContentColor.current) {
    com.specttre404.lastxwave.ui.common.PrismAnimatedPlayPauseIcon(
        isPlaying = isPlaying,
        modifier = modifier,
        tint = tint,
    )
}



/** Animated equalizer-style wave bars indicating active audio playback. */
@Composable
fun PlayingWaveBars(
    isPlaying: Boolean = true,
    modifier: Modifier = Modifier,
    waveColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    shape: Shape = CircleShape,
) {
    val isPitchBlack = com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled.current
    val effectiveWaveColor = if (isPitchBlack) Color.White else waveColor
    val effectiveContainerColor = when {
        containerColor == Color.Transparent -> Color.Transparent
        isPitchBlack -> Color.Black.copy(alpha = 0.85f)
        else -> Color.Black.copy(alpha = 0.62f)
    }

    val isScreenOn = com.specttre404.lastxwave.ui.theme.fusion.rememberIsScreenOn()
    val isReducedMotion = com.specttre404.lastxwave.ui.theme.LocalReducedMotion.current
    val shouldAnimate = isPlaying && isScreenOn && !isReducedMotion

    val transition = rememberInfiniteTransition(label = "miniArtworkWave")
    val firstAnim = transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 480, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "miniWaveFirst",
    )
    val secondAnim = transition.animateFloat(
        initialValue = 0.95f,
        targetValue = 0.30f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 640, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "miniWaveSecond",
    )
    val thirdAnim = transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 530, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "miniWaveThird",
    )
    val fourthAnim = transition.animateFloat(
        initialValue = 0.40f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 590, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "miniWaveFourth",
    )

    val activeAmp by animateFloatAsState(
        targetValue = if (shouldAnimate) 1f else 0f,
        animationSpec = tween(220),
        label = "waveActiveAmp",
    )

    val content: @Composable () -> Unit = {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .padding(horizontal = 5.dp, vertical = 5.dp)
                .size(16.dp, 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.foundation.Canvas(
                Modifier.fillMaxSize(),
            ) {
            if (size.width <= 0f || size.height <= 0f) return@Canvas
            val barCount = 4
            val barWidth = (size.width / 6.8f).coerceAtLeast(1.2f)
            val barGap = barWidth * 0.7f
            val totalContentWidth = barCount * barWidth + (barCount - 1) * barGap
            val startX = ((size.width - totalContentWidth) / 2f).coerceAtLeast(0f)

            repeat(barCount) { index ->
                val baseRest = when (index) {
                    0 -> 0.38f
                    1 -> 0.62f
                    2 -> 0.30f
                    else -> 0.48f
                }
                val dynamicVal = when (index) {
                    0 -> firstAnim.value
                    1 -> secondAnim.value
                    2 -> thirdAnim.value
                    else -> fourthAnim.value
                }
                val fraction = (baseRest + (dynamicVal - baseRest) * activeAmp).coerceIn(0.12f, 1.0f)
                val barHeight = (size.height * fraction).coerceIn(minOf(barWidth, size.height), size.height)
                drawRoundRect(
                    color = effectiveWaveColor,
                    topLeft = androidx.compose.ui.geometry.Offset(
                        x = startX + index * (barWidth + barGap),
                        y = size.height - barHeight,
                    ),
                    size = androidx.compose.ui.geometry.Size(barWidth, barHeight),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 2f, barWidth / 2f),
                )
            }
            }
        }
    }

    if (effectiveContainerColor == Color.Transparent) {
        Box(
            modifier = modifier.defaultMinSize(minWidth = 24.dp, minHeight = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    } else {
        Surface(
            shape = shape,
            color = effectiveContainerColor,
            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.28f)),
            modifier = modifier.defaultMinSize(minWidth = 26.dp, minHeight = 22.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun FullPlayer(
    viewModel: PlayerViewModel,
    state: MusicPlayerState,
    progressState: StateFlow<PlaybackProgressState>,
    player: MusicPlayer,
    lyricsState: LyricsUiState,
    lyricsUiVersion: LyricsUiVersion = LyricsUiVersion.MODERN,
    lyricsAnimation: LyricsAnimation = LyricsAnimation.APPLE_FLUID,
    wavySeekbarEnabled: Boolean = true,
    seekbarStyle: com.specttre404.lastxwave.data.local.SeekbarStyle = com.specttre404.lastxwave.ui.player.PrismSeekbarStyle.ANDROID_18_M3E,
    playerCoverStyle: com.specttre404.lastxwave.data.local.PlayerCoverStyle = com.specttre404.lastxwave.data.local.PlayerCoverStyle.SQUARE_COVER,
    showLyricsTranslation: Boolean = true,
    showLyricsPhonetic: Boolean = true,
    translucentMaterialStyle: com.specttre404.lastxwave.ui.theme.fusion.TranslucentMaterialStyle = com.specttre404.lastxwave.ui.theme.fusion.TranslucentMaterialStyle.NATURAL,
    glassTintBalance: Float = 0.35f,
    pitchBlackMonochrome: Boolean = false,
    ambientBriefEnabled: Boolean = true,
    glassClarity: Float = 0.45f,
    disableDynamicPlayerColor: Boolean = false,
    onToggleTranslation: (() -> Unit)? = null,
    onTogglePhonetic: (() -> Unit)? = null,
    currentTab: FullPlayerTab,
    onTabChange: (FullPlayerTab) -> Unit,
    onRetryLyrics: () -> Unit,
    onCollapse: () -> Unit,
    onOpenArtist: (String) -> Unit = {},
    isLiked: Boolean = false,
    onToggleLiked: () -> Unit = {},
    onDoubleTapLike: () -> Unit = {},
) {
    val track = state.current ?: return
    val isDark = com.specttre404.lastxwave.ui.theme.LocalIsDarkTheme.current
    val isReducedMotion = com.specttre404.lastxwave.ui.theme.LocalReducedMotion.current
    val sessionBlockedCount by viewModel.aiMusicShield.sessionBlockedCount.collectAsStateWithLifecycle()
    var lyricsFullscreen by remember(currentTab) { mutableStateOf(false) }
    BackHandler(enabled = lyricsFullscreen) { lyricsFullscreen = false }
    val view = LocalView.current
    DisposableEffect(view, lyricsFullscreen) {
        val fullscreenActive = lyricsFullscreen
        val activity = generateSequence(view.context) { (it as? android.content.ContextWrapper)?.baseContext }
            .filterIsInstance<android.app.Activity>().firstOrNull()
        val controller = activity?.window?.let { WindowCompat.getInsetsController(it, view) }
        val previousBehavior = controller?.systemBarsBehavior
        if (fullscreenActive) {
            controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            if (fullscreenActive) {
                controller?.show(WindowInsetsCompat.Type.systemBars())
                previousBehavior?.let { controller.systemBarsBehavior = it }
            }
        }
    }
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val keepAwakeEnabled = settings.keepScreenOnInPlayer
    DisposableEffect(view, keepAwakeEnabled) {
        val activity = generateSequence(view.context) { (it as? android.content.ContextWrapper)?.baseContext }
            .filterIsInstance<android.app.Activity>().firstOrNull()
        if (keepAwakeEnabled) {
            activity?.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            if (keepAwakeEnabled) {
                activity?.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }
    var showTrackMenu by remember(track.videoId, track.title) { mutableStateOf(false) }
    var artworkDragX by remember(track.videoId, track.title) { mutableFloatStateOf(0f) }
    var dismissDragY by remember(track.videoId, track.title) { mutableFloatStateOf(0f) }
    var isDismissDragging by remember { mutableStateOf(false) }
    var seekOverlayDirection by remember(track.videoId, track.title) { mutableStateOf<SeekDirection?>(null) }
    var seekOverlaySeconds by remember(track.videoId, track.title) { mutableIntStateOf(0) }
    var lastTapTimestamp by remember(track.videoId, track.title) { mutableLongStateOf(0L) }
    var lastTapSide by remember(track.videoId, track.title) { mutableStateOf<SeekDirection?>(null) }
    var lastLikeTapTimestamp by remember(track.videoId, track.title) { mutableLongStateOf(0L) }
    var seekResetJob by remember(track.videoId, track.title) { mutableStateOf<Job?>(null) }
    val coroutineScope = rememberCoroutineScope()
    val shownArtworkX by animateFloatAsState(
        artworkDragX,
        ExpressiveMotion.spatialSpring(),
        label = "fullPlayerArtworkX",
    )
    val shownDismissY by animateFloatAsState(
        targetValue = dismissDragY,
        animationSpec = if (isDismissDragging) snap() else ExpressiveMotion.spatialSpring(),
        label = "fullPlayerDismissY",
    )
    val dismissSensitivityDp = when (settings.playerDismissSensitivity.lowercase()) {
        "snappy" -> 56.dp
        "relaxed" -> 128.dp
        else -> 88.dp
    }
    val swipeThreshold = with(LocalDensity.current) { dismissSensitivityDp.toPx() }

    // Dominant cover-art color for the ambient background glow. Extracted
    // once per track through the shared Coil loader (normally a cache hit)
    // with Palette; any failure leaves the standard surface gradient.
    val context = LocalContext.current
    var ambientPrimary by remember(track.videoId, track.artworkUrl, track.title, track.artist) { mutableStateOf<Color?>(null) }
    var ambientSecondary by remember(track.videoId, track.artworkUrl, track.title, track.artist) { mutableStateOf<Color?>(null) }
    var ambientTertiary by remember(track.videoId, track.artworkUrl, track.title, track.artist) { mutableStateOf<Color?>(null) }
    LaunchedEffect(track.videoId, track.artworkUrl, track.title, track.artist) {
        val url = track.artworkUrl?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        withContext(Dispatchers.IO) {
            val _ = runCatching {
                val request = ImageRequest.Builder(context)
                    .data(url)
                    .allowHardware(false)
                    .size(128)
                    .build()
                val bitmap = (context.imageLoader.execute(request) as? SuccessResult)?.image?.toBitmap()
                    ?: return@runCatching
                val palette = Palette.from(bitmap).clearFilters().generate()
                val p = palette.vibrantSwatch ?: palette.dominantSwatch ?: palette.mutedSwatch
                val s = palette.lightVibrantSwatch ?: palette.darkVibrantSwatch ?: palette.mutedSwatch ?: palette.dominantSwatch
                val t = palette.darkVibrantSwatch ?: palette.darkMutedSwatch ?: palette.dominantSwatch
                if (p != null) ambientPrimary = Color(p.rgb)
                if (s != null) ambientSecondary = Color(s.rgb)
                if (t != null) ambientTertiary = Color(t.rgb)
            }
        }
    }
    val ambientColor by animateColorAsState(
        targetValue = ambientPrimary ?: MaterialTheme.colorScheme.primary,
        animationSpec = tween(700),
        label = "playerAmbientColor",
    )
    val ambientCompanion by animateColorAsState(
        targetValue = ambientSecondary ?: androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.tertiary, ambientColor, 0.42f),
        animationSpec = tween(700),
        label = "playerAmbientCompanion",
    )
    val ambientDeep by animateColorAsState(
        targetValue = ambientTertiary ?: androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.secondary, ambientColor, 0.25f),
        animationSpec = tween(700),
        label = "playerAmbientDeep",
    )
    val effectiveAmbientColor = if (pitchBlackMonochrome) Color.Black else if (disableDynamicPlayerColor) Color(0xFF07090F) else ambientColor
    val sensing = com.specttre404.lastxwave.ui.theme.fusion.SmartLightSensing.compute(
        luminance = effectiveAmbientColor.luminance(),
        isDark = isDark,
        isPitchBlack = pitchBlackMonochrome,
    )
    val opticsProfile = translucentMaterialStyle.opticsProfile(glassClarity, glassTintBalance)

    fun Modifier.playerVerticalSwipe(enabled: Boolean): Modifier = if (!enabled) this else pointerInput(track.videoId, track.title, currentTab) {
        detectVerticalDragGestures(
            onDragStart = { isDismissDragging = true },
            onDragCancel = {
                isDismissDragging = false
                dismissDragY = 0f
            },
            onDragEnd = {
                isDismissDragging = false
                when {
                    currentTab != FullPlayerTab.NOW_PLAYING && dismissDragY > swipeThreshold -> onTabChange(FullPlayerTab.NOW_PLAYING)
                    currentTab == FullPlayerTab.NOW_PLAYING && dismissDragY < -swipeThreshold -> onTabChange(FullPlayerTab.QUEUE)
                    currentTab == FullPlayerTab.NOW_PLAYING && dismissDragY > swipeThreshold -> onCollapse()
                }
                dismissDragY = 0f
            },
        ) { change, amount ->
            val updatedDrag = if (currentTab != FullPlayerTab.NOW_PLAYING) {
                (dismissDragY + amount).coerceAtLeast(0f)
            } else {
                dismissDragY + amount
            }
            if (updatedDrag != dismissDragY) change.consume()
            dismissDragY = updatedDrag
        }
    }

    val playerBackdropState = remember { dev.chrisbanes.haze.HazeState() }
    val playerPalette = com.specttre404.lastxwave.ui.theme.fusion.LocalPrismSurfacePalette.current
    CompositionLocalProvider(
        LocalLiquidGlassBackdrop provides playerBackdropState,
        LocalLiquidGlassOverlayBackdrop provides null,
        androidx.compose.material3.LocalContentColor provides playerPalette.ink,
    ) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = shownDismissY.coerceAtLeast(0f)
                val playerHeight = size.height.coerceAtLeast(1f)
                alpha = (1f - shownDismissY.coerceAtLeast(0f) / (playerHeight * 1.5f)).coerceIn(0.72f, 1f)
            }
            .playerVerticalSwipe(enabled = currentTab == FullPlayerTab.NOW_PLAYING),
    ) {
        val localCanvasUrl by androidx.compose.runtime.produceState<String?>(initialValue = null, track.videoId, track.album, track.playbackUrl) {
            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                resolveLocalCanvasUrl(track)
            }
        }
        val effectivePitchBlack = pitchBlackMonochrome
        LastWaveXPlayerRoot(
            dominantColor = effectiveAmbientColor,
            accentColor = ambientCompanion,
            track = track,
            isPlaying = state.isPlaying,
            canvasUrl = localCanvasUrl,
            pitchBlackMonochrome = effectivePitchBlack,
            backdropModifier = Modifier.liquidGlassSource(playerBackdropState),
            modifier = Modifier.fillMaxSize(),
        ) {
            if (!pitchBlackMonochrome) {
                val scrimGradient = com.specttre404.lastxwave.ui.theme.fusion.safeVerticalGradient(
                    0.0f to Color.Transparent,
                    0.50f to Color.Transparent,
                    1.0f to playerPalette.bg.copy(alpha = if (playerPalette.isDark) 0.72f else 0.65f),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(scrimGradient)
                )
            }
            Column(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // ── Header: slimmer, calmer, premium ─────────────────────
                FullPlayerHeaderAndTabs(
                    currentTab = currentTab,
                    lyricsFullscreen = lyricsFullscreen,
                    pitchBlackMonochrome = pitchBlackMonochrome,
                    track = track,
                    state = state,
                    verticalSwipeModifier = Modifier.playerVerticalSwipe(enabled = currentTab != FullPlayerTab.NOW_PLAYING),
                    onTabChange = onTabChange,
                    onCollapse = onCollapse,
                    onOpenTrackMenu = { showTrackMenu = true },
                )

                val codecPillStyle = com.specttre404.lastxwave.ui.theme.fusion.LocalCodecPillStyle.current
                val pillText = formatCodecTelemetryPill(state, codecPillStyle)
                if (ambientBriefEnabled && !lyricsFullscreen && currentTab == FullPlayerTab.NOW_PLAYING && pillText != null) {
                    val signalPath by player.signalPath.collectAsStateWithLifecycle()
                    val hardwareBadge = com.specttre404.lastxwave.playback.resolveHardwareTruthBadge(
                        codec = state.audioCodec?.takeIf { it.isNotBlank() } ?: "OPUS",
                        bitDepth = if (state.audioCodec?.contains("FLAC", ignoreCase = true) == true) 24 else null,
                        sampleRateHz = signalPath.sourceRateHz ?: 48_000,
                        isBluetoothLossy = signalPath.dacName == null && !signalPath.bitPerfect,
                        appOutputRateHz = signalPath.appRateHz,
                        platformMixerRateHz = signalPath.platformRateHz.takeIf { it > 0 } ?: 48_000,
                        platformBitPerfectConfigured = signalPath.bitPerfect,
                    )
                    val pathText = hardwareBadge.routeVerdict
                    val displayLabel = when (codecPillStyle) {
                        com.specttre404.lastxwave.ui.theme.fusion.CodecPillStyle.FULL -> "$pathText • $pillText"
                        com.specttre404.lastxwave.ui.theme.fusion.CodecPillStyle.CODEC_ONLY -> hardwareBadge.formatLine
                        com.specttre404.lastxwave.ui.theme.fusion.CodecPillStyle.NETWORK_ONLY -> pillText
                        com.specttre404.lastxwave.ui.theme.fusion.CodecPillStyle.HIDDEN -> ""
                    }
                    val pillPalette = com.specttre404.lastxwave.ui.theme.fusion.LocalPrismSurfacePalette.current
                    val pillBorderColor = if (pitchBlackMonochrome) {
                        Color.White.copy(alpha = 0.35f)
                    } else {
                        pillPalette.accentInk.copy(alpha = 0.35f)
                    }
                    val pillAccentColor = if (pitchBlackMonochrome) Color.White else pillPalette.accentInk
                    var showSignalInspector by remember { mutableStateOf(false) }
                    if (showSignalInspector) {
                        com.specttre404.lastxwave.ui.settings.SignalPathInspectorSheet(
                            report = player.inspectSignalPath(),
                            onDismiss = { showSignalInspector = false },
                        )
                    }
                    Surface(
                        onClick = { showSignalInspector = true },
                        shape = com.specttre404.lastxwave.ui.theme.fusion.rememberPrismCornerShape(20.dp),
                        color = if (pitchBlackMonochrome) Color.Black else pillPalette.s2,
                        border = BorderStroke(
                            width = 1.dp,
                            color = pillBorderColor,
                        ),
                        modifier = Modifier.padding(vertical = 4.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (state.isPlaying) {
                                PlayingWaveBars(
                                    isPlaying = true,
                                    waveColor = pillAccentColor,
                                    containerColor = Color.Transparent,
                                    modifier = Modifier.size(18.dp, 14.dp),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(pillAccentColor),
                                )
                            }
                            Text(
                                text = displayLabel,
                                style = MicroBadgeStyle,
                                color = if (pitchBlackMonochrome) Color.White else pillPalette.ink,
                                maxLines = 1,
                                softWrap = false,
                            )
                            if (sessionBlockedCount > 0) {
                                com.specttre404.lastxwave.ui.common.RollingMetricBadge(
                                    value = "Shield: $sessionBlockedCount",
                                    style = MicroBadgeStyle,
                                    color = pillAccentColor,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                val configuration = LocalConfiguration.current
                val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
                val isSplitScreen = isLandscape ||
                    com.specttre404.lastxwave.ui.common.AdaptiveLayoutSpec.shouldUseTwoPanePlayer(configuration.screenWidthDp)
                var splitRightPane by rememberSaveable { mutableIntStateOf(0) }

                if (isSplitScreen && !lyricsFullscreen) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(0.48f).fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                contentAlignment = Alignment.Center,
                            ) {
                                ArtworkImage(
                                    name = track.title,
                                    artist = track.artist,
                                    embeddedUrl = track.artworkUrl,
                                    fallbackIcon = Icons.Filled.MusicNote,
                                    modifier = Modifier.size(200.dp).clip(RoundedCornerShape(24.dp)),
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track.artist,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFCBD5E1),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            SeekBar(
                                progressState = progressState,
                                isPlaying = state.isPlaying,
                                trackKey = track.videoId ?: "${track.artist}|${track.title}",
                                wavyEnabled = wavySeekbarEnabled,
                                seekbarStyle = seekbarStyle,
                                onSeek = player::seekTo,
                                loopA = state.loopA,
                                loopB = state.loopB,
                                automixProgress = player.automixProgress.collectAsStateWithLifecycle().value,
                            )
                            MainControls(state = state, player = player, ambientPrimary = ambientColor)
                            PlayerUtilityControls(
                                state = state,
                                player = player,
                                iconOnly = false,
                                onSavePreset = viewModel::saveTrackAudioPreset,
                                onResetPreset = viewModel::resetTrackAudioPreset,
                                bassHapticsEnabled = settings.bassHapticsEnabled,
                                bassHapticsIntensity = settings.bassHapticsIntensity,
                                sleepTimerFadeOutEnabled = settings.sleepTimerFadeOutEnabled,
                                doubleTapSeekSeconds = settings.doubleTapSeekSeconds,
                                onToggleBassHaptics = viewModel::setBassHapticsEnabled,
                                onChangeBassIntensity = viewModel::setBassHapticsIntensity,
                                onToggleSleepFadeOut = viewModel::setSleepTimerFadeOutEnabled,
                                onChangeDoubleTapSeekSeconds = viewModel::setDoubleTapSeekSeconds,
                            )
                        }
                        Column(
                            modifier = Modifier.weight(0.52f).fillMaxHeight(),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilterChip(
                                    selected = splitRightPane == 0,
                                    onClick = { splitRightPane = 0 },
                                    label = { Text("Lyrics") },
                                )
                                FilterChip(
                                    selected = splitRightPane == 1,
                                    onClick = { splitRightPane = 1 },
                                    label = { Text("Queue") },
                                )
                            }
                            if (splitRightPane == 1) {
                                QueuePanel(
                                    state,
                                    player,
                                    Modifier.fillMaxSize().padding(horizontal = 4.dp),
                                    onSaveQueueAsCrate = { title -> viewModel.saveQueueAsCrate(state.queue, title) },
                                )
                            } else {
                                LyricsPanel(
                                    state = state,
                                    player = player,
                                    lyricsState = lyricsState,
                                    progressState = progressState,
                                    lyricsAnimation = lyricsAnimation,
                                    wavySeekbarEnabled = wavySeekbarEnabled,
                                    showTranslation = showLyricsTranslation,
                                    showPhonetic = showLyricsPhonetic,
                                    savedSyncOffsetsJson = settings.lyricsSyncOffsetsJson,
                                    lyricsFontSizeScale = settings.lyricsFontSizeScale,
                                    lyricsFontWeight = settings.lyricsFontWeight,
                                    lyricsAlignment = settings.lyricsAlignment,
                                    lyricsBlurInactiveLines = settings.lyricsBlurInactiveLines,
                                    onSaveSyncOffset = viewModel::saveLyricSyncOffset,
                                    onUpdateLyricsStyle = viewModel::updateLyricsStyle,
                                    onOverrideLyrics = viewModel::applyCustomLyrics,
                                    onToggleTranslation = onToggleTranslation,
                                    onTogglePhonetic = onTogglePhonetic,
                                    onRetry = onRetryLyrics,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                } else {
                AnimatedContent(
                    targetState = currentTab,
                    modifier = Modifier.weight(1f).adaptiveContentWidth(maxWidth = 680.dp),
                    transitionSpec = {
                        if (targetState != FullPlayerTab.NOW_PLAYING) {
                            (slideInVertically(animationSpec = ExpressiveMotion.smoothSpring()) { it / 6 } +
                                fadeIn(tween(ExpressiveMotion.Standard))) togetherWith
                                (slideOutVertically(animationSpec = tween(ExpressiveMotion.Quick)) { -it / 6 } +
                                    fadeOut(tween(ExpressiveMotion.Quick)))
                        } else {
                            (slideInVertically(animationSpec = ExpressiveMotion.smoothSpring()) { -it / 6 } +
                                fadeIn(tween(ExpressiveMotion.Standard))) togetherWith
                                (slideOutVertically(animationSpec = tween(ExpressiveMotion.Quick)) { it / 6 } +
                                    fadeOut(tween(ExpressiveMotion.Quick)))
                        }
                    },
                    label = "playerTabContent",
                ) { tab ->
                    when (tab) {
                        FullPlayerTab.LYRICS -> {
                            LyricsPanel(
                                state = state,
                                player = player,
                                lyricsState = lyricsState,
                                progressState = progressState,
                                lyricsAnimation = lyricsAnimation,
                                wavySeekbarEnabled = wavySeekbarEnabled,
                                showTranslation = showLyricsTranslation,
                                showPhonetic = showLyricsPhonetic,
                                savedSyncOffsetsJson = settings.lyricsSyncOffsetsJson,
                                lyricsFontSizeScale = settings.lyricsFontSizeScale,
                                lyricsFontWeight = settings.lyricsFontWeight,
                                lyricsAlignment = settings.lyricsAlignment,
                                lyricsBlurInactiveLines = settings.lyricsBlurInactiveLines,
                                onSaveSyncOffset = viewModel::saveLyricSyncOffset,
                                onUpdateLyricsStyle = viewModel::updateLyricsStyle,
                                onOverrideLyrics = viewModel::applyCustomLyrics,
                                onToggleTranslation = onToggleTranslation,
                                onTogglePhonetic = onTogglePhonetic,
                                onRetry = onRetryLyrics,
                                onToggleFullscreen = { lyricsFullscreen = !lyricsFullscreen },
                                isFullscreen = lyricsFullscreen,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .adaptiveContentWidth(maxWidth = 720.dp),
                            )
                        }

                        FullPlayerTab.QUEUE -> {
                            QueuePanel(
                                state,
                                player,
                                Modifier
                                    .fillMaxSize()
                                    .adaptiveContentWidth(maxWidth = 720.dp)
                                    .padding(horizontal = 20.dp),
                                onSaveQueueAsCrate = { title -> viewModel.saveQueueAsCrate(state.queue, title) },
                            )
                        }

                        FullPlayerTab.NOW_PLAYING -> {
                                // ── LASTWAVEX Prism Player Stage ──────
                                Column(
                                    Modifier.fillMaxSize().padding(horizontal = 20.dp).padding(bottom = 18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    // 1. Large Artwork Stage
                                    FullPlayerArtworkStage(
                                        track = track,
                                        state = state,
                                        player = player,
                                        playerCoverStyle = playerCoverStyle,
                                        ambientColor = ambientColor,
                                        ambientCompanion = ambientCompanion,
                                        shownArtworkX = shownArtworkX,
                                        swipeThreshold = swipeThreshold,
                                        disableSwipeToChangeTrack = settings.disableSwipeToChangeTrack,
                                        doubleTapSeekSeconds = settings.doubleTapSeekSeconds,
                                        showRealtimeAudioMeters = settings.showRealtimeAudioMeters,
                                        isReducedMotion = isReducedMotion,
                                        artworkDragX = artworkDragX,
                                        onArtworkDragXChange = { artworkDragX = it },
                                        onDoubleTapLike = onDoubleTapLike,
                                        modifier = Modifier.weight(1f),
                                    )

                                    Spacer(Modifier.height(8.dp))

                                    // 2. Track Information & Actions Row
                                    PlayerTrackMetadataRow(
                                        track = track,
                                        isLiked = isLiked,
                                        onToggleLike = onToggleLiked,
                                        onOpenArtist = onOpenArtist,
                                    )

                                    Spacer(Modifier.height(12.dp))

                                    // 3. Seek Progress Area
                                    SeekBar(
                                        progressState = progressState,
                                        isPlaying = state.isPlaying,
                                        trackKey = track.videoId ?: "${track.artist}|${track.title}",
                                        wavyEnabled = wavySeekbarEnabled,
                                        seekbarStyle = seekbarStyle,
                                        activeColor = ambientColor,
                                        secondaryAccentColor = ambientCompanion,
                                        onSeek = player::seekTo,
                                        isTranslucent = false,
                                        loopA = state.loopA,
                                        loopB = state.loopB,
                                        automixProgress = player.automixProgress.collectAsStateWithLifecycle().value,
                                    )

                                    Spacer(Modifier.height(12.dp))

                                    // 4. Expressive Transport Deck
                                    MainControls(
                                        state = state,
                                        player = player,
                                        isTranslucent = false,
                                        ambientPrimary = ambientColor,
                                    )

                                    Spacer(Modifier.height(16.dp))

                                    // 5. Secondary Satellite Actions Dock
                                    PlayerUtilityControls(
                                        state = state,
                                        player = player,
                                        isTranslucent = false,
                                        iconOnly = false,
                                        onSavePreset = viewModel::saveTrackAudioPreset,
                                        onResetPreset = viewModel::resetTrackAudioPreset,
                                        onOpenLyrics = { onTabChange(FullPlayerTab.LYRICS) },
                                        bassHapticsEnabled = settings.bassHapticsEnabled,
                                        bassHapticsIntensity = settings.bassHapticsIntensity,
                                        sleepTimerFadeOutEnabled = settings.sleepTimerFadeOutEnabled,
                                        doubleTapSeekSeconds = settings.doubleTapSeekSeconds,
                                        onToggleBassHaptics = viewModel::setBassHapticsEnabled,
                                        onChangeBassIntensity = viewModel::setBassHapticsIntensity,
                                        onToggleSleepFadeOut = viewModel::setSleepTimerFadeOutEnabled,
                                        onChangeDoubleTapSeekSeconds = viewModel::setDoubleTapSeekSeconds,
                                    )
                                }
                            }
                        }
                state.error?.takeUnless { lyricsFullscreen }?.let { message ->
                    Surface(
                        onClick = player::retry,
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    ) {
                        Row(
                            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.ErrorOutline, null, modifier = Modifier.size(21.dp))
                            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                Text(
                                    message,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "Tap to retry",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f),
                                )
                            }
                            IconButton(
                                onClick = player::clearError,
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(Icons.Filled.Close, "Dismiss error", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
        }
    }
    }
    }
    if (showTrackMenu) {
        TrackContextMenuSheet(
            target = TrackMenuTarget.Track(track.title, track.artist, ""),
            capabilities = TrackMenuCapabilities(
                showCopyActions = true,
                showDeleteScrobble = false,
            ),
            playableTrack = track,
            onDismiss = { showTrackMenu = false },
            onPlayInLastWave = { player.play(track, sourceLabel = state.sourceLabel) },
        )
    }
}

