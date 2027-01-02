package com.specttre404.lastxwave.ui.common

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.rememberCoroutineScope
import com.specttre404.lastxwave.data.converter.AudioFormatConverter
import com.specttre404.lastxwave.data.converter.TargetAudioFormat

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.platform.LocalView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.QueuePlayNext
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.TextButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlin.math.roundToInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.Locale
import com.specttre404.lastxwave.ui.theme.fusion.LocalLiquidGlass
import com.specttre404.lastxwave.ui.theme.fusion.LocalLiquidGlassOverlayBackdrop
import com.specttre404.lastxwave.ui.theme.fusion.LiquidGlassPreset
import com.specttre404.lastxwave.ui.theme.fusion.liquidGlassChrome
import com.specttre404.lastxwave.ui.theme.fusion.liquidGlassContainerColor
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.specttre404.lastxwave.ui.generate.MixLauncher
import com.specttre404.lastxwave.playback.MusicPlayer
import com.specttre404.lastxwave.playback.PlayableTrack
import com.specttre404.lastxwave.ui.navigation.ArtistAlbumNavigator
import com.specttre404.lastxwave.ui.player.LocalMusicPlayer
import com.specttre404.lastxwave.ui.player.LyricCardSheet
import com.specttre404.lastxwave.ui.player.LocalAddToPlaylist
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

/** Which optional rows this instance of the sheet should show — matches the
 *  reference's per-screen menu variance (§1.7 / §6.5 / home.js's reduced
 *  menu): Home and Discover omit Copy/Delete Scrobble; Playlist/Search/
 *  Genre Detail include everything. */
data class TrackMenuCapabilities(
    val showCopyActions: Boolean = true,
    val showDeleteScrobble: Boolean = true,
)

sealed interface TrackMenuTarget {
    data class Track(val name: String, val artist: String, val url: String) : TrackMenuTarget
    data class Artist(val name: String, val url: String) : TrackMenuTarget
    data class Album(val name: String, val artist: String, val url: String) : TrackMenuTarget
}

@HiltViewModel
class ArtistAlbumMenuViewModel @Inject constructor(
    private val navigator: ArtistAlbumNavigator,
) : ViewModel() {
    fun openArtist(name: String, browseId: String? = null) {
        navigator.openArtist(name, browseId)
    }

    fun openAlbum(title: String, artist: String = "", browseId: String? = null) {
        navigator.openAlbum(title, artist, browseId)
    }
}

/** Thin bridge so TrackContextMenuSheet can reach the MixLauncher singleton
 *  the same way it already reaches GenreRowViewModel — every caller gets
 *  "Start Mix with this Song" working for free, with no per-screen wiring. */
@HiltViewModel
class StartMixMenuViewModel @Inject constructor(private val mixLauncher: MixLauncher) : ViewModel() {
    fun startMix(trackName: String, artistName: String, videoId: String? = null) {
        mixLauncher.startMix(trackName, artistName, videoId)
    }
}

enum class TrackDownloadStatus {
    NOT_DOWNLOADED,
    DOWNLOADING,
    DOWNLOADED,
}

@HiltViewModel
class DownloadMenuViewModel @Inject constructor(
    private val downloadManager: com.specttre404.lastxwave.data.download.TrackDownloadManager,
) : ViewModel() {
    val activeDownloads = downloadManager.downloads

    suspend fun checkStatus(title: String, artist: String): TrackDownloadStatus {
        if (downloadManager.isDownloading(title, artist)) return TrackDownloadStatus.DOWNLOADING
        if (downloadManager.isTrackDownloaded(title, artist)) return TrackDownloadStatus.DOWNLOADED
        return TrackDownloadStatus.NOT_DOWNLOADED
    }

    fun download(title: String, artist: String, album: String? = null, artworkUrl: String? = null) {
        downloadManager.downloadTrack(title, artist, album, artworkUrl)
    }
}

@HiltViewModel
class RecommendationExclusionMenuViewModel @Inject constructor(
    private val discoverRepository: com.specttre404.lastxwave.data.discover.DiscoverRepository,
) : ViewModel() {
    fun exclude(trackName: String, artistName: String) {
        viewModelScope.launch {
            discoverRepository.excludeFromRecommendations(trackName, artistName)
        }
    }
}

/** Same idea, for the Genre row — every caller (Home, Discover, Playlist,
 *  Search) gets "tap the genre to open it in Genres" for free, without
 *  each of them needing to pass onExploreGenre + a NavController down
 *  through their own screen. */
@HiltViewModel
class ExploreGenreMenuViewModel @Inject constructor(private val genreExplorer: com.specttre404.lastxwave.ui.genres.GenreExplorer) : ViewModel() {
    fun explore(genre: String) {
        genreExplorer.explore(genre)
    }
}

@HiltViewModel
class BlacklistMenuViewModel @Inject constructor(
    private val settingsPreferences: com.specttre404.lastxwave.data.local.SettingsPreferences,
    private val aiMusicShield: com.specttre404.lastxwave.data.filter.AiMusicShield,
) : ViewModel() {
    fun muteTrack(videoId: String) {
        viewModelScope.launch { settingsPreferences.muteTrack(videoId) }
    }
    fun blockArtist(artist: String) {
        viewModelScope.launch {
            aiMusicShield.blockArtistAsAi(artist)
            settingsPreferences.blockArtist(artist)
        }
    }
}

@HiltViewModel
class EqualizerMenuViewModel @Inject constructor(
    val equalizerPreferences: com.specttre404.lastxwave.data.local.EqualizerPreferences,
) : ViewModel() {
    val settings = equalizerPreferences.settings

    fun setEnabled(enabled: Boolean) {
        viewModelScope.launch {
            equalizerPreferences.setEnabled(enabled)
        }
    }

    fun applyPreset(preset: com.specttre404.lastxwave.data.local.EqPreset) {
        viewModelScope.launch {
            equalizerPreferences.applyPreset(preset)
        }
    }

    fun setBassBoost(percent: Float) {
        viewModelScope.launch {
            val boostDb = (percent.coerceIn(0f, 100f) / 100f) * 6.0f
            for (i in 0..4) {
                equalizerPreferences.setBandGain(i, boostDb)
            }
        }
    }
}

/** music.youtube.com rather than youtube.com: if YouTube Music is installed
 *  it's registered as that domain's Android App Link target, so a plain
 *  ACTION_VIEW opens the app directly — no explicit package targeting (and
 *  the manifest <queries> visibility declaration that would need) required.
 *  Falls back to the YouTube Music website when the app isn't installed. */
@HiltViewModel
class DnaMenuViewModel @Inject constructor(
    val dnaClient: com.specttre404.lastxwave.data.dna.MusicBrainzDnaClient,
) : ViewModel()

@HiltViewModel
class LoreMenuViewModel @Inject constructor(
    val loreRepository: com.specttre404.lastxwave.data.lore.ArtistLoreAndVersionsRepository,
) : ViewModel()

