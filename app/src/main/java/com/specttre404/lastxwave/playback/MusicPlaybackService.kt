package com.specttre404.lastxwave.playback

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.PowerManager
import android.os.SystemClock
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.PlaybackState as PlatformPlaybackState
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.support.v4.media.MediaBrowserCompat
import android.support.v4.media.MediaDescriptionCompat
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import android.view.View
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.drawable.toBitmap
import androidx.media.MediaBrowserServiceCompat
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.specttre404.lastxwave.MainActivity
import com.specttre404.lastxwave.R
import com.specttre404.lastxwave.data.local.ScrobblerPreferences
import com.specttre404.lastxwave.data.local.ScrobblerSettings
import com.specttre404.lastxwave.data.repository.ScrobbleRepository
import com.specttre404.lastxwave.data.repository.ThemeRepository
import com.specttre404.lastxwave.service.ScrobbleDebugLog
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

private val TOPIC_SUFFIX_REGEX = Regex("""(?i)\s*-\s*topic$""")
private val VEVO_SUFFIX_REGEX = Regex("""(?i)\s*vevo$""")
private val TITLE_SUFFIX_REGEX = Regex(
    """(?i)\s*[\(\[](official\s*(music\s*)?video|official\s*audio|visualizer|audio|lyric\s*video|lyrics|hd|4k|remastered|hq)[\)\]]""",
)

private data class CleanTrackMetadata(val title: String, val artist: String)

private fun sameServiceState(previous: MusicPlayerState, current: MusicPlayerState): Boolean =
    previous.current == current.current &&
        previous.queue == current.queue &&
        previous.currentIndex == current.currentIndex &&
        previous.isPlaying == current.isPlaying &&
        previous.isBuffering == current.isBuffering &&
        previous.durationMs == current.durationMs &&
        previous.speed == current.speed &&
        previous.shuffleEnabled == current.shuffleEnabled &&
        previous.repeatMode == current.repeatMode &&
        (previous.isPlaying || current.isPlaying || previous.positionMs == current.positionMs)

/**
 * Foreground playback host and standard Android MediaSession bridge. It
 * gives the singleton player lock-screen, notification, headset, Bluetooth
 * and external hardware controls without requiring notification-listener
 * access.
 */
@AndroidEntryPoint
class MusicPlaybackService : MediaBrowserServiceCompat() {
    @Inject lateinit var musicPlayer: MusicPlayer
    @Inject lateinit var scrobbleRepository: ScrobbleRepository
    @Inject lateinit var scrobblerPreferences: ScrobblerPreferences
    @Inject lateinit var debugLog: ScrobbleDebugLog
    @Inject lateinit var themeRepository: ThemeRepository
    @Inject lateinit var artworkRepository: com.specttre404.lastxwave.data.artwork.ArtworkRepository
    @Inject lateinit var settingsPreferences: com.specttre404.lastxwave.data.local.SettingsPreferences
    @Inject lateinit var playlistRepository: com.specttre404.lastxwave.data.playlist.PlaylistRepository
    @Inject lateinit var likedSongsManager: com.specttre404.lastxwave.data.playlist.LikedSongsManager
    @Inject lateinit var displaySleepPowerGuard: com.specttre404.lastxwave.playback.power.DisplaySleepPowerGuard

    @Volatile private var isCurrentTrackLiked = false
    @Volatile private var lastPublishedPosMs = 0L
    @Volatile private var lastPublishedTimeMs = 0L
    @Volatile private var lastPublishedPlaying = false
    @Volatile private var lastPublishedSpeed = 1f

