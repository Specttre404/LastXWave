@file:OptIn(UnstableApi::class)

package com.lastwave.app.playback

import android.content.Context
import android.content.Intent
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.SystemClock
import androidx.annotation.MainThread
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.Cache
import android.os.Handler
import java.util.ArrayList
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.drm.DrmSessionManager
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import com.lastwave.app.data.discover.DiscoverRepository
import com.lastwave.app.data.generate.GeneratedTrack
import com.lastwave.app.data.generate.youtubeVideoIdOrNull
import com.lastwave.app.data.local.MiscSettings
import com.lastwave.app.data.local.EqualizerPreferences
import com.lastwave.app.data.local.SettingsPreferences
import com.lastwave.app.data.local.db.DownloadedTrackEntity
import com.lastwave.app.data.music.InnerTubeMusicApi
import com.lastwave.app.data.music.ConfirmedUnplayableMediaException
import com.lastwave.app.data.music.YouTubeAudioStream
import com.lastwave.app.data.music.YOUTUBE_WEB_USER_AGENT
import com.lastwave.app.data.lossless.LosslessAudioStream
import com.lastwave.app.data.lossless.LosslessMusicApi
import com.lastwave.app.data.plugin.ModulePlaybackResolver
import com.lastwave.app.data.plugin.ModuleDrmFactory
import com.lastwave.app.data.plugin.SegmentedDashBridge
import com.lastwave.app.data.plugin.stableCacheKey
import kotlinx.coroutines.flow.first
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.isActive
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.util.concurrent.CompletableFuture
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.yield
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton
import java.util.concurrent.atomic.AtomicLong
import kotlin.random.Random

internal object PlaybackSkipCircuitBreaker {
    private const val MAX_CONSECUTIVE_SKIPS = 3
    @Volatile private var consecutiveSkipCount = 0

    fun recordSuccess() {
        consecutiveSkipCount = 0
    }

    fun recordManualPlay() {
        consecutiveSkipCount = 0
    }

    fun shouldAllowSkip(): Boolean {
        consecutiveSkipCount++
        return consecutiveSkipCount <= MAX_CONSECUTIVE_SKIPS
    }
}

@Serializable
data class PlayableTrack(
    val title: String,
    val artist: String,
    val album: String? = null,
    val artworkUrl: String? = null,
    val videoId: String? = null,
    val playbackUrl: String? = null,
    val playbackMimeType: String? = null,
)

@Serializable
internal data class PersistedPlaybackSession(
    val version: Int = 2,
    val queue: List<PlayableTrack>,
    val currentIndex: Int,
    val positionMs: Long,
    val sourceLabel: String = "LastWave",
    val isEndlessQueue: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val speed: Float = 1f,
)

data class MusicPlayerState(
    val connected: Boolean = true,
    val current: PlayableTrack? = null,
    val queue: List<PlayableTrack> = emptyList(),
    val currentIndex: Int = -1,
    val sourceLabel: String = "LastWave",
    val isEndlessQueue: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0,
    val bufferedPositionMs: Long = 0,
    val durationMs: Long = 0,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val speed: Float = 1f,
    val bitrateKbps: Int? = null,
    val audioCodec: String? = null,
    val isLossless: Boolean = false,
    val bitDepth: Int? = null,
    val samplingRateKHz: Double? = null,
    val sleepTimerRemainingMs: Long? = null,
    val sleepTimerRemainingTracks: Int? = null,
    val sponsorSkipNotice: String? = null,
    val loopA: Long? = null,
    val loopB: Long? = null,
    val repeatNRemaining: Int = 0,
    val softwareVolume: Float = 1.0f,
    val error: String? = null,
)

/**
 * Playback fields used by list rows and collapsed player chrome. Unlike
 * [MusicPlayerState], this does not contain the 60 ms position ticker, so a
 * playing track no longer invalidates every visible track list 16 times/sec.
 */
data class PlaybackChromeState(
    val current: PlayableTrack? = null,
    val sourceLabel: String = "LastWave",
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val queueSize: Int = 0,
)

/** The small, frequently changing state consumed only by progress UI. */
data class PlaybackProgressState(
    val positionMs: Long = 0,
    val durationMs: Long = 0,
)

/**
 * Process-wide native ExoPlayer engine. A foreground service publishes its
 * platform MediaSession/notification while this object owns the actual
 * queue, ensuring the app UI and system controls always operate on the same
 * player instance.
 */