@HiltViewModel
class LiveRemixMenuViewModel @Inject constructor(
    private val trackAudioPresetDao: com.specttre404.lastxwave.data.local.db.TrackAudioPresetDao,
) : ViewModel() {
    fun savePreset(trackKey: String, speed: Float, pitchSemitones: Float, volumeTrim: Float) {
        viewModelScope.launch {
            trackAudioPresetDao.insertOrUpdate(
                com.specttre404.lastxwave.data.local.db.TrackAudioPresetEntity(
                    trackKey = trackKey,
                    speed = speed,
                    pitchSemitones = pitchSemitones,
                    volumeTrim = volumeTrim,
                )
            )
        }
    }

    fun resetPreset(trackKey: String) {
        viewModelScope.launch {
            trackAudioPresetDao.deleteByTrackKey(trackKey)
        }
    }
}

private fun openUrl(context: Context, url: String, sanitizeSharedLinks: Boolean = true) {
    if (url.isBlank()) return
    com.specttre404.lastxwave.util.SafeExternalIntents.openSafeWebUrl(context, url, sanitize = sanitizeSharedLinks)
}

private fun buildLastFmUrl(target: TrackMenuTarget): String {
    return when (target) {
        is TrackMenuTarget.Track -> if (target.url.isNotBlank()) target.url else try {
            "https://www.last.fm/music/${java.net.URLEncoder.encode(target.artist, "UTF-8")}/_/${java.net.URLEncoder.encode(target.name, "UTF-8")}"
        } catch (e: Exception) { "" }
        is TrackMenuTarget.Artist -> if (target.url.isNotBlank()) target.url else try {
            "https://www.last.fm/music/${java.net.URLEncoder.encode(target.name, "UTF-8")}"
        } catch (e: Exception) { "" }
        is TrackMenuTarget.Album -> if (target.url.isNotBlank()) target.url else try {
            "https://www.last.fm/music/${java.net.URLEncoder.encode(target.artist, "UTF-8")}/${java.net.URLEncoder.encode(target.name, "UTF-8")}"
        } catch (e: Exception) { "" }
    }
}

