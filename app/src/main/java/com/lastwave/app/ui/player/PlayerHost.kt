@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.lastwave.app.ui.player

import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.platform.LocalConfiguration
import com.lastwave.app.playback.haptics.BassHapticDriver
import com.lastwave.app.ui.player.spatial.SpatialPanningPuckView
import com.lastwave.app.ui.visualizer.OrbitalParticleSphereView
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
import com.lastwave.app.ui.common.PredictiveBackScreen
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
import com.lastwave.app.ui.common.adaptiveContentWidth
import com.lastwave.app.ui.common.isTabletOrWideScreen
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
import com.lastwave.app.ui.common.SegmentPosition
import com.lastwave.app.ui.common.rememberMagneticSegmentShape
import com.lastwave.app.ui.common.ExpressiveIconSizes
import com.lastwave.app.ui.theme.MicroBadgeStyle
import com.lastwave.app.ui.theme.SectionKickerStyle
import com.lastwave.app.ui.theme.TabularNumericStyle
import com.lastwave.app.ui.theme.PlayerTitleStyle
import com.lastwave.app.ui.theme.PlayerArtistStyle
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
import com.lastwave.app.data.generate.GeneratedTrack
import com.lastwave.app.data.lyrics.LyricsRepository
import com.lastwave.app.data.lyrics.LyricsResult
import com.lastwave.app.data.playlist.PlaylistRepository
import com.lastwave.app.data.playlist.SavedPlaylist
import com.lastwave.app.data.playlist.LIKED_SONGS_MODE
import com.lastwave.app.data.local.LyricsAnimation
import com.lastwave.app.data.local.LyricsUiVersion
import com.lastwave.app.playback.MusicPlayer
import com.lastwave.app.playback.MusicPlayerState
import com.lastwave.app.playback.PlaybackChromeState
import com.lastwave.app.playback.PlaybackProgressState
import com.lastwave.app.playback.PlayableTrack
import kotlinx.coroutines.isActive
import com.lastwave.app.ui.common.ArtworkImage
import com.lastwave.app.ui.common.ExpressiveInlineLoadingIndicator
import com.lastwave.app.ui.theme.fusion.ExpressiveMotion
import com.lastwave.app.ui.common.PlaylistCover
import com.lastwave.app.ui.common.TrackContextMenuSheet
import com.lastwave.app.ui.common.TrackMenuCapabilities
import com.lastwave.app.ui.common.TrackMenuTarget
import com.lastwave.app.ui.theme.fusion.expressivePressScale
import com.lastwave.app.ui.theme.fusion.rememberIsScreenOn
import com.lastwave.app.ui.theme.fusion.LocalLiquidGlass
import com.lastwave.app.ui.theme.fusion.LiquidGlassSurface
import com.lastwave.app.ui.theme.fusion.liquidGlassChrome
import com.lastwave.app.ui.theme.fusion.liquidGlassContainerColor
import com.lastwave.app.ui.theme.fusion.liquidGlassSource
import com.lastwave.app.ui.theme.fusion.LocalLiquidGlassBackdrop
import com.lastwave.app.ui.theme.fusion.LocalLiquidGlassOverlayBackdrop
import com.lastwave.app.ui.theme.fusion.LiquidGlassPreset
import com.lastwave.app.ui.theme.fusion.BackdropBlur
import com.lastwave.app.util.runCatchingCancellable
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
    private val settingsPreferences: com.lastwave.app.data.local.SettingsPreferences,
    val navigator: com.lastwave.app.ui.navigation.ArtistAlbumNavigator,
    val genreExplorer: com.lastwave.app.ui.genres.GenreExplorer,
    val mixLauncher: com.lastwave.app.ui.generate.MixLauncher,
    private val ytMusicLibraryManager: com.lastwave.app.data.ytmusic.YtMusicLibraryManager,
    private val likedSongsManager: com.lastwave.app.data.playlist.LikedSongsManager,
    private val scrobbleRepository: com.lastwave.app.data.repository.ScrobbleRepository,
    private val trackAudioPresetDao: com.lastwave.app.data.local.db.TrackAudioPresetDao,
    val aiMusicShield: com.lastwave.app.data.filter.AiMusicShield,
) : ViewModel() {
    val navEvents = navigator.events
    val state = player.state

    /** Saves a custom speed, pitch, and volume trim preset for a track. */
    fun saveTrackAudioPreset(trackKey: String, speed: Float, pitchSemitones: Float, volumeTrim: Float) {
        viewModelScope.launch(Dispatchers.IO) {
            trackAudioPresetDao.insertOrUpdate(
                com.lastwave.app.data.local.db.TrackAudioPresetEntity(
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
    val settings: StateFlow<com.lastwave.app.data.local.MiscSettings> = settingsPreferences.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), com.lastwave.app.data.local.MiscSettings())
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
            com.lastwave.app.data.repository.ScrobbleRepository.Result.Success,
            com.lastwave.app.data.repository.ScrobbleRepository.Result.NoSessionKey -> Unit
            is com.lastwave.app.data.repository.ScrobbleRepository.Result.Failed ->
                android.util.Log.w("PlayerViewModel", "Last.fm love sync failed: ${result.message}")
        }
    }
}