    // SupervisorJob stops sibling failure propagation; the handler below
    // additionally stops an unexpected exception in any fire-and-forget
    // launch (scrobble, artwork, notification publish) from reaching the
    // default handler and killing the whole process mid-playback.
    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.Main.immediate +
            CoroutineExceptionHandler { _, error ->
                android.util.Log.e("MusicPlaybackService", "Suppressed playback service coroutine failure", error)
            },
    )
    // A handful of ROMs ship broken or deliberately crippled media-session
    // stacks where constructing a MediaSession or MediaController throws, or
    // the binder calls fail at runtime. Audio playback itself never depends
    // on either handle, so they stay nullable and every use degrades to
    // notification-only transport controls instead of crashing the service.
    private var mediaSession: MediaSessionCompat? = null
    private var platformSessionToken: MediaSession.Token? = null
    private var ownController: MediaController? = null
    private var settings = ScrobblerSettings()
    private var detectorJob: Job? = null
    private var detectedKey = ""
    private var nowPlayingAnnouncedKey = ""
    @Volatile private var nowPlayingInFlight = false
    private var accumulatedMs = 0L
    private var lastPositionMs = 0L
    private var startedAtEpochSec = 0L
    private var submissionAttempted = false
    private var retryCount = 0
    private var pendingPreviousTrack: PlayableTrack? = null
    private var pendingPreviousStartedAt: Long = 0L
    private var cleanedSourceTitle = ""
    private var cleanedSourceArtist = ""
    private var cleanedMetadata = CleanTrackMetadata("", "")
    private var artworkJob: Job? = null
    private var shakeDetector: ShakeDetector? = null
    private var artworkUrl: String? = null
    private var artworkBitmap: Bitmap? = null
    private val headsetTapCounter = com.specttre404.lastxwave.playback.MediaButtonTapCounter()
    private var notificationSignature = ""
    private var systemStateSignature = ""
    private var legacyBroadcastSignature = ""
    private var sessionQueueSignature = ""
    @Volatile private var isPlaybackForeground = false
    private var artworkRequestKey = ""
    private var notificationPalette = NotificationPalette.default()
    private var playbackWakeLock: PowerManager.WakeLock? = null
    private var playbackWifiLock: WifiManager.WifiLock? = null
    private var currentMiscSettings = com.specttre404.lastxwave.data.local.MiscSettings()

    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    // Pause visualizer shaders & FFT calculations
                    com.specttre404.lastxwave.ui.visualizer.VisualizerStateHolder.isScreenOn.value = false
                }
                Intent.ACTION_SCREEN_ON -> {
                    // Resume visualizer
                    com.specttre404.lastxwave.ui.visualizer.VisualizerStateHolder.isScreenOn.value = true
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        displaySleepPowerGuard.register()
        val screenFilter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        registerReceiver(screenStateReceiver, screenFilter)
        scope.launch {
            var activeVolumeProviderSteps = -1
            settingsPreferences.settings.collect { settings ->
                currentMiscSettings = settings
                val session = mediaSession
                if (session != null) {
                    val useDacProvider = settings.isBitPerfectEnabled && settings.hardwareVolumeSteps > 15
                    if (useDacProvider && activeVolumeProviderSteps != settings.hardwareVolumeSteps) {
                        val _ = runCatching {
                            session.setPlaybackToRemote(UsbDacVolumeController.createVolumeProvider(settings.hardwareVolumeSteps))
                            activeVolumeProviderSteps = settings.hardwareVolumeSteps
                        }
                    } else if (!useDacProvider && activeVolumeProviderSteps != -1) {
                        val _ = runCatching {
                            session.setPlaybackToLocal(android.media.AudioManager.STREAM_MUSIC)
                            activeVolumeProviderSteps = -1
                        }
                    }
                }
            }
        }
        val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
        playbackWakeLock = powerManager?.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "LastWave:PlaybackWakeLock",
        )?.apply { setReferenceCounted(false) }

        val wifiManager = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        playbackWifiLock = wifiManager?.createWifiLock(
            WifiManager.WIFI_MODE_FULL_LOW_LATENCY,
            "LastWave:PlaybackWifiLock",
        )?.apply { setReferenceCounted(false) }

        createNotificationChannel()
        runCatching {
            val session = MediaSessionCompat(this, "LastWavePlayer").apply {
                setCallback(object : MediaSessionCompat.Callback() {
                    private fun isVaultBlocked(): Boolean {
                        if (!currentMiscSettings.vaultLockAppEnabled) return false
                        return !com.specttre404.lastxwave.security.VaultBiometricLock.isScopeUnlocked(
                            scope = com.specttre404.lastxwave.security.VaultLockScope.APP_LAUNCH,
                            enabledScopes = setOf(com.specttre404.lastxwave.security.VaultLockScope.APP_LAUNCH),
                        )
                    }
    override fun onMediaButtonEvent(mediaButtonIntent: Intent?): Boolean {
                        val keyEvent = mediaButtonIntent?.let {
                            androidx.core.content.IntentCompat.getParcelableExtra(it, Intent.EXTRA_KEY_EVENT, android.view.KeyEvent::class.java)
                        }
                        if (keyEvent != null && keyEvent.action == android.view.KeyEvent.ACTION_DOWN && keyEvent.repeatCount == 0 &&
                            (keyEvent.keyCode == android.view.KeyEvent.KEYCODE_HEADSETHOOK || keyEvent.keyCode == android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                        ) {
                            val tapCount = headsetTapCounter.registerTap(android.os.SystemClock.elapsedRealtime())
                            if (tapCount >= 2) {
                                val actionId = if (tapCount == 2) currentMiscSettings.mediaButtonDoubleTapAction else currentMiscSettings.mediaButtonTripleTapAction
                                val action = com.specttre404.lastxwave.playback.MediaButtonAction.fromId(actionId)
                                when (action) {
                                    com.specttre404.lastxwave.playback.MediaButtonAction.SKIP_NEXT -> musicPlayer.next()
                                    com.specttre404.lastxwave.playback.MediaButtonAction.SPIN_BACK -> musicPlayer.previous()
                                    com.specttre404.lastxwave.playback.MediaButtonAction.JUMP_FORWARD_15S -> {
                                        val nextPos = (musicPlayer.state.value.positionMs + 15_000L).coerceAtLeast(0L)
                                        musicPlayer.seekTo(nextPos)
                                    }
                                    com.specttre404.lastxwave.playback.MediaButtonAction.HEART_BOP -> onCustomAction(ACTION_CUSTOM_LIKE, null)
                                    com.specttre404.lastxwave.playback.MediaButtonAction.DROP_BOOKMARK -> musicPlayer.dropQuickBookmark()
                                    com.specttre404.lastxwave.playback.MediaButtonAction.FLIP_GHOST -> {
                                        val next = !com.specttre404.lastxwave.security.GhostSessionPolicy.isGhostModeActive.value
                                        com.specttre404.lastxwave.security.GhostSessionPolicy.setActive(next)
                                    }
                                }
                                if (tapCount >= 3) headsetTapCounter.reset()
                                return true
                            }
                        }
                        return super.onMediaButtonEvent(mediaButtonIntent)
                    }
                    override fun onPlay() {
                        if (isVaultBlocked()) return
                        musicPlayer.resume()
                    }
                    override fun onPause() = musicPlayer.pause()
                    override fun onSkipToNext() = musicPlayer.next()
                    override fun onSkipToPrevious() = musicPlayer.previous()
                    override fun onSeekTo(pos: Long) {
                        val dur = musicPlayer.state.value.durationMs.coerceAtLeast(0L)
                        val safePos = if (dur > 0L) pos.coerceIn(0L, dur) else pos.coerceAtLeast(0L)
                        musicPlayer.seekTo(safePos)
                        systemStateSignature = ""
                        lastPublishedPosMs = safePos
                        lastPublishedTimeMs = SystemClock.elapsedRealtime()
                        publishSystemState(musicPlayer.state.value.copy(positionMs = safePos))
                    }
                    override fun onCustomAction(action: String?, extras: Bundle?) {
                        when (action) {
                            ACTION_CUSTOM_LIKE -> {
                                val track = musicPlayer.state.value.current
                                if (track != null) {
                                    scope.launch(Dispatchers.IO) {
                                        val genTrack = com.specttre404.lastxwave.data.generate.GeneratedTrack(name = track.title, artist = track.artist, artworkUrl = track.artworkUrl, url = "https://music.youtube.com/watch?v=${track.videoId}", album = track.album)
                                        val liked = likedSongsManager.toggle(genTrack)
                                        isCurrentTrackLiked = liked
                                        withContext(Dispatchers.Main.immediate) {
                                            systemStateSignature = ""
                                            publishSystemState(musicPlayer.state.value)
                                            publishNotification(musicPlayer.state.value, force = true)
                                        }
                                    }
                                }
                            }
                            ACTION_CUSTOM_SHUFFLE -> {
                                musicPlayer.toggleShuffle()
                                systemStateSignature = ""
                                publishSystemState(musicPlayer.state.value)
                            }
                            ACTION_CUSTOM_REPEAT -> {
                                musicPlayer.cycleRepeatMode()
                                systemStateSignature = ""
                                publishSystemState(musicPlayer.state.value)
                            }
                        }
                    }
                    override fun onStop() = musicPlayer.stopAndClear()
                    override fun onSkipToQueueItem(id: Long) = musicPlayer.seekToQueueItem(id.toInt())
                    override fun onSetShuffleMode(shuffleMode: Int) {
                        musicPlayer.setShuffleEnabled(shuffleMode != PlaybackStateCompat.SHUFFLE_MODE_NONE)
                    }
                    override fun onSetRepeatMode(repeatMode: Int) {
                        musicPlayer.setRepeatMode(
                            when (repeatMode) {
                                PlaybackStateCompat.REPEAT_MODE_ONE -> androidx.media3.common.Player.REPEAT_MODE_ONE
                                PlaybackStateCompat.REPEAT_MODE_ALL,
                                PlaybackStateCompat.REPEAT_MODE_GROUP -> androidx.media3.common.Player.REPEAT_MODE_ALL
                                else -> androidx.media3.common.Player.REPEAT_MODE_OFF
                            },
                        )
                    }
                    override fun onPlayFromMediaId(mediaId: String?, extras: Bundle?) {
                        if (isVaultBlocked()) return
                        if (!mediaId.isNullOrBlank()) {
                            musicPlayer.play(PlayableTrack(title = mediaId, artist = "", videoId = mediaId))
                        }
                    }
                    override fun onPlayFromSearch(query: String?, extras: Bundle?) {
                        if (isVaultBlocked()) return
                        if (!query.isNullOrBlank()) musicPlayer.resume()
                    }
                })
                setSessionActivity(openAppPendingIntent())
                // KWGT / Bluetooth / headset discovery happens while idle too:
                // publish an initial state so media buttons (and widget play
                // buttons) can wake the player before any track is queued.
                setPlaybackState(
                    PlaybackStateCompat.Builder()
                        .setActions(
                            PlaybackStateCompat.ACTION_PLAY or
                                PlaybackStateCompat.ACTION_PLAY_PAUSE or
                                PlaybackStateCompat.ACTION_PLAY_FROM_MEDIA_ID or
                                PlaybackStateCompat.ACTION_PLAY_FROM_SEARCH,
                        )
                        .setState(PlaybackStateCompat.STATE_NONE, 0, 0f)
                        .build(),
                )
                isActive = true
            }
            mediaSession = session
            sessionToken = session.sessionToken
            platformSessionToken = session.sessionToken.token as? MediaSession.Token
            ownController = platformSessionToken?.let { token -> MediaController(this, token) }
        }.onFailure { error ->
            android.util.Log.e("MusicPlaybackService", "System media integration unavailable; continuing audio-only", error)
            val _ = runCatching { mediaSession?.release() }
            mediaSession = null
            platformSessionToken = null
            ownController = null
        }
        notificationPalette = NotificationPalette.from(themeRepository.uiState.value.colorScheme)
        scope.launch { scrobblerPreferences.settings.collect { settings = it } }
        scope.launch {
            themeRepository.uiState.collectLatest { theme ->
                val newPalette = NotificationPalette.from(theme.colorScheme)
                // Only force a notification rebuild when the palette actually
                // changed — unrelated DataStore settings also flow through this
                // state and used to trigger pointless notification rebuilds.
                if (newPalette != notificationPalette) {
                    notificationPalette = newPalette
                    notificationSignature = ""
                    publishNotification(musicPlayer.state.value, force = true)
                }
            }
        }
        scope.launch {
            settingsPreferences.settings.collectLatest { miscSettings ->
                if (miscSettings.shakeToSkipEnabled) {
                    if (shakeDetector == null) {
                        shakeDetector = ShakeDetector(this@MusicPlaybackService) {
                            if (musicPlayer.state.value.isPlaying) {
                                musicPlayer.next()
                            }
                        }
                    }
                    shakeDetector?.start()
                } else {
                    shakeDetector?.stop()
                    shakeDetector = null
                }
            }
        }
        scope.launch {
            musicPlayer.state
                // Position/buffer ticks arrive about 16 times per second for
                // the seek bar. Notification, widget and MediaSession chrome
                // do not need that cadence; Android extrapolates a playing
                // position from the published speed. Filter those ticks before
                // doing string work, artwork lookup and binder-state checks.
                .distinctUntilChanged(::sameServiceState)
                .collect { state ->
                    updateWakeLocks(state)
                    requestArtwork(state.current)
                    publishSystemState(state)
                    publishNotification(state)
                    detectTransition(state)
                }
        }
        scope.launch {
            artworkRepository.resolved.collect { map ->
                val current = musicPlayer.state.value.current ?: return@collect
                val key = com.specttre404.lastxwave.data.artwork.ArtworkNormalizer.cacheKey(current.title, current.artist)
                val resolvedUrl = map[key]
                if (!resolvedUrl.isNullOrBlank() && resolvedUrl != artworkUrl) {
                    fetchArtwork(resolvedUrl)
                }
            }
        }
        scope.launch {
            kotlinx.coroutines.flow.combine(
                musicPlayer.state.map { it.current }.distinctUntilChanged(),
                likedSongsManager.likedTrackKeys,
            ) { track, keys ->
                track != null && com.specttre404.lastxwave.data.generate.GeneratedTrack(
                    name = track.title,
                    artist = track.artist,
                    artworkUrl = track.artworkUrl,
                    url = "",
                ).key in keys
            }.distinctUntilChanged().collect { liked ->
                isCurrentTrackLiked = liked
                systemStateSignature = ""
                publishSystemState(musicPlayer.state.value)
                publishNotification(musicPlayer.state.value, force = true)
            }
        }
        startDetector()
    }

    override fun onGetRoot(
        clientPackageName: String,
        clientUid: Int,
        rootHints: Bundle?,
    ): BrowserRoot? {
        if (mediaSession == null) return null
        if (!isAllowedMediaClient(clientPackageName, clientUid)) return null
        return BrowserRoot("root", null)
    }

    override fun onLoadChildren(
        parentId: String,
        result: Result<List<MediaBrowserCompat.MediaItem>>,
    ) {
        if (currentMiscSettings.vaultLockAppEnabled &&
            !com.specttre404.lastxwave.security.VaultBiometricLock.isScopeUnlocked(
                scope = com.specttre404.lastxwave.security.VaultLockScope.APP_LAUNCH,
                enabledScopes = setOf(com.specttre404.lastxwave.security.VaultLockScope.APP_LAUNCH),
            )
        ) {
            result.sendResult(emptyList())
            return
        }
        result.sendResult(emptyList())
    }

    private fun isAllowedMediaClient(clientPackageName: String, clientUid: Int): Boolean = runCatching {
        if (clientUid == android.os.Process.SYSTEM_UID || clientUid == android.os.Process.myUid()) return@runCatching true
        val packages = packageManager.getPackagesForUid(clientUid)
        if (packages.isNullOrEmpty()) return@runCatching true
        packages.contains(clientPackageName)
    }.getOrDefault(true)

    /**
     * Stock Android music broadcasts (`com.android.music.metachanged` /
     * `playstatechanged` / `playbackcomplete`, plus the HTC doubles). KWGT,
     * Tasker, Zooper-style widgets and a long tail of headset/Bluetooth
     * helpers still listen for these alongside the modern MediaSession, and
     * several only list an app as a "media player" once they have seen one.
     * One ordered broadcast per track / play-state change; position ticks
     * are intentionally NOT rebroadcast.
     */
    private fun broadcastLegacyState(state: MusicPlayerState) {
        val track = state.current
        val playing = state.isPlaying
        val signature = "${track?.title}|${track?.artist}|${track?.album}|$playing"
        if (signature == legacyBroadcastSignature) return
        legacyBroadcastSignature = signature
        val title = track?.title.orEmpty()
        val artist = track?.artist.orEmpty()
        val album = track?.album.orEmpty()
        val extras = { intent: Intent ->
            intent
                .putExtra("track", title)
                .putExtra("artist", artist)
                .putExtra("album", album)
                .putExtra("playing", playing)
                .putExtra("isPlaying", playing)
                .putExtra("duration", state.durationMs)
                .putExtra("position", state.positionMs)
                .putExtra("package", packageName)
        }
        runCatching {
            if (track != null) {
                sendBroadcast(
                    extras(Intent("com.android.music.metachanged"))
                        .putExtra("id", state.currentIndex.toLong()),
                )
                sendBroadcast(extras(Intent("com.htc.music.metachanged")))
            } else {
                sendBroadcast(Intent("com.android.music.playbackcomplete"))
            }
            sendBroadcast(extras(Intent("com.android.music.playstatechanged")))
            sendBroadcast(extras(Intent("com.htc.music.playstatechanged")))

            // Standard Pano Scrobbler / Simple Last.fm Scrobbler broadcast
            val scrobbleState = when {
                track == null -> 3
                playing -> 1
                else -> 2
            }
            val panoIntent = Intent("com.adam.aslfms.notify.playstatechanged").apply {
                putExtra("state", scrobbleState)
                putExtra("app-name", "LastXWave")
                putExtra("app-package", packageName)
                putExtra("track", title)
                putExtra("artist", artist)
                putExtra("album", album)
                putExtra("duration", (state.durationMs / 1000L).toInt())
                putExtra("position", (state.positionMs / 1000L).toInt())
            }
            sendBroadcast(panoIntent)
        }.onFailure { error ->
            android.util.Log.w("MusicPlaybackService", "Legacy player broadcast failed", error)
        }
    }

    private fun updateWakeLocks(state: MusicPlayerState) {
        val shouldHold = state.isPlaying || state.isBuffering
        if (shouldHold) {
            val _ = runCatching {
                if (playbackWakeLock?.isHeld == false) {
                    playbackWakeLock?.acquire(60 * 60 * 1000L)
                }
                if (playbackWifiLock?.isHeld == false) {
                    playbackWifiLock?.acquire()
                }
            }
        } else {
            val _ = runCatching {
                if (playbackWakeLock?.isHeld == true) playbackWakeLock?.release()
                if (playbackWifiLock?.isHeld == true) playbackWifiLock?.release()
            }
        }
    }

    private fun promoteForPlayback(): Boolean {
        if (isPlaybackForeground) return true
        // Browse-only Android Auto connections stay notification-free. A
        // started playback request promotes the already-bound service here.
        val notification = buildNotification(musicPlayer.state.value, artworkBitmap)
        val promoted = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }.onFailure { firstError ->
            android.util.Log.w("MusicPlaybackService", "Rich startup notification rejected; retrying minimal", firstError)
        }.recoverCatching {
            val minimal = Notification.Builder(this, CHANNEL_ID)
             .setSmallIcon(R.drawable.ic_launcher_monochrome)
             .setContentTitle(musicPlayer.state.value.current?.title ?: "LastXWave")
             .setContentText(musicPlayer.state.value.current?.artist ?: "Music player")
             .build()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    minimal,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
                )
            } else {
                startForeground(NOTIFICATION_ID, minimal)
            }
        }.isSuccess
        isPlaybackForeground = promoted
        if (!promoted) {
            android.util.Log.w("MusicPlaybackService", "Foreground promotion refused by system")
        }
        return promoted
    }


    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!promoteForPlayback()) return START_NOT_STICKY
        when (intent?.action) {
            Intent.ACTION_MEDIA_BUTTON -> androidx.media.session.MediaButtonReceiver.handleIntent(mediaSession, intent)
            MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH -> {
                val query = intent.getStringExtra(android.app.SearchManager.QUERY)
                if (!query.isNullOrBlank()) musicPlayer.resume()
            }
            ACTION_PREVIOUS, ACTION_SKIP_PREVIOUS -> musicPlayer.previous()
            ACTION_TOGGLE, ACTION_TOGGLE_PLAYBACK -> musicPlayer.togglePlayPause()
            ACTION_NEXT, ACTION_SKIP_NEXT -> musicPlayer.next()
            ACTION_CUSTOM_LIKE -> {
                val track = musicPlayer.state.value.current
                if (track != null) {
                    scope.launch(Dispatchers.IO) {
                        val genTrack = com.specttre404.lastxwave.data.generate.GeneratedTrack(name = track.title, artist = track.artist, artworkUrl = track.artworkUrl, url = "https://music.youtube.com/watch?v=${track.videoId}", album = track.album)
                        val liked = likedSongsManager.toggle(genTrack)
                        isCurrentTrackLiked = liked
                        withContext(Dispatchers.Main.immediate) {
                            systemStateSignature = ""
                            publishSystemState(musicPlayer.state.value)
                            publishNotification(musicPlayer.state.value, force = true)
                        }
                    }
                }
            }
            ACTION_SHUFFLE -> musicPlayer.toggleShuffle()
            ACTION_REPEAT -> musicPlayer.cycleRepeatMode()
            ACTION_STOP -> musicPlayer.stopAndClear()
        }
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (musicPlayer.state.value.isPlaying) {
            // Something is actively playing — leave it running. The
            // foreground notification is what keeps the service (and the
            // process) alive; swiping the app from Recents shouldn't kill
            // playback out from under the user.
            super.onTaskRemoved(rootIntent)
            return
        }
        // Nothing is playing when the task is removed. Stop the service to
        // free resources, but do NOT clear the persisted session
        // (clearSession = false): the old unconditional stopAndClear() wiped
        // clearPersistedPlaybackSession() here too, so the paused/idle track
        // and queue vanished and could never be restored on the next
        // launch. Every other stopAndClear() call site (explicit stop
        // action, notification "stop", media session onStop) is untouched
        // and still clears the session as before.
        musicPlayer.stopAndClear(clearSession = false)
        if (currentMiscSettings.autoClearCacheOnExit) {
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                val _ = runCatching { musicPlayer.clearAudioCache() }
            }
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        displaySleepPowerGuard.unregister()
        val _ = runCatching { unregisterReceiver(screenStateReceiver) }
        shakeDetector?.stop()
        shakeDetector = null
        val _ = runCatching { if (playbackWakeLock?.isHeld == true) playbackWakeLock?.release() }
        val _ = runCatching { if (playbackWifiLock?.isHeld == true) playbackWifiLock?.release() }
        detectorJob?.cancel()
        artworkJob?.cancel()
        if (isPlaybackForeground) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            isPlaybackForeground = false
        }
        getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
        val releasedToken = platformSessionToken
        val _ = runCatching { mediaSession?.isActive = false }
        val _ = runCatching { mediaSession?.release() }
        // Let KWGT-style listeners clear their cached track on service death.
        val _ = runCatching { sendBroadcast(Intent("com.android.music.playbackcomplete")) }
        platformSessionToken = null
        scope.cancel()
        super.onDestroy()
    }

    private fun cleanTrackMetadata(title: String, artist: String): CleanTrackMetadata {
        if (title == cleanedSourceTitle && artist == cleanedSourceArtist) return cleanedMetadata
        val cleanArtist = artist.trim()
            .replace(TOPIC_SUFFIX_REGEX, "")
            .replace(VEVO_SUFFIX_REGEX, "")
            .trim()
        val cleanTitle = title.trim()
            .replace(TITLE_SUFFIX_REGEX, "")
            .trim()
        cleanedSourceTitle = title
        cleanedSourceArtist = artist
        return CleanTrackMetadata(
            cleanTitle.ifBlank { title },
            cleanArtist.ifBlank { artist },
        ).also { cleanedMetadata = it }
    }

    private fun detectTransition(state: MusicPlayerState) {
        val track = state.current ?: return
        val (cleanTitle, cleanArtist) = cleanTrackMetadata(track.title, track.artist)
        val key = "${cleanArtist.lowercase()}|${cleanTitle.lowercase()}"
        if (key == detectedKey) {
            if (state.isPlaying && key != nowPlayingAnnouncedKey) {
                announceNowPlaying(state)
            }
            return
        }

        // If previous track reached threshold before transition but wasn't submitted yet, submit now
        val prev = pendingPreviousTrack
        if (prev != null && !submissionAttempted && accumulatedMs >= 30_000L) {
            val (prevTitle, prevArtist) = cleanTrackMetadata(prev.title, prev.artist)
            val prevStartedAt = pendingPreviousStartedAt
            scope.launch(Dispatchers.IO) {
                runCatching {
                    scrobbleRepository.scrobble(
                        artist = prevArtist,
                        track = prevTitle,
                        album = prev.album,
                        timestampSec = prevStartedAt,
                    )
                }.onFailure { error ->
                    android.util.Log.e("MusicPlaybackService", "Deferred scrobble failed", error)
                }
            }
        }

        detectedKey = key
        pendingPreviousTrack = track
        pendingPreviousStartedAt = System.currentTimeMillis() / 1000
        nowPlayingAnnouncedKey = ""
        accumulatedMs = 0
        lastPositionMs = 0
        retryCount = 0
        startedAtEpochSec = System.currentTimeMillis() / 1000
        submissionAttempted = false
        debugLog.log("Own player detected: \"$cleanTitle\" — $cleanArtist")
        if (state.isPlaying) {
            announceNowPlaying(state)
        }
    }

    private fun announceNowPlaying(state: MusicPlayerState) {
        val track = state.current ?: return
        if (!state.isPlaying || !settings.submitNowPlaying) return
        // One announcement in flight at a time: during a rate-limit cooldown
        // each write can wait seconds on the shared write mutex — without this
        // guard the 1s detector loop would stack duplicate announcements that
        // all fire once the cooldown clears.
        if (nowPlayingInFlight) return
        val (cleanTitle, cleanArtist) = cleanTrackMetadata(track.title, track.artist)
        val key = "${cleanArtist.lowercase()}|${cleanTitle.lowercase()}"
        nowPlayingAnnouncedKey = key
        nowPlayingInFlight = true
        scope.launch(Dispatchers.IO) {
            try {
                val result = scrobbleRepository.updateNowPlaying(cleanArtist, cleanTitle, track.album)
                when {
                    result is ScrobbleRepository.Result.Success ->
                        debugLog.log("Now playing updated: \"$cleanTitle\" — $cleanArtist")
                    result is ScrobbleRepository.Result.Failed && result.retryable -> {
                        // Transient (rate limit / network): clear the announced key so
                        // the 1s detector loop re-attempts once the rate shield
                        // clears, instead of leaving Now Playing silently dead for
                        // the rest of the track.
                        if (nowPlayingAnnouncedKey == key) nowPlayingAnnouncedKey = ""
                    }
                    else -> Unit
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                // A throw here used to escape via try/finally with no catch
                // and (before the scope handler existed) kill the process.
                debugLog.log("Now playing update crashed: ${e.message}")
                android.util.Log.e("MusicPlaybackService", "updateNowPlaying failed", e)
            } finally {
                nowPlayingInFlight = false
            }
        }
    }

    private fun startDetector() {
        detectorJob?.cancel()
        detectorJob = scope.launch {
            var wasPlaying = false
            while (true) {
                delay(1_000)
                val state = musicPlayer.state.value
                val track = state.current

                if (track == null) {
                    wasPlaying = false
                    continue
                }

                val (cleanTitle, cleanArtist) = cleanTrackMetadata(track.title, track.artist)
                val key = "${cleanArtist.lowercase()}|${cleanTitle.lowercase()}"

                // Announce Now Playing when transitioning to playing or if not yet announced
                if (state.isPlaying && (!wasPlaying || key != nowPlayingAnnouncedKey)) {
                    announceNowPlaying(state)
                }
                wasPlaying = state.isPlaying

                if (!state.isPlaying) continue

                // Check for track replay / restart
                if (state.positionMs in 1..4_000 && lastPositionMs > 20_000L && accumulatedMs > 15_000L) {
                    accumulatedMs = 0L
                    startedAtEpochSec = System.currentTimeMillis() / 1000
                    submissionAttempted = false
                    retryCount = 0
                    announceNowPlaying(state)
                }
                lastPositionMs = state.positionMs

                accumulatedMs += 1_000

                if (submissionAttempted) continue

                // Calculate threshold with fallback for streaming tracks where duration is not yet reported
                val effectiveDuration = if (state.durationMs > 0) state.durationMs else 180_000L
                val percent = if (settings.scrobblePercent in 25..90) settings.scrobblePercent else 50
                val threshold = minOf(effectiveDuration * percent / 100, 4 * 60_000L).coerceAtLeast(30_000L)

                if (accumulatedMs < threshold) continue

                submissionAttempted = true
                scope.launch(Dispatchers.IO) {
                    runCatching {
                        when (val result = scrobbleRepository.scrobble(
                            artist = cleanArtist,
                            track = cleanTitle,
                            album = track.album,
                            timestampSec = startedAtEpochSec,
                        )) {
                            ScrobbleRepository.Result.Success -> {
                                debugLog.log("Own player scrobbled \"$cleanTitle\" — $cleanArtist")
                                // Re-announce now playing so Last.fm keeps active status during ongoing playback
                                if (musicPlayer.state.value.isPlaying) {
                                    scrobbleRepository.updateNowPlaying(cleanArtist, cleanTitle, track.album)
                                }
                            }
                            ScrobbleRepository.Result.NoSessionKey -> {
                                debugLog.log("Own play detected for \"$cleanTitle\"; connect Last.fm to submit it")
                            }
                            is ScrobbleRepository.Result.Failed -> {
                                debugLog.log("Own player scrobble failed for \"$cleanTitle\": ${result.message}")
                                // Allow up to 3 retries on network failure
                                if (retryCount < 3) {
                                    retryCount++
                                    submissionAttempted = false
                                }
                            }
                        }
                    }.onFailure { error ->
                        android.util.Log.e("MusicPlaybackService", "Scrobble submission crashed", error)
                    }
                }
            }
        }
    }

    private fun publishSystemState(state: MusicPlayerState) {
        val track = state.current


        // setMetadata/setPlaybackState are binder IPC into system_server. The
        // player state emits ~4x/second while playing; republishing on every
        // emission meant ~240 binder transactions/minute for identical data —
        // a constant main-thread tax that compounds into visible jank and
        // "app stopped responding" spells. PlaybackState carries position +
        // speed, so the system extrapolates between publishes; only actual
        // changes (track, duration, play/buffer state, artwork, or a seek
        // while paused) need to cross the binder.
        val playbackState = when {
            state.isBuffering -> PlaybackStateCompat.STATE_BUFFERING
            state.isPlaying -> PlaybackStateCompat.STATE_PLAYING
            track != null -> PlaybackStateCompat.STATE_PAUSED
            else -> PlaybackStateCompat.STATE_NONE
        }
        // Legacy stock-Android broadcasts KWGT/Tasker/Zooper-style widgets
        // still listen for. Sent even when the OEM media stack is broken
        // (session == null) so the fallback path keeps working.
        broadcastLegacyState(state)
        val session = mediaSession ?: return
        publishSessionQueue(session, state)
        val expectedPos = lastPublishedPosMs + ((SystemClock.elapsedRealtime() - lastPublishedTimeMs) * if (lastPublishedPlaying) lastPublishedSpeed else 0f).toLong()
        val positionJumped = lastPublishedTimeMs > 0L && kotlin.math.abs(state.positionMs - expectedPos) > 600L

        val signature = buildString {
            append(track?.title).append('|')
            append(track?.artist).append('|')
            append(track?.album).append('|')
            append(state.durationMs).append('|')
            append(playbackState).append('|')
            append(state.shuffleEnabled).append('|')
            append(state.repeatMode).append('|')
            append(isCurrentTrackLiked).append('|')
            append(artworkUrl).append('|')
            append(artworkBitmap != null)
            if (!state.isPlaying || positionJumped) append("|pos=").append(state.positionMs)
        }
        if (!positionJumped && signature == systemStateSignature) return
        systemStateSignature = signature
        lastPublishedPosMs = state.positionMs
        lastPublishedTimeMs = SystemClock.elapsedRealtime()
        lastPublishedPlaying = state.isPlaying
        lastPublishedSpeed = state.speed

        val artUri = artworkUrl ?: track?.artworkUrl.orEmpty()
        val likeIcon = if (isCurrentTrackLiked) R.drawable.ic_prism_heart_filled else R.drawable.ic_prism_heart_outline
        val likeLabel = if (isCurrentTrackLiked) "Unlike" else "Like"
        val shuffleLabel = if (state.shuffleEnabled) "Shuffle On" else "Shuffle Off"
        val shuffleIcon = if (state.shuffleEnabled) R.drawable.ic_prism_shuffle else R.drawable.ic_prism_shuffle_off
        val repeatLabel = when (state.repeatMode) {
            androidx.media3.common.Player.REPEAT_MODE_ONE -> "Repeat One"
            androidx.media3.common.Player.REPEAT_MODE_ALL -> "Repeat All"
            else -> "Repeat Off"
        }
        val repeatIcon = when (state.repeatMode) {
            androidx.media3.common.Player.REPEAT_MODE_ONE -> R.drawable.ic_prism_repeat_one
            androidx.media3.common.Player.REPEAT_MODE_ALL -> R.drawable.ic_prism_repeat_all
            else -> R.drawable.ic_prism_repeat_off
        }

        runCatching {
            session.setMetadata(
                MediaMetadataCompat.Builder()
                    .putString(MediaMetadataCompat.METADATA_KEY_MEDIA_ID, state.currentIndex.toString())
                    .putString(MediaMetadataCompat.METADATA_KEY_TITLE, track?.title.orEmpty())
                    .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, track?.artist.orEmpty())
                    .putString(MediaMetadataCompat.METADATA_KEY_ALBUM, track?.album.orEmpty())
                    .putString(MediaMetadataCompat.METADATA_KEY_ALBUM_ART_URI, artUri)
                    .putString(MediaMetadataCompat.METADATA_KEY_ART_URI, artUri)
                    .putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_ICON_URI, artUri)
                    .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, state.durationMs)
                    .apply {
                        val art = artworkBitmap?.let { src ->
                            if (currentMiscSettings.lockscreenCoverBlurEnabled) applyLockscreenCoverBlur(src) else src
                        }
                        if (art != null) {
                            putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, art)
                            putBitmap(MediaMetadataCompat.METADATA_KEY_ART, art)
                            putBitmap(MediaMetadataCompat.METADATA_KEY_DISPLAY_ICON, art)
                        }
                    }
                    .build(),
            )
            session.setPlaybackState(
                PlaybackStateCompat.Builder()
                    .setActions(
                        PlaybackStateCompat.ACTION_PLAY or PlaybackStateCompat.ACTION_PAUSE or
                            PlaybackStateCompat.ACTION_PLAY_PAUSE or PlaybackStateCompat.ACTION_SEEK_TO or
                            PlaybackStateCompat.ACTION_SKIP_TO_NEXT or PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
                            PlaybackStateCompat.ACTION_SKIP_TO_QUEUE_ITEM or PlaybackStateCompat.ACTION_STOP or
                            PlaybackStateCompat.ACTION_PLAY_FROM_MEDIA_ID or PlaybackStateCompat.ACTION_PLAY_FROM_SEARCH or
                            PlaybackStateCompat.ACTION_SET_SHUFFLE_MODE or PlaybackStateCompat.ACTION_SET_REPEAT_MODE,
                    )
                    .addCustomAction(PlaybackStateCompat.CustomAction.Builder(ACTION_CUSTOM_LIKE, likeLabel, likeIcon).build())
                    .addCustomAction(PlaybackStateCompat.CustomAction.Builder(ACTION_CUSTOM_SHUFFLE, shuffleLabel, shuffleIcon).build())
                    .addCustomAction(PlaybackStateCompat.CustomAction.Builder(ACTION_CUSTOM_REPEAT, repeatLabel, repeatIcon).build())
                    .addCustomAction(PlaybackStateCompat.CustomAction.Builder(ACTION_STOP, "Stop", R.drawable.ic_notification_stop).build())
                    .setActiveQueueItemId(state.currentIndex.toLong())
                    .setBufferedPosition(state.bufferedPositionMs)
                    .setState(playbackState, state.positionMs, if (state.isPlaying) state.speed else 0f)
                    .build(),
            )
            session.setShuffleMode(
                if (state.shuffleEnabled) PlaybackStateCompat.SHUFFLE_MODE_ALL
                else PlaybackStateCompat.SHUFFLE_MODE_NONE,
            )
            session.setRepeatMode(
                when (state.repeatMode) {
                    androidx.media3.common.Player.REPEAT_MODE_ONE -> PlaybackStateCompat.REPEAT_MODE_ONE
                    androidx.media3.common.Player.REPEAT_MODE_ALL -> PlaybackStateCompat.REPEAT_MODE_ALL
                    else -> PlaybackStateCompat.REPEAT_MODE_NONE
                },
            )
        }.onFailure { error ->
            // Binder IPC into a broken OEM media stack must not kill the
            // state collector that also drives notifications and widget.
            android.util.Log.w("MusicPlaybackService", "Media session publish failed", error)
        }
    }

    private fun applyLockscreenCoverBlur(source: Bitmap): Bitmap {
        return runCatching {
            val maxDim = 256
            val scale = minOf(maxDim.toFloat() / source.width.coerceAtLeast(1), maxDim.toFloat() / source.height.coerceAtLeast(1), 1f)
            val w = (source.width * scale).toInt().coerceAtLeast(16)
            val h = (source.height * scale).toInt().coerceAtLeast(16)
            val scaled = Bitmap.createScaledBitmap(source, w, h, true).copy(Bitmap.Config.ARGB_8888, true)
            val radius = 5
            val pixels = IntArray(w * h)
            val temp = IntArray(w * h)
            scaled.getPixels(pixels, 0, w, 0, 0, w, h)
            // Fast 2-pass separable box blur (low CPU & tiny <=256px RAM footprint)
            val win = radius * 2 + 1
            for (y in 0 until h) {
                var rSum = 0; var gSum = 0; var bSum = 0
                val rowOff = y * w
                for (dx in -radius..radius) {
                    val px = pixels[rowOff + dx.coerceIn(0, w - 1)]
                    rSum += (px shr 16) and 0xFF
                    gSum += (px shr 8) and 0xFF
                    bSum += px and 0xFF
                }
                for (x in 0 until w) {
                    temp[rowOff + x] = (0xFF shl 24) or ((rSum / win) shl 16) or ((gSum / win) shl 8) or (bSum / win)
                    val outPx = pixels[rowOff + (x - radius).coerceIn(0, w - 1)]
                    val inPx = pixels[rowOff + (x + radius + 1).coerceIn(0, w - 1)]
                    rSum += ((inPx shr 16) and 0xFF) - ((outPx shr 16) and 0xFF)
                    gSum += ((inPx shr 8) and 0xFF) - ((outPx shr 8) and 0xFF)
                    bSum += (inPx and 0xFF) - (outPx and 0xFF)
                }
            }
            for (x in 0 until w) {
                var rSum = 0; var gSum = 0; var bSum = 0
                for (dy in -radius..radius) {
                    val px = temp[dy.coerceIn(0, h - 1) * w + x]
                    rSum += (px shr 16) and 0xFF
                    gSum += (px shr 8) and 0xFF
                    bSum += px and 0xFF
                }
                for (y in 0 until h) {
                    pixels[y * w + x] = (0xFF shl 24) or ((rSum / win) shl 16) or ((gSum / win) shl 8) or (bSum / win)
                    val outPx = temp[(y - radius).coerceIn(0, h - 1) * w + x]
                    val inPx = temp[(y + radius + 1).coerceIn(0, h - 1) * w + x]
                    rSum += ((inPx shr 16) and 0xFF) - ((outPx shr 16) and 0xFF)
                    gSum += ((inPx shr 8) and 0xFF) - ((outPx shr 8) and 0xFF)
                    bSum += (inPx and 0xFF) - (outPx and 0xFF)
                }
            }
            scaled.setPixels(pixels, 0, w, 0, 0, w, h)
            scaled
        }.getOrDefault(source)
    }

    private fun publishSessionQueue(session: MediaSessionCompat, state: MusicPlayerState) {
        val signature = state.queue.joinToString(separator = "|") {
            "${it.videoId.orEmpty()}:${it.title}:${it.artist}"
        }
        if (signature == sessionQueueSignature) return
        sessionQueueSignature = signature
        val start = (state.currentIndex - MAX_CAR_QUEUE_BEFORE_CURRENT).coerceAtLeast(0)
        val end = (start + MAX_CAR_QUEUE_ITEMS).coerceAtMost(state.queue.size)
        val queue = (start until end).map { index ->
            val track = state.queue[index]
            MediaSessionCompat.QueueItem(
                MediaDescriptionCompat.Builder()
                    .setMediaId("queue:$index")
                    .setTitle(track.title)
                    .setSubtitle(track.artist)
                    .setDescription(track.album)
                    .build(),
                index.toLong(),
            )
        }
        runCatching {
            session.setQueue(queue)
            session.setQueueTitle(state.sourceLabel)
        }.onFailure { error ->
            android.util.Log.w("MusicPlaybackService", "Media session queue publish failed", error)
        }
    }


    private fun publishNotification(state: MusicPlayerState, force: Boolean = false) {
        val track = state.current
        if (track == null) {
            notificationSignature = ""
            if (isPlaybackForeground) {
                stopForeground(STOP_FOREGROUND_REMOVE)
                isPlaybackForeground = false
            }
            getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
            return
        }
        if (!isPlaybackForeground) {
            if (!promoteForPlayback()) return
        }
        val signature = "${track.title}|${track.artist}|${track.album}|${state.isPlaying}|${state.isBuffering}|${state.shuffleEnabled}|${state.repeatMode}|$artworkUrl|${artworkBitmap != null}"
        if (!force && signature == notificationSignature) return
        val success = runCatching {
            getSystemService(NotificationManager::class.java)
                ?.notify(NOTIFICATION_ID, buildNotification(state, artworkBitmap))
            true
        }.onFailure { error ->
            // Some OEMs throw from notify() for transient binder failures;
            // clearing signature allows subsequent state emissions to retry.
            android.util.Log.w("MusicPlaybackService", "Notification publish failed", error)
        }.getOrDefault(false)

        if (success) {
            notificationSignature = signature
        } else {
            notificationSignature = ""
        }
    }

    private fun requestArtwork(track: PlayableTrack?) {
        if (track == null) {
            artworkRequestKey = ""
            artworkUrl = null
            artworkBitmap = null
            artworkJob?.cancel()
            return
        }

        // The player state emits ~4x/second; without this guard every emission
        // re-launched an artwork resolution job for the same track.
        val requestKey = "${track.title}|${track.artist}|${track.artworkUrl.orEmpty()}"
        if (requestKey == artworkRequestKey) return
        artworkRequestKey = requestKey

        // Track has changed: immediately clear previous track's artwork
        // so the notification bar never displays the old song's cover art
        artworkBitmap = null
        artworkUrl = null
        artworkJob?.cancel()

        val directUrl = track.artworkUrl?.takeIf(String::isNotBlank)
        if (directUrl != null) {
            fetchArtwork(directUrl)
            return
        }

        // If track artwork is missing (e.g. from lists/generator), resolve via ArtworkRepository
        val key = com.specttre404.lastxwave.data.artwork.ArtworkNormalizer.cacheKey(track.title, track.artist)
        val cached = artworkRepository.resolved.value[key]?.takeIf(String::isNotBlank)
        if (cached != null) {
            fetchArtwork(cached)
        } else {
            scope.launch(Dispatchers.IO) {
                artworkRepository.resolve(track.title, track.artist)
            }
        }
    }

    private fun fetchArtwork(url: String) {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank()) return
        if (cleanUrl == artworkUrl && artworkBitmap != null) return
        artworkUrl = cleanUrl
        artworkJob?.cancel()

        artworkJob = scope.launch {
            val expectedUrl = cleanUrl
            val result = kotlinx.coroutines.withContext(Dispatchers.IO) {
                imageLoader.execute(
                    ImageRequest.Builder(this@MusicPlaybackService)
                        .data(expectedUrl)
                        .size(512)
                        .allowHardware(false)
                        .build(),
                )
            }
            if (expectedUrl != artworkUrl) return@launch
            artworkBitmap = (result as? SuccessResult)?.image?.toBitmap()
            val state = musicPlayer.state.value
            publishSystemState(state)
            publishNotification(state, force = true)
        }
    }


    private fun openAppPendingIntent(): PendingIntent = PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun buildNotification(state: MusicPlayerState, art: Bitmap?): Notification {
        val builder = Notification.Builder(this, CHANNEL_ID)

        if (currentMiscSettings.expressiveNotificationEnabled) {
            decorateExpressiveNotification(builder, art)
        }

        // Android 15+ (API 35+): SystemUI hosts the media player natively via MediaStyle.
        val trackAlbum = state.current?.album
        val telemetrySubText = when {
            state.isLossless && state.bitDepth != null -> "FLAC · ${state.bitDepth}-bit"
            state.audioCodec != null && state.bitrateKbps != null -> "${state.audioCodec} · ${state.bitrateKbps} kbps"
            !trackAlbum.isNullOrBlank() -> trackAlbum
            else -> "LastXWave"
        }

        val mediaStyle = Notification.MediaStyle()
            .setShowActionsInCompactView(1, 2, 3)
        platformSessionToken?.let { mediaStyle.setMediaSession(it) }

        val repeatIcon = when (state.repeatMode) {
            androidx.media3.common.Player.REPEAT_MODE_ONE -> R.drawable.ic_prism_repeat_one
            androidx.media3.common.Player.REPEAT_MODE_ALL -> R.drawable.ic_prism_repeat_all
            else -> R.drawable.ic_prism_repeat_off
        }
        val shuffleIcon = if (state.shuffleEnabled) R.drawable.ic_prism_shuffle else R.drawable.ic_prism_shuffle_off
        val playPauseIcon = if (state.isPlaying) R.drawable.ic_prism_pause else R.drawable.ic_prism_play
        val repeatLabel = when (state.repeatMode) {
            androidx.media3.common.Player.REPEAT_MODE_ONE -> "Repeat one"
            androidx.media3.common.Player.REPEAT_MODE_ALL -> "Repeat all"
            else -> "Repeat off"
        }

        val likeNotifIcon = if (isCurrentTrackLiked) R.drawable.ic_prism_heart_filled else R.drawable.ic_prism_heart_outline
        val likeNotifLabel = if (isCurrentTrackLiked) "Unlike" else "Like"
        return builder
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(state.current?.title ?: "LastXWave")
            .setContentText(state.current?.artist ?: "Music player")
            .setSubText(telemetrySubText)
            .setContentIntent(openAppPendingIntent())
            .setLargeIcon(scaledBitmap(art, 384))
            .setOnlyAlertOnce(true)
            .setOngoing(state.isPlaying)
            .setShowWhen(false)
            .setCategory(Notification.CATEGORY_TRANSPORT)
            .setColor(notificationPalette.primary)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setStyle(mediaStyle)
            .addAction(Notification.Action.Builder(Icon.createWithResource(this@MusicPlaybackService, likeNotifIcon), likeNotifLabel, serviceAction(ACTION_CUSTOM_LIKE, 4)).build())
            .addAction(Notification.Action.Builder(Icon.createWithResource(this@MusicPlaybackService, R.drawable.ic_prism_skip_previous), "Previous", serviceAction(ACTION_PREVIOUS, 1)).build())
            .addAction(Notification.Action.Builder(Icon.createWithResource(this@MusicPlaybackService, playPauseIcon), "Play or pause", serviceAction(ACTION_TOGGLE, 2)).build())
            .addAction(Notification.Action.Builder(Icon.createWithResource(this@MusicPlaybackService, R.drawable.ic_prism_skip_next), "Next", serviceAction(ACTION_NEXT, 3)).build())
            .addAction(Notification.Action.Builder(Icon.createWithResource(this@MusicPlaybackService, shuffleIcon), if (state.shuffleEnabled) "Shuffle on" else "Shuffle off", serviceAction(ACTION_SHUFFLE, 5)).build())
            .addAction(Notification.Action.Builder(Icon.createWithResource(this@MusicPlaybackService, repeatIcon), repeatLabel, serviceAction(ACTION_REPEAT, 6)).build())
            .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    private fun scaledBitmap(source: Bitmap?, maxEdge: Int): Bitmap? {
        source ?: return null
        val largest = maxOf(source.width, source.height)
        if (largest <= maxEdge) return source
        val scale = maxEdge.toFloat() / largest
        return Bitmap.createScaledBitmap(
            source,
            (source.width * scale).toInt().coerceAtLeast(1),
            (source.height * scale).toInt().coerceAtLeast(1),
            true,
        )
    }

    private fun serviceAction(action: String, requestCode: Int): PendingIntent = PendingIntent.getService(
        this,
        requestCode,
        Intent(this, MusicPlaybackService::class.java).setAction(action),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun createNotificationChannel() {
        runCatching {
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Music playback", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Native LastXWave playback controls"
                    setShowBadge(false)
                },
            )
        }.onFailure { error ->
            android.util.Log.w("MusicPlaybackService", "Notification channel unavailable", error)
        }
    }

    private fun decorateExpressiveNotification(builder: Notification.Builder, artworkBitmap: Bitmap?) {
        if (artworkBitmap == null) return
        runCatching {
            val palette = androidx.palette.graphics.Palette.from(artworkBitmap).generate()
            val swatch = palette.vibrantSwatch ?: palette.dominantSwatch ?: palette.mutedSwatch
            if (swatch != null) {
                val hsv = FloatArray(3)
                android.graphics.Color.colorToHSV(swatch.rgb, hsv)
                hsv[1] = (hsv[1] + 0.20f).coerceIn(0.0f, 1.0f)
                val saturatedColor = android.graphics.Color.HSVToColor(hsv)
                builder.setColor(saturatedColor)
                builder.setColorized(true)
            }
        }
    }

    companion object {
        const val ACTION_CUSTOM_LIKE = "com.specttre404.lastxwave.action.TOGGLE_LIKE"
        const val ACTION_CUSTOM_SHUFFLE = "com.specttre404.lastxwave.action.TOGGLE_SHUFFLE"
        const val ACTION_CUSTOM_REPEAT = "com.specttre404.lastxwave.action.CYCLE_REPEAT"
        const val CONTENT_STYLE_BROWSABLE_HINT = "android.media.browse.CONTENT_STYLE_BROWSABLE_HINT"
        const val CONTENT_STYLE_PLAYABLE_HINT = "android.media.browse.CONTENT_STYLE_PLAYABLE_HINT"
        const val CONTENT_STYLE_LIST = 1
        const val MAX_CAR_QUEUE_ITEMS = 100
        const val MAX_CAR_QUEUE_BEFORE_CURRENT = 50
        const val CHANNEL_ID = "lastwave_playback"
        const val NOTIFICATION_ID = 4102
        const val ACTION_PREVIOUS = "com.specttre404.lastxwave.playback.PREVIOUS"
        const val ACTION_TOGGLE = "com.specttre404.lastxwave.playback.TOGGLE"
        const val ACTION_NEXT = "com.specttre404.lastxwave.playback.NEXT"
        const val ACTION_SHUFFLE = "com.specttre404.lastxwave.playback.SHUFFLE"
        const val ACTION_REPEAT = "com.specttre404.lastxwave.playback.REPEAT"
        const val ACTION_STOP = "com.specttre404.lastxwave.playback.STOP"
        const val ACTION_TOGGLE_PLAYBACK = "com.specttre404.lastxwave.playback.action.TOGGLE_PLAYBACK"
        const val ACTION_SKIP_NEXT = "com.specttre404.lastxwave.playback.action.SKIP_NEXT"
        const val ACTION_SKIP_PREVIOUS = "com.specttre404.lastxwave.playback.action.SKIP_PREVIOUS"
    }
}

private data class NotificationPalette(
    val primary: Int,
    val onPrimary: Int,
    val surface: Int,
    val onSurface: Int,
    val onSurfaceVariant: Int,
    val tertiary: Int,
) {
    companion object {
        fun from(scheme: androidx.compose.material3.ColorScheme) = NotificationPalette(
            primary = scheme.primary.toArgb(),
            onPrimary = scheme.onPrimary.toArgb(),
            surface = scheme.surfaceContainerHigh.toArgb(),
            onSurface = scheme.onSurface.toArgb(),
            onSurfaceVariant = scheme.onSurfaceVariant.toArgb(),
            tertiary = scheme.tertiary.toArgb(),
        )

        fun default() = NotificationPalette(
            primary = 0xFFFFB4AB.toInt(),
            onPrimary = 0xFF690005.toInt(),
            surface = 0xFF211A1A.toInt(),
            onSurface = 0xFFEDE0DE.toInt(),
            onSurfaceVariant = 0xFFD8C2BF.toInt(),
            tertiary = 0xFFE7C089.toInt(),
        )
    }
}