/**
 * Faithful port of the shared track/artist/album 3-dot menu used across
 * Home, Playlist, Search, Discover, and Genre Detail (§1.7 / §6.5). One
 * component, capability-gated per screen rather than duplicated per screen.
 *
 * The sheet's own surface and every row here are tinted from the live app
 * accent (MaterialTheme.colorScheme) rather than a fixed neutral color —
 * see accentTint() below — so switching accent (a preset, Monochrome,
 * wallpaper Dynamic Color, or Dynamic Now Playing) restyles this popup the
 * same way it restyles the rest of the app, with no extra wiring needed
 * here: colorScheme.primary/primaryContainer already reflect whichever
 * source is currently driving the theme.
 *
 * [onStartMix] defaults to routing through MixLauncher (which
 * GenerateViewModel and MainShell both listen to) rather than requiring
 * every call site to wire it — "Start Mix with this Song" now works
 * everywhere this sheet is used with zero per-screen changes. A caller can
 * still pass its own [onStartMix] to override that default if a screen
 * ever needs different behavior.
 *
 * [onExploreGenre] / [onDeleteScrobble] remain caller-supplied: those need
 * screen-specific navigation / API side effects this component doesn't own.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackContextMenuSheet(
    target: TrackMenuTarget,
    capabilities: TrackMenuCapabilities,
    playableTrack: PlayableTrack? = null,
    onDismiss: () -> Unit,
    playbackSourceLabel: String = "LastXWave",
    onPlayInLastWave: (() -> Unit)? = null,
    onStartMix: ((trackName: String, artistName: String) -> Unit)? = null,
    onExploreGenre: ((genre: String) -> Unit)? = null,
    onDeleteScrobble: ((trackName: String, artistName: String) -> Unit)? = null,
    onRefreshArtwork: (() -> Unit)? = null,
    onRemoveFromPlaylist: (() -> Unit)? = null,
    genreResolverViewModel: GenreRowViewModel = hiltViewModel(),
    startMixViewModel: StartMixMenuViewModel = hiltViewModel(),
    exploreGenreViewModel: ExploreGenreMenuViewModel = hiltViewModel(),
    downloadViewModel: DownloadMenuViewModel = hiltViewModel(),
    exclusionViewModel: RecommendationExclusionMenuViewModel = hiltViewModel(),
    artistAlbumViewModel: ArtistAlbumMenuViewModel = hiltViewModel(),
    blacklistViewModel: BlacklistMenuViewModel = hiltViewModel(),
    dnaViewModel: DnaMenuViewModel = hiltViewModel(),
    loreViewModel: LoreMenuViewModel = hiltViewModel(),
    liveRemixViewModel: LiveRemixMenuViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState()
    val musicPlayer = LocalMusicPlayer.current
    val addToPlaylist = LocalAddToPlaylist.current
    var showDetailsSheet by remember { mutableStateOf(false) }
    var showEqualizerSheet by remember { mutableStateOf(false) }
    var showLyricCardSheet by remember { mutableStateOf(false) }
    var showShareCardSheet by remember { mutableStateOf(false) }
    var showMixBookmarksSheet by remember { mutableStateOf(false) }
    var showPlaybackSpeedDialog by remember { mutableStateOf(false) }
    var showStatsForNerdsDialog by remember { mutableStateOf(false) }
    var showTimerDialog by remember { mutableStateOf(false) }
    var resolvedGenre by remember(target) { mutableStateOf<String?>(null) }
    var resolvingGenre by remember(target) { mutableStateOf(false) }
    val activeDownloads by downloadViewModel.activeDownloads.collectAsStateWithLifecycle()
    var isDownloaded by remember(target) { mutableStateOf(false) }

    LaunchedEffect(target, activeDownloads) {
        if (target is TrackMenuTarget.Track) {
            isDownloaded = runCatching {
                downloadViewModel.checkStatus(target.name, target.artist)
            }.getOrDefault(TrackDownloadStatus.NOT_DOWNLOADED) == TrackDownloadStatus.DOWNLOADED
        }
    }

    LaunchedEffect(target) {
        if (target is TrackMenuTarget.Track) {
            resolvingGenre = true
            resolvedGenre = runCatching { genreResolverViewModel.resolve(target.name, target.artist) }.getOrNull()
            resolvingGenre = false
        }
    }

    fun exploreGenre(genre: String) {
        if (onExploreGenre != null) onExploreGenre(genre)
        else exploreGenreViewModel.explore(genre)
    }

    if (showDetailsSheet && target is TrackMenuTarget.Track) {
        val playable = playableTrack ?: PlayableTrack(title = target.name, artist = target.artist)
        TrackDetailsSheet(
            title = target.name,
            artist = target.artist,
            album = playable.album,
            artworkUrl = playable.artworkUrl,
            onDismiss = {
                showDetailsSheet = false
                onDismiss()
            },
            onPlayTrack = {
                onPlayInLastWave?.invoke() ?: musicPlayer.play(playable, sourceLabel = playbackSourceLabel)
            },
        )
        return
    }

    var showTagEditorSheet by remember { mutableStateOf(false) }
    if (showTagEditorSheet && target is TrackMenuTarget.Track) {
        val playable = playableTrack ?: PlayableTrack(title = target.name, artist = target.artist)
        com.specttre404.lastxwave.ui.common.TagEditorSheet(
            track = playable,
            onTagsCommitted = { newTitle, newArtist, newAlbum ->
                musicPlayer.updateCurrentTrackMetadata(newTitle, newArtist, newAlbum)
                onDismiss()
            },
            onDismiss = { showTagEditorSheet = false },
        )
        return
    }

    var showTrimSheet by remember { mutableStateOf(false) }
    if (showTrimSheet && target is TrackMenuTarget.Track) {
        val playable = playableTrack ?: PlayableTrack(title = target.name, artist = target.artist)
        val pState by musicPlayer.state.collectAsStateWithLifecycle()
        val existingTrim = remember(playable) { musicPlayer.getTrackTrim(playable) ?: com.specttre404.lastxwave.data.audio.TrackTrimRange() }
        com.specttre404.lastxwave.ui.settings.TrackTrimSheet(
            trackTitle = playable.title,
            durationMs = pState.durationMs,
            currentPositionMs = pState.positionMs,
            initialTrim = existingTrim,
            onLockTrim = { trimmed ->
                musicPlayer.saveTrackTrim(playable, trimmed.startMs, trimmed.endMs, pState.durationMs)
                android.widget.Toast.makeText(context, "Intro/outro trim locked", android.widget.Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showTrimSheet = false },
        )
        return
    }

    var showBlacklistDialog by remember { mutableStateOf(false) }
    if (showBlacklistDialog && target is TrackMenuTarget.Track) {
        val playable = playableTrack ?: PlayableTrack(title = target.name, artist = target.artist)
        AlertDialog(
            onDismissRequest = { showBlacklistDialog = false },
            title = { Text("Block Artist / Mute Track") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Select a restriction for this content:", style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(
                        onClick = {
                            val trackId = playable.videoId ?: playable.title
                            blacklistViewModel.muteTrack(trackId)
                            if (musicPlayer.state.value.current?.title == playable.title) {
                                musicPlayer.next()
                            }
                            android.widget.Toast.makeText(context, "Muted ${playable.title} — song will be auto-skipped", android.widget.Toast.LENGTH_SHORT).show()
                            showBlacklistDialog = false
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Never play this song again")
                    }
                    OutlinedButton(
                        onClick = {
                            blacklistViewModel.blockArtist(playable.artist)
                            if (musicPlayer.state.value.current?.artist.equals(playable.artist, ignoreCase = true)) {
                                musicPlayer.next()
                            }
                            android.widget.Toast.makeText(context, "Blocked ${playable.artist} as AI artist — skipping", android.widget.Toast.LENGTH_SHORT).show()
                            showBlacklistDialog = false
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Block as AI Artist (Skip & Hide)")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBlacklistDialog = false }) { Text("Bail") }
            },
        )
    }

    var showTranscodeDialog by remember { mutableStateOf(false) }
    if (showTranscodeDialog && target is TrackMenuTarget.Track) {
        val playable = playableTrack ?: PlayableTrack(title = target.name, artist = target.artist)
        AlertDialog(
            onDismissRequest = { showTranscodeDialog = false },
            title = { Text("Convert / Transcode Audio", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Select target audio format:", style = MaterialTheme.typography.bodyMedium)
                    listOf("FLAC (Lossless)", "AAC (M4A 256kbps)", "Opus (160kbps)", "MP3 (320kbps)").forEach { format ->
                        OutlinedButton(
                            onClick = {
                                showTranscodeDialog = false
                                onDismiss()
                                val codec = format.substringBefore(' ')
                                val streamUrl = playable.playbackUrl
                                if (streamUrl.isNullOrBlank() || streamUrl.startsWith("http")) {
                                    android.widget.Toast.makeText(
                                        context,
                                        "Direct transcoding is available for local and downloaded tracks ($codec)",
                                        android.widget.Toast.LENGTH_LONG
                                    ).show()
                                } else {
                                    scope.launch(Dispatchers.Main) {
                                        runCatching {
                                            val converter = AudioFormatConverter.getInstance(context)
                                            val inputUri = Uri.parse(streamUrl)
                                            val outputName = "${target.name} - ${target.artist}"
                                            android.widget.Toast.makeText(context, "Transcoding to $codec...", android.widget.Toast.LENGTH_SHORT).show()
                                            withContext(Dispatchers.IO) {
                                                converter.convertAudio(inputUri, outputName, TargetAudioFormat.FLAC)
                                            }
                                            android.widget.Toast.makeText(context, "Transcoding complete", android.widget.Toast.LENGTH_SHORT).show()
                                        }.onFailure {
                                            android.widget.Toast.makeText(context, "Transcode unavailable for this source format", android.widget.Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text(format)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showTranscodeDialog = false }) { Text("Bail") }
            },
            shape = RoundedCornerShape(24.dp),
        )
    }

    if (showEqualizerSheet) {
        EqualizerSheet(
            onDismiss = { showEqualizerSheet = false },
        )
    }

    var showTasteBreakdown by remember { mutableStateOf(false) }
    val tasteStore = remember { com.specttre404.lastxwave.data.generate.TasteMatrixStore.shared(context.applicationContext) }
    val tasteSnapshot by tasteStore.snapshot.collectAsStateWithLifecycle()

    if (showTasteBreakdown && target is TrackMenuTarget.Track) {
        val playable = playableTrack ?: PlayableTrack(title = target.name, artist = target.artist)
        val tKey = playable.videoId ?: "${target.artist}|${target.name}"
        val breakdown = com.specttre404.lastxwave.data.generate.TasteMatrixMath.evaluateTrack(
            trackKey = tKey,
            artist = target.artist,
            album = playable.album.orEmpty(),
            folder = playable.playbackUrl.orEmpty(),
            genre = "",
            snapshot = tasteSnapshot,
        )
        com.specttre404.lastxwave.ui.common.TasteBreakdownDialog(
            trackLabel = "${target.name} — ${target.artist}",
            breakdown = breakdown,
            onSnooze30d = { tasteStore.snooze30Days(tKey, target.name) },
            onExclude = { tasteStore.addExclusion(com.specttre404.lastxwave.data.generate.TasteExclusionKind.TRACK, tKey, target.name) },
            onDismiss = { showTasteBreakdown = false },
        )
    }

    if (showShareCardSheet && target is TrackMenuTarget.Track) {
        val playable = playableTrack ?: PlayableTrack(title = target.name, artist = target.artist)
        val playerState by musicPlayer.state.collectAsStateWithLifecycle()
        val signalPath by musicPlayer.signalPath.collectAsStateWithLifecycle()
        val badge = com.specttre404.lastxwave.playback.resolveHardwareTruthBadge(
            codec = playerState.audioCodec?.takeIf { it.isNotBlank() } ?: "OPUS",
            bitDepth = if (playerState.audioCodec?.contains("FLAC", ignoreCase = true) == true) 24 else null,
            sampleRateHz = signalPath.sourceRateHz ?: 48_000,
            isBluetoothLossy = signalPath.dacName == null && !signalPath.bitPerfect,
            appOutputRateHz = signalPath.appRateHz,
            platformMixerRateHz = signalPath.platformRateHz.takeIf { it > 0 } ?: 48_000,
            platformBitPerfectConfigured = signalPath.bitPerfect,
        )
        PrismCardForgeSheet(
            content = PrismCardContent(
                title = target.name,
                artist = target.artist,
                album = playable.album,
                artworkUrl = playable.artworkUrl,
                codecBadge = badge.formatLine,
                bitPerfect = badge.isBitPerfect,
                mixerRateHz = signalPath.platformRateHz.takeIf { it > 0 } ?: 48_000,
                positionMs = playerState.positionMs,
                durationMs = playerState.durationMs,
            ),
            initialTab = CardFrameTab.TRACK,
            onDismiss = { showShareCardSheet = false },
        )
    }

    if (showMixBookmarksSheet && target is TrackMenuTarget.Track) {
        val playable = playableTrack ?: PlayableTrack(title = target.name, artist = target.artist)
        val playerState by musicPlayer.state.collectAsStateWithLifecycle()
        com.specttre404.lastxwave.ui.player.MixBookmarksSheet(
            trackTitle = target.name,
            currentPositionMs = playerState.positionMs,
            bookmarks = musicPlayer.getBookmarksFor(playable),
            onAddBookmark = { posMs, label -> musicPlayer.addBookmark(playable, posMs, label) },
            onJumpToBookmark = { posMs -> musicPlayer.seekTo(posMs) },
            onRemoveBookmark = { id -> musicPlayer.removeBookmark(playable, id) },
            onDismiss = { showMixBookmarksSheet = false },
        )
    }

    if (showLyricCardSheet) {
        val playerState by musicPlayer.state.collectAsStateWithLifecycle()
        val currentTrack = playerState.current
        val trackTitle = currentTrack?.title ?: (target as? TrackMenuTarget.Track)?.name ?: ""
        val artistName = currentTrack?.artist ?: (target as? TrackMenuTarget.Track)?.artist ?: ""
        val artworkUrl = currentTrack?.artworkUrl ?: playableTrack?.artworkUrl

        LyricCardSheet(
            lyricsLines = emptyList(),
            plainLyrics = null,
            songTitle = trackTitle,
            artistName = artistName,
            artworkUrl = artworkUrl,
            onDismiss = { showLyricCardSheet = false },
        )
    }

    var showRingtoneStudioSheet by remember { mutableStateOf(false) }
    if (showRingtoneStudioSheet && target is TrackMenuTarget.Track) {
        val playable = playableTrack ?: PlayableTrack(title = target.name, artist = target.artist)
        val playerState by musicPlayer.state.collectAsStateWithLifecycle()
        com.specttre404.lastxwave.ui.ringtone.RingtoneStudioSheet(
            track = playable,
            durationMs = playerState.durationMs,
            onDismiss = { showRingtoneStudioSheet = false },
            onDownloadNow = {
                downloadViewModel.download(playable.title, playable.artist, playable.album, playable.artworkUrl)
                android.widget.Toast.makeText(context, "Stashing offline so you can slice a lossless ringtone", android.widget.Toast.LENGTH_SHORT).show()
            },
        )
    }

    var showLiveRemixSheet by remember { mutableStateOf(false) }
    if (showLiveRemixSheet && target is TrackMenuTarget.Track) {
        val playable = playableTrack ?: PlayableTrack(title = target.name, artist = target.artist)
        com.specttre404.lastxwave.ui.dsp.LiveRemixStudioSheet(
            track = playable,
            onSavePreset = { trackKey, speed, pitch, volumeTrim ->
                musicPlayer.setDecoupledSpeedAndPitch(speed, pitch)
                liveRemixViewModel.savePreset(trackKey, speed, pitch, volumeTrim)
                android.widget.Toast.makeText(context, "Saved remix preset for $trackKey", android.widget.Toast.LENGTH_SHORT).show()
            },
            onResetPreset = { trackKey ->
                musicPlayer.setDecoupledSpeedAndPitch(1.0f, 0.0f)
                liveRemixViewModel.resetPreset(trackKey)
                android.widget.Toast.makeText(context, "Reset remix preset", android.widget.Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showLiveRemixSheet = false },
        )
    }

    var showSongDnaSheet by remember { mutableStateOf(false) }
    var showVersionsSheet by remember { mutableStateOf(false) }

    if (showSongDnaSheet && target is TrackMenuTarget.Track) {
        com.specttre404.lastxwave.ui.dna.SongDnaGraphSheet(
            title = target.name,
            artist = target.artist,
            dnaClient = dnaViewModel.dnaClient,
            onOpenArtist = { artistName ->
                artistAlbumViewModel.openArtist(artistName)
            },
            onDismiss = { showSongDnaSheet = false },
        )
    }

    if (showVersionsSheet && target is TrackMenuTarget.Track) {
        val playable = playableTrack ?: PlayableTrack(title = target.name, artist = target.artist)
        com.specttre404.lastxwave.ui.lore.TrackVersionsAndLoreSheet(
            title = target.name,
            artist = target.artist,
            loreRepository = loreViewModel.loreRepository,
            onPlayTrack = { tr ->
                musicPlayer.play(tr, sourceLabel = "LastXWave Versions")
            },
            onDismiss = { showVersionsSheet = false },
        )
    }

    if (showPlaybackSpeedDialog) {
        PlaybackSpeedDialog(
            musicPlayer = musicPlayer,
            onDismiss = { showPlaybackSpeedDialog = false },
        )
    }

    if (showStatsForNerdsDialog) {
        StatsForNerdsDialog(
            musicPlayer = musicPlayer,
            onDismiss = { showStatsForNerdsDialog = false },
        )
    }

    if (showTimerDialog) {
        SleepTimerDialog(
            musicPlayer = musicPlayer,
            onDismiss = { showTimerDialog = false },
        )
    }

    val isPitchBlack = com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled.current
    val view = LocalView.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        scrimColor = Color.Black.copy(alpha = 0.48f),
        containerColor = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        contentWindowInsets = { WindowInsets(0) },
        dragHandle = {
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isPitchBlack) Color.White.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .size(width = 36.dp, height = 4.dp),
            ) {}
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding(),
        ) {
            EdgeToEdgeDialogWindow()
            if (target is TrackMenuTarget.Track) {
                val t = target
                val playable = playableTrack ?: PlayableTrack(title = t.name, artist = t.artist)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .adaptiveContentWidth(maxWidth = 600.dp)
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))) {
                        ArtworkImage(
                            name = t.name,
                            artist = t.artist,
                            embeddedUrl = playable.artworkUrl,
                            fallbackIcon = Icons.Filled.MusicNote,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            t.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            t.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                HorizontalDivider(
                    color = if (isPitchBlack) Color.White.copy(alpha = 0.22f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .adaptiveContentWidth(maxWidth = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 14.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 24.dp + safeDrawingBottomPadding()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
            if (target is TrackMenuTarget.Track) {
                val t = target
                val playable = playableTrack ?: PlayableTrack(title = t.name, artist = t.artist)

                StartMixCard {
                    if (onStartMix != null) onStartMix(t.name, t.artist)
                    else startMixViewModel.startMix(t.name, t.artist, playable.videoId)
                    onDismiss()
                }

                QuickActionsRow(
                    onPlay = {
                        onPlayInLastWave?.invoke() ?: musicPlayer.play(playable, sourceLabel = playbackSourceLabel)
                        onDismiss()
                    },
                    onPlayNext = { musicPlayer.playNext(playable); onDismiss() },
                    onTimer = { showTimerDialog = true },
                )

                // 1. PLAYBACK & QUEUE
                val playbackRows = buildList<@Composable (GroupPosition) -> Unit> {
                    add { pos -> MenuActionRow(androidx.compose.material.icons.Icons.AutoMirrored.Filled.QueueMusic, "Add to queue", position = pos) { musicPlayer.addToQueue(playable); onDismiss() } }
                    add { pos -> MenuActionRow(Icons.Filled.AutoAwesome, "Live Remix Studio (Slowed / Nightcore / 432 Hz)", position = pos) { showLiveRemixSheet = true } }
                    add { pos -> MenuActionRow(Icons.Filled.GraphicEq, "Equalizer & Sound FX", position = pos) { showEqualizerSheet = true } }
                    add { pos -> MenuActionRow(Icons.Filled.Speed, "Playback Speed", position = pos) { showPlaybackSpeedDialog = true } }
                }
                if (playbackRows.isNotEmpty()) {
                    MenuDomainHeader("PLAYBACK & QUEUE", com.specttre404.lastxwave.ui.theme.fusion.ExpressiveDomain.AUDIO)
                    ExpressiveGroup(rowCount = playbackRows.size) { index, position -> playbackRows[index](position) }
                }

                // 2. LIBRARY & COLLECTION
                val downloadKey = com.specttre404.lastxwave.data.download.TrackDownloadManager.makeDownloadKey(t.name, t.artist)
                val isDownloading = activeDownloads[downloadKey]?.let { !it.isFinished } == true

                val libraryRows = buildList<@Composable (GroupPosition) -> Unit> {
                    add { pos -> MenuActionRow(androidx.compose.material.icons.Icons.AutoMirrored.Filled.PlaylistAdd, "Add to playlist", position = pos) { addToPlaylist(playable); onDismiss() } }
                    add { pos ->
                        when {
                            isDownloaded -> MenuActionRow(Icons.Filled.CheckCircle, "Downloaded", position = pos) {
                                android.widget.Toast.makeText(context, "Track is already downloaded", android.widget.Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }
                            isDownloading -> MenuActionRow(Icons.Filled.Download, "Downloading\u2026", position = pos) {
                                android.widget.Toast.makeText(context, "Download is in progress", android.widget.Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }
                            else -> MenuActionRow(Icons.Filled.Download, "Download (Max Quality)", position = pos) {
                                downloadViewModel.download(t.name, t.artist, playable.album, playable.artworkUrl)
                                onDismiss()
                            }
                        }
                    }
                    add { pos -> MenuActionRow(Icons.Filled.ContentCut, "Ringtone Studio (Lossless FLAC)", position = pos) { showRingtoneStudioSheet = true } }
                    if (onRemoveFromPlaylist != null) {
                        add { pos -> MenuActionRow(Icons.Filled.Delete, "Remove from Playlist", danger = true, position = pos) { onRemoveFromPlaylist(); onDismiss() } }
                    }
                    add { pos -> MenuActionRow(Icons.Filled.ThumbDown, "Don't recommend again", danger = true, position = pos) { exclusionViewModel.exclude(t.name, t.artist); onDismiss() } }
                }
                if (libraryRows.isNotEmpty()) {
                    MenuDomainHeader("LIBRARY & COLLECTION", com.specttre404.lastxwave.ui.theme.fusion.ExpressiveDomain.APPEARANCE)
                    ExpressiveGroup(rowCount = libraryRows.size) { index, position -> libraryRows[index](position) }
                }

                // 3. EXPLORE & DETAILS
                val exploreRows = buildList<@Composable (GroupPosition) -> Unit> {
                    if (resolvingGenre || !resolvedGenre.isNullOrBlank()) {
                        add { pos ->
                            val genre = resolvedGenre
                            MenuInfoRow(
                                icon = Icons.Filled.Sell,
                                text = if (resolvingGenre) "Resolving genre\u2026" else "Genre: ${genre?.takeIf { it.isNotBlank() } ?: "Unknown"}",
                                loading = resolvingGenre,
                                position = pos,
                                onClick = if (!resolvingGenre && !genre.isNullOrBlank()) { { exploreGenre(genre); onDismiss() } } else null,
                            )
                        }
                    }
                    val splitArtists = com.specttre404.lastxwave.util.ArtistHelper.splitArtists(t.artist)
                    for (art in splitArtists) {
                        add { pos -> MenuActionRow(Icons.Filled.Person, "Go to Artist ($art)", position = pos) { artistAlbumViewModel.openArtist(art); onDismiss() } }
                    }
                    if (!playable.album.isNullOrBlank()) {
                        add { pos ->
                            val primaryArt = splitArtists.firstOrNull() ?: t.artist
                            val album = playable.album
                            MenuActionRow(Icons.Filled.Album, "Go to Album ($album)", position = pos) { artistAlbumViewModel.openAlbum(album, primaryArt); onDismiss() }
                        }
                    }
                    if (onRefreshArtwork != null) {
                        add { pos -> MenuActionRow(Icons.Filled.Refresh, "Refresh Cover Art", position = pos) { onRefreshArtwork(); onDismiss() } }
                    }
                    add { pos -> MenuActionRow(Icons.Filled.Grain, "Song DNA & Liner-Note Graph", position = pos) { showSongDnaSheet = true } }
                    add { pos -> MenuActionRow(Icons.Filled.LibraryMusic, "Artist Lore & Versions", position = pos) { showVersionsSheet = true } }
                    add { pos -> MenuActionRow(Icons.Rounded.EditNote, "Studio Tag & Metadata Editor", position = pos) { showTagEditorSheet = true } }
                    add { pos -> MenuActionRow(Icons.Filled.ContentCut, "Trim Intro / Outro", position = pos) { showTrimSheet = true } }
                    add { pos -> MenuActionRow(Icons.Rounded.QueryStats, "Mix Pins & Drop Marks", position = pos) { showMixBookmarksSheet = true } }
                    add { pos -> MenuActionRow(Icons.Rounded.Transform, "Lossless Audio Transcoder", position = pos) { showTranscodeDialog = true } }
                    add { pos -> MenuActionRow(Icons.Rounded.QueryStats, "Live Signal Telemetry", position = pos) { showStatsForNerdsDialog = true } }
                    add { pos -> MenuActionRow(Icons.Rounded.Info, "Acoustic Specifications", position = pos) { showDetailsSheet = true } }
                }
                if (exploreRows.isNotEmpty()) {
                    MenuDomainHeader("EXPLORE & DETAILS", com.specttre404.lastxwave.ui.theme.fusion.ExpressiveDomain.GENERAL)
                    ExpressiveGroup(rowCount = exploreRows.size) { index, position -> exploreRows[index](position) }
                }

                // 4. SHARE & EXTERNAL
                val shareRows = buildList<@Composable (GroupPosition) -> Unit> {
                    add { pos ->
                        MenuActionRow(Icons.Rounded.QueryStats, "Taste Breakdown", position = pos) {
                            showTasteBreakdown = true
                        }
                    }
                    add { pos ->
                        val tKey = playable.videoId ?: "${t.artist}|${t.name}"
                        MenuActionRow(Icons.Rounded.VisibilityOff, "30-Day Snooze", position = pos) {
                            tasteStore.snooze30Days(tKey, t.name)
                            android.widget.Toast.makeText(context, "Snoozed for 30 days", android.widget.Toast.LENGTH_SHORT).show()
                            onDismiss()
                        }
                    }
                    add { pos ->
                        MenuActionRow(Icons.Rounded.Share, "Track Frame", position = pos) {
                            showShareCardSheet = true
                        }
                    }
                    add { pos -> MenuActionRow(Icons.Filled.FormatQuote, "Lyric Frame", position = pos) { showLyricCardSheet = true } }
                    if (capabilities.showCopyActions) {
                        add { pos -> MenuActionRow(Icons.Filled.ContentCopy, "Copy Spin", position = pos) { clipboard.setText(AnnotatedString("${t.name} \u2014 ${t.artist}")); onDismiss() } }
                    }
                    val targetUrl = com.specttre404.lastxwave.util.PrivacyAndAdShield.stripTrackingParams(
                        if (!playable.videoId.isNullOrBlank()) "https://music.youtube.com/watch?v=${playable.videoId}" else "https://musicbrainz.org/search?type=recording&query=${java.net.URLEncoder.encode("${t.artist} ${t.name}", "UTF-8")}",
                    )
                    val targetLabel = if (!playable.videoId.isNullOrBlank()) "Pop in YT Music" else "Peep in MusicBrainz"
                    add { pos -> MenuActionRow(androidx.compose.material.icons.Icons.AutoMirrored.Filled.OpenInNew, targetLabel, position = pos) { openUrl(context, targetUrl); onDismiss() } }
                }
                if (shareRows.isNotEmpty()) {
                    MenuDomainHeader("SHARE & EXTERNAL", com.specttre404.lastxwave.ui.theme.fusion.ExpressiveDomain.SYSTEM)
                    ExpressiveGroup(rowCount = shareRows.size) { index, position -> shareRows[index](position) }
                }
            } else if (target is TrackMenuTarget.Artist) {
                val rows = buildList<@Composable (GroupPosition) -> Unit> {
                    add { pos ->
                        MenuActionRow(Icons.Filled.Person, "Peep Artist Deck", position = pos) {
                            artistAlbumViewModel.openArtist(target.name)
                            onDismiss()
                        }
                    }
                    add { pos ->
                        MenuActionRow(Icons.Filled.Language, "Open in MusicBrainz", position = pos) {
                            val mbUrl = "https://musicbrainz.org/search?type=artist&query=${java.net.URLEncoder.encode(target.name, "UTF-8")}"
                            openUrl(context, mbUrl)
                            onDismiss()
                        }
                    }
                }
                ExpressiveGroup(rowCount = rows.size) { index, position -> rows[index](position) }
            } else if (target is TrackMenuTarget.Album) {
                val rows = buildList<@Composable (GroupPosition) -> Unit> {
                    add { pos ->
                        MenuActionRow(Icons.Filled.Album, "View Album Page", position = pos) {
                            artistAlbumViewModel.openAlbum(target.name, target.artist)
                            onDismiss()
                        }
                    }
                    if (target.artist.isNotBlank()) {
                        add { pos ->
                            MenuActionRow(Icons.Filled.Person, "View Artist (${target.artist})", position = pos) {
                                artistAlbumViewModel.openArtist(target.artist)
                                onDismiss()
                            }
                        }
                    }
                    add { pos ->
                        MenuActionRow(Icons.Filled.Language, "Open in MusicBrainz", position = pos) {
                            val mbUrl = "https://musicbrainz.org/search?type=release&query=${java.net.URLEncoder.encode("${target.artist} ${target.name}", "UTF-8")}"
                            openUrl(context, mbUrl)
                            onDismiss()
                        }
                    }
                }
                ExpressiveGroup(rowCount = rows.size) { index, position -> rows[index](position) }
            }
        }
    }
}
}

/**
 * "Start Mix with this Song" (§6) — a featured card rather than a plain
 * text row, so it reads as the primary action in the sheet. Colored with
 * the app's live accent (MaterialTheme.colorScheme.primary), which already
 * reflects whichever source is currently driving the theme — a manual
 * preset, Monochrome, wallpaper Dynamic Color, or (when active) the
 * Dynamic Now Playing Theme's extracted artwork palette. There's no
 * separate "which accent source" branch to maintain here: reading
 * colorScheme.primary is inherently correct for all of them since that's
 * exactly the value ThemeRepository recomputes for whichever source is
 * currently active.
 */