@OptIn(UnstableApi::class)
@Singleton
class MusicPlayer @Inject constructor(
    @ApplicationContext context: Context,
    internal val innerTube: InnerTubeMusicApi,
    internal val losslessMusicApi: LosslessMusicApi,
    internal val moduleResolver: ModulePlaybackResolver,
    private val moduleDrmFactory: ModuleDrmFactory,
    internal val moduleManager: com.lastwave.app.data.plugin.ModuleManager,
    internal val offlineLicense: com.lastwave.app.data.plugin.ModuleOfflineLicense,
    internal val segBridge: SegmentedDashBridge,
    internal val settingsPreferences: SettingsPreferences,
    private val equalizerPreferences: EqualizerPreferences,
    internal val discoverRepository: DiscoverRepository,
    internal val nativeAudioEngine: dagger.Lazy<NativeAudioEngine>,
    internal val audioEffectsEngine: AudioEffectsEngine,
    internal val applicationScope: CoroutineScope,
    internal val downloadedTrackDao: dagger.Lazy<com.lastwave.app.data.local.db.DownloadedTrackDao>,
    internal val usbDacMonitor: UsbDacMonitor,
    private val songPlayStatsRepository: dagger.Lazy<com.lastwave.app.data.repository.SongPlayStatsRepository>,
    internal val sponsorBlockRepository: com.lastwave.app.data.sponsorblock.SponsorBlockRepository,
    private val audioDeviceManager: AudioDeviceManager,
    internal val autoHardwareAudioTuner: com.lastwave.app.audio.AutoHardwareAudioTuner,
    private val bluetoothCodecMonitor: com.lastwave.app.audio.BluetoothCodecMonitor,
    private val trackAudioPresetDao: com.lastwave.app.data.local.db.TrackAudioPresetDao,
    private val smartAutomixEngine: com.lastwave.app.playback.automix.SmartAutomixEngine,
    private val statusBarLyricsBridge: com.lastwave.app.playback.lyrics.StatusBarLyricsBridge,
    private val bitPerfectOutputRouter: dagger.Lazy<BitPerfectOutputRouter>,
    private val spatialAudioCapabilityProbe: dagger.Lazy<SpatialAudioCapabilityProbe>,
    internal val aiMusicShield: dagger.Lazy<com.lastwave.app.data.filter.AiMusicShield>,
) {
    val deviceTelemetry: StateFlow<AudioDeviceTelemetry> = audioDeviceManager.telemetry
    val bluetoothTelemetry: StateFlow<com.lastwave.app.audio.BluetoothCodecTelemetry> = bluetoothCodecMonitor.telemetry
    val automixProgress: StateFlow<Float?> = smartAutomixEngine.automixProgress

    fun broadcastLyricLine(lineText: String) {
        val track = _state.value.current
        statusBarLyricsBridge.broadcastLyricLine(track, lineText, enabled = true)
    }

    fun isAiTrack(track: PlayableTrack?): Boolean {
        if (track == null) return false
        return aiMusicShield.get().isAiTrack(track.title, track.artist, track.album)
    }

    private val _keyLockEnabled = MutableStateFlow(false)
    val keyLockEnabled: StateFlow<Boolean> = _keyLockEnabled.asStateFlow()

    private val _resolvedStreamTelemetry = MutableStateFlow(ResolvedStreamTelemetry())
    val resolvedStreamTelemetry: StateFlow<ResolvedStreamTelemetry> = _resolvedStreamTelemetry.asStateFlow()

    @Volatile internal var cachedMiscSettings: MiscSettings = MiscSettings()
    internal var lastInsertedIndex: Int = -1

    private var rememberRepeatMode: Boolean = true
    private var restoredPermanentRepeat: Boolean = false

    internal val hotCues = androidx.compose.runtime.mutableStateMapOf<Int, Long>()
    val activeHotCues: Map<Int, Long> get() = hotCues

    internal val _activeLoopBars = MutableStateFlow(0)
    val activeLoopBars: StateFlow<Int> = _activeLoopBars.asStateFlow()
    internal var loopStartMs: Long = -1L
    internal var loopEndMs: Long = -1L
    internal var isLooping: Boolean = false
    private var lastLoopSeekTimeMs: Long = 0L

    fun toggleKeyLock() = onMain {
        _keyLockEnabled.value = !_keyLockEnabled.value
    }
    internal val appContext = context.applicationContext
    internal val streamResolutionWakeLock by lazy {
        (appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "LastWave:StreamResolutionWakeLock",
        )?.apply { setReferenceCounted(false) }
    }
    private val playbackPreferences = appContext.getSharedPreferences(
        PLAYBACK_PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )
    internal val persistenceJson = Json { ignoreUnknownKeys = true }
    private var lastPersistedSignature = ""
    private var playbackPersistenceJob: Job? = null
    private var pendingRestoredSession: PersistedPlaybackSession? = null
    @Volatile private var persistenceGeneration = 0L
    private val playbackPersistenceLock = Any()
    private var ticker: Job? = null
    private var playRequest: Job? = null
    private val playRequestGeneration = AtomicLong()
    internal var queueEnrichmentJob: Job? = null
    internal var preloadJob: Job? = null
    internal var currentTrackCacheJob: Job? = null
    internal val resolutionRequests = ConcurrentHashMap<List<Any?>, Pair<Long, Deferred<ResolvedStream>>>()
    internal var discoverQueueLoadJob: Job? = null
    internal var discoverQueueActive = false
    internal var radioQueueLoadJob: Job? = null
    internal var radioQueueActive = false
    internal val radioUsedSeeds = ConcurrentHashMap.newKeySet<String>()
    private var unavailableSkipJob: Job? = null
    private val unavailableMediaIds = mutableSetOf<String>()
    internal var sleepTimerDeadlineMs: Long? = null
    internal var sleepTimerStep = 0
    internal var sleepTimerRemainingTracks: Int? = null
    @Volatile
    internal var sleepTimerFadeOutEnabled = true
    @Volatile internal var pauseOnOutputUnplug = true
    @Volatile internal var autoResumeOnReconnect = false
    @Volatile internal var pausedByUnplugAtMs = 0L
    @Volatile internal var audioFocusMode = AudioFocusMode.PAUSE
    @Volatile internal var audioFocusGainFactor = 1.0f
    @Volatile internal var replayGainMode = ReplayGainMode.OFF
    @Volatile internal var replayGainTargetLufs = -14.0f
    @Volatile internal var replayGainFallbackPreampDb = 0.0f
    @Volatile internal var activeOutputType: AudioOutputType = AudioOutputType.SPEAKER
    private var audioDeviceCallback: android.media.AudioDeviceCallback? = null
    private var audioFocusRequest: android.media.AudioFocusRequest? = null
    private val duckFocusListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                if (audioFocusMode == AudioFocusMode.DUCK) audioFocusGainFactor = 0.25f
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                if (audioFocusMode == AudioFocusMode.DUCK) audioFocusGainFactor = 0.25f
                else if (audioFocusMode == AudioFocusMode.PAUSE && playerDelegate.isInitialized()) pause()
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                audioFocusGainFactor = 1.0f
            }
            AudioManager.AUDIOFOCUS_LOSS -> {
                if (audioFocusMode == AudioFocusMode.PAUSE && playerDelegate.isInitialized()) pause()
            }
        }
    }
    private var noisyReceiverRegistered = false
    private val becomingNoisyReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY && pauseOnOutputUnplug) {
                if (playerDelegate.isInitialized() && player.isPlaying) {
                    pausedByUnplugAtMs = SystemClock.elapsedRealtime()
                    pause()
                }
            }
        }
    }
    @Volatile
    private var bassHapticsEnabled = false
    @Volatile
    private var bassHapticsIntensity = 0.7f
    private var lastBassPulseCheckMs = 0L
    private val bassMeterScratch = FloatArray(4)
    private var sponsorSkipNoticeUntilMs = 0L
    @Volatile
    private var crossfadeEnabled = false
    @Volatile
    private var crossfadeDurationMs = 5_000L
    @Volatile
    private var skipSilenceEnabled = false
    @Volatile
    internal var sponsorBlockEnabled = true
    @Volatile
    private var skipMusicVideoIntros = true
    @Volatile
    private var sponsorBlockEnabledCategories: Set<String> = com.lastwave.app.data.sponsorblock.SponsorBlockCategory.DEFAULT_ENABLED_IDS
    private val countedSkippedSegmentKeys = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    internal val skipSegmentsCache = java.util.concurrent.ConcurrentHashMap<String, List<com.lastwave.app.data.sponsorblock.SkipSegment>>()
    private var currentSkipSegments: List<com.lastwave.app.data.sponsorblock.SkipSegment> = emptyList()
    private var sponsorBlockJob: Job? = null
    private var lastSkippedSegmentStartMs: Long = -1L
    private var transitionWatchdogJob: Job? = null

    private fun startTransitionWatchdog() {
        transitionWatchdogJob?.cancel()
        transitionWatchdogJob = applicationScope.launch(Dispatchers.Main.immediate) {
            delay(PlaybackRecoveryGuard.STALL_WATCHDOG_MS)
            if (player.playbackState == Player.STATE_BUFFERING && _state.value.current != null) {
                android.util.Log.w("MusicPlayer", "Transition watchdog: player stuck buffering for >4.5s; force resuming playback")
                cancelCrossfade()
                runCatching { nativeAudioEngine.get().flushOutput() }
                val pos = player.currentPosition.coerceAtLeast(0L)
                player.seekTo(pos)
                player.play()
            }
        }
    }

    private fun cancelTransitionWatchdog() {
        transitionWatchdogJob?.cancel()
        transitionWatchdogJob = null
    }
    private var activePlayer: ExoPlayer? = null
    private var secondaryPlayer: ExoPlayer? = null
    private var secondaryNativeEngine: NativeAudioEngine? = null
    private var secondaryEffects: AudioEffectsEngine? = null
    private var outgoingPlayer: ExoPlayer? = null
    private var overlapDurationMs = 0L
    private var standbyQueue: List<MediaItem> = emptyList()
    private var standbyIndex = C.INDEX_UNSET
    internal val _state = MutableStateFlow(MusicPlayerState())
    val state: StateFlow<MusicPlayerState> = _state.asStateFlow()
    internal val _sessionHistory = MutableStateFlow<List<PlayableTrack>>(emptyList())
    val sessionHistory: StateFlow<List<PlayableTrack>> = _sessionHistory.asStateFlow()
    internal val _lastClearedUpcoming = MutableStateFlow<List<PlayableTrack>>(emptyList())
    val lastClearedUpcoming: StateFlow<List<PlayableTrack>> = _lastClearedUpcoming.asStateFlow()
    internal val _abLoopState = MutableStateFlow(AbLoopState())
    val abLoopState: StateFlow<AbLoopState> = _abLoopState.asStateFlow()
    internal val _lastDedupedCount = MutableStateFlow(0)
    val lastDedupedCount: StateFlow<Int> = _lastDedupedCount.asStateFlow()
    private var lastRecordedHistoryKey: String = ""
    private var lastAbLoopTrackKey: String = ""
    @Volatile internal var sleepShakeToExtend = false
    @Volatile internal var pauseOnFaceDownPocket = false
    private val sleepTimerSensorController: SleepTimerSensorController by lazy {
        SleepTimerSensorController(
            context = appContext,
            onShakeExtend = {
                val rem = sleepTimerDeadlineMs?.minus(SystemClock.elapsedRealtime()) ?: return@SleepTimerSensorController
                if (rem > 0L) {
                    val extendedMs = rem + 5 * 60_000L
                    sleepTimerDeadlineMs = SystemClock.elapsedRealtime() + extendedMs
                    _state.update { it.copy(sleepTimerRemainingMs = extendedMs) }
                }
            },
            onFaceDownPause = {
                if (playerDelegate.isInitialized() && player.isPlaying) {
                    pause()
                }
            },
        )
    }
    val chromeState: StateFlow<PlaybackChromeState> = state
        .map {
            PlaybackChromeState(
                current = it.current,
                sourceLabel = it.sourceLabel,
                isPlaying = it.isPlaying,
                isBuffering = it.isBuffering,
                queueSize = it.queue.size,
            )
        }
        .distinctUntilChanged()
        .stateIn(applicationScope, SharingStarted.Eagerly, PlaybackChromeState())
    val progressState: StateFlow<PlaybackProgressState> = state
        .map { PlaybackProgressState(positionMs = it.positionMs, durationMs = it.durationMs) }
        .distinctUntilChanged()
        .stateIn(applicationScope, SharingStarted.Eagerly, PlaybackProgressState())

    private var errorRetryCount = 0
    private var retryMediaId: String? = null
    private val losslessBypassMediaIds = ConcurrentHashMap.newKeySet<String>()
    // Written by the settings collector, read on the main thread.
    @Volatile
    internal var bitPerfectEnabled = false
    /**
     * Whether the native layer actually honors the current Bit-Perfect
     * request (read back after every [updateBitPerfectState], not just the
     * DataStore wish). The verdict ANDs this with the sinks' direct-path
     * state so the badge can never claim Bit-Perfect on a pref alone.
     */
    @Volatile
    private var nativeBitPerfectApplied = false
    /** Previous system level saved when DAC mode auto-maxed it; -1 = untouched. */
    private var savedSystemVolume = -1
    private var dacVolumeManaged = false
    private val audioManager: AudioManager? by lazy {
        appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    /** Every ExoPlayer audio sink, so DAC routing/rate follow player rebuilds. */
    private val audioSinks = CopyOnWriteArrayList<NativeProcessingAudioSink>()
    /** AudioDeviceInfo id currently requested via setPreferredDevice, if any. */
    private var routedDacDeviceId: Int? = null
    private val healthTracker = StreamHealthTracker()
    private var lastHealthTrackKey: String? = null
    private var lastSignalPathMs = 0L
    private val _signalPath = MutableStateFlow(SignalPathReport.initial())
    /** Verified signal-path report; BIT-PERFECT shows only when all checks pass. */
    val signalPath: StateFlow<SignalPathReport> = _signalPath.asStateFlow()
    private val _signalPathBadge = MutableStateFlow("Standard PCM Pipeline")
    val signalPathBadge: StateFlow<String> = _signalPathBadge.asStateFlow()
    private val _spatialDecision = MutableStateFlow(SpatialPlaybackDecision.STANDARD_PCM_PIPELINE)
    val spatialDecision: StateFlow<SpatialPlaybackDecision> = _spatialDecision.asStateFlow()
    val usbDacState: StateFlow<UsbDacMonitor.State> = usbDacMonitor.state
    private val resolvingMediaIds = ConcurrentHashMap<String, Long>()
    internal val preparedStreams = ConcurrentHashMap<String, ResolvedStream>()

    internal val mediaCache: Cache? by lazy {
        val cacheDir = java.io.File(appContext.cacheDir, "media_stream_cache")
        val quotaMb = cachedMiscSettings.cacheQuotaMb.toLong()
        val maxBytes = if (quotaMb < 0) Long.MAX_VALUE else (quotaMb * 1024 * 1024).coerceAtLeast(100 * 1024 * 1024)
        val evictor = LeastRecentlyUsedCacheEvictor(maxBytes)
        val dbProvider = StandaloneDatabaseProvider(appContext)
        runCatching {
            SimpleCache(cacheDir, evictor, dbProvider)
        }.getOrNull()
    }

    internal val cacheDataSourceFactory: CacheDataSource.Factory by lazy {
        val httpUpstream = DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/143.0.0.0 Safari/537.36")
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15000)
            .setReadTimeoutMs(20000)
            .setContentTypePredicate(HttpDataSource.REJECT_PAYWALL_TYPES)
            .setDefaultRequestProperties(
                mapOf(
                    "Accept" to "audio/*,*/*;q=0.8",
                    "Accept-Encoding" to "identity",
                    "Origin" to "https://music.youtube.com",
                    "Referer" to "https://music.youtube.com/",
                ),
            )
        val defaultDataSourceFactory = androidx.media3.datasource.DefaultDataSource.Factory(appContext, httpUpstream)
        val activeCache = mediaCache
        if (activeCache != null) {
            CacheDataSource.Factory()
                .setCache(activeCache)
                .setUpstreamDataSourceFactory(defaultDataSourceFactory)
                .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        } else {
            CacheDataSource.Factory()
                .setCache(SimpleCache(java.io.File(appContext.cacheDir, "temp_fallback_cache"), LeastRecentlyUsedCacheEvictor(10 * 1024 * 1024L), StandaloneDatabaseProvider(appContext)))
                .setUpstreamDataSourceFactory(defaultDataSourceFactory)
                .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        }
    }

    /**
     * Feeds SongPlayStatsRepository — the real "how much did you actually
     * listen to this" + skip signal that LocalTasteSuggestionEngine scores
     * on. Called right before onMediaItemTransition overwrites [_state],
     * since that's the last moment the outgoing track's position is known.
     * AUTO transition = the track played out naturally; anything else
     * (SEEK, via next()/previous()/tapping the queue) with < 85% played is
     * counted as a skip.
     */
    private fun recordLocalListenSignal(reason: Int) {
        val currentMisc = cachedMiscSettings
        if (!com.lastwave.app.security.GhostSessionPolicy.shouldRecordActivity(currentMisc?.isIncognitoMode == true)) return
        val previousTrack = _state.value.current ?: return
        val previousPositionMs = _state.value.positionMs
        val previousDurationMs = _state.value.durationMs
        if (previousPositionMs <= 0L) return
        val playedRatio = if (previousDurationMs > 0L) {
            (previousPositionMs.toDouble() / previousDurationMs.toDouble()).coerceIn(0.0, 1.0)
        } else 1.0
        val completedNaturally = reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO || playedRatio >= 0.85
        val wasSkip = !completedNaturally
        applicationScope.launch(Dispatchers.IO) {
            val repo = songPlayStatsRepository.get()
            repo.recordListenedMs(
                title = previousTrack.title,
                artist = previousTrack.artist,
                videoId = previousTrack.videoId,
                artworkUrl = previousTrack.artworkUrl,
                listenedMs = previousPositionMs,
                completed = completedNaturally,
            )
            if (wasSkip) {
                repo.recordSkip(previousTrack.title, previousTrack.artist, previousTrack.videoId)
            }
        }
    }

    @Volatile
    private var midTrackRecoveryAttempts = 0

    @Volatile
    private var lastKnownGoodPositionMs = 0L

    @Volatile
    private var lastObservedPositionMs = -1L

    @Volatile
    private var lastProgressWallClockMs = 0L

    private fun recoverMidTrack(
        track: PlayableTrack,
        index: Int,
        mediaId: String?,
        savedPosMs: Long,
        staleCacheKey: String? = null,
    ) {
        val activeCacheKey = staleCacheKey ?: runCatching {
            if (index in 0 until player.mediaItemCount) {
                player.getMediaItemAt(index).localConfiguration?.customCacheKey
            } else {
                player.currentMediaItem?.localConfiguration?.customCacheKey
            }
        }.getOrNull()
        val generation = playRequestGeneration.incrementAndGet()
        playRequest?.cancel()
        playRequest = applicationScope.launch(Dispatchers.IO) {
            try {
                if (!activeCacheKey.isNullOrBlank()) {
                    preparedStreams.remove(activeCacheKey)
                    runCatching { mediaCache?.removeResource(activeCacheKey) }
                }
                track.videoId?.takeIf { it.isNotBlank() }?.let { innerTube.invalidateCache(it) }
                val updated = track.copy(playbackUrl = null, playbackMimeType = null)
                val stream = resolveTrackAudioStream(
                    track = updated,
                    allowLocalDownloads = false,
                    videoId = track.videoId,
                    allowLossless = true,
                )
                withContext(Dispatchers.Main.immediate) {
                    if (generation == playRequestGeneration.get() && index in 0 until player.mediaItemCount) {
                        registerPreparedStream(stream)
                        publishResolvedQuality(stream)
                        applyDacRoutingFor(dacRateFor(stream))
                        player.replaceMediaItem(index, updated.toMediaItem(stream))
                        player.seekTo(index, savedPosMs)
                        player.prepare()
                        player.play()
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (e: Throwable) {
                android.util.Log.e("MusicPlayer", "Mid-track recovery failed", e)
            }
        }
    }

    private val listener: Player.Listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            if (player === this@MusicPlayer.player) refresh(player)
        }
        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_READY || playbackState == Player.STATE_ENDED) {
                cancelTransitionWatchdog()
            }
            if (playbackState == Player.STATE_ENDED) {
                val pos = maxOf(lastKnownGoodPositionMs, player.currentPosition.coerceAtLeast(0L))
                val dur = player.duration.coerceAtLeast(0L)
                if (PlaybackRecoveryGuard.isPrematureTrackEnd(pos, dur) &&
                    PlaybackRecoveryGuard.canAttemptMidTrackRecovery(midTrackRecoveryAttempts)
                ) {
                    midTrackRecoveryAttempts++
                    val currentTrack = _state.value.current
                    if (currentTrack != null) {
                        onMain {
                            val mediaId = player.currentMediaItem?.mediaId
                            val index = player.currentMediaItemIndex
                            val cacheKey = player.currentMediaItem?.localConfiguration?.customCacheKey
                            recoverMidTrack(currentTrack, index, mediaId, pos, cacheKey)
                        }
                        return
                    }
                }
            }
        }
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            outgoingPlayer?.playWhenReady = isPlaying
            if (isPlaying) {
                PlaybackSkipCircuitBreaker.recordSuccess()
                cancelTransitionWatchdog()
                unavailableSkipJob?.cancel()
                unavailableSkipJob = null
                player.currentMediaItem?.mediaId?.let(unavailableMediaIds::remove)
            }
        }
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val prevTrack = _state.value.current
            val prevPos = lastKnownGoodPositionMs
            val prevDur = _state.value.durationMs
            val prevIndex = player.previousMediaItemIndex

            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO &&
                outgoingPlayer == null &&
                prevTrack != null &&
                prevIndex in 0 until player.mediaItemCount &&
                PlaybackRecoveryGuard.isPrematureTrackEnd(prevPos, prevDur) &&
                PlaybackRecoveryGuard.canAttemptMidTrackRecovery(midTrackRecoveryAttempts)
            ) {
                midTrackRecoveryAttempts++
                android.util.Log.w("MusicPlayer", "Premature auto-transition detected at $prevPos ms / $prevDur ms; recovering track")
                onMain {
                    recoverMidTrack(prevTrack, prevIndex, prevTrack.mediaIdKey(), prevPos)
                }
                return
            }

            midTrackRecoveryAttempts = 0
            lastKnownGoodPositionMs = 0L
            lastObservedPositionMs = -1L
            lastProgressWallClockMs = 0L
            startTransitionWatchdog()
            recordLocalListenSignal(reason)
            if (mediaItem != null) {
                val currentRepeatN = _state.value.repeatNRemaining
                if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO && currentRepeatN > 0) {
                    val nextRepeatN = currentRepeatN - 1
                    _state.update { it.copy(repeatNRemaining = nextRepeatN) }
                    onMain {
                        player.seekTo(player.previousMediaItemIndex.coerceAtLeast(0), 0L)
                        player.play()
                    }
                    return
                }
                val currentTracks = sleepTimerRemainingTracks
                if (currentTracks != null) {
                    val nextTracks = currentTracks - 1
                    if (nextTracks <= 0) {
                        sleepTimerRemainingTracks = null
                        _state.update { it.copy(sleepTimerRemainingTracks = null) }
                        player.pause()
                    } else {
                        sleepTimerRemainingTracks = nextTracks
                        _state.update { it.copy(sleepTimerRemainingTracks = nextTracks) }
                    }
                }
                losslessBypassMediaIds.retainAll(setOf(mediaItem.mediaId))
                if (retryMediaId != mediaItem.mediaId) {
                    retryMediaId = mediaItem.mediaId
                    errorRetryCount = 0
                }
                val currentIndex = player.currentMediaItemIndex
                val currentTrack = mediaItem.toPlayableTrack()
                val currentQueue = (0 until player.mediaItemCount).map { player.getMediaItemAt(it).toPlayableTrack() }

                val videoId = currentTrack.videoId
                if (!videoId.isNullOrBlank() && sponsorBlockEnabled) {
                    sponsorBlockJob?.cancel()
                    sponsorBlockJob = applicationScope.launch(Dispatchers.Main.immediate) {
                        var cached = skipSegmentsCache[videoId]
                        if (cached == null) {
                            val prevVol = player.volume
                            player.volume = 0f
                            cached = kotlinx.coroutines.withTimeoutOrNull(200L) {
                                runCatching {
                                    withContext(Dispatchers.IO) { sponsorBlockRepository.getSkipSegments(videoId) }
                                }.getOrNull()
                            }
                            if (!cached.isNullOrEmpty()) {
                                skipSegmentsCache[videoId] = cached
                            }
                            if (player.volume == 0f) {
                                player.volume = prevVol
                            }
                        }
                        val rawSegments = cached.orEmpty()
                        val effectiveCategories = if (skipMusicVideoIntros) {
                            sponsorBlockEnabledCategories
                        } else {
                            sponsorBlockEnabledCategories - setOf("intro", "music_offtopic")
                        }
                        currentSkipSegments = com.lastwave.app.data.sponsorblock.SponsorBlockCategory.filterEnabledSegments(
                            segments = rawSegments,
                            enabledCategoryIds = effectiveCategories,
                        )
                        lastSkippedSegmentStartMs = -1L

                        val initialSegment = currentSkipSegments.firstOrNull { it.startMs <= 1000L }
                        if (initialSegment != null) {
                            android.util.Log.d("MusicPlayer", "SponsorBlock: pre-seeking from ${initialSegment.startMs}ms to ${initialSegment.endMs}ms before playback renders")
                            player.seekTo(initialSegment.endMs)
                            lastSkippedSegmentStartMs = initialSegment.startMs
                            val segKey = "$videoId|${initialSegment.category}|${initialSegment.startMs}|${initialSegment.endMs}"
                            if (countedSkippedSegmentKeys.add(segKey)) {
                                val deltaMs = (initialSegment.endMs - initialSegment.startMs).coerceAtLeast(0L)
                                if (deltaMs > 0L) {
                                    applicationScope.launch(Dispatchers.IO) {
                                        runCatching { settingsPreferences.addSponsorBlockTimeSavedMs(deltaMs) }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    currentSkipSegments = emptyList()
                    lastSkippedSegmentStartMs = -1L
                }
                _state.update {
                    it.copy(
                        current = currentTrack,
                        currentIndex = currentIndex,
                        positionMs = player.currentPosition.coerceAtLeast(0L),
                        bufferedPositionMs = player.bufferedPosition.coerceAtLeast(0L),
                        durationMs = player.duration.takeIf { duration -> duration > 0L } ?: 0L,
                        queue = if (currentQueue.isNotEmpty()) currentQueue else it.queue,
                        isBuffering = true,
                        error = null,
                    )
                }
                mediaItem.localConfiguration
                    ?.customCacheKey
                    ?.let(preparedStreams::get)
                    ?.let(::publishResolvedQuality)
                if (outgoingPlayer == null) cancelCrossfade()
                // Queue placeholders are intentionally non-playable until
                // their signed stream has been resolved. Resolve an item
                // before Media3 can attempt to open its lastwave:// URI.
                val prepared = mediaItem.localConfiguration
                    ?.customCacheKey
                    ?.let(preparedStreams::get)
                if (mediaItem.localConfiguration?.uri?.scheme == "lastwave" || prepared?.isExpired() == true) {
                    // During lazy-player construction a restored queue is
                    // installed before the lazy value is published. Defer
                    // resolution until the first explicit playback action.
                    if (playerDelegate.isInitialized()) {
                        resolveAndPlayQueueItem(currentIndex)
                    }
                    return
                }
                if (currentTrack.playbackUrl != null) {
                    applicationScope.launch(Dispatchers.IO) {
                        publishLocalTrackQuality(currentTrack)
                    }
                }
                updateBitPerfectState()
                enrichUpcomingQueue(currentIndex)
                extendDiscoverQueueIfNeeded(currentIndex)
                extendRadioQueueIfNeeded(currentIndex)
                val nextIndex = if (player.shuffleModeEnabled) {
                    player.nextMediaItemIndex
                } else {
                    currentIndex + 1
                }
                if (nextIndex != C.INDEX_UNSET && nextIndex in 0 until player.mediaItemCount) {
                    preloadNextTrack(nextIndex, player.getMediaItemAt(nextIndex).toPlayableTrack())
                }
            }
        }
        override fun onPlayerError(error: PlaybackException) {
            
            android.util.Log.e("MusicPlayer", "Playback error code: ${error.errorCodeName}, message: ${error.message}", error)
            cancelCrossfade()
            resolutionRequests.clear()
            val currentTrack = _state.value.current
            val currentPos = maxOf(lastKnownGoodPositionMs, player.currentPosition.coerceAtLeast(0L))
            val trackVideoId = currentTrack?.videoId
            val failedIndex = player.currentMediaItemIndex
            val failedMediaId = player.currentMediaItem?.mediaId
            val selectedMediaId = currentTrack?.mediaIdKey()
            val selectedResolution = selectedMediaId?.let(resolvingMediaIds::get)
            if (selectedResolution == playRequestGeneration.get() &&
                (selectedMediaId != failedMediaId || player.currentMediaItem?.localConfiguration?.uri?.scheme == "lastwave")
            ) return
            val rejectedStream = player.currentMediaItem
                ?.localConfiguration
                ?.customCacheKey
                ?.let(preparedStreams::get)
            val customCacheKey = player.currentMediaItem?.localConfiguration?.customCacheKey
            val failedLocalStream = player.currentMediaItem?.localConfiguration?.uri?.scheme in setOf("file", "content")
            val failedLosslessStream = !failedLocalStream && (rejectedStream?.isLossless
                ?: customCacheKey?.startsWith("lossless:")
                ?: _state.value.isLossless)
            val rejectedYouTubeCandidate = rejectedStream?.youtubeCandidate
            val videoId = rejectedYouTubeCandidate?.videoId ?: trackVideoId
            val httpStatus = error.httpStatusCodeOrNull()

            if (currentTrack?.playbackUrl != null && failedMediaId?.startsWith("local:") == true) {
                _state.update { it.copy(error = error.message ?: "Local file playback error (${error.errorCodeName})", isPlaying = false, isBuffering = false) }
                scheduleUnavailableMediaSkip(failedIndex, failedMediaId, failure = error)
                return
            }

            rejectedStream?.let {
                logStreamEvent(
                    stage = "player-error",
                    stream = it,
                    retry = errorRetryCount,
                    httpStatus = httpStatus,
                    error = error,
                )
            } ?: currentTrack?.let { logResolutionFailure(it, "player-error", errorRetryCount, error) }

            if (failedLosslessStream) {
                if (failedMediaId != null && (errorRetryCount > 0 || !isRetryablePlaybackFailure(error))) {
                    losslessBypassMediaIds += failedMediaId
                }
            } else if (!failedLocalStream && !videoId.isNullOrBlank()) {
                if (rejectedYouTubeCandidate == null) innerTube.invalidateCache(videoId)
                innerTube.reportPlaybackFailure(videoId, rejectedYouTubeCandidate)
            }

            val confirmedUnplayable = isExplicitlyUnplayableFailure(error)

            if (currentTrack != null &&
                errorRetryCount < MAX_PLAYBACK_RETRIES &&
                (failedLocalStream || failedLosslessStream || confirmedUnplayable || isRetryablePlaybackFailure(error))
            ) {
                errorRetryCount++
                val retry = errorRetryCount
                val generation = playRequestGeneration.incrementAndGet()
                playRequest?.cancel()
                playRequest = applicationScope.launch(Dispatchers.IO) {
                    var retryResolutionFailure: Throwable? = null
                    try {
                        rejectedStream?.cacheKey?.let { cacheKey ->
                            runCatching { mediaCache?.removeResource(cacheKey) }
                            preparedStreams.remove(cacheKey)
                        }
                        val retryDelayMs = if (failedLocalStream) 0L else playbackRetryDelayMs(error, retry)
                        if (retryDelayMs > 0L) delay(retryDelayMs)
                        currentCoroutineContext().ensureActive()
                        val updated = currentTrack.copy(
                            playbackUrl = null,
                            playbackMimeType = null,
                        )
                        val stream = resolveTrackAudioStream(
                            track = updated,
                            allowLocalDownloads = false,
                            videoId = videoId,
                            allowLossless = failedMediaId !in losslessBypassMediaIds,
                            excludedLosslessUrls = if (failedLosslessStream) {
                                setOfNotNull(rejectedStream?.url)
                            } else emptySet(),
                        )
                        withContext(Dispatchers.Main.immediate) {
                            if (generation != playRequestGeneration.get() ||
                                player.currentMediaItemIndex != failedIndex ||
                                player.currentMediaItem?.mediaId != failedMediaId
                            ) {
                                return@withContext
                            }
                            if (failedIndex in 0 until player.mediaItemCount) {
                                registerPreparedStream(stream)
                                publishResolvedQuality(stream)
                                applyDacRoutingFor(dacRateFor(stream))
                                logStreamEvent("player-retry", stream, retry = retry)
                                cacheCurrentTrackStream(stream)
                                player.replaceMediaItem(failedIndex, updated.toMediaItem(stream))
                                player.seekTo(failedIndex, currentPos)
                                player.prepare()
                                player.play()
                                preloadNextQueueItem(failedIndex)
                            }
                        }
                        return@launch
                    } catch (cancellation: CancellationException) {
                        throw cancellation
                    } catch (e: Throwable) {
                        retryResolutionFailure = e
                        logResolutionFailure(currentTrack, "player-retry-resolve", retry, e)
                    }
                    withContext(Dispatchers.Main.immediate) {
                        if (generation != playRequestGeneration.get() ||
                            player.currentMediaItemIndex != failedIndex ||
                            player.currentMediaItem?.mediaId != failedMediaId
                        ) {
                            return@withContext
                        }
                        _state.update { it.copy(error = error.message ?: "Playback error (${error.errorCodeName})", isBuffering = false) }
                        scheduleUnavailableMediaSkip(
                            failedIndex = failedIndex,
                            failedMediaId = failedMediaId,
                            expectedGeneration = generation,
                            failure = retryResolutionFailure ?: error,
                            allowAutoSkip = true,
                        )
                    }
                }
                _state.update { it.copy(isBuffering = true, error = null) }
                return
            }

            _state.update { it.copy(error = error.message ?: "Playback error (${error.errorCodeName})", isBuffering = false) }
            scheduleUnavailableMediaSkip(failedIndex, failedMediaId, failure = error)
        }
    }

    // Do not initialize ExoPlayer/audio/cache merely to draw the launcher.
    // Several Android 11 OEM audio stacks are fragile during cold start; the
    // engine is needed only when the user actually operates playback.
    internal fun createPlayer(
        engineProvider: () -> NativeAudioEngine?,
        effects: AudioEffectsEngine,
        handleAudioFocus: Boolean,
    ): ExoPlayer {
        val resolving = ResolvingDataSource.Factory(cacheDataSourceFactory) { dataSpec ->
            val placeholder = dataSpec.uri.takeIf { it.scheme == "lastwave" }
            val resolvedPlaceholder = placeholder?.let { uri ->
                val videoId = uri.lastPathSegment.takeIf { uri.host == "youtube" }
                val title = uri.getQueryParameter("title").orEmpty()
                val artist = uri.getQueryParameter("artist").orEmpty()
                val track = _state.value.queue.firstOrNull {
                    if (videoId != null) it.videoId == videoId else it.title == title && it.artist == artist
                } ?: PlayableTrack(title = title, artist = artist, videoId = videoId)
                // Media3 can open the next item before its transition callback.
                // Resolve queue placeholders on its loader thread as well.
                val future = CompletableFuture<ResolvedStream>()
                val job = applicationScope.launch(Dispatchers.IO) {
                    try {
                        val resolved = resolveTrackAudioStreamWithRetry(track, track.videoId, allowLossless = true)
                        future.complete(resolved)
                    } catch (cancellation: CancellationException) {
                        future.completeExceptionally(cancellation)
                    } catch (e: Throwable) {
                        future.completeExceptionally(e)
                    }
                }
                val resolvedStream = try {
                    future.get(15, java.util.concurrent.TimeUnit.SECONDS)
                } catch (e: java.util.concurrent.ExecutionException) {
                    val cause = e.cause ?: e
                    if (cause is CancellationException) throw cause
                    throw cause
                } catch (e: java.util.concurrent.TimeoutException) {
                    throw java.io.IOException("Stream resolution timed out", e)
                } catch (e: java.lang.InterruptedException) {
                    Thread.currentThread().interrupt()
                    throw java.io.IOException("Stream resolution interrupted", e)
                } finally {
                    if (!future.isDone) job.cancel()
                }
                applicationScope.launch(Dispatchers.Main.immediate) { registerPreparedStream(resolvedStream) }
                resolvedStream
            }
            val stream = resolvedPlaceholder ?: dataSpec.key?.let(preparedStreams::get)
                ?: preparedStreams.values.firstOrNull { it.url == dataSpec.uri.toString() }
            if (stream?.isExpired() == true) {
                throw java.io.IOException("Signed stream expired before open")
            }
            when {
                resolvedPlaceholder != null -> dataSpec.buildUpon()
                    .setUri(resolvedPlaceholder.url)
                    .setKey(resolvedPlaceholder.cacheKey)
                    .build()
                    .withRequestHeaders(resolvedPlaceholder.requestHeaders)
                stream != null -> dataSpec.withRequestHeaders(stream.requestHeaders)
                else -> dataSpec
            }
        }
        val profile = autoHardwareAudioTuner.probeAndApply()
        applyAutoTunedRouting(profile)

        val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (!noisyReceiverRegistered) {
            val _ = runCatching {
                appContext.registerReceiver(
                    becomingNoisyReceiver,
                    android.content.IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
                    Context.RECEIVER_NOT_EXPORTED,
                )
                noisyReceiverRegistered = true
            }
        }
        val callback = object : android.media.AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out android.media.AudioDeviceInfo>?) {
                val updatedProfile = autoHardwareAudioTuner.probeAndApply()
                applyAutoTunedRouting(updatedProfile)
                val newType = AudioOutputProfileManager.detectActiveOutputType(appContext)
                if (newType != activeOutputType) {
                    activeOutputType = newType
                    applySavedOutputProfileIfEnabled(newType)
                }
                if (autoResumeOnReconnect && pausedByUnplugAtMs > 0L) {
                    val elapsed = SystemClock.elapsedRealtime() - pausedByUnplugAtMs
                    if (elapsed in 0L..(15 * 60_000L) && newType != AudioOutputType.SPEAKER) {
                        pausedByUnplugAtMs = 0L
                        resume()
                    }
                }
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out android.media.AudioDeviceInfo>?) {
                val updatedProfile = autoHardwareAudioTuner.probeAndApply()
                applyAutoTunedRouting(updatedProfile)
                val newType = AudioOutputProfileManager.detectActiveOutputType(appContext)
                if (newType != activeOutputType) {
                    activeOutputType = newType
                    applySavedOutputProfileIfEnabled(newType)
                }
            }
        }
        audioDeviceCallback = callback
        audioManager?.registerAudioDeviceCallback(callback, null)

        val gaplessTarget = cachedMiscSettings.gaplessPrebufferMs.coerceIn(0, 3000)
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                profile.minBufferMs,
                profile.maxBufferMs,
                maxOf(profile.playbackBufferMs, gaplessTarget),
                5000
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .setBackBuffer(15_000, true)
            .build()
        val renderersFactory = try {
            object : LastWaveRenderersFactory(appContext) {
                override fun buildAudioRenderers(
                    context: Context,
                    extensionRendererMode: Int,
                    mediaCodecSelector: MediaCodecSelector,
                    enableDecoderFallback: Boolean,
                    audioSink: androidx.media3.exoplayer.audio.AudioSink,
                    eventHandler: Handler,
                    eventListener: androidx.media3.exoplayer.audio.AudioRendererEventListener,
                    out: ArrayList<androidx.media3.exoplayer.Renderer>,
                ) {
                    super.buildAudioRenderers(
                        context,
                        extensionRendererMode,
                        mediaCodecSelector,
                        enableDecoderFallback,
                        audioSink,
                        eventHandler,
                        eventListener,
                        out,
                    )
                }

                override fun buildAudioSink(
                    context: Context,
                    enableFloatOutput: Boolean,
                    enableAudioTrackPlaybackParams: Boolean,
                ): androidx.media3.exoplayer.audio.AudioSink {
                    val silenceProc = androidx.media3.exoplayer.audio.SilenceSkippingAudioProcessor(
                        cachedMiscSettings.minSilenceDurationMs.coerceIn(150L, 1000L) * 1000L,
                        0.01f,
                        20_000L,
                        0,
                        silenceDbToLinearShortThreshold(cachedMiscSettings.silenceThresholdDb),
                    )
                    val processorChain = DefaultAudioSink.DefaultAudioProcessorChain(
                        arrayOf(),
                        silenceProc,
                        androidx.media3.common.audio.SonicAudioProcessor(),
                    )
                    val fallbackSink = DefaultAudioSink.Builder(context)
                        .setEnableFloatOutput(false)
                        .setEnableAudioTrackPlaybackParams(false)
                        .setAudioProcessorChain(processorChain)
                        .build()
                    val engine = runCatching(engineProvider).getOrNull()
                    if (engine?.isAvailable != true) {
                        effects.setFallbackRequired(true)
                        return fallbackSink
                    }
                    val enhancedSink = try {
                        DefaultAudioSink.Builder(context)
                            .setEnableFloatOutput(true)
                            .setEnableAudioTrackPlaybackParams(false)
                            .setAudioProcessorChain(processorChain)
                            .build()
                    } catch (error: Exception) {
                        android.util.Log.w("MusicPlayer", "Enhanced audio sink unavailable; using PCM16", error)
                        effects.setFallbackRequired(true)
                        return fallbackSink
                    } catch (error: LinkageError) {
                        android.util.Log.w("MusicPlayer", "Enhanced audio sink linkage failed; using PCM16", error)
                        effects.setFallbackRequired(true)
                        return fallbackSink
                    }
                    effects.setFallbackRequired(false)
                    return NativeProcessingAudioSink(
                        enhancedDelegate = enhancedSink,
                        fallbackDelegate = fallbackSink,
                        processor = NativePcmAudioProcessor(engine),
                        onPlatformEffectsRequired = effects::setFallbackRequired,
                        usbOutput = if (handleAudioFocus) UsbBitPerfectOutput(audioManager) else null,
                    ).also { sink ->
                        sink.setBitPerfectRequested(bitPerfectEnabled)
                        audioSinks.add(sink)
                        // A sink built after routing was requested (e.g. crossfade
                        // player) must join the same DAC route immediately.
                        runCatching {
                            routedDacDeviceId?.let { id -> findOutputDevice(id)?.let(sink::setPreferredDevice) }
                        }
                    }
                }
            }.apply {
                // FFmpeg-first decoding, the Poweramp/VLC model: every codec the
                // bundled GPL build supports (FLAC 24/96-192, Opus, AAC, MP3,
                // Vorbis) decodes through the same battle-tested software path on
                // every device, eliminating per-OEM platform codec bugs that
                // surface as noise/distortion. setEnableDecoderFallback keeps the
                // platform decoder for anything FFmpeg rejects.
                setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
                setEnableDecoderFallback(true)
                setEnableAudioTrackPlaybackParams(false)
                setMediaCodecSelector(accurateAudioMediaCodecSelector)
            }
        } catch (t: Throwable) {
            android.util.Log.w("MusicPlayer", "Extension renderer initialization failed; falling back to default", t)
            DefaultRenderersFactory(appContext).apply {
                setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF)
                setEnableDecoderFallback(true)
            }
        }

        return ExoPlayer.Builder(appContext, renderersFactory)
            .setMediaSourceFactory(
                DefaultMediaSourceFactory(appContext).setDataSourceFactory(resolving)
                    // Module-resolved items carry their Widevine session in
                    // the prepared stream; the session manager (and license
                    // envelope) comes from the module via ModuleDrmFactory.
                    // Everything else plays clear as before.
                    .setDrmSessionManagerProvider { mediaItem ->
                        val stream = mediaItem.localConfiguration?.customCacheKey
                            ?.let(preparedStreams::get)
                        val descriptor = stream?.segmentedDrm
                        if (descriptor?.drm == null) DrmSessionManager.DRM_UNSUPPORTED
                        else moduleDrmFactory.sessionManagerFor(descriptor)
                    },
            )
            .setLoadControl(loadControl)
            .build().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                        .setAllowedCapturePolicy(C.ALLOW_CAPTURE_BY_ALL)
                        .build(),
                    handleAudioFocus && audioFocusMode == AudioFocusMode.PAUSE,
                )
                setHandleAudioBecomingNoisy(pauseOnOutputUnplug)
                setWakeMode(C.WAKE_MODE_NETWORK)
                skipSilenceEnabled = this@MusicPlayer.skipSilenceEnabled
                addListener(object : Player.Listener {
                    override fun onAudioSessionIdChanged(audioSessionId: Int) {
                        effects.attach(audioSessionId)
                    }
                })
            }
    }

    internal val playerDelegate: Lazy<ExoPlayer> = lazy {
        createPlayer({ nativeAudioEngine.get() }, audioEffectsEngine, true)
            .also { restoredPlayer ->
                activePlayer = restoredPlayer
                restoredPlayer.addListener(listener)
                // A persisted queue is UI state, not a reason to touch the
                // device's codec/audio stack during process launch. Hydrate
                // ExoPlayer only when an actual player operation first asks
                // for it. The renderer, sink, DSP and fallback graph above is
                // otherwise identical on every device.
                val restoredSession = pendingRestoredSession
                pendingRestoredSession = null
                if (restoredSession != null && restoredSession.queue.isNotEmpty()) {
                    val restoredIndex = restoredSession.currentIndex.coerceIn(restoredSession.queue.indices)
                    restoredPlayer.setMediaItems(
                        restoredSession.queue.map(PlayableTrack::toMediaItem),
                        restoredIndex,
                        restoredSession.positionMs.coerceAtLeast(0),
                    )
                    restoredPlayer.shuffleModeEnabled = restoredSession.shuffleEnabled
                    restoredPlayer.repeatMode = restoredSession.repeatMode.takeIf {
                        it in Player.REPEAT_MODE_OFF..Player.REPEAT_MODE_ALL
                    } ?: Player.REPEAT_MODE_OFF
                    // A persisted tempo stretch resamples by definition — it
                    // must not survive into a Bit-Perfect session.
                    val restoredSpeed = restoredSession.speed.coerceIn(0.5f, 2f)
                    restoredPlayer.setPlaybackSpeed(if (bitPerfectEnabled) 1f else restoredSpeed)
                    restoredPlayer.pause()
                }
            }
    }

    internal val player: ExoPlayer
        get() = activePlayer ?: playerDelegate.value

    init {
        applicationScope.launch(Dispatchers.IO) {
            settingsPreferences.settings.collect { misc ->
                cachedMiscSettings = misc
            }
        }
        applicationScope.launch(Dispatchers.IO) {
            runCatching {
                val shield = aiMusicShield.get()
                shield.syncCommunityBlocklists(force = false)
            }
        }
        runCatching { restorePlaybackSession() }.getOrElse { error ->
            // A corrupt session or OEM media-stack failure must not become a
            // permanent launch-crash loop. Discard only the resumable session.
            android.util.Log.e("MusicPlayer", "Playback restore disabled", error)
            _state.value = MusicPlayerState()
            clearPersistedPlaybackSession()
            false
        }
        ticker = applicationScope.launch(Dispatchers.Main.immediate) {
            var lastTickerPersistMs = 0L
            while (isActive) {
                try {
                    if (_state.value.current != null && playerDelegate.isInitialized()) {
                        val remaining = sleepTimerDeadlineMs?.minus(SystemClock.elapsedRealtime())
                        val sleepFade = if (sleepTimerFadeOutEnabled && remaining != null && remaining in 1..MusicPlayerDspSync.SLEEP_FADE_WINDOW_MS) {
                            MusicPlayerDspSync.computeSleepFadeFactor(remaining)
                        } else 1.0f
                        val rgLinear = ReplayGainEngine.computeLinearGain(
                            mode = replayGainMode,
                            metadata = null,
                            targetLufs = replayGainTargetLufs,
                            fallbackPreampDb = replayGainFallbackPreampDb,
                        ).coerceIn(0.05f, 1.0f)
                        val targetCombinedVol = if (bitPerfectEnabled) 1.0f else (sleepFade * audioFocusGainFactor * rgLinear).coerceIn(0f, 1f)
                        if (remaining != null && remaining <= 0) {
                            sleepTimerDeadlineMs = null
                            sleepTimerStep = 0
                            if (playerDelegate.isInitialized()) player.volume = 1f
                            player.pause()
                        } else if (playerDelegate.isInitialized() && kotlin.math.abs(player.volume - targetCombinedVol) > 0.01f) {
                            player.volume = targetCombinedVol
                        }
                        if (player.currentMediaItem?.mediaId != _state.value.current?.mediaIdKey()) {
                            if (isLooping) exitLoop()
                            _state.update { it.copy(sleepTimerRemainingMs = remaining?.coerceAtLeast(0), sleepTimerRemainingTracks = sleepTimerRemainingTracks) }
                            delay(60L)
                            continue
                        }
                        val dur = player.duration.takeIf { value -> value > 0 } ?: _state.value.durationMs
                        val rawPos = player.currentPosition.coerceAtLeast(0)
                        val pos = if (dur > 0) rawPos.coerceIn(0L, dur) else rawPos

                        val currentTrack = _state.value.current
                        val curTrackKey = currentTrack?.videoId ?: "${currentTrack?.title}|${currentTrack?.artist}"
                        if (currentTrack != null && curTrackKey != lastRecordedHistoryKey && player.isPlaying) {
                            lastRecordedHistoryKey = curTrackKey
                            _sessionHistory.value = MusicPlayerQueueOps.appendSessionHistory(_sessionHistory.value, currentTrack)
                        }
                        if (curTrackKey != lastAbLoopTrackKey) {
                            lastAbLoopTrackKey = curTrackKey
                            if (_abLoopState.value.pointAMs != null || _abLoopState.value.pointBMs != null) {
                                _abLoopState.value = AbLoopState()
                            }
                        }
                        if (AbLoopController.shouldWrapToA(pos, _abLoopState.value)) {
                            _abLoopState.value.pointAMs?.let { aMs -> player.seekTo(aMs) }
                        }
                        sleepTimerSensorController.updateRegistration(
                            sleepTimerActive = sleepTimerDeadlineMs != null || sleepTimerRemainingTracks != null,
                            shakeToExtendEnabled = sleepShakeToExtend,
                            isPlaying = player.isPlaying,
                            pauseOnFaceDownEnabled = pauseOnFaceDownPocket,
                        )
                        val nowWall = SystemClock.elapsedRealtime()
                        if (pos > 0L) {
                            lastKnownGoodPositionMs = pos
                            if (pos != lastObservedPositionMs) {
                                lastObservedPositionMs = pos
                                lastProgressWallClockMs = nowWall
                            }
                        }

                        if (player.isPlaying && player.playbackState == Player.STATE_READY && !player.isLoading) {
                            if (pos > 0L && pos == lastObservedPositionMs && (nowWall - lastProgressWallClockMs) >= PlaybackRecoveryGuard.STALL_WATCHDOG_MS) {
                                if (PlaybackRecoveryGuard.canAttemptMidTrackRecovery(midTrackRecoveryAttempts)) {
                                    midTrackRecoveryAttempts++
                                    lastProgressWallClockMs = nowWall
                                    if (midTrackRecoveryAttempts >= 2) {
                                        val currentTrack = _state.value.current
                                        if (currentTrack != null) {
                                            val index = player.currentMediaItemIndex
                                            val mediaId = player.currentMediaItem?.mediaId
                                            val cacheKey = player.currentMediaItem?.localConfiguration?.customCacheKey
                                            recoverMidTrack(currentTrack, index, mediaId, pos, cacheKey)
                                        }
                                    } else {
                                        runCatching { nativeAudioEngine.get().flushOutput() }
                                        player.seekTo(pos)
                                        player.prepare()
                                        player.play()
                                    }
                                }
                            }
                        }
                        if (isLooping && loopEndMs > loopStartMs && pos >= loopEndMs) {
                            val now = android.os.SystemClock.elapsedRealtime()
                            if (now - lastLoopSeekTimeMs > 600L) {
                                lastLoopSeekTimeMs = now
                                player.seekTo(loopStartMs)
                            }
                        }
                        val buf = player.bufferedPosition.coerceAtLeast(0)
                        val sleepRemaining = remaining?.coerceAtLeast(0)

                        if (sponsorBlockEnabled && currentSkipSegments.isNotEmpty() && player.isPlaying) {
                            val segmentToSkip = currentSkipSegments.firstOrNull { segment ->
                                pos >= segment.startMs && pos < segment.endMs - 300L && segment.startMs != lastSkippedSegmentStartMs
                            }
                            if (segmentToSkip != null) {
                                lastSkippedSegmentStartMs = segmentToSkip.startMs
                                sponsorSkipNoticeUntilMs = SystemClock.elapsedRealtime() + 3_200L
                                val skipVid = _state.value.current?.videoId.orEmpty()
                                val segKey = "$skipVid|${segmentToSkip.category}|${segmentToSkip.startMs}|${segmentToSkip.endMs}"
                                val deltaMs = (segmentToSkip.endMs - segmentToSkip.startMs).coerceAtLeast(0L)
                                if (skipVid.isNotBlank() && deltaMs > 0L && countedSkippedSegmentKeys.add(segKey)) {
                                    applicationScope.launch(Dispatchers.IO) {
                                        runCatching { settingsPreferences.addSponsorBlockTimeSavedMs(deltaMs) }
                                    }
                                }
                                android.util.Log.d("MusicPlayer", "SponsorBlock: skipping ${segmentToSkip.category} [${segmentToSkip.startMs}ms -> ${segmentToSkip.endMs}ms]")
                                _state.update { it.copy(sponsorSkipNotice = "Skipped ${segmentToSkip.category} • +${deltaMs / 1000}s saved") }
                                player.seekTo(segmentToSkip.endMs)
                            }
                        }
                        if (sponsorSkipNoticeUntilMs > 0L && SystemClock.elapsedRealtime() >= sponsorSkipNoticeUntilMs) {
                            sponsorSkipNoticeUntilMs = 0L
                            _state.update { it.copy(sponsorSkipNotice = null) }
                        }

                        if (bassHapticsEnabled && player.isPlaying && !bitPerfectEnabled) {
                            val hapticNow = SystemClock.elapsedRealtime()
                            if (hapticNow - lastBassPulseCheckMs >= 110L) {
                                lastBassPulseCheckMs = hapticNow
                                val meters = runCatching { nativeAudioEngine.get().getAudioMeters(bassMeterScratch) }.getOrNull()
                                if (meters != null && meters.size >= 2) {
                                    MusicPlayerDspSync.dispatchBassHapticsPulse(context, meters, bassHapticsIntensity)
                                }
                            }
                        }

                        if (updateCrossfade(pos, dur)) continue

                        val tickerNow = SystemClock.elapsedRealtime()
                        if (player.isPlaying && tickerNow - lastSignalPathMs >= SIGNAL_PATH_TICK_MS) {
                            lastSignalPathMs = tickerNow
                            healthTracker.sample(pos, tickerNow, true)
                            updateSignalPath()
                        }

                        val previous = _state.value
                        val loopA = previous.loopA
                        val loopB = previous.loopB
                        if (loopA != null && loopB != null && pos >= loopB && player.isPlaying) {
                            player.seekTo(loopA)
                        }
                        val unchanged = !player.isPlaying &&
                            previous.positionMs == pos &&
                            previous.bufferedPositionMs == buf &&
                            previous.durationMs == dur &&
                            previous.sleepTimerRemainingMs == sleepRemaining &&
                            previous.sleepTimerRemainingTracks == sleepTimerRemainingTracks
                        if (!unchanged) {
                            _state.update {
                                it.copy(
                                    positionMs = pos,
                                    bufferedPositionMs = buf,
                                    durationMs = dur,
                                    sleepTimerRemainingMs = sleepRemaining,
                                    sleepTimerRemainingTracks = sleepTimerRemainingTracks,
                                )
                            }
                            val now = SystemClock.elapsedRealtime()
                            if (now - lastTickerPersistMs >= TICKER_PERSIST_INTERVAL_MS) {
                                lastTickerPersistMs = now
                                persistPlaybackSession()
                            }
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (t: Throwable) {
                    android.util.Log.w("MusicPlayer", "Ticker loop recovered from error", t)
                }
                delay(
                    if (_state.value.current != null &&
                        playerDelegate.isInitialized() &&
                        player.isPlaying
                    ) 60L else 500L,
                )
            }
        }

        applicationScope.launch {
            settingsPreferences.settings.collect { settings ->
                rememberRepeatMode = settings.rememberRepeatMode
                if (!restoredPermanentRepeat) {
                    restoredPermanentRepeat = true
                    if (settings.rememberRepeatMode) {
                        val permMode = settings.permanentRepeatMode.coerceIn(0, 2)
                        onMain { setRepeatMode(permMode) }
                    }
                }
                crossfadeEnabled = settings.crossfadeEnabled
                crossfadeDurationMs = settings.crossfadeSeconds.coerceIn(1, 12) * 1000L
                skipSilenceEnabled = settings.skipSilenceEnabled
                sponsorBlockEnabled = settings.sponsorBlockEnabled
                skipMusicVideoIntros = settings.skipMusicVideoIntros
                sponsorBlockEnabledCategories = settings.sponsorBlockEnabledCategories
                com.lastwave.app.security.GhostSessionPolicy.setActive(settings.isIncognitoMode)
                sleepTimerFadeOutEnabled = settings.sleepTimerFadeOutEnabled
                sleepShakeToExtend = settings.sleepShakeToExtend
                pauseOnFaceDownPocket = settings.pauseOnFaceDownPocket
                pauseOnOutputUnplug = settings.pauseOnOutputUnplug
                autoResumeOnReconnect = settings.autoResumeOnReconnect
                audioFocusMode = AudioFocusMode.fromId(settings.audioFocusMode)
                val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                if (am != null) {
                    if (audioFocusMode == AudioFocusMode.DUCK && audioFocusRequest == null) {
                        val req = android.media.AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                            .setAudioAttributes(
                                android.media.AudioAttributes.Builder()
                                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                                    .build(),
                            )
                            .setAcceptsDelayedFocusGain(true)
                            .setOnAudioFocusChangeListener(duckFocusListener)
                            .build()
                        audioFocusRequest = req
                        val _ = runCatching { am.requestAudioFocus(req) }
                    } else if (audioFocusMode != AudioFocusMode.DUCK) {
                        audioFocusRequest?.let { req ->
                            val _ = runCatching { am.abandonAudioFocusRequest(req) }
                            audioFocusRequest = null
                        }
                        audioFocusGainFactor = 1.0f
                    }
                }
                replayGainMode = ReplayGainMode.fromId(settings.replayGainMode)
                replayGainTargetLufs = settings.replayGainTargetLufs
                replayGainFallbackPreampDb = settings.replayGainFallbackPreampDb
                UsbDacVolumeController.setVolumeSteps(settings.hardwareVolumeSteps)
                nativeAudioEngine.get().setVolumeBoostDb(settings.volumeBoostDb)
                bassHapticsEnabled = settings.bassHapticsEnabled
                bassHapticsIntensity = settings.bassHapticsIntensity
                com.lastwave.app.playback.haptics.BassHapticDriver.getInstance(context).apply {
                    enabled = settings.bassHapticsEnabled
                    intensity = settings.bassHapticsIntensity
                }
                bitPerfectEnabled = settings.isBitPerfectEnabled
                audioEffectsEngine.setLoudnessNormalizationEnabled(settings.loudnessNormalizationEnabled)
                secondaryEffects?.setLoudnessNormalizationEnabled(settings.loudnessNormalizationEnabled)
                updateBitPerfectState()
                if (bitPerfectEnabled && settings.isStudioMasterClarityEnabled) {
                    // Self-heal: both must never be on — Bit-Perfect wins.
                    settingsPreferences.setStudioMasterClarity(false)
                }
                onMain {
                    applyDacRoutingFor(currentSourceRateHz())
                    updateSignalPath()
                }
                if (playerDelegate.isInitialized()) {
                    onMain {
                        player.skipSilenceEnabled = skipSilenceEnabled
                        secondaryPlayer?.skipSilenceEnabled = skipSilenceEnabled
                        if (!crossfadeEnabled || bitPerfectEnabled) cancelCrossfade()
                        if (bitPerfectEnabled) {
                            // Bulletproofing: tempo stretch resamples and any
                            // leftover fade gain scales samples — both defeat
                            // bit-perfect, so engaging the mode resets them.
                            if (runCatching { player.playbackParameters.speed }.getOrDefault(1f) != 1f) {
                                runCatching { player.setPlaybackSpeed(1f) }
                            }
                            if (runCatching { player.volume }.getOrDefault(1f) != 1f) {
                                runCatching { player.volume = 1f }
                            }
                        }
                    }
                }
            }
        }

        applicationScope.launch {
            usbDacMonitor.state.collect {
                onMain {
                    applyDacRoutingFor(currentSourceRateHz())
                    updateSignalPath()
                }
            }
        }

        applicationScope.launch {
            discoverRepository.feed.collect { feed ->
                if (discoverQueueActive) appendMissingDiscoverTracks(feed.map(GeneratedTrack::toPlayableTrack))
            }
        }
    }

    fun play(
        track: PlayableTrack,
        sourceLabel: String = "LastWave",
        startRadio: Boolean = true,
    ) {
        PlaybackSkipCircuitBreaker.recordManualPlay()
        pendingRestoredSession = null
        disableDiscoverQueue()
        disableRadioQueue()
        queueEnrichmentJob?.cancel()
        unavailableSkipJob?.cancel()
        unavailableMediaIds.clear()
        radioQueueActive = startRadio
        startResolvedQueuePlayback(
            tracks = listOf(track),
            selectedIndex = 0,
            startPositionMs = 0L,
            sourceLabel = sourceLabel,
            endlessDiscover = false,
        )
        if (startRadio) {
            _state.update { it.copy(isEndlessQueue = true) }
            startRadioQueue(track)
        }
    }

    fun playQueue(
        tracks: List<PlayableTrack>,
        startIndex: Int = 0,
        sourceLabel: String = "LastWave",
        startShuffled: Boolean = false,
    ) {
        disableRadioQueue()
        playQueueInternal(tracks, startIndex, endlessDiscover = false, sourceLabel = sourceLabel, startShuffled = startShuffled)
    }

    fun playDiscoverQueue(tracks: List<PlayableTrack>, startIndex: Int = 0) {
        disableRadioQueue()
        playQueueInternal(tracks, startIndex, endlessDiscover = true, sourceLabel = "Discover", startShuffled = false)
    }

    internal fun playQueueInternal(
        tracks: List<PlayableTrack>,
        startIndex: Int,
        endlessDiscover: Boolean,
        sourceLabel: String = if (endlessDiscover) "Discover" else "LastWave",
        startShuffled: Boolean = false,
    ) {
        if (tracks.isEmpty()) return
        PlaybackSkipCircuitBreaker.recordManualPlay()
        pendingRestoredSession = null
        discoverQueueLoadJob?.cancel()
        discoverQueueActive = endlessDiscover
        disableRadioQueue()
        val selectedIndex = startIndex.coerceIn(tracks.indices)
        playRequest?.cancel()
        queueEnrichmentJob?.cancel()
        unavailableSkipJob?.cancel()
        unavailableMediaIds.clear()

        startResolvedQueuePlayback(
            tracks = tracks,
            selectedIndex = selectedIndex,
            startPositionMs = 0L,
            sourceLabel = sourceLabel,
            endlessDiscover = endlessDiscover,
            startShuffled = startShuffled,
        )
    }

    private fun startResolvedQueuePlayback(
        tracks: List<PlayableTrack>,
        selectedIndex: Int,
        startPositionMs: Long,
        sourceLabel: String,
        endlessDiscover: Boolean,
        startShuffled: Boolean = false,
    ) {
        val selectedTrack = tracks[selectedIndex].withYoutubeArtwork()

        warmArtwork(selectedTrack)
        val generation = playRequestGeneration.incrementAndGet()
        playRequest?.cancel()
        preloadJob?.cancel()
        onMain {
            if (generation != playRequestGeneration.get()) return@onMain
            lastInsertedIndex = -1
            ensureForegroundService()
            cancelCrossfade()
            losslessBypassMediaIds.clear()
            errorRetryCount = 0
            retryMediaId = null
            if (playerDelegate.isInitialized()) {
                player.stop()
                player.clearMediaItems()
            }
            _state.value = MusicPlayerState(
                current = selectedTrack,
                queue = tracks,
                currentIndex = selectedIndex,
                sourceLabel = sourceLabel,
                isEndlessQueue = endlessDiscover || radioQueueActive,
                isBuffering = true,
                isPlaying = true,
                positionMs = startPositionMs.coerceAtLeast(0L),
                shuffleEnabled = if (playerDelegate.isInitialized()) player.shuffleModeEnabled else startShuffled,
                repeatMode = player.repeatMode,
            )
            persistPlaybackSession()
        }
        playRequest = applicationScope.launch(Dispatchers.IO) {
            try {
                val resolved = if (selectedTrack.playbackUrl == null) {
                    resolveTrackAudioStreamWithRetry(
                        track = selectedTrack,
                        videoId = selectedTrack.videoId,
                        allowLossless = selectedTrack.mediaIdKey() !in losslessBypassMediaIds,
                    )
                } else {
                    null
                }
                currentCoroutineContext().ensureActive()
                if (generation != playRequestGeneration.get()) return@launch
                withContext(Dispatchers.Main.immediate) {
                    if (generation != playRequestGeneration.get()) return@withContext
                    if (startShuffled) player.shuffleModeEnabled = true
                    resolved?.let {
                        registerPreparedStream(it)
                        publishResolvedQuality(it)
                        applyDacRoutingFor(dacRateFor(it))
                        logStreamEvent("player-prepare", it, retry = 0)
                        cacheCurrentTrackStream(it)
                    }
                    if (selectedTrack.playbackUrl != null) {
                        applicationScope.launch(Dispatchers.IO) { publishLocalTrackQuality(selectedTrack) }
                    }
                    val mediaItems = tracks.mapIndexed { index, track ->
                        track.toMediaItem(if (index == selectedIndex) resolved else null)
                    }
                    player.setMediaItems(mediaItems, selectedIndex, startPositionMs.coerceAtLeast(0L))
                    player.prepare()
                    player.play()
                    enrichUpcomingQueue(selectedIndex)
                    if (endlessDiscover) {
                        appendMissingDiscoverTracks(discoverRepository.getCachedFeed().map(GeneratedTrack::toPlayableTrack))
                    }
                    extendDiscoverQueueIfNeeded(selectedIndex)
                    extendRadioQueueIfNeeded(selectedIndex)
                    preloadNextQueueItem(selectedIndex)
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Throwable) {
                currentCoroutineContext().ensureActive()
                if (generation != playRequestGeneration.get()) return@launch
                logResolutionFailure(selectedTrack, "resolve-before-prepare", 0, error)
                if (selectedTrack.mediaIdKey() !in losslessBypassMediaIds) {
                    losslessBypassMediaIds += selectedTrack.mediaIdKey()
                    val ytFallback = try {
                        resolveYoutubeTrackAudioStream(selectedTrack, selectedTrack.videoId)
                    } catch (cancellation: CancellationException) {
                        throw cancellation
                    } catch (_: Exception) {
                        null
                    }
                    if (ytFallback != null && generation == playRequestGeneration.get()) {
                        withContext(Dispatchers.Main.immediate) {
                            if (generation != playRequestGeneration.get()) return@withContext
                            registerPreparedStream(ytFallback)
                            publishResolvedQuality(ytFallback)
                            cacheCurrentTrackStream(ytFallback)
                            val mediaItems = tracks.mapIndexed { index, track ->
                                track.toMediaItem(if (index == selectedIndex) ytFallback else null)
                            }
                            player.setMediaItems(mediaItems, selectedIndex, startPositionMs.coerceAtLeast(0L))
                            player.prepare()
                            player.play()
                            enrichUpcomingQueue(selectedIndex)
                            if (endlessDiscover) {
                                appendMissingDiscoverTracks(discoverRepository.getCachedFeed().map(GeneratedTrack::toPlayableTrack))
                            }
                            extendDiscoverQueueIfNeeded(selectedIndex)
                            extendRadioQueueIfNeeded(selectedIndex)
                            preloadNextQueueItem(selectedIndex)
                        }
                        return@launch
                    }
                }
                withContext(Dispatchers.Main.immediate) {
                    if (generation == playRequestGeneration.get()) {
                        unavailableMediaIds += selectedTrack.mediaIdKey()
                        val nextIndex = if (startShuffled) {
                            tracks.indices
                                .filter { tracks[it].mediaIdKey() !in unavailableMediaIds }
                                .randomOrNull()
                        } else {
                            val ordered = (selectedIndex + 1 until tracks.size) +
                                if (player.repeatMode == Player.REPEAT_MODE_ALL) {
                                    0 until selectedIndex
                                } else {
                                    emptyList()
                                }
                            ordered.firstOrNull { tracks[it].mediaIdKey() !in unavailableMediaIds }
                        }
                        if (nextIndex != null) {
                            playRequest = null
                            startResolvedQueuePlayback(
                                tracks = tracks,
                                selectedIndex = nextIndex,
                                startPositionMs = 0L,
                                sourceLabel = sourceLabel,
                                endlessDiscover = endlessDiscover,
                                startShuffled = startShuffled,
                            )
                        } else {
                            val isOffline = isNetworkException(error)
                            val userMessage = if (isOffline) {
                                "Track not available offline"
                            } else {
                                error.message ?: "Unable to resolve audio"
                            }
                            _state.update {
                                it.copy(
                                    isPlaying = false,
                                    isBuffering = false,
                                    error = userMessage,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    fun playNext(track: PlayableTrack) {
        val videoId = track.videoId
        if (!videoId.isNullOrBlank() && sponsorBlockEnabled && !skipSegmentsCache.containsKey(videoId)) {
            applicationScope.launch(Dispatchers.IO) {
                runCatching {
                    val segments = sponsorBlockRepository.getSkipSegments(videoId)
                    if (segments.isNotEmpty()) skipSegmentsCache[videoId] = segments
                }
            }
        }
        applicationScope.launch {
            val enriched = runCatching { matchMetadata(track) }.getOrDefault(track)
            withContext(Dispatchers.Main.immediate) {

                val index = (player.currentMediaItemIndex + 1).coerceAtMost(player.mediaItemCount)
                player.addMediaItem(index, enriched.toMediaItem())
                _state.update { snapshot ->
                    val queue = snapshot.queue.toMutableList()
                    val insertPos = (snapshot.currentIndex + 1).coerceIn(0, queue.size)
                    queue.add(insertPos, enriched)
                    snapshot.copy(queue = queue)
                }
                persistPlaybackSession()
            }
        }
    }

    fun addToQueue(track: PlayableTrack) {
        applicationScope.launch {
            val enriched = runCatching { matchMetadata(track) }.getOrDefault(track)
            withContext(Dispatchers.Main.immediate) {
                player.addMediaItem(enriched.toMediaItem())
                _state.update { it.copy(queue = it.queue + enriched) }
                persistPlaybackSession()
            }
        }
    }

    /** Adds the varied continuation loaded for a search-started track.
     * A stale response can never modify a newer playback queue. */
    fun appendSearchRecommendations(seed: PlayableTrack, tracks: List<PlayableTrack>) {
        if (tracks.isEmpty()) return
        onMain {
            val current = player.currentMediaItem?.toPlayableTrack() ?: return@onMain
            val sameSeed = if (!seed.videoId.isNullOrBlank()) {
                seed.videoId == current.videoId
            } else {
                seed.title.equals(current.title, ignoreCase = true) &&
                    seed.artist.equals(current.artist, ignoreCase = true)
            }
            if (!sameSeed || _state.value.sourceLabel != "Search") return@onMain

            val seenQueueKeys = (0 until player.mediaItemCount).mapTo(mutableSetOf()) {
                player.getMediaItemAt(it).toPlayableTrack().queueKey()
            }
            val seenTitles = (0 until player.mediaItemCount).mapTo(mutableSetOf()) {
                player.getMediaItemAt(it).toPlayableTrack().searchQueueTitleKey()
            }
            val fresh = tracks.filter { track ->
                track.title.isNotBlank() && track.artist.isNotBlank() &&
                    seenQueueKeys.add(track.queueKey()) &&
                    seenTitles.add(track.searchQueueTitleKey())
            }
            if (fresh.isEmpty()) return@onMain

            player.addMediaItems(fresh.map(PlayableTrack::toMediaItem))
            refresh(player)
            val currentIndex = player.currentMediaItemIndex
            enrichUpcomingQueue(currentIndex)
            val nextIndex = if (player.shuffleModeEnabled) player.nextMediaItemIndex else currentIndex + 1
            if (nextIndex != C.INDEX_UNSET && nextIndex in 0 until player.mediaItemCount) {
                preloadNextTrack(nextIndex, player.getMediaItemAt(nextIndex).toPlayableTrack())
            }
        }
    }

    fun resume() = onMain {
        
        ensureForegroundService()
        if (retryInterruptedPlayback()) return@onMain
        val pendingCurrent = _state.value.current
        if (player.mediaItemCount == 0 && pendingCurrent != null) {
            val q = _state.value.queue.ifEmpty { listOf(pendingCurrent) }
            val idx = _state.value.currentIndex.coerceIn(q.indices)
            startResolvedQueuePlayback(
                tracks = q,
                selectedIndex = idx,
                startPositionMs = _state.value.positionMs,
                sourceLabel = _state.value.sourceLabel,
                endlessDiscover = _state.value.isEndlessQueue,
                startShuffled = _state.value.shuffleEnabled,
            )
            return@onMain
        }
        val currentItem = player.currentMediaItem
        val currentPrepared = currentItem
            ?.localConfiguration
            ?.customCacheKey
            ?.let(preparedStreams::get)
        if (currentItem?.localConfiguration?.uri?.scheme == "lastwave" || currentPrepared?.isExpired() == true) {
            resolveAndPlayQueueItem(player.currentMediaItemIndex)
            return@onMain
        }
        if (player.playbackState == Player.STATE_IDLE) player.prepare()
        if (player.playbackState == Player.STATE_ENDED) {
            player.seekTo(0)
            player.prepare()
        }
        player.play()
        outgoingPlayer?.play()
    }

    fun pause() {
        cancelPendingPlaybackResolution()
        onMain {
            if (playerDelegate.isInitialized()) {
                player.pause()
                outgoingPlayer?.pause()
            }
            _state.update { it.copy(isPlaying = false, isBuffering = false) }
        }
    }

    fun togglePlayPause() = onMain {
        if (playRequest?.isActive == true && _state.value.isBuffering) {
            pause()
            return@onMain
        }
        if (player.isPlaying) {
            player.pause()
        } else {
            ensureForegroundService()
            if (retryInterruptedPlayback()) return@onMain
            val pendingCurrent = _state.value.current
            if (player.mediaItemCount == 0 && pendingCurrent != null) {
                val q = _state.value.queue.ifEmpty { listOf(pendingCurrent) }
                val idx = _state.value.currentIndex.coerceIn(q.indices)
                startResolvedQueuePlayback(
                    tracks = q,
                    selectedIndex = idx,
                    startPositionMs = _state.value.positionMs,
                    sourceLabel = _state.value.sourceLabel,
                    endlessDiscover = _state.value.isEndlessQueue,
                    startShuffled = _state.value.shuffleEnabled,
                )
                return@onMain
            }
            val currentItem = player.currentMediaItem
            val currentPrepared = currentItem
                ?.localConfiguration
                ?.customCacheKey
                ?.let(preparedStreams::get)
            if (currentItem?.localConfiguration?.uri?.scheme == "lastwave" || currentPrepared?.isExpired() == true) {
                resolveAndPlayQueueItem(player.currentMediaItemIndex)
                return@onMain
            }
            if (player.playbackState == Player.STATE_IDLE) {
                player.prepare()
            }
            if (player.playbackState == Player.STATE_ENDED) {
                player.seekTo(0)
                player.prepare()
            }
            player.play()
        }
    }

    @MainThread
    private fun retryInterruptedPlayback(): Boolean {
        val snapshot = _state.value
        val track = snapshot.current ?: return false
        if (snapshot.error == null || track.playbackUrl != null) return false
        errorRetryCount = 0
        val queue = snapshot.queue.ifEmpty { listOf(track) }
        startResolvedQueuePlayback(
            tracks = queue,
            selectedIndex = snapshot.currentIndex.coerceIn(queue.indices),
            startPositionMs = snapshot.positionMs,
            sourceLabel = snapshot.sourceLabel,
            endlessDiscover = snapshot.isEndlessQueue,
            startShuffled = snapshot.shuffleEnabled,
        )
        return true
    }
    fun seekTo(positionMs: Long) = onMain {
        cancelCrossfade()
        lastSkippedSegmentStartMs = -1L
        val target = positionMs.coerceAtLeast(0)
        player.seekTo(target)
        _state.update { it.copy(positionMs = target) }
    }

    @MainThread
    internal fun cancelCrossfade() {
        if (!playerDelegate.isInitialized()) return
        val outgoing = outgoingPlayer
        outgoingPlayer = null
        outgoing?.stop()
        outgoing?.clearMediaItems()
        val standby = if (player === secondaryPlayer) playerDelegate.value else secondaryPlayer
        standby?.stop()
        standby?.clearMediaItems()
        standbyQueue = emptyList()
        standbyIndex = C.INDEX_UNSET
        player.volume = 1f
    }

    @MainThread
    private fun updateCrossfade(positionMs: Long, durationMs: Long): Boolean {
        if (!crossfadeEnabled || bitPerfectEnabled) {
            if (outgoingPlayer != null) cancelCrossfade()
            return false
        }
        outgoingPlayer?.let { outgoing ->
            val progress = (positionMs.toFloat() / overlapDurationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
            if (progress >= 1f || outgoing.playbackState == Player.STATE_ENDED || outgoing.playerError != null) {
                cancelCrossfade()
            } else {
                val angle = progress * (Math.PI / 2.0)
                player.volume = kotlin.math.sin(angle).toFloat()
                outgoing.volume = kotlin.math.cos(angle).toFloat()
                outgoing.playWhenReady = player.isPlaying
            }
            return false
        }
        if (!player.isPlaying || durationMs <= 0L || player.repeatMode == Player.REPEAT_MODE_ONE) return false
        val nextIndex = player.nextMediaItemIndex
        if (nextIndex == C.INDEX_UNSET || nextIndex == player.currentMediaItemIndex) return false
        val fadeMs = minOf((crossfadeDurationMs * player.playbackParameters.speed).toLong(), durationMs / 3)
        val remainingMs = (durationMs - positionMs).coerceAtLeast(0L)
        if (!PlaybackRecoveryGuard.shouldTriggerEarlyTransition(positionMs, durationMs, fadeMs)) return false
        val nextItem = player.getMediaItemAt(nextIndex)
        if (nextItem.localConfiguration?.uri?.scheme == "lastwave") return false
        val stream = nextItem.localConfiguration?.customCacheKey?.let(preparedStreams::get)
        if (stream?.isExpired() == true) return false

        val standby = if (player === secondaryPlayer) playerDelegate.value else {
            secondaryPlayer ?: run {
                val engine = NativeAudioEngine(settingsPreferences, equalizerPreferences, applicationScope)
                val effects = AudioEffectsEngine(equalizerPreferences, settingsPreferences, applicationScope)
                secondaryNativeEngine = engine
                secondaryEffects = effects
                createPlayer({ engine }, effects, false).also { secondaryPlayer = it }
            }
        }
        if (standbyIndex != nextIndex || standbyQueue.size != player.mediaItemCount ||
            standbyQueue.getOrNull(nextIndex) != nextItem
        ) {
            standbyQueue = (0 until player.mediaItemCount).map(player::getMediaItemAt)
            standbyIndex = nextIndex
            standby.volume = 0f
            standby.setAudioAttributes(player.audioAttributes, false)
            standby.pause()
            standby.setMediaItems(standbyQueue, nextIndex, 0L)
            standby.prepare()
        }
        if (remainingMs > fadeMs || standby.playbackState != Player.STATE_READY) return false
        // A queue edit during preparation must never start a stale next track.
        if (standbyQueue.indices.any { standbyQueue[it] != player.getMediaItemAt(it) }) {
            cancelCrossfade()
            return false
        }
        val outgoing = player
        val shuffleOrder = mutableListOf<Int>()
        val timeline = outgoing.currentTimeline
        var index = timeline.getFirstWindowIndex(outgoing.shuffleModeEnabled)
        while (index != C.INDEX_UNSET) {
            shuffleOrder.add(index)
            index = timeline.getNextWindowIndex(index, Player.REPEAT_MODE_OFF, outgoing.shuffleModeEnabled)
        }
        standby.setShuffleOrder(DefaultShuffleOrder(shuffleOrder.toIntArray(), Random.nextLong()))
        standby.shuffleModeEnabled = outgoing.shuffleModeEnabled
        standby.repeatMode = outgoing.repeatMode
        standby.playbackParameters = outgoing.playbackParameters
        overlapDurationMs = minOf(fadeMs, remainingMs,
            standby.duration.takeIf { it > 0L }?.div(3) ?: fadeMs).coerceAtLeast(1L)
        outgoing.removeListener(listener)
        outgoing.setAudioAttributes(outgoing.audioAttributes, false)
        outgoing.repeatMode = Player.REPEAT_MODE_OFF
        outgoing.shuffleModeEnabled = false
        outgoing.removeMediaItems(outgoing.currentMediaItemIndex + 1, outgoing.mediaItemCount)
        outgoingPlayer = outgoing
        activePlayer = standby
        standby.addListener(listener)
        standby.setAudioAttributes(standby.audioAttributes, true)
        standby.play()
        listener.onMediaItemTransition(standby.currentMediaItem, Player.MEDIA_ITEM_TRANSITION_REASON_AUTO)
        refresh(standby)
        return true
    }

    internal fun updateBitPerfectState() {
        // Bit-Perfect applies to every stream (Lossless, YouTube Music, local downloads)
        // Completely bypassing native DSP and Android AudioFX processing.
        val effectiveBitPerfect = bitPerfectEnabled
        val primaryOk = runCatching {
            val engine = nativeAudioEngine.get()
            engine.setBitPerfect(effectiveBitPerfect)
            engine.isAvailable && engine.isBitPerfectActive() == effectiveBitPerfect
        }.getOrDefault(false)
        audioEffectsEngine.setBitPerfectActive(effectiveBitPerfect)
        val secondaryOk = secondaryNativeEngine?.let { engine ->
            runCatching {
                engine.setBitPerfect(effectiveBitPerfect)
                engine.isAvailable && engine.isBitPerfectActive() == effectiveBitPerfect
            }.getOrDefault(false)
        } ?: true
        secondaryEffects?.setBitPerfectActive(effectiveBitPerfect)
        nativeBitPerfectApplied = primaryOk && secondaryOk
        android.util.Log.i(
            "MusicPlayer",
            "BIT-PERFECT REQUEST enabled=$effectiveBitPerfect nativeApplied=$nativeBitPerfectApplied " +
                "(primary=$primaryOk secondary=$secondaryOk)",
        )
    }

    /** Forwards USB-access permission requests to [UsbDacMonitor]. */
    fun requestUsbPermission() = usbDacMonitor.requestPermission()

    private fun findOutputDevice(deviceId: Int): AudioDeviceInfo? = runCatching {
        audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            ?.firstOrNull { it.id == deviceId }
    }.getOrNull()

    private fun currentSourceRateHz(): Int? =
        _state.value.samplingRateKHz?.times(1000.0)?.toInt()?.takeIf { it > 0 }

    private fun dacRateFor(resolved: ResolvedStream): Int? =
        resolved.samplingRateKHz?.times(1000.0)?.toInt()?.takeIf { it > 0 }
            ?: currentSourceRateHz()

    /**
     * Routes ExoPlayer output to the USB DAC at the track's native rate.
     * Always active when a DAC is present (it can only improve delivery);
     * the Bit-Perfect toggle decides bypass, volume policy and verdict.
     * The SOURCE rate always drives the output-stream request (44.1/48/
     * 88.2/96/176.4/192/352.8/384 kHz) — never a fixed 48 kHz — so no
     * LastWave resampler runs when the route accepts the source format.
     */
    private fun applyDacRoutingFor(sourceRateHz: Int?) {
        val dac = usbDacMonitor.state.value.dac
        val device = if (dac != null && (sourceRateHz ?: 0) > 0) {
            findOutputDevice(dac.deviceId)
        } else {
            null
        }
        routedDacDeviceId = device?.id
        audioSinks.forEach { sink ->
            sink.setBitPerfectRequested(bitPerfectEnabled)
            runCatching { sink.setPreferredDevice(device) }
            runCatching { sink.setOutputSampleRateOverride(sourceRateHz) }
        }
        android.util.Log.i(
            "MusicPlayer",
            "BIT-PERFECT OUTPUT REQUEST srcRate=$sourceRateHz " +
                "dac=${dac?.name} routed=${device != null} bitPerfect=$bitPerfectEnabled",
        )
        usbDacMonitor.setRouteRequested(device != null)
        manageDacSystemVolume(device != null && bitPerfectEnabled)
    }

    /**
     * Bulletproofing: a non-max music stream is digitally attenuated before
     * the DAC, which alone defeats bit-perfect. While a Bit-Perfect DAC
     * session is active (and the route has no hardware volume), raise it to
     * MAX once and restore the user's level when the session ends. A manual
     * change mid-session is respected and never overwritten or restored.
     */
    private fun manageDacSystemVolume(engaged: Boolean) {
        val manager = audioManager ?: return
        if (engaged && !dacVolumeManaged) {
            val max = runCatching { manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(0)
            val current = runCatching { manager.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(0)
            val fixed = runCatching { manager.isVolumeFixed() }.getOrNull() == true
            if (!fixed && max > 0 && current < max) {
                savedSystemVolume = current
                runCatching { manager.setStreamVolume(AudioManager.STREAM_MUSIC, max, 0) }
                dacVolumeManaged = true
            }
        } else if (!engaged && dacVolumeManaged) {
            dacVolumeManaged = false
            val max = runCatching { manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(0)
            val current = runCatching { manager.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(-1)
            if (savedSystemVolume in 0 until max && current == max) {
                runCatching { manager.setStreamVolume(AudioManager.STREAM_MUSIC, savedSystemVolume, 0) }
            }
            savedSystemVolume = -1
        }
    }

    /** Rebuilds the verified signal-path report; main thread (reads player). */
    private fun updateSignalPath() {
        val snapshot = _state.value
        val trackKey = snapshot.current?.mediaIdKey()
        if (trackKey != lastHealthTrackKey) {
            lastHealthTrackKey = trackKey
            healthTracker.reset()
        }
        val initialized = playerDelegate.isInitialized()
        val sourceRateHz = snapshot.samplingRateKHz?.times(1000.0)?.toInt()?.takeIf { it > 0 }
        val appRateHz = audioSinks.firstNotNullOfOrNull { sink ->
            runCatching { sink.currentOutputSampleRateHz() }.getOrNull()?.takeIf { it > 0 }
        } ?: 0
        val platformRateHz = runCatching { audioManager?.mixerRateHz() }.getOrNull() ?: 0
        val speed = if (initialized) {
            runCatching { player.playbackParameters.speed }.getOrDefault(snapshot.speed)
        } else {
            snapshot.speed
        }
        val playerUnity = if (initialized) {
            runCatching { player.volume == 1f }.getOrDefault(true)
        } else {
            true
        }
        // Effective gain is what the sinks forwarded to AudioTrack: ducking
        // scales it without touching player.volume, so observe the sinks.
        val appVolume = if (initialized) {
            val sinkVolume = audioSinks.minOfOrNull { sink ->
                runCatching { sink.currentVolume() }.getOrDefault(1f)
            } ?: 1f
            minOf(if (playerUnity) 1f else 0f, sinkVolume)
        } else {
            1f
        }
        val sysMax = runCatching {
            audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        }.getOrNull() ?: 0
        val sysVol = runCatching {
            audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC)
        }.getOrNull() ?: 0
        val sysFixed = runCatching {
            audioManager?.isVolumeFixed()
        }.getOrNull() == true
        val dac = usbDacMonitor.state.value.dac
        val srcLabel = snapshot.audioCodec
            ?: if (snapshot.isLossless) "LOSSLESS" else "Audio"
        // Truthful bypass: the DataStore wish AND the native read-back AND an
        // actually-direct sink configuration — never the toggle alone. A
        // mid-track toggle (stale) or a compatibility reroute fails closed.
        val sinkDirect = audioSinks.any { sink ->
            runCatching { sink.isBitPerfectBypassActive() }.getOrDefault(false)
        }
        val sinkStale = audioSinks.any { sink ->
            runCatching { sink.isBitPerfectConfigStale() }.getOrDefault(false)
        }
        val verdict = SignalPathVerifier.evaluate(
            isBitPerfectRequested = bitPerfectEnabled,
            isEqActive = snapshot.speed != 1.0f || snapshot.loopA != null,
            isCrossfeedActive = false,
            isMbcActive = false,
            isBalanceActive = false,
            isMonoActive = false,
            isVocalAttenuated = false,
            softwareVolume = snapshot.softwareVolume,
            speed = speed,
            pitchSemitones = 0.0f,
            isResampled = sourceRateHz != null && appRateHz != 0 && sourceRateHz != appRateHz,
        )
        val dspBypassActuallyActive =
            bitPerfectEnabled && nativeBitPerfectApplied && sinkDirect && !sinkStale && verdict.isBitPerfectVerified
        val telemetry = HiResStreamPolicy.classifyStream(
            mimeType = snapshot.current?.playbackMimeType,
            codec = snapshot.audioCodec,
            sampleRateHz = sourceRateHz ?: 44100,
            bitDepth = snapshot.bitDepth ?: 16,
            bitrateKbps = snapshot.bitrateKbps ?: 256,
            sourceName = srcLabel,
        )
        _resolvedStreamTelemetry.value = telemetry

        _signalPath.value = evaluateSignalPath(
            SignalPathInput(
                sourceLabel = srcLabel,
                sourceRateHz = sourceRateHz,
                sourceBitDepth = snapshot.bitDepth?.takeIf { it > 0 },
                isLossless = snapshot.isLossless,
                appOutputRateHz = appRateHz,
                platformMixerRateHz = platformRateHz,
                platformBitPerfectConfigured = audioSinks.any {
                    runCatching { it.isPlatformBitPerfectConfigured() }.getOrDefault(false)
                },
                dspBypassEnabled = dspBypassActuallyActive,
                crossfadeMixing = outgoingPlayer != null,
                speed = speed,
                appVolume = appVolume,
                systemVolume = sysVol,
                systemVolumeMax = sysMax,
                systemVolumeFixed = sysFixed,
                dac = dac,
                routedToDac = routedDacDeviceId != null && routedDacDeviceId == dac?.deviceId,
                driftPpm = healthTracker.driftPpm,
                glitchCount = healthTracker.glitchCount,
                isPlaying = snapshot.isPlaying,
            ),
        )

        val isDsdOrDoP = snapshot.current?.playbackMimeType?.contains("dsd") == true || snapshot.current?.title?.contains("DSD", ignoreCase = true) == true
        val routingState = bitPerfectOutputRouter.get().evaluateRouting(
            requestedSampleRate = sourceRateHz ?: 44100,
            requestedBitDepth = snapshot.bitDepth ?: 16,
            isDsdOrDoP = isDsdOrDoP,
            isExclusiveUsbRequested = bitPerfectEnabled,
            isExclusiveUsbConnected = usbDacMonitor.state.value.dac != null,
        )
        val decision = spatialAudioCapabilityProbe.get().makePlaybackDecision(
            mimeType = snapshot.current?.playbackMimeType,
        )
        _signalPathBadge.value = bitPerfectOutputRouter.get().formatSignalPathBadge(routingState, decision)
        _spatialDecision.value = decision

        if (isDsdOrDoP && routingState.dsdSafetyAction == DsdSafetyAction.FORCE_PCM_DECIMATION) {
            android.util.Log.i("MusicPlayer", "DSD/DoP safety lock engaged: forcing safe PCM decimation on non-USB route")
        }
    }

    fun seekToQueueItem(index: Int) = onMain {
        if (index in 0 until player.mediaItemCount) {
            resolveAndPlayQueueItem(index)
        } else {
            playPendingQueueItem(index, _state.value)
        }
    }
    fun previous() = onMain {
        PlaybackSkipCircuitBreaker.recordManualPlay()
        cancelCrossfade()
        val pendingState = _state.value
        if (player.currentPosition > 5_000) {
            player.seekTo(0)
        } else {
            val index = player.previousMediaItemIndex.takeIf { it != C.INDEX_UNSET }
                ?: previousQueueIndex(pendingState)
            index.takeIf { it != C.INDEX_UNSET }?.let {
                if (it in 0 until player.mediaItemCount) resolveAndPlayQueueItem(it)
                else playPendingQueueItem(it, pendingState)
            }
        }
    }
    fun next() = onMain {
        PlaybackSkipCircuitBreaker.recordManualPlay()
        val pendingState = _state.value
        val index = player.nextMediaItemIndex.takeIf { it != C.INDEX_UNSET }
            ?: nextQueueIndex(pendingState)
        index.takeIf { it != C.INDEX_UNSET }?.let {
            if (it in 0 until player.mediaItemCount) resolveAndPlayQueueItem(it)
            else playPendingQueueItem(it, pendingState)
        }
    }

    private fun nextQueueIndex(state: MusicPlayerState): Int {
        val queue = state.queue
        if (queue.isEmpty()) return C.INDEX_UNSET
        val start = (state.currentIndex + 1).coerceAtLeast(0)
        val ordered = if (state.shuffleEnabled) queue.indices.shuffled() else {
            (start until queue.size) + if (state.repeatMode == Player.REPEAT_MODE_ALL) (0 until start) else emptyList()
        }
        return ordered.firstOrNull {
            it != state.currentIndex && queue[it].mediaIdKey() !in unavailableMediaIds && !isBlacklisted(queue[it])
        } ?: C.INDEX_UNSET
    }

    private fun previousQueueIndex(state: MusicPlayerState): Int {
        val queue = state.queue
        if (queue.isEmpty()) return C.INDEX_UNSET
        val start = state.currentIndex - 1
        val ordered = (start downTo 0) + if (state.repeatMode == Player.REPEAT_MODE_ALL) (queue.lastIndex downTo 0) else emptyList()
        return ordered.firstOrNull { queue[it].mediaIdKey() !in unavailableMediaIds }
            ?: C.INDEX_UNSET
    }

    @MainThread
    private fun playPendingQueueItem(index: Int, pendingState: MusicPlayerState) {
        if (index !in pendingState.queue.indices) return
        if (index in 0 until player.mediaItemCount) {
            resolveAndPlayQueueItem(index)
        } else {
            startResolvedQueuePlayback(
                tracks = pendingState.queue,
                selectedIndex = index,
                startPositionMs = 0L,
                sourceLabel = pendingState.sourceLabel,
                endlessDiscover = pendingState.isEndlessQueue,
                startShuffled = pendingState.shuffleEnabled,
            )
        }
    }

    @MainThread
    private fun resolveAndPlayQueueItem(index: Int) {
        if (index !in 0 until player.mediaItemCount) {
            playPendingQueueItem(index, _state.value)
            return
        }
        var targetIndex = index
        while (targetIndex < player.mediaItemCount) {
            val candidateTrack = player.getMediaItemAt(targetIndex).toPlayableTrack()
            if (aiMusicShield.get().isAiTrack(candidateTrack.title, candidateTrack.artist, candidateTrack.album)) {
                android.util.Log.i("MusicPlayer", "Anti-AI Shield blocked & skipped: ${candidateTrack.artist} - ${candidateTrack.title}")
                targetIndex++
            } else {
                break
            }
        }
        if (targetIndex >= player.mediaItemCount) {
            player.pause()
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    error = "Blocked AI-generated track",
                )
            }
            return
        }

        cancelCrossfade()
        ensureForegroundService()
        val generation = playRequestGeneration.incrementAndGet()
        playRequest?.cancel()
        preloadJob?.cancel()
        unavailableSkipJob?.cancel()
        unavailableSkipJob = null
        val mediaItem = player.getMediaItemAt(targetIndex)
        val prepared = mediaItem.localConfiguration?.customCacheKey?.let(preparedStreams::get)
        if (mediaItem.localConfiguration?.uri?.scheme != "lastwave" && prepared?.isExpired() != true) {
            player.seekToDefaultPosition(targetIndex)
            if (player.playbackState == Player.STATE_IDLE) player.prepare()
            player.play()
            preloadNextQueueItem(targetIndex)
            return
        }

        val track = mediaItem.toPlayableTrack()
        val expectedMediaId = mediaItem.mediaId
        resolvingMediaIds[expectedMediaId] = generation
        player.pause()
        _state.update {
            it.copy(
                current = track,
                currentIndex = targetIndex,
                positionMs = 0L,
                bufferedPositionMs = 0L,
                durationMs = 0L,
                isPlaying = true,
                isBuffering = true,
                error = null,
            )
        }
        playRequest = applicationScope.launch(Dispatchers.IO) {
            try {
                val resolved = resolveTrackAudioStreamWithRetry(
                    track = track,
                    videoId = track.videoId,
                    allowLossless = expectedMediaId !in losslessBypassMediaIds,
                )
                currentCoroutineContext().ensureActive()
                withContext(Dispatchers.Main.immediate) {
                    if (generation != playRequestGeneration.get() ||
                        index !in 0 until player.mediaItemCount ||
                        player.getMediaItemAt(index).mediaId != expectedMediaId
                    ) {
                        return@withContext
                    }
                    registerPreparedStream(resolved)
                    publishResolvedQuality(resolved)
                    applyDacRoutingFor(dacRateFor(resolved))
                    logStreamEvent("queue-prepare", resolved, retry = 0)
                    cacheCurrentTrackStream(resolved)
                    player.replaceMediaItem(index, track.toMediaItem(resolved))
                    player.seekToDefaultPosition(index)
                    player.prepare()
                    player.play()
                    enrichUpcomingQueue(index)
                    extendDiscoverQueueIfNeeded(index)
                    preloadNextQueueItem(index)
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Throwable) {
                logResolutionFailure(track, "queue-resolve", 0, error)
                withContext(Dispatchers.Main.immediate) {
                    if (generation == playRequestGeneration.get()) {
                        _state.update {
                            it.copy(
                                isPlaying = false,
                                isBuffering = false,
                                error = error.message ?: "Unable to resolve audio",
                            )
                        }
                        scheduleUnavailableMediaSkip(index, expectedMediaId, generation, error, allowAutoSkip = true)
                    }
                }
            } finally {
                resolvingMediaIds.remove(expectedMediaId, generation)
            }
        }
    }

    private fun cancelPendingPlaybackResolution() {
        playRequestGeneration.incrementAndGet()
        playRequest?.cancel()
        playRequest = null
        preloadJob?.cancel()
        preloadJob = null
        currentTrackCacheJob?.cancel()
        currentTrackCacheJob = null
        unavailableSkipJob?.cancel()
        unavailableSkipJob = null
    }

    fun toggleShuffle() = setShuffleEnabled(!state.value.shuffleEnabled)

    fun setShuffleEnabled(enabled: Boolean) = onMain {
        if (player.shuffleModeEnabled == enabled) return@onMain
        cancelCrossfade()
        player.shuffleModeEnabled = enabled
        preloadNextQueueItem(player.currentMediaItemIndex)
        _state.update { it.copy(shuffleEnabled = enabled) }
        persistPlaybackSession()
    }

    fun cycleRepeatMode() = setRepeatMode(
        when (state.value.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        },
    )

    fun setRepeatMode(mode: Int) = onMain {
        val supportedMode = when (mode) {
            Player.REPEAT_MODE_ONE, Player.REPEAT_MODE_ALL -> mode
            else -> Player.REPEAT_MODE_OFF
        }
        if (rememberRepeatMode) {
            applicationScope.launch { settingsPreferences.setPermanentRepeatMode(supportedMode) }
        }
        if (player.repeatMode == supportedMode) return@onMain
        player.repeatMode = supportedMode
        _state.update { it.copy(repeatMode = supportedMode) }
        persistPlaybackSession()
    }
    fun setPlaybackSpeed(speed: Float) = setPlaybackSpeedImpl(speed)
    fun setSpatialAudio(enabled: Boolean, roomSize: Float = 0.6f, damping: Float = 0.5f, haasDelayMs: Float = 18.0f, widthRatio: Float = 1.3f) = setSpatialAudioImpl(enabled, roomSize, damping, haasDelayMs, widthRatio)
    fun setVocalRemover(enabled: Boolean, strength: Float = 0.85f) = setVocalRemoverImpl(enabled, strength)
    fun getAudioMeters(outputMeters: FloatArray = FloatArray(4)): FloatArray = getAudioMetersImpl(outputMeters)
    fun setMbcPreset(presetId: Int) = setMbcPresetImpl(presetId)
    fun setStereoBalance(balance: Float) = setStereoBalanceImpl(balance)
    fun setMonoDownmix(enabled: Boolean) = setMonoDownmixImpl(enabled)
    fun setHearingGuardLimitDb(limitDb: Float) = setHearingGuardLimitDbImpl(limitDb)
    fun setCorrectionEqBands(gainsDb: FloatArray) = setCorrectionEqBandsImpl(gainsDb)
    fun setLiveprogGainDb(gainDb: Float) = setLiveprogGainDbImpl(gainDb)
    fun setCrossfeedPreset(presetId: Int) = setCrossfeedPresetImpl(presetId)
    fun applyAutoTunedRouting(profile: com.lastwave.app.audio.AutoHardwareAudioTuner.HardwareAudioProfile) = applyAutoTunedRoutingImpl(profile)
    fun setSlowedReverb(enabled: Boolean) = setSlowedReverbImpl(enabled)
    fun insertAfterLatest(tracks: List<PlayableTrack>) = insertAfterLatestImpl(tracks)
    fun startFlowEndlessQueue(tracks: List<PlayableTrack>, fallback: List<PlayableTrack> = emptyList()) = startFlowEndlessQueueImpl(tracks, fallback)
    fun setRepeatN(count: Int) = setRepeatNImpl(count)
    fun setLoopA(posMs: Long?) = setLoopAImpl(posMs)
    fun setLoopB(posMs: Long?) = setLoopBImpl(posMs)
    fun clearABLoop() = clearABLoopImpl()
    fun setSoftwareVolume(vol: Float) = setSoftwareVolumeImpl(vol)
    fun getAudioCacheUsageMb(): Long = getAudioCacheUsageMbImpl()
    fun clearAudioCache() = clearAudioCacheImpl()
    fun setBitcrusher(enabled: Boolean, bits: Int = 10, downsampleFactor: Int = 4) = setBitcrusherImpl(enabled, bits, downsampleFactor)
    fun setSurroundVirtualizer(enabled: Boolean, strength: Int = 800) = setSurroundVirtualizerImpl(enabled, strength)
    fun setHotCue(index: Int) = setHotCueImpl(index)
    fun jumpToHotCue(index: Int) = jumpToHotCueImpl(index)
    fun clearHotCue(index: Int) = clearHotCueImpl(index)
    fun startPhraseLoop(bars: Int, bpm: Float) = startPhraseLoopImpl(bars, bpm)
    fun exitLoop() = exitLoopImpl()
    fun updateCurrentTrackMetadata(newTitle: String, newArtist: String, newAlbum: String) = updateCurrentTrackMetadataImpl(newTitle, newArtist, newAlbum)
    fun nudgePlayback(forward: Boolean) = nudgePlaybackImpl(forward)
    fun setChannelBalance(pan: Float) = setChannelBalanceImpl(pan)
    fun setConvolutionParams(
        preDelayMs: Float,
        tailTrimPercent: Float,
        stereoWidth: Float,
        lowCutHz: Float,
        highCutHz: Float
    ) = setConvolutionParamsImpl(preDelayMs, tailTrimPercent, stereoWidth, lowCutHz, highCutHz)
    fun setDecoupledSpeedAndPitch(speed: Float, pitchSemitones: Float) = setDecoupledSpeedAndPitchImpl(speed, pitchSemitones)
    fun setPlaybackPitch(semitones: Float) = setPlaybackPitchImpl(semitones)
    fun isBlacklisted(track: PlayableTrack): Boolean = isBlacklistedImpl(track)
    fun cycleSpeed() = cycleSpeedImpl()
    fun cycleSleepTimer() = cycleSleepTimerImpl()
    fun setSleepTimerMinutes(minutes: Int) = setSleepTimerMinutesImpl(minutes)
    fun setSleepTimerTracks(tracks: Int) = setSleepTimerTracksImpl(tracks)
    fun setSleepTimerAfterCurrentTrack() = setSleepTimerTracks(1)
    fun clearSleepTimer() = clearSleepTimerImpl()


    fun clearUpcoming() = onMain {
        cancelCrossfade()
        disableDiscoverQueue()
        disableRadioQueue()
        val current = player.currentMediaItemIndex
        if (current >= 0 && current + 1 < player.mediaItemCount) {
            val snapshot = _state.value.queue
            val removed = if (current + 1 < snapshot.size) snapshot.subList(current + 1, snapshot.size).toList() else emptyList()
            _lastClearedUpcoming.value = removed
            player.removeMediaItems(current + 1, player.mediaItemCount)
        }
    }

    fun undoClearUpcoming() = onMain {
        val toRestore = _lastClearedUpcoming.value
        if (toRestore.isEmpty()) return@onMain
        _lastClearedUpcoming.value = emptyList()
        val items = toRestore.map { it.toMediaItem() }
        val insertAt = (player.currentMediaItemIndex.coerceAtLeast(0) + 1).coerceAtMost(player.mediaItemCount)
        player.addMediaItems(insertAt, items)
        refresh(player)
    }

    fun deduplicateUpcomingQueue() = onMain {
        val snapshot = _state.value
        val (deduped, removedCount) = MusicPlayerQueueOps.deduplicateUpcoming(snapshot.queue, snapshot.currentIndex)
        _lastDedupedCount.value = removedCount
        if (removedCount <= 0) return@onMain
        val cur = snapshot.currentIndex.coerceAtLeast(0)
        if (cur + 1 < player.mediaItemCount) {
            player.removeMediaItems(cur + 1, player.mediaItemCount)
        }
        val upcoming = if (cur + 1 < deduped.size) deduped.subList(cur + 1, deduped.size) else emptyList()
        if (upcoming.isNotEmpty()) {
            player.addMediaItems(cur + 1, upcoming.map { it.toMediaItem() })
        }
        refresh(player)
    }

    fun toggleAbLoopPoint() = onMain {
        val pos = if (playerDelegate.isInitialized()) player.currentPosition.coerceAtLeast(0L) else 0L
        val dur = if (playerDelegate.isInitialized()) player.duration.coerceAtLeast(0L) else _state.value.durationMs
        _abLoopState.value = AbLoopController.resolveNextTap(pos, dur, _abLoopState.value)
    }

    fun clearAbLoopState() {
        _abLoopState.value = AbLoopState()
    }

    fun setSleepShakeToExtend(enabled: Boolean) {
        sleepShakeToExtend = enabled
        applicationScope.launch { settingsPreferences.setSleepShakeToExtend(enabled) }
    }

    fun setPauseOnFaceDownPocket(enabled: Boolean) {
        pauseOnFaceDownPocket = enabled
        applicationScope.launch { settingsPreferences.setPauseOnFaceDownPocket(enabled) }
    }

    fun saveLyricSyncOffset(trackId: String, offsetMs: Long) {
        applicationScope.launch { settingsPreferences.saveLyricSyncOffsetForTrack(trackId, offsetMs) }
    }
    /**
     * Stops playback and tears down the service.
     *
     * @param clearSession When true (the default — matches every existing
     *   caller's prior behavior), the persisted queue/track in
     *   SharedPreferences is wiped along with the in-memory state, so the
     *   next launch starts with no player. Pass false when the stop is
     *   incidental (e.g. the task was swiped from Recents while nothing was
     *   playing) and the last session should still be restorable the next
     *   time the app opens.
     */
    fun stopAndClear(clearSession: Boolean = true) = onMain {
        cancelCrossfade()
        resolutionRequests.values.forEach { it.second.cancel() }
        resolutionRequests.clear()
        cancelPendingPlaybackResolution()
        queueEnrichmentJob?.cancel()
        disableDiscoverQueue()
        disableRadioQueue()
        unavailableSkipJob?.cancel()
        sleepTimerDeadlineMs = null
        sleepTimerStep = 0
        sleepTimerRemainingTracks = null
        player.stop()
        player.clearMediaItems()
        preparedStreams.clear()
        _state.value = MusicPlayerState()
        if (clearSession) clearPersistedPlaybackSession()
        val _ = runCatching {
            if (noisyReceiverRegistered) {
                appContext.unregisterReceiver(becomingNoisyReceiver)
                noisyReceiverRegistered = false
            }
        }
        audioDeviceCallback?.let { cb ->
            val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            val _ = runCatching { am?.unregisterAudioDeviceCallback(cb) }
            audioDeviceCallback = null
        }
        audioFocusRequest?.let { req ->
            val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            val _ = runCatching { am?.abandonAudioFocusRequest(req) }
            audioFocusRequest = null
        }
        sleepTimerSensorController.release()
        appContext.stopService(Intent(appContext, MusicPlaybackService::class.java))
    }

    private fun applySavedOutputProfileIfEnabled(type: AudioOutputType) {
        val misc = cachedMiscSettings
        if (!misc.autoSwitchOutputProfile) return
        val profiles = AudioOutputProfileManager.decodeProfiles(misc.outputProfilesJson)
        val profile = profiles[type] ?: return
        applicationScope.launch(Dispatchers.IO) {
            if (profile.eqGainsDb.size == NativeAudioEngine.EQUALIZER_BAND_COUNT) {
                nativeAudioEngine.get().setEqualizer(true, profile.preampCeilingDb, profile.eqGainsDb.toFloatArray())
            }
            nativeAudioEngine.get().setCrossfeed(profile.crossfeedEnabled)
            bassHapticsEnabled = profile.bassHapticsEnabled
        }
    }

    private fun silenceDbToLinearShortThreshold(db: Float): Short {
        val safeDb = db.coerceIn(-50f, -30f)
        val linear = Math.pow(10.0, safeDb.toDouble() / 20.0)
        return (linear * Short.MAX_VALUE.toDouble()).toInt().coerceIn(1, Short.MAX_VALUE.toInt()).toShort()
    }
    fun removeQueueItem(index: Int) = onMain {
        cancelCrossfade()
        if (index in 0 until player.mediaItemCount) player.removeMediaItem(index)
    }
    fun moveQueueItem(fromIndex: Int, toIndex: Int) = onMain {
        if (fromIndex == toIndex) return@onMain
        if (fromIndex in 0 until player.mediaItemCount && toIndex in 0 until player.mediaItemCount) {
            player.moveMediaItem(fromIndex, toIndex)
        }
    }
    fun clearError() = _state.update { it.copy(error = null) }
    fun retry() = onMain {
        val snapshot = _state.value
        val currentTrack = snapshot.current ?: return@onMain
        val queue = snapshot.queue.ifEmpty { listOf(currentTrack) }
        unavailableMediaIds.clear()
        errorRetryCount = 0
        resolutionRequests.clear()
        startResolvedQueuePlayback(
            tracks = queue,
            selectedIndex = snapshot.currentIndex.coerceIn(queue.indices),
            startPositionMs = snapshot.positionMs,
            sourceLabel = snapshot.sourceLabel,
            endlessDiscover = snapshot.isEndlessQueue,
            startShuffled = snapshot.shuffleEnabled,
        )
    }

    /**
     * Keeps Last.fm's canonical display naming while attaching the exact
     * YouTube Music identity, album and high-resolution catalog artwork.
     */
    internal suspend fun matchMetadata(track: PlayableTrack): PlayableTrack {
        if (!track.videoId.isNullOrBlank() && !track.artworkUrl.isNullOrBlank()) return track
        track.videoId?.takeIf(String::isNotBlank)?.let { videoId ->
            return track.copy(
                artworkUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
            )
        }
        val match = innerTube.findBestMatch(track.title, track.artist, prefetchStreams = false)
        return track.copy(
            title = track.title.ifBlank { match.title },
            artist = track.artist.ifBlank { match.artist },
            album = track.album?.takeIf(String::isNotBlank) ?: match.album,
            artworkUrl = match.artworkUrl?.takeIf(String::isNotBlank)
                ?: track.artworkUrl?.takeIf(String::isNotBlank),
            videoId = track.videoId ?: match.videoId,
        )
    }

    internal fun warmArtwork(track: PlayableTrack) {
        val url = track.withYoutubeArtwork().artworkUrl?.takeIf(String::isNotBlank) ?: return
        appContext.imageLoader.enqueue(ImageRequest.Builder(appContext).data(url).size(512).build())
    }

    @MainThread
    private fun scheduleUnavailableMediaSkip(
        failedIndex: Int,
        failedMediaId: String?,
        expectedGeneration: Long = playRequestGeneration.get(),
        failure: Throwable,
        allowAutoSkip: Boolean = true,
    ) {
        if (failure is CancellationException || expectedGeneration != playRequestGeneration.get()) return
        if (!allowAutoSkip || !PlaybackSkipCircuitBreaker.shouldAllowSkip()) {
            player.pause()
            _state.update { it.copy(isPlaying = false, isBuffering = false, error = "Multiple tracks unavailable. Playback paused.") }
            return
        }
        if (failedIndex == C.INDEX_UNSET || failedMediaId == null) return
        unavailableSkipJob?.cancel()
        unavailableSkipJob = applicationScope.launch(Dispatchers.Main.immediate) {
            yield()
            val snapshot = _state.value
            val hasTimeline = !player.currentTimeline.isEmpty
            val failedItemStillQueued = if (hasTimeline) {
                failedIndex in 0 until player.mediaItemCount && player.getMediaItemAt(failedIndex).mediaId == failedMediaId
            } else {
                snapshot.queue.getOrNull(failedIndex)?.mediaIdKey() == failedMediaId
            }
            if (expectedGeneration != playRequestGeneration.get() ||
                !failedItemStillQueued || _state.value.currentIndex != failedIndex || player.isPlaying
            ) {
                unavailableSkipJob = null
                return@launch
            }

            // A resolver or Media3 load has completed with a failure; advance
            // only while the same failed item is still selected.
            unavailableMediaIds += failedMediaId
            if (!hasTimeline) {
                unavailableSkipJob = null
                val nextIndex = nextQueueIndex(snapshot)
                if (nextIndex == C.INDEX_UNSET) {
                    player.stop()
                    _state.update { it.copy(isPlaying = false, isBuffering = false, error = "Track unavailable") }
                } else {
                    playPendingQueueItem(nextIndex, snapshot)
                }
                return@launch
            }
            val timeline = player.currentTimeline
            val repeatMode = if (player.repeatMode == Player.REPEAT_MODE_ALL) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
            var nextIndex = timeline.getNextWindowIndex(failedIndex, repeatMode, player.shuffleModeEnabled)
            var visited = 0
            while (nextIndex != C.INDEX_UNSET && visited < player.mediaItemCount) {
                if (nextIndex == failedIndex) {
                    nextIndex = C.INDEX_UNSET
                    break
                }
                if (player.getMediaItemAt(nextIndex).mediaId !in unavailableMediaIds) break
                nextIndex = timeline.getNextWindowIndex(nextIndex, repeatMode, player.shuffleModeEnabled)
                visited++
            }
            if (visited >= player.mediaItemCount) nextIndex = C.INDEX_UNSET
            unavailableSkipJob = null
            if (nextIndex == C.INDEX_UNSET) {
                player.stop()
                _state.update {
                    it.copy(isPlaying = false, isBuffering = false, error = "Track unavailable")
                }
                return@launch
            }
            ensureForegroundService()
            _state.update { it.copy(error = null, isBuffering = true) }
            resolveAndPlayQueueItem(nextIndex)
        }
    }

    internal fun onMain(action: () -> Unit) {
        applicationScope.launch(Dispatchers.Main.immediate) { action() }
    }

    data class ResolvedStream(
        val url: String,
        val mimeType: String,
        val bitrateKbps: Int?,
        val audioCodec: String?,
        val cacheKey: String,
        val requestHeaders: Map<String, String> = emptyMap(),
        val isLossless: Boolean = false,
        val bitDepth: Int? = null,
        val samplingRateKHz: Double? = null,
        val youtubeCandidate: YouTubeAudioStream? = null,
        val durationMs: Long? = null,
        /** Provider chunk descriptor; when set, playback is DASH+Widevine. */
        val segmentedDrm: com.lastwave.app.data.plugin.SegmentedStreamDescriptor? = null,
    )

    private fun isNetworkException(error: Throwable): Boolean {
        var cause: Throwable? = error
        while (cause != null) {
            if (cause is java.net.UnknownHostException ||
                cause is java.net.ConnectException ||
                cause is java.net.SocketTimeoutException ||
                cause is java.net.NoRouteToHostException ||
                (cause is java.io.IOException && cause.message?.contains("Unable to resolve host", ignoreCase = true) == true)
            ) {
                return true
            }
            cause = cause.cause
        }
        return false
    }

    internal fun cleanTrackTitle(raw: String): String =
        MusicPlayerQueueOps.cleanTrackTitle(raw)

    internal fun cleanTrackArtist(raw: String): String =
        MusicPlayerQueueOps.cleanTrackArtist(raw)

    internal fun sanitizeFilename(title: String): String =
        MusicPlayerQueueOps.sanitizeFilename(title)


    private fun ensureForegroundService() {
        val intent = Intent(appContext, MusicPlaybackService::class.java)
        // Background-start restrictions (Android 12+) can reject this when
        // playback is triggered from widget/tile paths — that must never take
        // the app down; playback simply continues without foreground priority.
        runCatching {
            appContext.startForegroundService(intent)
        }.onFailure {
            android.util.Log.w("MusicPlayer", "Foreground service start rejected", it)
        }
    }

    private fun restorePlaybackSession(): Boolean {
        val raw = playbackPreferences.getString(PLAYBACK_SESSION_KEY, null) ?: return false
        val session = runCatching {
            persistenceJson.decodeFromString<PersistedPlaybackSession>(raw)
        }.getOrElse {
            clearPersistedPlaybackSession()
            return false
        }
        val restoredQueue = session.queue
            .filter { it.title.isNotBlank() && it.artist.isNotBlank() }
            .map {
                val isLocal = it.playbackUrl?.let { url ->
                    url.startsWith("/") || url.startsWith("content://") || url.startsWith("file://")
                } == true
                if (isLocal) it else it.copy(playbackUrl = null, playbackMimeType = null)
            }
        if (restoredQueue.isEmpty()) {
            clearPersistedPlaybackSession()
            return false
        }
        val restoredIndex = session.currentIndex.coerceIn(restoredQueue.indices)
        discoverQueueActive = session.isEndlessQueue && session.sourceLabel == "Discover"
        radioQueueActive = session.isEndlessQueue && session.sourceLabel != "Discover"
        _state.value = MusicPlayerState(
            current = restoredQueue[restoredIndex],
            queue = restoredQueue,
            currentIndex = restoredIndex,
            sourceLabel = session.sourceLabel,
            isEndlessQueue = session.isEndlessQueue,
            positionMs = session.positionMs.coerceAtLeast(0),
            shuffleEnabled = session.shuffleEnabled,
            repeatMode = session.repeatMode,
            speed = session.speed,
        )
        pendingRestoredSession = session.copy(
            queue = restoredQueue,
            currentIndex = restoredIndex,
        )
        return true
    }

    private fun isExplicitlyUnplayableFailure(error: Throwable): Boolean =
        error.causeChain().filterIsInstance<java.io.IOException>().firstOrNull() is ConfirmedUnplayableMediaException

    internal fun isUnsupportedMediaFailure(error: Throwable): Boolean =
        error.causeChain().filterIsInstance<PlaybackException>().any {
            it.errorCode in PERMANENT_PLAYBACK_ERROR_CODES
        }

    internal fun Throwable.causeChain(): Sequence<Throwable> =
        generateSequence(this) { it.cause }.take(12)

    internal fun persistPlaybackSession() {
        val snapshot = _state.value
        val sourceQueue = snapshot.queue.ifEmpty {
            snapshot.current?.let(::listOf).orEmpty()
        }
        if (sourceQueue.isEmpty()) {
            clearPersistedPlaybackSession()
            return
        }
        val sourceIndex = snapshot.currentIndex.coerceIn(sourceQueue.indices)
        val startIndex = (sourceIndex - RESTORED_PREVIOUS_TRACKS).coerceAtLeast(0)
        val endIndex = minOf(sourceQueue.size, startIndex + MAX_PERSISTED_QUEUE_SIZE)
        val persistedQueue = sourceQueue.subList(startIndex, endIndex).map {
            val isLocal = it.playbackUrl?.let { url ->
                url.startsWith("/") || url.startsWith("content://") || url.startsWith("file://")
            } == true
            if (isLocal) it else it.copy(playbackUrl = null, playbackMimeType = null)
        }
        val persistedIndex = sourceIndex - startIndex
        val signature = buildString {
            append(persistedQueue.size).append('|')
            append(persistedIndex).append('|')
            append(persistedQueue[persistedIndex].queueKey()).append('|')
            append(snapshot.positionMs / POSITION_PERSIST_INTERVAL_MS).append('|')
            append(snapshot.sourceLabel).append('|')
            append(snapshot.isEndlessQueue).append('|')
            append(snapshot.shuffleEnabled).append('|')
            append(snapshot.repeatMode).append('|')
            append(snapshot.speed)
        }
        if (signature == lastPersistedSignature) return
        val session = PersistedPlaybackSession(
            queue = persistedQueue,
            currentIndex = persistedIndex,
            positionMs = snapshot.positionMs.coerceAtLeast(0),
            sourceLabel = snapshot.sourceLabel,
            isEndlessQueue = snapshot.isEndlessQueue,
            shuffleEnabled = snapshot.shuffleEnabled,
            repeatMode = snapshot.repeatMode,
            speed = snapshot.speed,
        )
        lastPersistedSignature = signature
        val generation = ++persistenceGeneration
        playbackPersistenceJob?.cancel()
        playbackPersistenceJob = applicationScope.launch(Dispatchers.IO) {
            val encoded = runCatching { persistenceJson.encodeToString(session) }.getOrNull()
                ?: return@launch
            synchronized(playbackPersistenceLock) {
                if (generation == persistenceGeneration) {
                    playbackPreferences.edit().putString(PLAYBACK_SESSION_KEY, encoded).apply()
                }
            }
        }
    }

    private fun clearPersistedPlaybackSession() {
        pendingRestoredSession = null
        persistenceGeneration++
        playbackPersistenceJob?.cancel()
        playbackPersistenceJob = null
        lastPersistedSignature = ""
        synchronized(playbackPersistenceLock) {
            playbackPreferences.edit().remove(PLAYBACK_SESSION_KEY).apply()
        }
    }


    @MainThread
    internal fun refresh(player: Player) {
        
        val previous = _state.value
        val selectedMediaId = previous.current?.mediaIdKey()
        val selectionIsResolving = selectedMediaId != null &&
            resolvingMediaIds[selectedMediaId] == playRequestGeneration.get()
        if ((selectionIsResolving || unavailableSkipJob?.isActive == true) &&
            (player.currentMediaItemIndex != previous.currentIndex || player.currentMediaItem?.mediaId != selectedMediaId)
        ) return
        val queue = (0 until player.mediaItemCount).map { player.getMediaItemAt(it).toPlayableTrack() }
        val current = player.currentMediaItem?.toPlayableTrack()
        if (queue.isEmpty() && current == null && previous.current != null) {
            // ExoPlayer briefly reports an empty timeline while a selected
            // track is being resolved. Keep the logical queue available for
            // transport controls until the new timeline is installed.
            return
        }
        val sameTrack = current?.let { it.title == previous.current?.title && it.artist == previous.current?.artist } == true ||
            (current?.videoId != null && current.videoId == previous.current?.videoId)
        val isBuffering = player.playbackState == Player.STATE_BUFFERING ||
            (player.playWhenReady && player.playbackState == Player.STATE_IDLE && player.mediaItemCount > 0)
        val dur = player.duration.takeIf { it > 0 } ?: 0L
        val rawPos = player.currentPosition.coerceAtLeast(0)
        val pos = if (dur > 0) rawPos.coerceIn(0L, dur) else rawPos
        _state.value = MusicPlayerState(
            current = current,
            queue = queue,
            currentIndex = player.currentMediaItemIndex.takeIf { player.mediaItemCount > 0 } ?: -1,
            sourceLabel = previous.sourceLabel,
            isEndlessQueue = discoverQueueActive || radioQueueActive,
            isPlaying = player.isPlaying,
            isBuffering = isBuffering,
            positionMs = pos,
            bufferedPositionMs = player.bufferedPosition.coerceAtLeast(0),
            durationMs = dur,
            shuffleEnabled = player.shuffleModeEnabled,
            repeatMode = player.repeatMode,
            speed = player.playbackParameters.speed,
            bitrateKbps = previous.bitrateKbps.takeIf { sameTrack },
            audioCodec = previous.audioCodec.takeIf { sameTrack },
            isLossless = previous.isLossless && sameTrack,
            bitDepth = previous.bitDepth.takeIf { sameTrack },
            samplingRateKHz = previous.samplingRateKHz.takeIf { sameTrack },
            sleepTimerRemainingMs = sleepTimerDeadlineMs?.minus(SystemClock.elapsedRealtime())?.coerceAtLeast(0),
            sleepTimerRemainingTracks = sleepTimerRemainingTracks,
            error = if (player.isPlaying) null else previous.error,
        )
        persistPlaybackSession()
        updateSignalPath()
    }

    internal companion object {
        const val DISCOVER_QUEUE_BATCH_SIZE = 16
        const val DISCOVER_QUEUE_REFILL_THRESHOLD = 8
        const val RADIO_QUEUE_BATCH_SIZE = 25
        const val RADIO_QUEUE_REFILL_THRESHOLD = 6
        const val POSITION_PERSIST_INTERVAL_MS = 5_000L
        const val MAX_PERSISTED_QUEUE_SIZE = 200
        const val RESTORED_PREVIOUS_TRACKS = 50
        const val PLAYBACK_PREFERENCES_NAME = "lastwave_playback_session"
        const val PLAYBACK_SESSION_KEY = "active_session"
        /** Ticker-driven session persistence cadence (explicit state changes persist immediately). */
        const val TICKER_PERSIST_INTERVAL_MS = 2_000L
        /** Signal-path report + stream-health sampling cadence while playing. */
        const val SIGNAL_PATH_TICK_MS = 1_000L
        const val MAX_PLAYBACK_RETRIES = 3
        const val PLAYBACK_RETRY_BASE_DELAY_MS = 350L
        const val PLAYBACK_RETRY_JITTER_MS = 250L
        const val MEDIA_STREAM_CACHE_BYTES = 64L * 1024 * 1024
        const val NEXT_TRACK_PREFETCH_BYTES = 1L * 1024 * 1024
        const val NEXT_TRACK_PREFETCH_DELAY_MS = 500L
        /** Delayed start keeps current-track caching off the startup path. */
        const val CURRENT_TRACK_CACHE_START_DELAY_MS = 2_000L
        /** Bounded windows: progressive ahead-cache, never a full predownload. */
        const val CURRENT_TRACK_CACHE_CHUNK_BYTES = 2L * 1024 * 1024
        const val CURRENT_TRACK_CACHE_CHUNK_DELAY_MS = 500L
        /** Safety cap so one hi-res FLAC cannot fill the whole stream cache. */
        const val CURRENT_TRACK_CACHE_MAX_BYTES = 48L * 1024 * 1024
        const val CURRENT_TRACK_CACHE_MAX_SKIP_WINDOWS = 64
        const val MAX_PREPARED_STREAMS = 256
        const val RESOLVED_URL_EXPIRY_MARGIN_MS = 2 * 60 * 1000L
        /** Module lookups must never stall the YouTube fallback behind them. */
        const val MODULE_RESOLVE_TIMEOUT_MS = 12_000L
        /** Offline license renewal attempt before giving up to streaming. */
        const val OFFLINE_LICENSE_RENEW_TIMEOUT_MS = 8_000L
        val PERMANENT_PLAYBACK_ERROR_CODES = setOf(
            PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
            PlaybackException.ERROR_CODE_IO_NO_PERMISSION,
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
        )
        val SLEEP_TIMER_MINUTES = intArrayOf(0, 15, 30, 60)
    }
}