internal fun PlayableTrack.toGeneratedTrack() = com.lastwave.app.data.generate.GeneratedTrack(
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

@Composable
internal fun PlayerArtwork(
    track: PlayableTrack,
    modifier: Modifier,
    corner: androidx.compose.ui.unit.Dp,
    decodeSizePx: Int? = null,
    coverStyle: com.lastwave.app.data.local.PlayerCoverStyle = com.lastwave.app.data.local.PlayerCoverStyle.SQUARE_COVER,
    isPlaying: Boolean = false,
) {
    Box(modifier.clip(RoundedCornerShape(corner)).background(MaterialTheme.colorScheme.surfaceContainerHighest), contentAlignment = Alignment.Center) {
        ArtworkImage(
            name = track.title,
            artist = track.artist,
            embeddedUrl = track.artworkUrl,
            fallbackIcon = Icons.Filled.MusicNote,
            modifier = Modifier.fillMaxSize(),
            decodeSizePx = decodeSizePx,
        )
    }
}

@Composable
internal fun MainControls(
    state: MusicPlayerState,
    player: MusicPlayer,
    isTranslucent: Boolean = false,
    ambientPrimary: Color? = null,
) {
    val view = androidx.compose.ui.platform.LocalView.current
    val isDark = com.lastwave.app.ui.theme.LocalIsDarkTheme.current
    val isPitchBlack = com.lastwave.app.ui.theme.LocalPitchBlackOled.current
    val fabBackground = when {
        isPitchBlack || isTranslucent || isDark -> Color.White
        else -> (ambientPrimary ?: MaterialTheme.colorScheme.primary)
    }
    val fabForeground = if (fabBackground.luminance() > 0.5f) Color(0xFF0B0F1A) else Color.White

    val prevInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val isPrevPressed by prevInteraction.collectIsPressedAsState()
    val prevScale by animateFloatAsState(if (isPrevPressed) 0.85f else 1.0f, ExpressiveMotion.spatialSpring(), label = "prevScale")

    val playInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val isPlayPressed by playInteraction.collectIsPressedAsState()
    val playScale by animateFloatAsState(
        targetValue = if (isPlayPressed) 0.88f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "playScale",
    )

    val nextInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val isNextPressed by nextInteraction.collectIsPressedAsState()
    val nextScale by animateFloatAsState(if (isNextPressed) 0.85f else 1.0f, ExpressiveMotion.spatialSpring(), label = "nextScale")

    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = {
                com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                player.toggleShuffle()
            },
            modifier = Modifier.size(44.dp),
        ) {
            Icon(
                com.lastwave.app.ui.common.LastXWaveIcons.Shuffle,
                contentDescription = "Shuffle",
                tint = if (state.shuffleEnabled) (if (isPitchBlack) Color.White else MaterialTheme.colorScheme.primary) else Color.White.copy(alpha = 0.65f),
                modifier = Modifier.size(22.dp),
            )
        }
        LiquidGlassSurface(
            glassModifier = Modifier.liquidGlassChrome(CircleShape, LocalLiquidGlass.current, LiquidGlassPreset.PlayerControls),
            onClick = { com.lastwave.app.ui.common.ExpressiveHaptics.thud(view); player.previous() },
            interactionSource = prevInteraction,
            shape = CircleShape,
            color = liquidGlassContainerColor(if (isTranslucent) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.40f)),
            contentColor = Color.White,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier
                .size(if (isTranslucent) 54.dp else 58.dp)
                .graphicsLayer {
                    scaleX = prevScale
                    scaleY = prevScale
                },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(com.lastwave.app.ui.common.LastXWaveIcons.SkipPrevious, "Previous", Modifier.size(if (isTranslucent) 28.dp else 31.dp), tint = Color.White)
            }
        }
        LiquidGlassSurface(
            glassModifier = Modifier.liquidGlassChrome(CircleShape, LocalLiquidGlass.current, LiquidGlassPreset.FloatingControls),
            onClick = { com.lastwave.app.ui.common.ExpressiveHaptics.confirm(view); player.togglePlayPause() },
            interactionSource = playInteraction,
            shape = CircleShape,
            color = fabBackground,
            contentColor = fabForeground,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier
                .size(if (isTranslucent) 72.dp else 76.dp)
                .graphicsLayer {
                    scaleX = playScale
                    scaleY = playScale
                },
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (state.isBuffering) {
                    ExpressiveInlineLoadingIndicator(
                        size = if (isTranslucent) 28.dp else 30.dp,
                        color = fabForeground,
                        strokeWidth = 3.dp,
                    )
                } else {
                    AnimatedPlayPauseIcon(state.isPlaying, Modifier.size(if (isTranslucent) 36.dp else 39.dp), tint = fabForeground)
                }
            }
        }
        LiquidGlassSurface(
            glassModifier = Modifier.liquidGlassChrome(CircleShape, LocalLiquidGlass.current, LiquidGlassPreset.PlayerControls),
            onClick = { com.lastwave.app.ui.common.ExpressiveHaptics.thud(view); player.next() },
            interactionSource = nextInteraction,
            shape = CircleShape,
            color = liquidGlassContainerColor(if (isTranslucent) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.40f)),
            contentColor = Color.White,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier
                .size(if (isTranslucent) 54.dp else 58.dp)
                .graphicsLayer {
                    scaleX = nextScale
                    scaleY = nextScale
                },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(com.lastwave.app.ui.common.LastXWaveIcons.SkipNext, "Next", Modifier.size(if (isTranslucent) 28.dp else 31.dp), tint = Color.White)
            }
        }
        IconButton(
            onClick = {
                com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                player.cycleRepeatMode()
            },
            modifier = Modifier.size(44.dp),
        ) {
            val isRepeatOne = state.repeatMode == androidx.media3.common.Player.REPEAT_MODE_ONE
            val isRepeatActive = state.repeatMode != androidx.media3.common.Player.REPEAT_MODE_OFF
            Icon(
                imageVector = if (isRepeatOne) com.lastwave.app.ui.common.LastXWaveIcons.RepeatOne else com.lastwave.app.ui.common.LastXWaveIcons.Repeat,
                contentDescription = "Repeat",
                tint = if (isRepeatActive) (if (isPitchBlack) Color.White else MaterialTheme.colorScheme.primary) else Color.White.copy(alpha = 0.65f),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlayerUtilityControls(
    state: MusicPlayerState,
    player: MusicPlayer,
    isTranslucent: Boolean = false,
    iconOnly: Boolean = false,
    onSavePreset: (key: String, speed: Float, pitch: Float, vol: Float) -> Unit = { _, _, _, _ -> },
    onResetPreset: (key: String) -> Unit = {},
    onOpenLyrics: () -> Unit = {},
    bassHapticsEnabled: Boolean = false,
    bassHapticsIntensity: Float = 0.7f,
    sleepTimerFadeOutEnabled: Boolean = true,
    onToggleBassHaptics: (Boolean) -> Unit = {},
    onChangeBassIntensity: (Float) -> Unit = {},
    onToggleSleepFadeOut: (Boolean) -> Unit = {},
) {
    var showSignalPath by remember { mutableStateOf(false) }
    var showAudioControlsSheet by remember { mutableStateOf(false) }
    val signalPath by player.signalPath.collectAsStateWithLifecycle()
    val usbDac by player.usbDacState.collectAsStateWithLifecycle()
    val edgeButtonBackground = if (isTranslucent) {
        Color.White.copy(alpha = 0.12f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.40f)
    }
    val isPitchBlack = com.lastwave.app.ui.theme.LocalPitchBlackOled.current
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = if (isPitchBlack) Color.Black else Color.White.copy(alpha = 0.11f),
            border = BorderStroke(0.75.dp, Color.White.copy(alpha = if (isPitchBlack) 0.35f else 0.22f)),
            onClick = { showSignalPath = true },
            modifier = Modifier
                .wrapContentWidth()
                .height(34.dp),
        ) {
            Row(
                Modifier.padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Filled.HighQuality,
                    null,
                    tint = Color.White,
                    modifier = Modifier.size(15.dp),
                )
                val isAi = remember(state.current?.videoId, state.current?.title) {
                    player.isAiTrack(state.current)
                }
                val qualityText = (if (isAi) "AI AUDIO • " else "") + qualityLabel(state) + if (signalPath.bitPerfect) " • " + stringResource(com.lastwave.app.R.string.signal_bit_perfect) else ""
                com.lastwave.app.ui.common.RollingMetricBadge(
                    value = qualityText,
                    style = com.lastwave.app.ui.theme.TabularNumericStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.3.sp),
                    color = Color.White,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
        }
    }
    val view = LocalView.current
    var showSleepTimerSheet by remember { mutableStateOf(false) }
    var showQuickEqSheet by remember { mutableStateOf(false) }

    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val chipAccent = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.primary
        val chipColors = FilterChipDefaults.filterChipColors(
            containerColor = if (isPitchBlack) Color.Black else Color.White.copy(alpha = 0.08f),
            labelColor = Color.White,
            selectedContainerColor = if (isPitchBlack) Color.Black else chipAccent.copy(alpha = 0.28f),
            selectedLabelColor = if (isPitchBlack) Color.White else chipAccent,
        )
        val chipBorder = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = false,
            borderColor = Color.White.copy(alpha = if (isPitchBlack) 0.30f else 0.16f),
            selectedBorderColor = chipAccent,
        )

        // 1. Lyrics
        FilterChip(
            selected = false,
            onClick = {
                com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                onOpenLyrics()
            },
            colors = chipColors,
            border = chipBorder,
            label = {
                if (iconOnly) {
                    Icon(Icons.Rounded.Lyrics, contentDescription = "Lyrics", tint = Color.White, modifier = Modifier.size(16.dp))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Lyrics, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("Lyrics", style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
        )

        // 2. Equalizer
        FilterChip(
            selected = showQuickEqSheet,
            onClick = {
                com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                showQuickEqSheet = true
            },
            colors = chipColors,
            border = chipBorder,
            label = {
                if (iconOnly) {
                    Icon(Icons.Rounded.Equalizer, contentDescription = "Equalizer", tint = Color.White, modifier = Modifier.size(16.dp))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Equalizer, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("Equalizer", style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
        )

        if (showQuickEqSheet) {
            QuickPlayerEqualizerSheet(
                player = player,
                onDismiss = { showQuickEqSheet = false },
            )
        }

        // 3. Audio & Speed
        FilterChip(
            selected = showAudioControlsSheet,
            onClick = {
                com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                showAudioControlsSheet = true
            },
            colors = chipColors,
            border = chipBorder,
            label = {
                if (iconOnly) {
                    Icon(Icons.Rounded.Speed, contentDescription = "Audio & Speed", tint = Color.White, modifier = Modifier.size(16.dp))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Speed, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("Audio & Speed", style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
        )

        if (showAudioControlsSheet) {
            PlayerAudioControlsSheet(
                state = state,
                player = player,
                onDismiss = { showAudioControlsSheet = false },
                onSavePreset = onSavePreset,
                onResetPreset = onResetPreset,
                bassHapticsEnabled = bassHapticsEnabled,
                bassHapticsIntensity = bassHapticsIntensity,
                onToggleBassHaptics = onToggleBassHaptics,
                onChangeBassIntensity = onChangeBassIntensity,
            )
        }

        // 4. Bass Haptics (persistent via SettingsPreferences)
        val context = LocalContext.current
        FilterChip(
            selected = bassHapticsEnabled,
            onClick = {
                com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                val next = !bassHapticsEnabled
                onToggleBassHaptics(next)
                val driver = BassHapticDriver.getInstance(context)
                driver.enabled = next
                driver.intensity = bassHapticsIntensity
            },
            colors = chipColors,
            border = chipBorder,
            label = {
                if (iconOnly) {
                    Icon(Icons.Rounded.Vibration, contentDescription = "Bass Haptics", tint = Color.White, modifier = Modifier.size(16.dp))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Vibration, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("Bass Haptics", style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
        )

        // 5. Pitch & Key Lock
        val keyLockOn by player.keyLockEnabled.collectAsStateWithLifecycle()
        var pitchSemitones by remember { mutableFloatStateOf(0f) }
        var showPitchDialog by remember { mutableStateOf(false) }

        FilterChip(
            selected = pitchSemitones != 0f || keyLockOn,
            onClick = {
                com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                showPitchDialog = true
            },
            colors = chipColors,
            border = chipBorder,
            label = {
                if (iconOnly) {
                    Icon(Icons.Rounded.Tune, contentDescription = "Pitch", tint = Color.White, modifier = Modifier.size(16.dp))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text(
                            if (pitchSemitones == 0f) "Pitch: 0st" else "Pitch: ${if (pitchSemitones > 0) "+" else ""}${"%.1f".format(pitchSemitones)}st",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            },
        )

        // 6. 3D Spatial
        var spatialActive by remember { mutableStateOf(false) }
        var showSpatialPuckDialog by remember { mutableStateOf(false) }
        FilterChip(
            selected = spatialActive,
            onClick = {
                com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                spatialActive = !spatialActive
                player.setSpatialAudio(spatialActive, 0.6f, 0.5f, 18.0f, 1.3f)
                if (spatialActive) showSpatialPuckDialog = true
            },
            colors = chipColors,
            border = chipBorder,
            label = {
                if (iconOnly) {
                    Icon(Icons.Rounded.SurroundSound, contentDescription = "Surround Virtualizer", tint = Color.White, modifier = Modifier.size(16.dp))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.SurroundSound, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("3D Spatial", style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
        )

        if (showSpatialPuckDialog) {
            SpatialAudioPuckSheet(
                player = player,
                onDismiss = { showSpatialPuckDialog = false },
            )
        }

        // 7. Lo-Fi
        var lofiActive by remember { mutableStateOf(false) }
        FilterChip(
            selected = lofiActive,
            onClick = {
                com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                lofiActive = !lofiActive
                player.setBitcrusher(lofiActive, 10, 4)
            },
            colors = chipColors,
            border = chipBorder,
            label = {
                if (iconOnly) {
                    Icon(Icons.Rounded.Album, contentDescription = "Lo-Fi", tint = Color.White, modifier = Modifier.size(16.dp))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Album, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("Lo-Fi", style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
        )

        // 8. Slowed + Reverb
        var slowedActive by remember { mutableStateOf(false) }
        FilterChip(
            selected = slowedActive,
            onClick = {
                com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                slowedActive = !slowedActive
                player.setSlowedReverb(slowedActive)
            },
            colors = chipColors,
            border = chipBorder,
            label = {
                if (iconOnly) {
                    Icon(Icons.Rounded.BlurOn, contentDescription = "Slowed + Reverb", tint = Color.White, modifier = Modifier.size(16.dp))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.BlurOn, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("Slowed + Reverb", style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
        )

        // 9. Sleep Timer
        val sleepTimerRemainingMs = state.sleepTimerRemainingMs
        FilterChip(
            selected = sleepTimerRemainingMs != null && sleepTimerRemainingMs > 0L,
            onClick = {
                com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                showSleepTimerSheet = true
            },
            colors = chipColors,
            border = chipBorder,
            label = {
                if (iconOnly) {
                    Icon(Icons.Rounded.Bedtime, contentDescription = "Sleep Timer", tint = Color.White, modifier = Modifier.size(16.dp))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        val timerLabel = sleepTimerRemainingMs?.let { ms ->
                            val mins = (ms / 60000L).coerceAtLeast(1)
                            "Sleep: ${mins}m"
                        } ?: "Sleep Timer"
                        Text(timerLabel, style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
        )

        // 10. Add to Playlist
        val requestAddToPlaylist = LocalAddToPlaylist.current
        FilterChip(
            selected = false,
            onClick = {
                com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                state.current?.let { requestAddToPlaylist(it) }
            },
            colors = chipColors,
            border = chipBorder,
            label = {
                if (iconOnly) {
                    Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = "Add to Playlist", tint = Color.White, modifier = Modifier.size(16.dp))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("Add to Playlist", style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
        )

        // 11. Share Track (tracker-scrubbed)
        FilterChip(
            selected = false,
            onClick = {
                com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                val activeTrack = state.current
                if (activeTrack != null) {
                    val shareText = buildString {
                        append("${activeTrack.title} — ${activeTrack.artist}")
                        if (!activeTrack.videoId.isNullOrBlank()) {
                            val cleanLink = com.lastwave.app.util.PrivacyAndAdShield.stripTrackingParams("https://music.youtube.com/watch?v=${activeTrack.videoId}")
                            append("\n$cleanLink")
                        }
                    }
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        putExtra(Intent.EXTRA_TEXT, shareText)
                        type = "text/plain"
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "Share Track"))
                }
            },
            colors = chipColors,
            border = chipBorder,
            label = {
                if (iconOnly) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share", tint = Color.White, modifier = Modifier.size(16.dp))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("Share", style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
        )

        state.sponsorSkipNotice?.let { notice ->
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
            ) {
                Text(
                    text = notice,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }

        if (showSleepTimerSheet) {
            SleepTimerModalSheet(
                sleepTimerRemainingMs = sleepTimerRemainingMs,
                sleepTimerFadeOutEnabled = sleepTimerFadeOutEnabled,
                player = player,
                onToggleSleepFadeOut = onToggleSleepFadeOut,
                onDismiss = { showSleepTimerSheet = false },
            )
        }

        if (showPitchDialog) {
            AlertDialog(
                onDismissRequest = { showPitchDialog = false },
                containerColor = Color(0xFF0B0F1A),
                title = {
                    Text(
                        text = "Key Lock & Pitch Tuning",
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("WSOLA Key Lock", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                                Text("Preserve musical key when changing speed", style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                            }
                            Switch(
                                checked = keyLockOn,
                                onCheckedChange = { player.toggleKeyLock() },
                            )
                        }
                        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF26304A)))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Semitone Shift", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = Color.White)
                            Text("${if (pitchSemitones > 0) "+" else ""}${"%.1f".format(pitchSemitones)} st", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = pitchSemitones,
                            onValueChange = {
                                pitchSemitones = (it * 2f).roundToInt() / 2f
                                player.setPlaybackPitch(pitchSemitones)
                            },
                            valueRange = -12f..12f,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = { pitchSemitones = 0f; player.setPlaybackPitch(0f) }, modifier = Modifier.weight(1f)) {
                                Text("Reset")
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showPitchDialog = false }) { Text("Done") }
                },
            )
        }
    }
    if (showSignalPath) {
        val dac = usbDac.dac
        val btTelemetry by player.bluetoothTelemetry.collectAsStateWithLifecycle()
        SignalPathDialog(
            report = signalPath,
            needsUsbPermission = dac != null && dac.hasUsbPeripheral && !dac.usbPermissionGranted,
            onRequestUsbAccess = player::requestUsbPermission,
            onDismiss = { showSignalPath = false },
            bluetoothInfo = btTelemetry.formattedInfo,
            getAudioMeters = player::getAudioMeters,
        )
    }
}

@Composable
internal fun PlayerProgressSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val inactive = Color.White.copy(alpha = 0.22f)
    val range = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / range).coerceIn(0f, 1f)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            enabled = enabled,
            modifier = modifier.drawBehind {
                val inset = 10.dp.toPx()
                val startX = inset
                val endX = (size.width - inset).coerceAtLeast(startX)
                val activeEndX = startX + ((endX - startX) * fraction)
                val centerY = size.height / 2f
                drawLine(
                    color = inactive,
                    start = androidx.compose.ui.geometry.Offset(startX, centerY),
                    end = androidx.compose.ui.geometry.Offset(endX, centerY),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                if (activeEndX > startX) {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                primary.copy(alpha = if (enabled) 1f else 0.42f),
                                secondary.copy(alpha = if (enabled) 0.92f else 0.36f),
                            ),
                            startX = startX,
                            endX = activeEndX,
                        ),
                        start = androidx.compose.ui.geometry.Offset(startX, centerY),
                        end = androidx.compose.ui.geometry.Offset(activeEndX, centerY),
                        strokeWidth = 4.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            },
            colors = SliderDefaults.colors(
                thumbColor = primary,
                activeTrackColor = Color.Transparent,
                inactiveTrackColor = Color.Transparent,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent,
                disabledThumbColor = primary.copy(alpha = 0.34f),
                disabledActiveTrackColor = Color.Transparent,
                disabledInactiveTrackColor = Color.Transparent,
                disabledActiveTickColor = Color.Transparent,
                disabledInactiveTickColor = Color.Transparent,
            ),
        )
    }
}

@Composable
internal fun SeekBar(
    progressState: StateFlow<PlaybackProgressState>,
    isPlaying: Boolean,
    trackKey: String?,
    wavyEnabled: Boolean = true,
    seekbarStyle: com.lastwave.app.data.local.SeekbarStyle = com.lastwave.app.data.local.SeekbarStyle.WAVY_FLUID,
    activeColor: Color? = null,
    secondaryAccentColor: Color? = null,
    onSeek: (Long) -> Unit,
    isTranslucent: Boolean = false,
    loopA: Long? = null,
    loopB: Long? = null,
    automixProgress: Float? = null,
) {
    val progress by progressState.collectAsStateWithLifecycle()

    val effectiveStyle = seekbarStyle

    WavySeekBar(
        positionMs = progress.positionMs,
        durationMs = progress.durationMs,
        isPlaying = isPlaying,
        onSeek = onSeek,
        isTranslucent = isTranslucent,
        trackKey = trackKey,
        seekbarStyle = effectiveStyle,
        ambientColor = activeColor ?: MaterialTheme.colorScheme.primary,
        activeColor = activeColor,
        secondaryAccentColor = secondaryAccentColor,
        loopA = loopA,
        loopB = loopB,
        automixProgress = automixProgress,
    )
}

/** App-wide collapsed + maximized player layered over every navigation route. */
@Composable
fun PlayerHost(
    viewModel: PlayerViewModel = hiltViewModel(),
    hasBottomNavigation: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val state by viewModel.chromeState.collectAsStateWithLifecycle()
    val hostSettings by viewModel.settings.collectAsStateWithLifecycle()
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
                CompositionLocalProvider(LocalLiquidGlassBackdrop provides null) {
                    content()
                }
            }
            AnimatedVisibility(
                visible = showGlobalMiniPlayer,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        bottom = if (hasBottomNavigation) {
                            78.dp + com.lastwave.app.ui.common.safeDrawingBottomPadding()
                        } else {
                            12.dp + com.lastwave.app.ui.common.safeDrawingBottomPadding()
                        },
                    )
                    .padding(horizontal = 12.dp),
            ) {
                ExpressiveMiniPlayer(
                    playbackState = state,
                    onExpand = { expanded = true },
                    onPlayPause = { viewModel.player.togglePlayPause() },
                    onNext = { viewModel.player.next() },
                    onPrevious = { viewModel.player.previous() },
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
        playerStyle = settings.playerStyle,
        playerBackgroundStyle = settings.playerBackgroundStyle,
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
    AnimatedContent(
        targetState = isPlaying,
        transitionSpec = {
            (fadeIn(tween(ExpressiveMotion.Quick)) +
                scaleIn(ExpressiveMotion.spatialSpring(), initialScale = 0.7f)) togetherWith
                (fadeOut(tween(ExpressiveMotion.Quick)) +
                    scaleOut(tween(ExpressiveMotion.Quick), targetScale = 0.7f))
        },
        label = "playPauseIcon",
        modifier = modifier,
    ) { playing ->
        Icon(
            if (playing) com.lastwave.app.ui.common.LastXWaveIcons.Pause else com.lastwave.app.ui.common.LastXWaveIcons.Play,
            contentDescription = "Play or pause",
            tint = tint,
            modifier = Modifier.fillMaxSize(),
        )
    }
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
    val isPitchBlack = com.lastwave.app.ui.theme.LocalPitchBlackOled.current
    val effectiveWaveColor = if (isPitchBlack) Color.White else waveColor
    val effectiveContainerColor = when {
        containerColor == Color.Transparent -> Color.Transparent
        isPitchBlack -> Color.Black.copy(alpha = 0.85f)
        else -> Color.Black.copy(alpha = 0.62f)
    }

    val isScreenOn = com.lastwave.app.ui.theme.fusion.rememberIsScreenOn()
    val isReducedMotion = com.lastwave.app.ui.theme.LocalReducedMotion.current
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
    seekbarStyle: com.lastwave.app.data.local.SeekbarStyle = com.lastwave.app.data.local.SeekbarStyle.WAVY_FLUID,
    playerCoverStyle: com.lastwave.app.data.local.PlayerCoverStyle = com.lastwave.app.data.local.PlayerCoverStyle.SQUARE_COVER,
    playerStyle: com.lastwave.app.data.local.PlayerStyle = com.lastwave.app.data.local.PlayerStyle.MODERN_M3,
    playerBackgroundStyle: com.lastwave.app.data.local.PlayerBackgroundStyle = com.lastwave.app.data.local.PlayerBackgroundStyle.BLURRED_GLASS,
    showLyricsTranslation: Boolean = true,
    showLyricsPhonetic: Boolean = true,
    translucentMaterialStyle: com.lastwave.app.ui.theme.fusion.TranslucentMaterialStyle = com.lastwave.app.ui.theme.fusion.TranslucentMaterialStyle.NATURAL,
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
    val isDark = com.lastwave.app.ui.theme.LocalIsDarkTheme.current
    val isReducedMotion = com.lastwave.app.ui.theme.LocalReducedMotion.current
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
                previousBehavior?.let { controller?.systemBarsBehavior = it }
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
    val swipeThreshold = with(LocalDensity.current) { 88.dp.toPx() }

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
            runCatching {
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
    val sensing = com.lastwave.app.ui.theme.fusion.SmartLightSensing.compute(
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

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val playerBackdropState = remember { dev.chrisbanes.haze.HazeState() }
    CompositionLocalProvider(
        LocalLiquidGlassBackdrop provides playerBackdropState,
        LocalLiquidGlassOverlayBackdrop provides null,
        androidx.compose.material3.LocalContentColor provides Color.White,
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
        val localCanvasUrl by androidx.compose.runtime.produceState<String?>(initialValue = null, track?.videoId, track?.album, track?.playbackUrl) {
            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                resolveLocalCanvasUrl(track)
            }
        }
        val effectivePitchBlack = pitchBlackMonochrome
        LastWaveXPlayerRoot(
            backgroundStyle = playerBackgroundStyle,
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
                val isDarkTheme = com.lastwave.app.ui.theme.LocalIsDarkTheme.current
                val scrimGradient = if (isDarkTheme) {
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.45f to Color.Transparent,
                        0.75f to Color(0x88050811),
                        1.0f to Color(0xDD050811),
                    )
                } else {
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.45f to Color.Transparent,
                        0.75f to MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.55f),
                        1.0f to MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.88f),
                    )
                }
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
                if (!lyricsFullscreen) Box(
                    Modifier
                        .fillMaxWidth()
                        .adaptiveContentWidth(maxWidth = 640.dp)
                        .height(52.dp)
                        .padding(horizontal = 20.dp)
                        .playerVerticalSwipe(enabled = currentTab != FullPlayerTab.NOW_PLAYING),
                ) {
                    val collapseSource = remember { MutableInteractionSource() }
                    val isDarkBackdrop = com.lastwave.app.ui.theme.LocalIsDarkTheme.current || pitchBlackMonochrome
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
                        onClick = { showTrackMenu = true },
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
                        shape = RoundedCornerShape(24.dp),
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

                if (ambientBriefEnabled && !lyricsFullscreen && currentTab == FullPlayerTab.NOW_PLAYING) {
                    val displayOptics = com.lastwave.app.ui.theme.LocalDisplayOptics.current
                    val signalPath by player.signalPath.collectAsStateWithLifecycle()
                    val codecLabel = qualityLabel(state)
                    val signalPathLabel = if (signalPath.bitPerfect) "BIT-PERFECT DAC" else "C++20 DIRECT"
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (pitchBlackMonochrome) Color.Black else Color(0x33101727),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (pitchBlackMonochrome) Color.White.copy(alpha = 0.35f) else Color(0xFF00E5FF).copy(alpha = sensing.borderContrastAlpha),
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
                                    waveColor = if (pitchBlackMonochrome) Color.White else Color(0xFF00E5FF),
                                    containerColor = Color.Transparent,
                                    modifier = Modifier.size(18.dp, 14.dp),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (pitchBlackMonochrome) Color.White else Color(0xFF00E5FF)),
                                )
                            }
                            Text(
                                text = signalPathLabel,
                                style = MicroBadgeStyle,
                                color = if (pitchBlackMonochrome) Color.White else sensing.foregroundColor,
                                maxLines = 1,
                                softWrap = false,
                            )
                            if (sessionBlockedCount > 0) {
                                com.lastwave.app.ui.common.RollingMetricBadge(
                                    value = "Shield: $sessionBlockedCount",
                                    style = MicroBadgeStyle,
                                    color = if (pitchBlackMonochrome) Color.White else Color(0xFF93C5FD),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                val configuration = LocalConfiguration.current
                val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
                val isSplitScreen = isLandscape

                if (isSplitScreen && !lyricsFullscreen) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(0.45f).fillMaxHeight(),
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
                                onToggleBassHaptics = viewModel::setBassHapticsEnabled,
                                onChangeBassIntensity = viewModel::setBassHapticsIntensity,
                                onToggleSleepFadeOut = viewModel::setSleepTimerFadeOutEnabled,
                            )
                        }
                        Column(
                            modifier = Modifier.weight(0.55f).fillMaxHeight(),
                        ) {
                            LyricsPanel(
                                state = state,
                                player = player,
                                lyricsState = lyricsState,
                                progressState = progressState,
                                lyricsAnimation = lyricsAnimation,
                                wavySeekbarEnabled = wavySeekbarEnabled,
                                showTranslation = showLyricsTranslation,
                                showPhonetic = showLyricsPhonetic,
                                onToggleTranslation = onToggleTranslation,
                                onTogglePhonetic = onTogglePhonetic,
                                onRetry = onRetryLyrics,
                                modifier = Modifier.fillMaxSize(),
                            )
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
                                    BoxWithConstraints(
                                        modifier = Modifier.fillMaxWidth().weight(1f),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        val maxArtSize = when (playerStyle) {
                                            com.lastwave.app.data.local.PlayerStyle.MINIMALIST -> 220.dp
                                            com.lastwave.app.data.local.PlayerStyle.COMPACT_DOCK -> 260.dp
                                            com.lastwave.app.data.local.PlayerStyle.IMMERSIVE_FULLSCREEN -> 420.dp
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
                                            com.lastwave.app.data.local.PlayerStyle.MINIMALIST -> 24.dp
                                            com.lastwave.app.data.local.PlayerStyle.COMPACT_DOCK -> 20.dp
                                            com.lastwave.app.data.local.PlayerStyle.IMMERSIVE_FULLSCREEN -> 36.dp
                                            else -> 28.dp
                                        }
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
                                                                    if (!settings.disableSwipeToChangeTrack) {
                                                                        when {
                                                                            artworkDragX < -swipeThreshold -> player.next()
                                                                            artworkDragX > swipeThreshold -> player.previous()
                                                                        }
                                                                    }
                                                                    artworkDragX = 0f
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
                                                                            val newSeconds = if (seekOverlayDirection == side) seekOverlaySeconds + 5 else 5
                                                                            seekOverlaySeconds = newSeconds
                                                                            seekOverlayDirection = side
                                                                            lastTapTimestamp = now
                                                                            val deltaMs = if (side == SeekDirection.FORWARD) 5_000L else -5_000L
                                                                            val newPos = (player.state.value.positionMs + deltaMs).coerceIn(0L, player.state.value.durationMs.coerceAtLeast(0L))
                                                                            player.seekTo(newPos)

                                                                            seekResetJob?.cancel()
                                                                            seekResetJob = coroutineScope.launch {
                                                                                delay(700L)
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
                                                                artworkDragX = 0f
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
                                                                artworkDragX = dx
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

                                                androidx.compose.animation.AnimatedVisibility(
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
                                                            .background(Color.Black.copy(alpha = 0.58f)),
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

                                                androidx.compose.animation.AnimatedVisibility(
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
                                                            .background(Color.Black.copy(alpha = 0.58f)),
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
                                    }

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
                                        isTranslucent = (playerBackgroundStyle != com.lastwave.app.data.local.PlayerBackgroundStyle.DYNAMIC_MONET),
                                        ambientPrimary = ambientColor,
                                    )

                                    Spacer(Modifier.height(16.dp))

                                    // 5. Secondary Satellite Actions Dock
                                    if (playerStyle != com.lastwave.app.data.local.PlayerStyle.MINIMALIST) {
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
                                            onToggleBassHaptics = viewModel::setBassHapticsEnabled,
                                            onChangeBassIntensity = viewModel::setBassHapticsIntensity,
                                            onToggleSleepFadeOut = viewModel::setSleepTimerFadeOutEnabled,
                                        )
                                    }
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

@Composable
private fun PlayerModeButton(
    active: Boolean,
    description: String,
    icon: ImageVector,
    onClick: () -> Unit,
    background: Color,
    foreground: Color,
    iconSize: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.92f else 1f, ExpressiveMotion.spatialSpring(), label = "modePress",
    )
    val container by animateColorAsState(
        if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.86f)
        else liquidGlassContainerColor(background), label = "modeContainer",
    )
    val content by animateColorAsState(
        if (active) MaterialTheme.colorScheme.onPrimaryContainer else foreground, label = "modeContent",
    )
    LiquidGlassSurface(
        glassModifier = Modifier.liquidGlassChrome(CircleShape, LocalLiquidGlass.current, LiquidGlassPreset.PlayerControls),
        onClick = onClick,
        interactionSource = interaction,
        shape = CircleShape,
        color = container,
        contentColor = content,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics {
                selected = active
                stateDescription = description
            },
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(icon, description, Modifier.size(iconSize))
            if (active) {
                Box(
                    Modifier.align(Alignment.BottomCenter).padding(bottom = 5.dp)
                        .size(4.dp).background(content, CircleShape),
                )
            }
        }
    }
}

internal fun formatTime(ms: Long): String {
    val total = (ms.coerceAtLeast(0) / 1000)
    return "%d:%02d".format(total / 60, total % 60)
}