@Composable
private fun StartMixCard(onClick: () -> Unit) {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "startMixScale",
    )

    Card(
        onClick = {
            ExpressiveHaptics.tick(view)
            onClick()
        },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
        // 0dp deliberately — see ModeCard/SettingsToggleCard for why a
        // nonzero tonalElevation would blend a second tinted layer on top
        // of containerColor here.
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = RoundedCornerShape(22.dp),
        interactionSource = interactionSource,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .scale(scale),
    ) {
        Row(
            Modifier.padding(horizontal = 18.dp, vertical = 12.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onPrimary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Shuffle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(16.dp))
            Text(
                "Start Mix with this Song",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Three quick actions directly below Start Mix — no outline, no dividers.
 *  Each action is its own card in a spaced Row, so separation matches the
 *  sheet's current grouped language instead of the old outlined container. */
@Composable
private fun QuickActionsRow(
    onPlay: () -> Unit,
    onPlayNext: () -> Unit,
    onTimer: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        QuickActionCard(Icons.Filled.PlayCircle, "Play", Modifier.weight(1f), onPlay)
        QuickActionCard(Icons.Filled.QueuePlayNext, "Play next", Modifier.weight(1f), onPlayNext)
        QuickActionCard(Icons.Filled.Timer, "Timer", Modifier.weight(1f), onTimer)
    }
}

@Composable
private fun QuickActionCard(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val view = LocalView.current
    val isPitchBlack = com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled.current
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberGroupPressScale(interactionSource)
    Card(
        onClick = {
            ExpressiveHaptics.tick(view)
            onClick()
        },
        colors = CardDefaults.cardColors(containerColor = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, if (isPitchBlack) Color.White.copy(alpha = 0.22f) else Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = RoundedCornerShape(22.dp),
        interactionSource = interactionSource,
        modifier = modifier.scale(scale),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface)
        }
    }
}

/** A rounded, elevated-feeling row (real Card, not a flat clickable Row) —
 *  each menu action is one row in the shared ExpressiveGroup surface (see
 *  the call site), so the whole set of actions reads as one continuous
 *  premium container instead of separate floating rows — same language as
 *  Settings/Generator's grouped lists. */
@Composable
private fun MenuActionRow(
    icon: ImageVector,
    label: String,
    danger: Boolean = false,
    position: GroupPosition = GroupPosition.SINGLE,
    onClick: () -> Unit,
) {
    val view = LocalView.current
    val isPitchBlack = com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled.current
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberGroupPressScale(interactionSource)
    val contentColor = if (danger) MaterialTheme.colorScheme.error else if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface
    val badgeColor = if (danger) MaterialTheme.colorScheme.errorContainer else if (isPitchBlack) Color(0xFF1E293B) else MaterialTheme.colorScheme.primaryContainer
    val badgeContentColor = if (danger) MaterialTheme.colorScheme.onErrorContainer else if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onPrimaryContainer

    Card(
        onClick = {
            ExpressiveHaptics.tick(view)
            onClick()
        },
        colors = CardDefaults.cardColors(containerColor = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, if (isPitchBlack) Color.White.copy(alpha = 0.22f) else Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = groupShape(position),
        interactionSource = interactionSource,
        modifier = Modifier.fillMaxWidth().scale(scale),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(badgeColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = badgeContentColor, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(16.dp))
            Text(
                label,
                style = MaterialTheme.typography.bodyLarge,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MenuDomainHeader(title: String, domain: com.specttre404.lastxwave.ui.theme.fusion.ExpressiveDomain) {
    val color = com.specttre404.lastxwave.ui.theme.fusion.vividDomainColor(domain)
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium.copy(
            fontFeatureSettings = "ss02, tnum",
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp,
        ),
        color = color,
        modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 2.dp),
    )
}

@Composable
private fun MenuInfoRow(
    icon: ImageVector,
    text: String,
    loading: Boolean,
    position: GroupPosition = GroupPosition.SINGLE,
    onClick: (() -> Unit)? = null,
) {
    Card(
        onClick = onClick ?: {},
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = groupShape(position),
        // Not actually interactive when there's no genre to open yet
        // (still resolving, or resolution came back empty) — no ripple,
        // no press feedback pretending there's something to tap.
        enabled = onClick != null,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(16.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            if (loading) {
                ExpressiveInlineLoadingIndicator(
                    modifier = Modifier.padding(start = 8.dp),
                    size = 14.dp,
                    strokeWidth = 2.dp,
                )
            } else if (onClick != null) {
                Icon(Icons.AutoMirrored.Filled.ArrowForwardIos, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun SleepTimerDialog(
    musicPlayer: MusicPlayer,
    onDismiss: () -> Unit,
) {
    val playerState by musicPlayer.state.collectAsStateWithLifecycle()
    var customMinutesText by rememberSaveable { mutableStateOf("") }
    val customMinutes = customMinutesText.toIntOrNull()?.takeIf { it > 0 }
    var selectedTrackCount by rememberSaveable { mutableIntStateOf(3) }

    val activeRemainingMs = playerState.sleepTimerRemainingMs
    val activeRemainingTracks = playerState.sleepTimerRemainingTracks
    val isTimerActive = (activeRemainingMs != null && activeRemainingMs > 0) || activeRemainingTracks != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Sleep timer",
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (isTimerActive) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Timer Active",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                val statusText = when {
                                    activeRemainingMs != null -> {
                                        val mins = (activeRemainingMs / 60_000L) + 1
                                        "~$mins minutes remaining"
                                    }
                                    activeRemainingTracks != null -> {
                                        if (activeRemainingTracks == 1) "Stop after current track ends"
                                        else "Stop after $activeRemainingTracks tracks"
                                    }
                                    else -> ""
                                }
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                            TextButton(
                                onClick = {
                                    musicPlayer.clearSleepTimer()
                                },
                            ) {
                                Text("Turn off")
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Stop by Tracks",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )

                    Surface(
                        onClick = {
                            musicPlayer.setSleepTimerAfterCurrentTrack()
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Stop after current track ends",
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Stop after N tracks",
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    IconButton(
                                        onClick = { if (selectedTrackCount > 1) selectedTrackCount-- },
                                        enabled = selectedTrackCount > 1,
                                    ) {
                                        Icon(Icons.Filled.Remove, contentDescription = "Decrease track count")
                                    }
                                    Text(
                                        text = "$selectedTrackCount track${if (selectedTrackCount > 1) "s" else ""}",
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    IconButton(
                                        onClick = { if (selectedTrackCount < 10) selectedTrackCount++ },
                                        enabled = selectedTrackCount < 10,
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = "Increase track count")
                                    }
                                }
                                TextButton(
                                    onClick = {
                                        musicPlayer.setSleepTimerTracks(selectedTrackCount)
                                        onDismiss()
                                    },
                                ) {
                                    Text("Set")
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Stop by Time",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(15, 30, 60).forEach { minutes ->
                            Surface(
                                onClick = {
                                    musicPlayer.setSleepTimerMinutes(minutes)
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 12.dp),
                                ) {
                                    Text(
                                        text = "$minutes min",
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = customMinutesText,
                        onValueChange = { customMinutesText = it },
                        label = { Text("Custom minutes") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        isError = customMinutesText.isNotEmpty() && customMinutes == null,
                        supportingText = {
                            if (customMinutesText.isNotEmpty() && customMinutes == null) {
                                Text("Enter a positive number")
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            if (customMinutes != null) {
                TextButton(
                    onClick = {
                        musicPlayer.setSleepTimerMinutes(customMinutes)
                        onDismiss()
                    },
                ) {
                    Text("Set custom time")
                }
            } else {
                TextButton(onClick = { musicPlayer.clearSleepTimer(); onDismiss() }) {
                    Text("Turn off timer")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Bail")
            }
        },
    )
}

@Composable
private fun StatsForNerdsDialog(
    musicPlayer: MusicPlayer,
    onDismiss: () -> Unit,
) {
    val playerState by musicPlayer.state.collectAsStateWithLifecycle()
    val signalPath by musicPlayer.signalPath.collectAsStateWithLifecycle()

    val codec = playerState.audioCodec ?: "Opus / AAC (Auto)"
    val bitrate = playerState.bitrateKbps?.let { "$it kbps" } ?: "Variable / Stream"
    val sampleRate = playerState.samplingRateKHz?.let {
        if (it % 1.0 == 0.0) "${it.toInt()} kHz" else "$it kHz"
    } ?: "44.1 kHz"
    val bitDepth = playerState.bitDepth?.let { "$it-bit" } ?: "16-bit"
    val losslessText = if (playerState.isLossless) "$bitDepth Lossless" else "$bitDepth Lossy"
    val outputDevice = signalPath.dacName ?: "Built-in Speaker / System Default"
    val dacStatus = when {
        signalPath.bitPerfect -> "Bit-Perfect Direct Passthrough (Bit-Exact)"
        signalPath.dacName != null -> "External USB/Hardware DAC"
        else -> "Standard AudioTrack Mixer (${if (signalPath.platformRateHz > 0) "${signalPath.platformRateHz / 1000.0} kHz" else "Shared"})"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Filled.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Stats for Nerds",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Live Audio Stream Specs",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                playerState.current?.let { track ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                        ) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = track.artist,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                StatItemRow(label = "Audio Codec", value = codec)
                StatItemRow(label = "Bitrate", value = bitrate)
                StatItemRow(label = "Sample Rate", value = sampleRate)
                StatItemRow(
                    label = "Bit Depth & Lossless",
                    value = losslessText,
                    highlight = playerState.isLossless,
                )
                StatItemRow(label = "Output Device", value = outputDevice)
                StatItemRow(
                    label = "DAC / Routing Status",
                    value = dacStatus,
                    highlight = signalPath.bitPerfect,
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                StatItemRow(label = "Playback Source", value = playerState.sourceLabel)
                if (signalPath.glitchCount > 0) {
                    StatItemRow(
                        label = "Buffer Underruns",
                        value = "${signalPath.glitchCount} glitches",
                        isError = true,
                    )
                }
                signalPath.driftPpm?.let { drift ->
                    StatItemRow(
                        label = "Clock Drift",
                        value = String.format(Locale.ROOT, "%+.1f PPM", drift),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Bail")
            }
        },
    )
}

@Composable
private fun StatItemRow(
    label: String,
    value: String,
    highlight: Boolean = false,
    isError: Boolean = false,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = when {
            isError -> MaterialTheme.colorScheme.errorContainer
            highlight -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = when {
                    isError -> MaterialTheme.colorScheme.onErrorContainer
                    highlight -> MaterialTheme.colorScheme.onPrimaryContainer
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.weight(0.42f),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.End,
                color = when {
                    isError -> MaterialTheme.colorScheme.onErrorContainer
                    highlight -> MaterialTheme.colorScheme.onPrimaryContainer
                    else -> MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.weight(0.58f),
            )
        }
    }
}

@Composable
private fun PlaybackSpeedDialog(
    musicPlayer: MusicPlayer,
    onDismiss: () -> Unit,
) {
    val playerState by musicPlayer.state.collectAsStateWithLifecycle()
    var currentSpeed by remember(playerState.speed) {
        mutableFloatStateOf(playerState.speed.coerceIn(0.5f, 2.0f))
    }

    val presetSpeeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Filled.Speed,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Playback Speed",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = String.format(Locale.ROOT, "%.2fx Speed", currentSpeed),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = "Presets",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    presetSpeeds.take(3).forEach { speed ->
                        val isSelected = Math.abs(currentSpeed - speed) < 0.02f
                        Surface(
                            onClick = {
                                currentSpeed = speed
                                musicPlayer.setPlaybackSpeed(speed)
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 10.dp),
                            ) {
                                Text(
                                    text = if (speed == 1.0f) "1.0x (Normal)" else "${speed}x",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    presetSpeeds.drop(3).forEach { speed ->
                        val isSelected = Math.abs(currentSpeed - speed) < 0.02f
                        Surface(
                            onClick = {
                                currentSpeed = speed
                                musicPlayer.setPlaybackSpeed(speed)
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 10.dp),
                            ) {
                                Text(
                                    text = "${speed}x",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Custom Speed",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = String.format(Locale.ROOT, "%.2fx", currentSpeed),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Slider(
                        value = currentSpeed,
                        onValueChange = { speed ->
                            val rounded = (Math.round(speed * 20.0f) / 20.0f).coerceIn(0.5f, 2.0f)
                            currentSpeed = rounded
                            musicPlayer.setPlaybackSpeed(rounded)
                        },
                        valueRange = 0.5f..2.0f,
                        steps = 29,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("0.5x", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("1.0x", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("2.0x", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    currentSpeed = 1.0f
                    musicPlayer.setPlaybackSpeed(1.0f)
                },
            ) {
                Text("Reset to Normal (1.0x)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Lock In")
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EqualizerSheet(
    equalizerViewModel: EqualizerMenuViewModel = hiltViewModel(),
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState()
    val eqSettings by equalizerViewModel.settings.collectAsStateWithLifecycle(
        initialValue = com.specttre404.lastxwave.data.local.EqualizerSettings()
    )

    var selectedPresetName by remember(eqSettings.presetName) {
        mutableStateOf(eqSettings.presetName.ifBlank { "Flat" })
    }

    val avgBassGain = eqSettings.gainsDb.take(5).average().toFloat().coerceIn(0f, 6f)
    var bassBoostPercent by remember(eqSettings.gainsDb) {
        mutableFloatStateOf(((avgBassGain / 6.0f) * 100f).coerceIn(0f, 100f))
    }

    val presets = remember {
        listOf(
            Triple("Flat", 0f, com.specttre404.lastxwave.data.local.EqPreset("Flat", List(31) { 0f })),
            Triple("Bass Boost", 80f, com.specttre404.lastxwave.data.local.EqPreset("Bass Boost", List(31) { idx -> if (idx < 6) 5.0f - idx * 0.7f else 0f })),
            Triple("Vocal Enhancer", 20f, com.specttre404.lastxwave.data.local.EqPreset("Vocal Enhancer", List(31) { idx -> if (idx in 10..20) 3.5f else 0f })),
            Triple("Rock", 55f, com.specttre404.lastxwave.data.local.EqPreset("Rock", List(31) { idx -> if (idx < 5) 3.5f else if (idx > 22) 3.0f else -0.5f })),
            Triple("Pop", 35f, com.specttre404.lastxwave.data.local.EqPreset("Pop", List(31) { idx -> if (idx in 8..22) 2.5f else 1.0f })),
            Triple("Electronic", 70f, com.specttre404.lastxwave.data.local.EqPreset("Electronic", List(31) { idx -> if (idx < 6) 4.5f else if (idx > 20) 3.5f else 0f })),
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = Color(0xFF0B0F1A),
        scrimColor = Color.Black.copy(alpha = 0.65f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        Icons.Filled.GraphicEq,
                        contentDescription = null,
                        tint = Color(0xFF00F0FF),
                        modifier = Modifier.size(28.dp),
                    )
                    Column {
                        Text(
                            text = "Equalizer & Sound FX",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.ExtraBold,
                                brush = Brush.linearGradient(
                                    colors = listOf(Color(0xFF00F0FF), Color(0xFFFF2E93), Color(0xFFFFC700)),
                                ),
                            ),
                        )
                        Text(
                            text = if (eqSettings.enabled) "Active • Live Gain Processing" else "Disabled",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (eqSettings.enabled) Color(0xFF00F0FF) else Color(0xFF94A3B8),
                        )
                    }
                }
                Switch(
                    checked = eqSettings.enabled,
                    onCheckedChange = { equalizerViewModel.setEnabled(it) },
                )
            }

            HorizontalDivider()

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Bass Boost",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                    Text(
                        text = "${bassBoostPercent.roundToInt()}%",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF00F0FF),
                    )
                }
                Slider(
                    value = bassBoostPercent,
                    onValueChange = { percent ->
                        bassBoostPercent = percent
                        equalizerViewModel.setBassBoost(percent)
                    },
                    valueRange = 0f..100f,
                    enabled = eqSettings.enabled,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            HorizontalDivider()

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Quick Presets",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.chunked(3).forEach { rowPresets ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowPresets.forEach { (presetName, targetBass, eqPreset) ->
                                val isSelected = selectedPresetName.equals(presetName, ignoreCase = true)

                                Surface(
                                    onClick = {
                                        equalizerViewModel.setEnabled(true)
                                        selectedPresetName = presetName
                                        bassBoostPercent = targetBass
                                        equalizerViewModel.applyPreset(eqPreset)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isSelected && eqSettings.enabled) Color(0xFF00F0FF) else Color(0xFF26304A),
                                    ),
                                    color = if (isSelected && eqSettings.enabled) {
                                        Color(0xFF00F0FF).copy(alpha = 0.2f)
                                    } else {
                                        Color(0xFF13192B)
                                    },
                                    contentColor = if (isSelected && eqSettings.enabled) {
                                        Color(0xFF00F0FF)
                                    } else {
                                        Color.White
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
                                    ) {
                                        Text(
                                            text = presetName,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

