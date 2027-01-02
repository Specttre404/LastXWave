package com.specttre404.lastxwave.ui.settings

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.specttre404.lastxwave.data.backup.BackupRepository
import com.specttre404.lastxwave.data.backup.RestoreResult
import com.specttre404.lastxwave.data.generate.GenerateRepository
import com.specttre404.lastxwave.data.local.AccentMode
import com.specttre404.lastxwave.data.local.ThemeMode
import com.specttre404.lastxwave.data.local.AppLanguage
import com.specttre404.lastxwave.data.local.EqualizerSettings
import com.specttre404.lastxwave.data.local.LyricsUiVersion
import com.specttre404.lastxwave.data.local.MiscSettings
import com.specttre404.lastxwave.data.local.ScrobblerPreferences
import com.specttre404.lastxwave.data.local.ScrobblerSettings
import com.specttre404.lastxwave.data.local.SessionData
import com.specttre404.lastxwave.data.local.SessionPreferences
import com.specttre404.lastxwave.data.local.SettingsPreferences
import com.specttre404.lastxwave.data.playlist.PlaylistRepository
import com.specttre404.lastxwave.data.repository.AuthRepository
import com.specttre404.lastxwave.data.repository.ThemeRepository
import com.specttre404.lastxwave.data.repository.ThemeUiState
import com.specttre404.lastxwave.playback.NativeAudioEngine
import com.specttre404.lastxwave.util.FileExportHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class PendingRestoreKind { FULL_BACKUP, PLAYLIST_MIRROR }

private val SettingsSharing = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000)
private const val SETTINGS_TAG = "SettingsViewModel"

/** Settings aggregates several independent stores. A broken legacy value or
 * one unreadable Room table must only disable that section, never crash the
 * entire destination. Flow.catch preserves cancellation and handles only
 * failures from the upstream source. */
private fun <T> Flow<T>.withSettingsFallback(source: String, fallback: T): Flow<T> =
    catch { error ->
        android.util.Log.e(SETTINGS_TAG, "$source unavailable; using safe defaults", error)
        emit(fallback)
    }

data class SettingsScreenState(
    val session: SessionData = SessionData(),
    val theme: ThemeUiState? = null,
    val misc: MiscSettings = MiscSettings(),
    val recommendationExclusionCount: Int = 0,
    val toastMessage: String? = null,
    val showColorWheel: Boolean = false,
    val showResetStatsConfirm: Boolean = false,
    val showClearAllConfirm: Boolean = false,
    val showRestoreConfirm: Boolean = false,
    val pendingRestoreContent: String? = null,
    val pendingRestorePlaylistCount: Int? = null,
    val pendingRestoreKind: PendingRestoreKind? = null,
    val pendingRestoreUri: android.net.Uri? = null,
    val showSessionKeyDialog: Boolean = false,
    val sessionKeyError: String? = null,
    val sessionKeyLoading: Boolean = false,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val authCallback: com.specttre404.lastxwave.data.repository.LastFmAuthCallbackCoordinator,
    private val sessionPreferences: SessionPreferences,
    private val themeRepository: ThemeRepository,
    private val settingsPreferences: SettingsPreferences,
    private val audioEngine: dagger.Lazy<NativeAudioEngine>,
    private val generateRepository: GenerateRepository,
    private val discoverRepository: com.specttre404.lastxwave.data.discover.DiscoverRepository,
    private val backupRepository: BackupRepository,
    private val playlistRepository: PlaylistRepository,
    private val fileExportHelper: FileExportHelper,
    private val scrobblerPreferences: ScrobblerPreferences,
    private val equalizerPreferences: com.specttre404.lastxwave.data.local.EqualizerPreferences,
    private val ytAuthManager: com.specttre404.lastxwave.data.ytmusic.YtMusicAuthManager,
    private val ytMusicSyncManager: com.specttre404.lastxwave.data.ytmusic.YtMusicSyncManager,
    private val ytMusicPreferences: com.specttre404.lastxwave.data.ytmusic.YtMusicPreferences,
    private val ytMusicLibraryManager: com.specttre404.lastxwave.data.ytmusic.YtMusicLibraryManager,
    private val downloadedTrackDao: com.specttre404.lastxwave.data.local.db.DownloadedTrackDao,
    private val songPlayStatsRepository: com.specttre404.lastxwave.data.repository.SongPlayStatsRepository,
    private val appLocaleManager: com.specttre404.lastxwave.util.AppLocaleManager,
    private val autoEqRepository: com.specttre404.lastxwave.data.eq.AutoEqRepository,
    private val webDavSyncManager: com.specttre404.lastxwave.data.backup.WebDavSyncManager,
    val playlistImportManager: com.specttre404.lastxwave.data.playlist.PlaylistImportManager,
    val innerTube: com.specttre404.lastxwave.data.music.InnerTubeMusicApi,
    val appUpdateManager: com.specttre404.lastxwave.data.update.AppUpdateManager,
    val musicPlayer: com.specttre404.lastxwave.playback.MusicPlayer,
    val providerStatusTester: dagger.Lazy<com.specttre404.lastxwave.data.music.providers.ProviderStatusTester>,
    val aiMusicShield: com.specttre404.lastxwave.data.filter.AiMusicShield,
    private val externalApiClient: com.specttre404.lastxwave.data.api.ExternalApiClient,
    private val listenBrainzClient: com.specttre404.lastxwave.data.scrobble.ListenBrainzScrobbleClient,
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context,
) : ViewModel() {

    fun setAiMusicShieldEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsPreferences.setAiMusicShieldEnabled(enabled)
        }
    }

    fun setAiShieldStrictSearch(enabled: Boolean) {
        viewModelScope.launch {
            settingsPreferences.setAiShieldStrictSearch(enabled)
        }
    }

    fun setHideAiTracksInSearch(enabled: Boolean) {
        viewModelScope.launch {
            settingsPreferences.setHideAiTracksInSearch(enabled)
        }
    }

    fun setHardPurgeAiTracks(enabled: Boolean) {
        viewModelScope.launch {
            settingsPreferences.setHardPurgeAiTracks(enabled)
        }
    }

    fun setHyperLocalRegion(region: com.specttre404.lastxwave.data.local.HyperLocalRegion) {
        viewModelScope.launch {
            settingsPreferences.setHyperLocalRegion(region)
        }
    }

    fun syncCommunityAiBlocklists() {
        viewModelScope.launch {
            val result = aiMusicShield.syncCommunityBlocklists(force = true)
            if (result.isSuccess) {
                _uiState.update { it.copy(toastMessage = "Synced ${result.getOrNull()} AI artists & channels") }
            } else {
                _uiState.update { it.copy(toastMessage = "Sync failed — using offline cache") }
            }
        }
    }

    fun unblockAiArtist(artist: String) {
        viewModelScope.launch {
            aiMusicShield.unblockAiArtist(artist)
            _uiState.update { it.copy(toastMessage = "Unblocked $artist") }
        }
    }

    fun addWhitelistedHumanArtist(artist: String) {
        viewModelScope.launch {
            aiMusicShield.whitelistHumanArtist(artist)
            _uiState.update { it.copy(toastMessage = "Whitelisted $artist") }
        }
    }

    fun removeWhitelistedHumanArtist(artist: String) {
        viewModelScope.launch {
            aiMusicShield.removeWhitelistedHumanArtist(artist)
            _uiState.update { it.copy(toastMessage = "Removed $artist from whitelist") }
        }
    }

    val authState: StateFlow<com.specttre404.lastxwave.data.model.AuthState> = authRepository.authState
    val updateInfo = appUpdateManager.updateInfo

    fun checkForUpdates() = appUpdateManager.checkForUpdate(isSilent = false)
    fun openUpdate(context: android.content.Context) = appUpdateManager.openUpdate(context)

    /** YouTube Music account connection + playlist-sync state (§ YouTube Music). */
    val ytConnection: StateFlow<com.specttre404.lastxwave.data.ytmusic.YtConnection> = ytAuthManager.connection
    val ytSyncState: StateFlow<com.specttre404.lastxwave.data.ytmusic.YtSyncState> = ytMusicSyncManager.state
    val ytSyncEnabled: StateFlow<Boolean> = ytMusicPreferences.syncEnabled
        .withSettingsFallback("YouTube sync preference", false)
        .stateIn(viewModelScope, SettingsSharing, false)
    /** History sync defaults ON (see YtMusicPreferences.historySyncEnabled). */
    val ytHistorySyncEnabled: StateFlow<Boolean> = ytMusicPreferences.historySyncEnabled
        .withSettingsFallback("YouTube history sync preference", true)
        .stateIn(viewModelScope, SettingsSharing, true)
    val ytLastSyncAt: StateFlow<Long> = ytMusicPreferences.lastSyncAt
        .withSettingsFallback("YouTube sync timestamp", 0L)
        .stateIn(viewModelScope, SettingsSharing, 0L)
    val syncedPlaylistIds: StateFlow<Set<Long>?> = ytMusicPreferences.syncedPlaylistIds
        .withSettingsFallback("YouTube playlist selection", null)
        .stateIn(viewModelScope, SettingsSharing, null)
    val ytAccountPlaylists = ytMusicLibraryManager.accountPlaylists
    val hiddenYtLibraryPlaylistIds: StateFlow<Set<String>> = ytMusicPreferences.hiddenLibraryPlaylistIds
        .withSettingsFallback("YouTube library visibility", emptySet())
        .stateIn(viewModelScope, SettingsSharing, emptySet())
    val allPlaylists: StateFlow<List<com.specttre404.lastxwave.data.playlist.SavedPlaylist>> = playlistRepository.playlists
        .map { playlists -> playlists.filterNot { it.mode == com.specttre404.lastxwave.data.playlist.LIKED_SONGS_MODE } }
        .withSettingsFallback("playlists", emptyList())
        .stateIn(viewModelScope, SettingsSharing, emptyList())

    val session: StateFlow<SessionData> = kotlinx.coroutines.flow.combine(
        sessionPreferences.session,
        authRepository.authState,
    ) { sess, auth ->
        if (sess.username.isNotBlank()) {
            sess
        } else if (auth is com.specttre404.lastxwave.data.model.AuthState.SignedIn && auth.username.isNotBlank()) {
            sess.copy(username = auth.username)
        } else {
            sess
        }
    }
        .withSettingsFallback("session", SessionData())
        .stateIn(viewModelScope, SettingsSharing, SessionData())

    val theme: StateFlow<ThemeUiState> = themeRepository.uiState

    val misc: StateFlow<MiscSettings> = settingsPreferences.settings
        .withSettingsFallback("misc preferences", MiscSettings())
        .stateIn(viewModelScope, SettingsSharing, MiscSettings())

    val scrobbler: StateFlow<ScrobblerSettings> = scrobblerPreferences.settings
        .withSettingsFallback("scrobbler preferences", ScrobblerSettings())
        .stateIn(viewModelScope, SettingsSharing, ScrobblerSettings())

    /** Experimental 31-band equalizer state (Settings → Experimental). */
    val equalizer: StateFlow<EqualizerSettings> = equalizerPreferences.settings
        .withSettingsFallback("equalizer preferences", EqualizerSettings())
        .stateIn(viewModelScope, SettingsSharing, EqualizerSettings())
    private var immediateEqEnabled = false
    private var immediatePreampDb = 0f
    private var immediateEqGains = EqualizerSettings().gainsDb.toFloatArray()

    val downloadCount: StateFlow<Int> = downloadedTrackDao.count()
        .withSettingsFallback("download count", 0)
        .stateIn(viewModelScope, SettingsSharing, 0)

    val downloadTotalBytes: StateFlow<Long?> = downloadedTrackDao.totalBytes()
        .withSettingsFallback("download size", 0L)
        .stateIn(viewModelScope, SettingsSharing, 0L)

    private val _uiState = MutableStateFlow(SettingsScreenState())
    val uiState: StateFlow<SettingsScreenState> = _uiState.asStateFlow()

    /** Prevent DataStore/Room/runtime write failures from escaping as an
     * uncaught root coroutine and terminating the app. */
    private fun launchSettingsAction(action: String, block: suspend () -> Unit) =
        viewModelScope.launch {
            try {
                block()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                android.util.Log.e(SETTINGS_TAG, "Failed to $action", error)
                _uiState.update { state ->
                    state.copy(toastMessage = "Couldn't $action. Please try again.")
                }
            } catch (error: LinkageError) {
                // Missing/altered framework or JNI symbols on a custom ROM
                // disable only this action, never the Settings destination.
                android.util.Log.e(SETTINGS_TAG, "Unsupported platform action: $action", error)
                _uiState.update { state ->
                    state.copy(toastMessage = "This action isn't supported on this device.")
                }
            }
        }

    private val eqPreviews = Channel<Triple<Boolean, Float, FloatArray>>(Channel.CONFLATED)

    private suspend fun applyNativeAudio(block: (NativeAudioEngine) -> Unit) =
        withContext(Dispatchers.Default) { block(audioEngine.get()) }

    init {
        viewModelScope.launch {
            for ((enabled, preamp, gains) in eqPreviews) {
                try {
                    applyNativeAudio { it.setEqualizer(enabled, preamp, gains) }
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    android.util.Log.e(SETTINGS_TAG, "Equalizer preview failed", error)
                    _uiState.update { it.copy(toastMessage = "Couldn't apply equalizer settings.") }
                } catch (error: LinkageError) {
                    android.util.Log.e(SETTINGS_TAG, "Equalizer unavailable", error)
                    _uiState.update { it.copy(toastMessage = "Equalizer isn't available on this device.") }
                }
            }
        }
        viewModelScope.launch {
            equalizer.collect {
                immediateEqEnabled = it.enabled
                immediatePreampDb = it.preampDb
                immediateEqGains = it.gainsDb.toFloatArray()
            }
        }
        viewModelScope.launch {
            generateRepository.observeRecommendationExclusions()
                .withSettingsFallback("recommendation exclusions", emptyList())
                .collect { exclusions ->
                    _uiState.update { it.copy(recommendationExclusionCount = exclusions.size) }
                }
        }
        calculateCacheSize()
    }

    fun refreshRecommendationExclusionCount() {
        launchSettingsAction("refresh exclusions") {
            val count = generateRepository.recommendationExclusionCount()
            _uiState.update { it.copy(recommendationExclusionCount = count) }
        }
    }

    private val _cacheSizeText = MutableStateFlow("0.0 MB")
    val cacheSizeText: StateFlow<String> = _cacheSizeText.asStateFlow()

    fun calculateCacheSize() {
        viewModelScope.launch(Dispatchers.IO) {
            var totalBytes = musicPlayer.getAudioCacheUsageMb() * 1024 * 1024
            val _ = runCatching {
                context.cacheDir?.walkTopDown()?.forEach { file ->
                    if (file.isFile && !file.absolutePath.contains("download", ignoreCase = true)) {
                        totalBytes += file.length()
                    }
                }
            }
            val mb = totalBytes / (1024.0 * 1024.0)
            val formatted = if (mb < 0.1) "0.0 MB" else String.format(java.util.Locale.US, "%.1f MB", mb)
            _cacheSizeText.value = formatted
        }
    }

    fun clearCache() {
        viewModelScope.launch(Dispatchers.IO) {
            musicPlayer.clearAudioCache()
            val _ = runCatching {
                context.cacheDir?.listFiles()?.forEach { file: java.io.File ->
                    if (file.isDirectory && !file.name.contains("download", ignoreCase = true)) {
                        file.deleteRecursively()
                    } else if (file.isFile) {
                        file.delete()
                    }
                }
            }
            calculateCacheSize()
            _uiState.update { it.copy(toastMessage = "Temporary audio & image cache cleared") }
        }
    }

    // ── Integrations / Scrobbling: Last.fm is optional and lives here, not
    //    in onboarding. Bring-your-own-key with no shared key: everyone
    //    pastes their own API key/secret (created at last.fm/api/account/
    //    create) before connecting. Connect/disconnect anytime; stats +
    //    scrobbling degrade to local-first when disconnected. ──

    /** True when a Last.fm username is persisted (scrobbles sync globally). */
    val isLastFmConnected: StateFlow<Boolean> = session
        .map { it.username.isNotBlank() }
        .stateIn(viewModelScope, SettingsSharing, false)

    /**
     * True when the user pasted their own API key + secret. There is no
     * shared key: web auth and every Last.fm call require this.
     */
    val hasApiKey: StateFlow<Boolean> = session
        .map { it.apiKey.isNotBlank() && it.apiSecret.isNotBlank() }
        .stateIn(viewModelScope, SettingsSharing, false)

    fun saveApiCredentials(apiKey: String, apiSecret: String) {
        val key = apiKey.trim()
        val secret = apiSecret.trim()
        if (key.length < 16 || secret.length < 16) {
            _uiState.update { it.copy(toastMessage = "That key/secret looks too short — check both fields") }
            return
        }
        launchSettingsAction("save API credentials") {
            authRepository.saveApiCredentials(key, secret)
            _uiState.update { it.copy(toastMessage = "API key saved — now connect Last.fm") }
        }
    }

    /** Forgets the saved key (e.g. it was revoked). Reconnecting needs a key again. */
    fun clearApiKey() {
        launchSettingsAction("remove the API key") {
            sessionPreferences.setApiCredentials("", "")
            _uiState.update { it.copy(toastMessage = "API key removed") }
        }
    }

    /** Pending Last.fm web-auth URL for Settings to open in Custom Tabs. Null when idle. */
    private val _lastFmAuthUrl = MutableStateFlow<String?>(null)
    val lastFmAuthUrl: StateFlow<String?> = _lastFmAuthUrl.asStateFlow()

    private val _lastFmConnecting = MutableStateFlow(false)
    val lastFmConnecting: StateFlow<Boolean> = _lastFmConnecting.asStateFlow()

    init {
        // Complete Settings-initiated Last.fm web auth from the app callback.
        // AuthViewModel observes the same singleton for the (legacy) login
        // path; both funnel through AuthRepository.completeWebAuth.
        viewModelScope.launch {
            authCallback.pendingToken.collect { token ->
                token ?: return@collect
                if (_lastFmAuthUrl.value == null && !_lastFmConnecting.value) return@collect
                authCallback.consume(token)
                _lastFmConnecting.value = true
                try {
                    val result = authRepository.completeWebAuth(token)
                    if (result.isFailure) {
                        _uiState.update {
                            it.copy(toastMessage = result.exceptionOrNull()?.message ?: "Could not connect Last.fm")
                        }
                    } else {
                        val _ = runCatching { sessionPreferences.exitGuestMode() }
                        _uiState.update { it.copy(toastMessage = "Last.fm connected") }
                    }
                } finally {
                    _lastFmConnecting.value = false
                    _lastFmAuthUrl.value = null
                }
            }
        }
    }

    /** Starts Last.fm web auth; the URL flows to Settings via [lastFmAuthUrl]. */
    fun beginLastFmConnect() {
        val url = authRepository.authUrl()
        if (url == null) {
            _uiState.update { it.copy(toastMessage = "Paste your API key below first — then connect") }
            return
        }
        _lastFmAuthUrl.value = url
    }

    fun cancelLastFmConnect() {
        _lastFmAuthUrl.value = null
        _lastFmConnecting.value = false
    }

    fun onReturnedFromBrowser() {
        authCallback.pendingToken.value?.let { token ->
            // Collected by the init observer above; this is a resume fallback.
        }
    }

    fun disconnectLastFm() {
        launchSettingsAction("disconnect Last.fm") {
            authRepository.signOut()
            _lastFmAuthUrl.value = null
            _uiState.update { it.copy(toastMessage = "Last.fm disconnected — using local stats") }
        }
    }

    fun logOut(onComplete: () -> Unit) {
        launchSettingsAction("log out") {
            sessionPreferences.logOutApiCredentials()
            onComplete()
        }
    }

    fun clearSession(onComplete: () -> Unit) {
        launchSettingsAction("clear the session") {
            sessionPreferences.clearAll()
            onComplete()
        }
    }

    // ── Appearance (§8.2 / §8.3 / §8.4) ──

    fun setThemeMode(mode: ThemeMode) = launchSettingsAction("update theme mode") { themeRepository.setThemeMode(mode) }
    fun setAmoled(enabled: Boolean) = launchSettingsAction("update AMOLED mode") { themeRepository.setAmoled(enabled) }
    fun setLiquidGlass(enabled: Boolean) = launchSettingsAction("update Liquid Glass") { themeRepository.setLiquidGlass(enabled) }
    fun setAccentMode(mode: AccentMode) = launchSettingsAction("update accent mode") { themeRepository.setMode(mode) }
    fun setManualAccent(color: Color) = launchSettingsAction("update accent color") { themeRepository.setManualAccent(color) }
    fun openColorWheel() = _uiState.update { it.copy(showColorWheel = true) }
    fun dismissColorWheel() = _uiState.update { it.copy(showColorWheel = false) }
    fun applyCustomColor(color: Color) {
        setManualAccent(color)
        dismissColorWheel()
    }

    fun setDynamicNowPlaying(enabled: Boolean) = launchSettingsAction("update dynamic theme") { themeRepository.setDynamicNowPlaying(enabled) }
    fun setUseCustomFont(enabled: Boolean) = launchSettingsAction("update the app font") { settingsPreferences.setUseCustomFont(enabled) }
    fun setPreferLosslessStreaming(enabled: Boolean) = launchSettingsAction("update streaming preference") { settingsPreferences.setPreferLosslessStreaming(enabled) }
    fun setLosslessQuality(quality: Int) = launchSettingsAction("update streaming quality") { settingsPreferences.setLosslessQuality(quality) }
    fun setDownloadQuality(quality: Int) = launchSettingsAction("update download quality") { settingsPreferences.setDownloadQuality(quality) }
    fun setStudioMasterClarity(enabled: Boolean) {
        // Apply immediately; DataStore persists the same state for future engine instances.
        launchSettingsAction("update Studio Master Clarity") {
            applyNativeAudio { it.setStudioMasterClarity(enabled) }
            settingsPreferences.setStudioMasterClarity(enabled)
            if (enabled) {
                // Enabling DSP clarity disables Bit-Perfect mode
                settingsPreferences.setBitPerfectEnabled(false)
                applyNativeAudio { it.setBitPerfect(false) }
            }
        }
    }
    fun setBitPerfectEnabled(enabled: Boolean) {
        launchSettingsAction("update Bit-Perfect mode") {
            applyNativeAudio { it.setBitPerfect(enabled) }
            settingsPreferences.setBitPerfectEnabled(enabled)
            if (enabled) {
                // When Bit-Perfect is turned on, automatically turn off Studio Master Clarity
                settingsPreferences.setStudioMasterClarity(false)
                applyNativeAudio { it.setStudioMasterClarity(false) }
            }
        }
    }
    fun setCellularStreamingQuality(quality: Int) = launchSettingsAction("update cellular quality") {
        settingsPreferences.setCellularStreamingQuality(quality)
    }
    fun setWifiStreamingQuality(quality: Int) = launchSettingsAction("update Wi-Fi quality") {
        settingsPreferences.setWifiStreamingQuality(quality)
    }
    fun setAutoDataSaverEnabled(enabled: Boolean) = launchSettingsAction("update Auto Data Saver setting") {
        settingsPreferences.setAutoDataSaverEnabled(enabled)
    }
    fun setCellularQuality(quality: Int) = setCellularStreamingQuality(quality)
    fun setWifiQuality(quality: Int) = setWifiStreamingQuality(quality)
    fun setAutoNetworkQualityEnabled(enabled: Boolean) = setAutoDataSaverEnabled(enabled)
    fun setLyricsUiVersion(version: LyricsUiVersion) = launchSettingsAction("update lyrics UI version") { settingsPreferences.setLyricsUiVersion(version) }
    fun setWordByWordLyrics(enabled: Boolean) = launchSettingsAction("update word-by-word lyrics") { settingsPreferences.setWordByWordLyrics(enabled) }
    fun setShowLyricsTranslation(enabled: Boolean) = launchSettingsAction("update lyrics translation setting") { settingsPreferences.setShowLyricsTranslation(enabled) }
    fun setShowLyricsPhonetic(enabled: Boolean) = launchSettingsAction("update lyrics phonetic setting") { settingsPreferences.setShowLyricsPhonetic(enabled) }
    fun setLyricsAnimation(animation: com.specttre404.lastxwave.data.local.LyricsAnimation) = launchSettingsAction("update lyrics animation") { settingsPreferences.setLyricsAnimation(animation) }
    fun setCrossfadeEnabled(enabled: Boolean) = launchSettingsAction("update crossfade") { settingsPreferences.setCrossfadeEnabled(enabled) }
    fun setCrossfadeSeconds(seconds: Int) = launchSettingsAction("update crossfade duration") {
        settingsPreferences.setCrossfadeSeconds(seconds.coerceIn(1, 12))
    }
    fun setSkipSilenceEnabled(enabled: Boolean) = launchSettingsAction("update skip silence") {
        settingsPreferences.setSkipSilenceEnabled(enabled)
    }
    fun setLoudnessNormalizationEnabled(enabled: Boolean) = launchSettingsAction("update loudness normalization") {
        settingsPreferences.setLoudnessNormalizationEnabled(enabled)
    }
    fun setSponsorBlockEnabled(enabled: Boolean) = launchSettingsAction("update SponsorBlock setting") {
        settingsPreferences.setSponsorBlockEnabled(enabled)
    }
    fun setSkipMusicVideoIntros(enabled: Boolean) = launchSettingsAction("update skip intros setting") {
        settingsPreferences.setSkipMusicVideoIntros(enabled)
    }
    fun setShakeToSkipEnabled(enabled: Boolean) = launchSettingsAction("update Shake to Skip setting") {
        settingsPreferences.setShakeToSkipEnabled(enabled)
    }
    fun setCrossfeedEnabled(enabled: Boolean) = launchSettingsAction("update crossfeed setting") {
        settingsPreferences.setCrossfeedEnabled(enabled)
    }
    fun setCrossfeedLevelDb(levelDb: Float) = launchSettingsAction("update crossfeed level") {
        settingsPreferences.setCrossfeedLevelDb(levelDb)
    }
    fun setCrossfeedCutoffHz(cutoffHz: Float) = launchSettingsAction("update crossfeed cutoff") {
        settingsPreferences.setCrossfeedCutoffHz(cutoffHz)
    }
    fun setPlayerCoverStyle(style: com.specttre404.lastxwave.data.local.PlayerCoverStyle) = launchSettingsAction("update player cover style") {
        settingsPreferences.setPlayerCoverStyle(style)
    }
    fun setWavySeekbarEnabled(enabled: Boolean) = launchSettingsAction("update seekbar style") {
        settingsPreferences.setWavySeekbarEnabled(enabled)
    }
    fun setSeekbarStyle(style: com.specttre404.lastxwave.data.local.SeekbarStyle) = launchSettingsAction("update seekbar style variant") {
        settingsPreferences.setSeekbarStyle(style)
    }
    fun setDownloadLyrics(enabled: Boolean) = launchSettingsAction("update download lyrics setting") {
        settingsPreferences.setDownloadLyrics(enabled)
    }
    fun setLrcRedEnabled(enabled: Boolean) = launchSettingsAction("update LRC.red enabled") {
        settingsPreferences.setLrcRedEnabled(enabled)
    }
    fun setSyncLrcEnabled(enabled: Boolean) = launchSettingsAction("update SyncLRC enabled") {
        settingsPreferences.setSyncLrcEnabled(enabled)
    }
    fun setLyricsSourceMode(mode: com.specttre404.lastxwave.data.local.LyricsSourceMode) = launchSettingsAction("update lyrics source mode") {
        settingsPreferences.setLyricsSourceMode(mode)
    }

    /** Persists + applies; AppLocaleManager owns error handling and threading. */
    fun setAppLanguage(language: AppLanguage) {
        appLocaleManager.applyLanguage(language)
    }



    fun setBufferTuning(minBufferMs: Int, maxBufferMs: Int, bufferForPlaybackMs: Int, bufferForPlaybackAfterRebufferMs: Int) = launchSettingsAction("update buffer tuning") {
        settingsPreferences.setBufferTuning(minBufferMs, maxBufferMs, bufferForPlaybackMs, bufferForPlaybackAfterRebufferMs)
    }

    fun setDynamicNotchSettings(enabled: Boolean, topMarginDp: Int, widthDp: Int, dismissSec: Int) = launchSettingsAction("update notch settings") {
        settingsPreferences.setDynamicNotchSettings(enabled, topMarginDp, widthDp, dismissSec)
    }

    fun setCacheQuotaMb(quotaMb: Long) = launchSettingsAction("update cache quota") {
        settingsPreferences.setCacheQuotaMb(quotaMb)
    }

    fun setBitPerfectRoutingMode(mode: com.specttre404.lastxwave.data.local.BitPerfectRoutingMode) = launchSettingsAction("update bit-perfect routing mode") {
        settingsPreferences.setBitPerfectRoutingMode(mode)
    }

    fun setStatusBarLyricsEnabled(enabled: Boolean) = launchSettingsAction("update status bar lyrics") {
        settingsPreferences.setStatusBarLyricsEnabled(enabled)
    }

    fun setGlassClarity(clarity: Float) = launchSettingsAction("update glass clarity") {
        settingsPreferences.setGlassClarity(clarity)
    }

    fun setReduceTransparency(enabled: Boolean) = launchSettingsAction("update reduce transparency") {
        settingsPreferences.setReduceTransparency(enabled)
    }

    fun setHighContrastEnabled(enabled: Boolean) = launchSettingsAction("update high contrast") {
        settingsPreferences.setHighContrastEnabled(enabled)
    }

    fun setStartPage(option: com.specttre404.lastxwave.util.StartPageOption) = launchSettingsAction("update start page") {
        settingsPreferences.setStartPage(option)
    }

    fun setShowDownloadsNavTab(enabled: Boolean) = launchSettingsAction("update downloads nav tab") {
        settingsPreferences.setShowDownloadsNavTab(enabled)
    }

    fun setHideNavLabels(enabled: Boolean) = launchSettingsAction("update hide nav labels") {
        settingsPreferences.setHideNavLabels(enabled)
    }

    fun setListCoverSize(size: com.specttre404.lastxwave.util.ListCoverSize) = launchSettingsAction("update list cover size") {
        settingsPreferences.setListCoverSize(size)
    }

    fun setRememberLastFeedFilter(enabled: Boolean) = launchSettingsAction("update remember feed filter") {
        settingsPreferences.setRememberLastFeedFilter(enabled)
    }

    fun setLastFeedFilter(filter: String) = launchSettingsAction("update last feed filter") {
        settingsPreferences.setLastFeedFilter(filter)
    }

    fun setDisableDynamicPlayerColor(disabled: Boolean) = launchSettingsAction("update dynamic player color") {
        settingsPreferences.setDisableDynamicPlayerColor(disabled)
    }

    fun setDisableSwipeToChangeTrack(disabled: Boolean) = launchSettingsAction("update disable swipe to change track") {
        settingsPreferences.setDisableSwipeToChangeTrack(disabled)
    }

    fun setRememberRepeatMode(enabled: Boolean) = launchSettingsAction("update remember repeat mode") {
        settingsPreferences.setRememberRepeatMode(enabled)
    }

    fun setSanitizeSharedLinks(enabled: Boolean) = launchSettingsAction("update sanitize shared links") {
        settingsPreferences.setSanitizeSharedLinks(enabled)
    }

    fun setForcePortraitOrientation(enabled: Boolean) = launchSettingsAction("update force portrait orientation") {
        settingsPreferences.setForcePortraitOrientation(enabled)
    }

    fun setEqualizer(enabled: Boolean, preampDb: Float, gainsDb: FloatArray) = launchSettingsAction("update equalizer") {
        equalizerPreferences.applyCustomSettings(
            com.specttre404.lastxwave.data.local.EqualizerSettings(
                enabled = enabled,
                preampDb = preampDb,
                gainsDb = gainsDb.toList(),
            )
        )
    }

    fun setMbcPreset(presetId: Int) = launchSettingsAction("update MBC preset") {
        settingsPreferences.setMbcPreset(presetId)
        musicPlayer.setMbcPreset(presetId)
    }

    fun setStereoBalance(balance: Float) = launchSettingsAction("update stereo balance") {
        settingsPreferences.setStereoBalance(balance)
        musicPlayer.setStereoBalance(balance)
    }

    fun setMonoDownmix(enabled: Boolean) = launchSettingsAction("update mono downmix") {
        settingsPreferences.setMonoDownmix(enabled)
        musicPlayer.setMonoDownmix(enabled)
    }

    fun setHearingGuardLimitDb(limitDb: Float) = launchSettingsAction("update hearing guard") {
        settingsPreferences.setHearingGuardLimitDb(limitDb)
        musicPlayer.setHearingGuardLimitDb(limitDb)
    }

    fun setLiveprogGainDb(gainDb: Float) = launchSettingsAction("update Liveprog gain") {
        musicPlayer.setLiveprogGainDb(gainDb)
    }

    fun exportPlaylistsToM3u8(): String {
        val playlists = allPlaylists.value
        val allTracks = playlists.flatMap { it.tracks }.map {
            com.specttre404.lastxwave.playback.PlayableTrack(title = it.name, artist = it.artist, album = it.album)
        }
        return com.specttre404.lastxwave.data.playlist.PlaylistM3uCsvCodec.exportToM3u8("LastWave Export", allTracks)
    }

    fun exportPlaylistsToCsv(): String {
        val playlists = allPlaylists.value
        val allTracks = playlists.flatMap { it.tracks }.map {
            com.specttre404.lastxwave.playback.PlayableTrack(title = it.name, artist = it.artist, album = it.album)
        }
        return com.specttre404.lastxwave.data.playlist.PlaylistM3uCsvCodec.exportToCsv(allTracks)
    }

    fun writeTextToUri(uri: android.net.Uri, content: String, label: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val success = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(content.toByteArray(Charsets.UTF_8))
                }
                true
            }.getOrDefault(false)
            withContext(Dispatchers.Main) {
                if (success) {
                    showToast("Exported $label successfully")
                } else {
                    showToast("Failed to export $label")
                }
            }
        }
    }

    fun importCsvFromUri(uri: android.net.Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val content: String? = runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.bufferedReader(Charsets.UTF_8).readText()
                }
            }.getOrNull()

            if (content.isNullOrBlank()) {
                withContext(Dispatchers.Main) { showToast("Failed to read CSV file") }
                return@launch
            }

            var title = "Imported CSV Playlist"
            val _ = runCatching {
                context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                        if (nameIdx >= 0) {
                            val name = cursor.getString(nameIdx)
                            if (!name.isNullOrBlank()) {
                                title = name.removeSuffix(".csv").removeSuffix(".CSV")
                            }
                        }
                    }
                }
            }

            importCsvPlaylist(title, content)
        }
    }

    fun importCsvPlaylist(title: String, csvContent: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val importedTracks = com.specttre404.lastxwave.data.playlist.PlaylistM3uCsvCodec.importFromCsv(csvContent)
            if (importedTracks.isEmpty()) {
                withContext(Dispatchers.Main) { showToast("No valid tracks found in CSV") }
                return@launch
            }

            val generated = importedTracks.map {
                com.specttre404.lastxwave.data.generate.GeneratedTrack(
                    name = it.title,
                    artist = it.artist,
                    album = it.album,
                    artworkUrl = it.artworkUrl,
                )
            }

            val displayTitle = title.ifBlank { "Imported CSV Playlist" }
            playlistRepository.save(
                title = displayTitle,
                subtitle = "Imported from CSV • ${generated.size} tracks",
                mode = "custom",
                tracks = generated,
            )

            withContext(Dispatchers.Main) { showToast("Imported '$displayTitle' (${generated.size} tracks)") }
        }
    }

    fun setAudioOffloadEnabled(enabled: Boolean) = launchSettingsAction("update audio offload") {
        settingsPreferences.setAudioOffloadEnabled(enabled)
    }

    fun setPreferredAudioCodec(codec: com.specttre404.lastxwave.data.local.PreferredAudioCodec) = launchSettingsAction("update preferred audio codec") {
        settingsPreferences.setPreferredAudioCodec(codec)
    }

    fun setSilenceSettings(thresholdDb: Float, minDurationMs: Long) = launchSettingsAction("update silence settings") {
        settingsPreferences.setSilenceSettings(thresholdDb, minDurationMs)
    }

    fun setIncognitoMode(enabled: Boolean) = launchSettingsAction("update incognito mode") {
        com.specttre404.lastxwave.security.GhostSessionPolicy.setActive(enabled)
        settingsPreferences.setIncognitoMode(enabled)
    }

    fun toggleIncognitoGhostMode() = launchSettingsAction("toggle ghost mode") {
        val next = !misc.value.isIncognitoMode
        com.specttre404.lastxwave.security.GhostSessionPolicy.setActive(next)
        settingsPreferences.setIncognitoMode(next)
        _uiState.update { it.copy(toastMessage = if (next) "Ghost Mode ON — zero history or scrobbles" else "Ghost Mode OFF — logging live") }
    }

    fun setVaultLockAppEnabled(enabled: Boolean) = launchSettingsAction("update app vault lock") {
        settingsPreferences.setVaultLockAppEnabled(enabled)
        if (!enabled) com.specttre404.lastxwave.security.VaultBiometricLock.lockScope(com.specttre404.lastxwave.security.VaultLockScope.APP_LAUNCH)
    }

    fun setVaultLockCratesEnabled(enabled: Boolean) = launchSettingsAction("update crates vault lock") {
        settingsPreferences.setVaultLockCratesEnabled(enabled)
        if (!enabled) com.specttre404.lastxwave.security.VaultBiometricLock.lockScope(com.specttre404.lastxwave.security.VaultLockScope.PRIVATE_CRATES)
    }

    fun setVaultLockKeysEnabled(enabled: Boolean) = launchSettingsAction("update keys vault lock") {
        settingsPreferences.setVaultLockKeysEnabled(enabled)
        if (!enabled) com.specttre404.lastxwave.security.VaultBiometricLock.lockScope(com.specttre404.lastxwave.security.VaultLockScope.API_KEYS)
    }

    fun setDohProvider(provider: com.specttre404.lastxwave.network.DohProvider) = launchSettingsAction("update DoH provider") {
        val misc = misc.value
        settingsPreferences.setDohProviderName(provider.id)
        com.specttre404.lastxwave.network.PrivacyDnsAndProxy.updateConfig(
            com.specttre404.lastxwave.network.PrivacyNetworkConfig(
                dohProvider = provider,
                customDohUrl = misc.customDohUrl,
                proxyType = com.specttre404.lastxwave.network.ProxyType.fromId(misc.proxyType),
                proxyHost = misc.proxyHost,
                proxyPort = misc.proxyPort,
            ),
        )
    }

    fun setCustomDohUrl(rawUrl: String) = launchSettingsAction("update custom DoH URL") {
        val validated = com.specttre404.lastxwave.network.PrivacyDnsAndProxy.validateDohUrl(rawUrl)
        if (rawUrl.isNotBlank() && validated == null) {
            _uiState.update { it.copy(toastMessage = "DoH URL needs valid https:// host with zero creds") }
            return@launchSettingsAction
        }
        val clean = validated.orEmpty()
        settingsPreferences.setCustomDohUrl(clean)
        val misc = misc.value
        com.specttre404.lastxwave.network.PrivacyDnsAndProxy.updateConfig(
            com.specttre404.lastxwave.network.PrivacyNetworkConfig(
                dohProvider = com.specttre404.lastxwave.network.DohProvider.fromId(misc.dohProviderName),
                customDohUrl = clean,
                proxyType = com.specttre404.lastxwave.network.ProxyType.fromId(misc.proxyType),
                proxyHost = misc.proxyHost,
                proxyPort = misc.proxyPort,
            ),
        )
        _uiState.update { it.copy(toastMessage = if (clean.isBlank()) "Custom DoH cleared" else "Custom DoH locked in live") }
    }

    fun setProxyConfig(type: com.specttre404.lastxwave.network.ProxyType, host: String, port: Int) = launchSettingsAction("update proxy rig") {
        if (!com.specttre404.lastxwave.network.PrivacyDnsAndProxy.validateProxyConfig(type, host, port)) {
            _uiState.update { it.copy(toastMessage = "Need valid proxy host and port (1–65535)") }
            return@launchSettingsAction
        }
        val cleanHost = if (type == com.specttre404.lastxwave.network.ProxyType.NONE) "" else host.trim()
        val cleanPort = if (type == com.specttre404.lastxwave.network.ProxyType.NONE) 0 else port
        settingsPreferences.setProxyConfig(type.id, cleanHost, cleanPort)
        val misc = misc.value
        com.specttre404.lastxwave.network.PrivacyDnsAndProxy.updateConfig(
            com.specttre404.lastxwave.network.PrivacyNetworkConfig(
                dohProvider = com.specttre404.lastxwave.network.DohProvider.fromId(misc.dohProviderName),
                customDohUrl = misc.customDohUrl,
                proxyType = type,
                proxyHost = cleanHost,
                proxyPort = cleanPort,
            ),
        )
        _uiState.update { it.copy(toastMessage = if (type == com.specttre404.lastxwave.network.ProxyType.NONE) "Proxy bypassed — direct rig" else "${type.label} proxy active live") }
    }

    fun toggleSponsorBlockCategory(categoryId: String) = launchSettingsAction("toggle SponsorBlock category") {
        val current = misc.value.sponsorBlockEnabledCategories
        val next = if (categoryId in current) current - categoryId else current + categoryId
        settingsPreferences.setSponsorBlockEnabledCategories(next)
    }

    fun resetSponsorBlockTimeSaved() = launchSettingsAction("reset SponsorBlock time saved") {
        settingsPreferences.resetSponsorBlockTimeSaved()
        _uiState.update { it.copy(toastMessage = "Fluff time-saved counter wiped") }
    }

    fun unghostQuarantinedArtist(artistName: String) = launchSettingsAction("un-ghost quarantined artist") {
        aiMusicShield.unghostAndWhitelistArtist(artistName)
        _uiState.update { it.copy(toastMessage = "Un-ghosted $artistName as human") }
    }

    fun clearSlopQuarantine() = launchSettingsAction("clear slop quarantine") {
        com.specttre404.lastxwave.data.filter.AiMusicShield.clearQuarantine()
        _uiState.update { it.copy(toastMessage = "Quarantine vault wiped") }
    }

    fun setSingleBandQ(bandIndex: Int, q: Float) = launchSettingsAction("update single band Q") {
        equalizerPreferences.setSingleBandQ(bandIndex, q)
    }

    fun setUiScaleFactor(scale: Float) = launchSettingsAction("update UI density scale") {
        settingsPreferences.setUiScaleFactor(scale)
    }

    fun setLyricsOffsetMs(offsetMs: Long) = launchSettingsAction("update lyrics sync offset") {
        settingsPreferences.setLyricsOffsetMs(offsetMs)
    }

    fun setMiniPlayerSwipeStyle(style: com.specttre404.lastxwave.data.local.MiniPlayerSwipeStyle) = launchSettingsAction("update mini player swipe style") {
        settingsPreferences.setMiniPlayerSwipeStyle(style)
    }

    fun searchAutoEqProfiles(query: String): List<com.specttre404.lastxwave.data.eq.AutoEqProfile> {
        return autoEqRepository.searchProfiles(query)
    }

    fun applyAutoEqProfile(profile: com.specttre404.lastxwave.data.eq.AutoEqProfile) = launchSettingsAction("apply AutoEQ profile") {
        autoEqRepository.applyProfile(profile)
        _uiState.update { it.copy(toastMessage = "Applied AutoEQ for ${profile.name}") }
    }

    fun backupToWebDav(serverUrl: String, user: String, pass: String, secretKey: String) = launchSettingsAction("WebDAV backup") {
        val success = webDavSyncManager.backupToWebDav(serverUrl, user, pass, secretKey)
        _uiState.update { it.copy(toastMessage = if (success) "WebDAV backup successful" else "WebDAV backup failed") }
    }

    fun loadImpulseResponseUri(context: android.content.Context, uri: android.net.Uri) = launchSettingsAction("load IR WAV") {
        val wetMix = misc.value.convolutionWetLevel
        val preDelay = misc.value.convolutionPreDelayMs
        val result = SettingsDspController.loadImpulseResponse(context, uri, wetMix, preDelay, audioEngine.get())
        if (result.success) {
            settingsPreferences.setConvolutionPresetId(com.specttre404.lastxwave.data.audio.ConvolutionRoomPreset.CUSTOM_WAV_ID)
        }
        _uiState.update { it.copy(toastMessage = result.statusMessage) }
    }

    fun applyConvolutionPreset(preset: com.specttre404.lastxwave.data.audio.ConvolutionRoomPreset) = launchSettingsAction("apply IR room preset") {
        val wetMix = misc.value.convolutionWetLevel
        val preDelay = misc.value.convolutionPreDelayMs
        settingsPreferences.setConvolutionPresetId(preset.id)
        val result = SettingsDspController.loadProceduralPreset(preset, wetMix, preDelay, audioEngine.get())
        _uiState.update { it.copy(toastMessage = result.statusMessage) }
    }

    fun clearImpulseResponse() = launchSettingsAction("clear IR WAV") {
        settingsPreferences.setConvolutionPresetId(com.specttre404.lastxwave.data.audio.ConvolutionRoomPreset.OFF_ID)
        val msg = SettingsDspController.clearImpulseResponse(audioEngine.get())
        _uiState.update { it.copy(toastMessage = msg) }
    }

    fun setConvolutionWetLevel(level: Float) = launchSettingsAction("update convolution wet level") {
        settingsPreferences.setConvolutionWetLevel(level)
        audioEngine.get().setConvolutionParams(level, misc.value.convolutionPreDelayMs)
    }

    fun setConvolutionPreDelayMs(delayMs: Float) = launchSettingsAction("update convolution pre-delay") {
        settingsPreferences.setConvolutionPreDelayMs(delayMs)
        audioEngine.get().setConvolutionParams(misc.value.convolutionWetLevel, delayMs)
    }

    fun stashOutputAudioProfileForActiveRig() = launchSettingsAction("save output audio profile") {
        val activeType = com.specttre404.lastxwave.playback.AudioOutputProfileManager.detectActiveOutputType(context)
        val currentMap = com.specttre404.lastxwave.playback.AudioOutputProfileManager.decodeProfiles(misc.value.outputProfilesJson).toMutableMap()
        val eq = equalizer.value
        currentMap[activeType] = com.specttre404.lastxwave.playback.OutputAudioProfile(
            eqPresetName = eq.presetName,
            eqGainsDb = eq.gainsDb,
            autoEqId = null,
            crossfeedEnabled = misc.value.crossfeedEnabled,
            spatialEnabled = false,
            bassHapticsEnabled = misc.value.bassHapticsEnabled,
            preampCeilingDb = eq.preampDb,
        )
        settingsPreferences.setOutputProfilesJson(
            com.specttre404.lastxwave.playback.AudioOutputProfileManager.encodeProfiles(currentMap),
        )
        _uiState.update { it.copy(toastMessage = "Stashed EQ & DSP rig for ${activeType.label}") }
    }

    fun setAutoSwitchOutputProfile(enabled: Boolean) = launchSettingsAction("update auto switch output profile") {
        settingsPreferences.setAutoSwitchOutputProfile(enabled)
    }

    fun setPauseOnOutputUnplug(enabled: Boolean) = launchSettingsAction("update pause on unplug") {
        settingsPreferences.setPauseOnOutputUnplug(enabled)
    }

    fun setAutoResumeOnReconnect(enabled: Boolean) = launchSettingsAction("update auto resume on reconnect") {
        settingsPreferences.setAutoResumeOnReconnect(enabled)
    }

    fun setAudioFocusMode(mode: com.specttre404.lastxwave.playback.AudioFocusMode) = launchSettingsAction("update audio focus mode") {
        settingsPreferences.setAudioFocusMode(mode.id)
    }

    fun setVolumeBoostDb(boostDb: Float) = launchSettingsAction("update volume boost") {
        settingsPreferences.setVolumeBoostDb(boostDb)
        audioEngine.get().setVolumeBoostDb(boostDb)
    }

    fun setHardwareVolumeSteps(steps: Int) = launchSettingsAction("update hardware volume steps") {
        settingsPreferences.setHardwareVolumeSteps(steps)
        com.specttre404.lastxwave.playback.UsbDacVolumeController.setVolumeSteps(steps)
    }

    fun setReplayGainMode(mode: com.specttre404.lastxwave.playback.ReplayGainMode) = launchSettingsAction("update replaygain mode") {
        settingsPreferences.setReplayGainMode(mode.id)
    }

    fun setReplayGainTargetLufs(lufs: Float) = launchSettingsAction("update replaygain target lufs") {
        settingsPreferences.setReplayGainTargetLufs(lufs)
    }

    fun setReplayGainFallbackPreampDb(preampDb: Float) = launchSettingsAction("update replaygain fallback preamp") {
        settingsPreferences.setReplayGainFallbackPreampDb(preampDb)
    }

    fun setGaplessPrebufferMs(ms: Int) = launchSettingsAction("update gapless prebuffer") {
        settingsPreferences.setGaplessPrebufferMs(ms)
    }

    fun setSilenceThresholdDb(db: Float) = launchSettingsAction("update silence threshold") {
        settingsPreferences.setSilenceSettings(db.coerceIn(-50f, -30f), misc.value.minSilenceDurationMs.coerceIn(150L, 1000L))
    }

    fun setMinSilenceDurationMs(ms: Long) = launchSettingsAction("update min silence duration") {
        settingsPreferences.setSilenceSettings(misc.value.silenceThresholdDb.coerceIn(-50f, -30f), ms.coerceIn(150L, 1000L))
    }

    fun setShowRealtimeAudioMeters(enabled: Boolean) = launchSettingsAction("update realtime audio meters") {
        settingsPreferences.setShowRealtimeAudioMeters(enabled)
    }

    fun setDoubleTapSeekSeconds(seconds: Int) = launchSettingsAction("update double tap seek seconds") {
        settingsPreferences.setDoubleTapSeekSeconds(seconds)
    }

    fun setPlayerDismissSensitivity(level: String) = launchSettingsAction("update player dismiss sensitivity") {
        settingsPreferences.setPlayerDismissSensitivity(level)
    }

    fun setKeepScreenOnInPlayer(enabled: Boolean) = launchSettingsAction("update keep screen on") {
        settingsPreferences.setKeepScreenOnInPlayer(enabled)
    }

    fun setTrackSwipeLeftAction(action: com.specttre404.lastxwave.ui.common.TrackSwipeAction) = launchSettingsAction("update swipe left action") {
        settingsPreferences.setTrackSwipeLeftAction(action.id)
    }

    fun setTrackSwipeRightAction(action: com.specttre404.lastxwave.ui.common.TrackSwipeAction) = launchSettingsAction("update swipe right action") {
        settingsPreferences.setTrackSwipeRightAction(action.id)
    }

    fun setSleepShakeToExtend(enabled: Boolean) = launchSettingsAction("update sleep shake extend") {
        settingsPreferences.setSleepShakeToExtend(enabled)
    }

    fun setPauseOnFaceDownPocket(enabled: Boolean) = launchSettingsAction("update face down pause") {
        settingsPreferences.setPauseOnFaceDownPocket(enabled)
    }

    fun setLyricsFontSizeScale(scale: Float) = launchSettingsAction("update lyrics font scale") {
        settingsPreferences.setLyricsFontSizeScale(scale)
    }

    fun setLyricsFontWeight(weight: String) = launchSettingsAction("update lyrics font weight") {
        settingsPreferences.setLyricsFontWeight(weight)
    }

    fun setLyricsAlignment(align: String) = launchSettingsAction("update lyrics alignment") {
        settingsPreferences.setLyricsAlignment(align)
    }

    fun setLyricsBlurInactiveLines(enabled: Boolean) = launchSettingsAction("update lyrics inactive blur") {
        settingsPreferences.setLyricsBlurInactiveLines(enabled)
    }

    fun setGlassPerformanceMode(mode: com.specttre404.lastxwave.ui.theme.fusion.GlassPerformanceMode) = launchSettingsAction("update glass perf mode") {
        settingsPreferences.setGlassPerformanceMode(mode.id)
    }

    fun setAppIconStyle(context: android.content.Context, style: com.specttre404.lastxwave.ui.theme.AppIconStyle) = launchSettingsAction("update app icon drip") {
        settingsPreferences.setAppIconStyle(style.id)
        com.specttre404.lastxwave.ui.theme.AppIconManager.applyAppIcon(context, style)
    }

    fun setVenomFlipEnabled(enabled: Boolean) = launchSettingsAction("update venom fluid flip") {
        settingsPreferences.setVenomFlipEnabled(enabled)
    }

    fun setMotionCoverEnabled(enabled: Boolean) = launchSettingsAction("update animated cover") {
        settingsPreferences.setMotionCoverEnabled(enabled)
    }

    fun setSmartCacheCeilingGb(gb: Int) = launchSettingsAction("update smart cache ceiling") {
        settingsPreferences.setSmartCacheCeilingGb(gb)
    }

    fun setCustomAccentColorArgb(argb: Long) = launchSettingsAction("update custom accent color") {
        settingsPreferences.setCustomAccentColorArgb(argb)
    }

    fun setUiDensityMode(mode: com.specttre404.lastxwave.ui.theme.fusion.UiDensityMode) = launchSettingsAction("update ui density mode") {
        settingsPreferences.setUiDensityMode(mode.id)
    }

    fun setPrismCornerScale(scale: com.specttre404.lastxwave.ui.theme.fusion.PrismCornerScale) = launchSettingsAction("update corner radius scale") {
        settingsPreferences.setPrismCornerScale(scale.id)
    }

    fun setHideMiniPlayerOnScrollDown(enabled: Boolean) = launchSettingsAction("update hide miniplayer on scroll") {
        settingsPreferences.setHideMiniPlayerOnScrollDown(enabled)
    }

    fun setLockscreenCoverBlurEnabled(enabled: Boolean) = launchSettingsAction("update lockscreen cover blur") {
        settingsPreferences.setLockscreenCoverBlurEnabled(enabled)
    }

    fun setCodecPillStyle(style: com.specttre404.lastxwave.ui.theme.fusion.CodecPillStyle) = launchSettingsAction("update codec pill style") {
        settingsPreferences.setCodecPillStyle(style.id)
    }

    fun setIgnoreShortClipsSec(seconds: Int) = launchSettingsAction("update short clip filter") {
        settingsPreferences.setIgnoreShortClipsSec(seconds)
    }

    fun setAutoBackupEnabled(enabled: Boolean) = launchSettingsAction("update auto backup toggle") {
        settingsPreferences.setAutoBackupEnabled(enabled)
    }

    fun runAutoBackupNow(appVersionName: String) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val payload = runCatching { backupRepository.buildBackup(appVersionName) }.getOrNull().orEmpty()
            if (payload.isBlank()) {
                _uiState.update { it.copy(toastMessage = "Auto-backup skipped: empty vault") }
                return@launch
            }
            val now = System.currentTimeMillis()
            val maxKeep = settingsPreferences.settings.first().autoBackupRetentionCount
            val outFile = com.specttre404.lastxwave.data.local.AutoBackupScheduler.writeLocalAutoBackup(
                context = context,
                payloadJson = payload,
                maxKeep = maxKeep,
                nowMs = now,
            )
            if (outFile != null) {
                settingsPreferences.setLastAutoBackupEpochMs(now)
                _uiState.update { it.copy(toastMessage = "Saved auto-backup: ${outFile.name}") }
            } else {
                _uiState.update { it.copy(toastMessage = "Couldn't write auto-backup file") }
            }
        }
    }

    fun setAudioCacheQuotaMb(quotaMb: Int) = launchSettingsAction("update audio cache quota") {
        settingsPreferences.setAudioCacheQuotaMb(quotaMb)
    }

    fun setArtworkCacheQuotaMb(quotaMb: Int) = launchSettingsAction("update artwork cache quota") {
        settingsPreferences.setArtworkCacheQuotaMb(quotaMb)
        context.getSharedPreferences("lw_cache_boot", android.content.Context.MODE_PRIVATE)
            .edit().putInt("artwork_quota_mb", quotaMb).apply()
    }

    fun setAutoClearCacheOnExit(enabled: Boolean) = launchSettingsAction("update auto clear cache on exit") {
        settingsPreferences.setAutoClearCacheOnExit(enabled)
    }

    fun setWifiOnlyPrefetch(enabled: Boolean) = launchSettingsAction("update wifi only prefetch") {
        settingsPreferences.setWifiOnlyPrefetch(enabled)
    }

    fun setPrismReflectionsEnabled(enabled: Boolean) = launchSettingsAction("update prism reflections") {
        settingsPreferences.setPrismReflectionsEnabled(enabled)
    }

    fun setTouchCausticRipplesEnabled(enabled: Boolean) = launchSettingsAction("update tap caustic ripples") {
        settingsPreferences.setTouchCausticRipplesEnabled(enabled)
    }

    fun setPrismBokehDensity(density: Float) = launchSettingsAction("update prism bokeh density") {
        settingsPreferences.setPrismBokehDensity(density)
    }

    fun setInnerTubeClientName(name: String) = launchSettingsAction("update InnerTube client") {
        settingsPreferences.setInnerTubeClientName(name)
    }

    fun setDohProviderName(name: String) = launchSettingsAction("update DoH provider") {
        settingsPreferences.setDohProviderName(name)
    }

    fun setListenBrainzToken(token: String) = launchSettingsAction("update ListenBrainz token") {
        settingsPreferences.setListenBrainzToken(token)
    }

    fun validateAndSaveListenBrainzToken(token: String) = viewModelScope.launch {
        if (token.isBlank()) {
            settingsPreferences.setListenBrainzToken("")
            _uiState.update { it.copy(toastMessage = "ListenBrainz token cleared") }
            return@launch
        }
        val result = listenBrainzClient.validateToken(token)
        result.onSuccess { username ->
            settingsPreferences.setListenBrainzToken(token)
            _uiState.update { it.copy(toastMessage = "Verified as $username! ListenBrainz enabled.") }
        }.onFailure { e ->
            _uiState.update { it.copy(toastMessage = e.message ?: "Invalid ListenBrainz token") }
        }
    }

    fun setAudiophilePalette(paletteName: String) = launchSettingsAction("update palette") {
        val color = if (paletteName.contains("expressive", ignoreCase = true)) {
            androidx.compose.ui.graphics.Color(0xFF7F52FF)
        } else {
            androidx.compose.ui.graphics.Color(0xFF00E5FF)
        }
        setManualAccent(color)
    }

    fun restoreFromWebDav(serverUrl: String, user: String, pass: String, secretKey: String) = launchSettingsAction("WebDAV restore") {
        val success = webDavSyncManager.restoreFromWebDav(serverUrl, user, pass, secretKey)
        _uiState.update { it.copy(toastMessage = if (success) "WebDAV restore successful" else "WebDAV restore failed") }
    }

    fun setLyricsTypographySettings(fontSize: Int, lineSpacing: Int, blurRadius: Int) = launchSettingsAction("update lyrics typography") {
        settingsPreferences.setLyricsTypographySettings(fontSize, lineSpacing, blurRadius)
    }

    fun muteTrack(videoId: String) = launchSettingsAction("mute track") {
        settingsPreferences.muteTrack(videoId)
    }

    fun blockArtist(artist: String) = launchSettingsAction("block artist") {
        settingsPreferences.blockArtist(artist)
    }

    fun toggleNavTab(tabId: String) = launchSettingsAction("toggle nav tab") {
        val current = settingsPreferences.settings.first().visibleNavTabs
        val updated = if (tabId in current) {
            if (current.size > 1) current - tabId else current
        } else {
            current + tabId
        }
        settingsPreferences.setVisibleNavTabs(updated)
    }

    fun setDownloadConcurrency(threads: Int) = launchSettingsAction("update download concurrency") {
        settingsPreferences.setDownloadConcurrency(threads)
    }

    fun setDownloadWifiOnly(wifiOnly: Boolean) = launchSettingsAction("update download wifi setting") {
        settingsPreferences.setDownloadWifiOnly(wifiOnly)
    }

    // ── Experimental: 31-band equalizer ──

    fun setEqualizerEnabled(enabled: Boolean) {
        immediateEqEnabled = enabled
        eqPreviews.trySend(Triple(enabled, immediatePreampDb, immediateEqGains.copyOf()))
        launchSettingsAction("update the equalizer") { equalizerPreferences.setEnabled(enabled) }
    }

    fun setPreampDb(db: Float) {
        if (!db.isFinite()) return
        immediatePreampDb = db.coerceIn(-10f, 10f)
        eqPreviews.trySend(Triple(immediateEqEnabled, immediatePreampDb, immediateEqGains.copyOf()))
        launchSettingsAction("update the preamp gain") { equalizerPreferences.setPreampDb(db) }
    }

    fun previewPreampDb(db: Float) {
        if (!db.isFinite()) return
        immediatePreampDb = db.coerceIn(-10f, 10f)
        eqPreviews.trySend(Triple(immediateEqEnabled, immediatePreampDb, immediateEqGains.copyOf()))
    }

    /** Selecting a preset also switches the EQ on — an off equalizer with a
     *  fresh preset would read as a dead control. */
    fun applyEqPreset(name: String) {
        com.specttre404.lastxwave.data.local.EqualizerPresets.byName(name)?.let { preset ->
            immediateEqEnabled = true
            immediateEqGains = preset.gainsDb.toFloatArray()
            eqPreviews.trySend(Triple(true, immediatePreampDb, immediateEqGains.copyOf()))
            launchSettingsAction("apply the equalizer preset") { equalizerPreferences.applyPreset(preset) }
        }
    }

    /** Audible preview during drag; persistence is deferred until release. */
    fun previewEqBandGain(bandIndex: Int, gainDb: Float) {
        if (bandIndex !in immediateEqGains.indices || !gainDb.isFinite()) return
        immediateEqGains = immediateEqGains.copyOf().also {
            it[bandIndex] = gainDb.coerceIn(
                -com.specttre404.lastxwave.data.local.EQ_MAX_GAIN_DB,
                com.specttre404.lastxwave.data.local.EQ_MAX_GAIN_DB,
            )
        }
        eqPreviews.trySend(Triple(immediateEqEnabled, immediatePreampDb, immediateEqGains.copyOf()))
    }

    /** Manual band drag → curve becomes Custom. */
    fun setEqBandGain(bandIndex: Int, gainDb: Float) {
        if (bandIndex !in immediateEqGains.indices) return
        previewEqBandGain(bandIndex, gainDb)
        launchSettingsAction("update the equalizer band") { equalizerPreferences.setBandGain(bandIndex, gainDb) }
    }

    fun exportCustomEqJson(): String {
        return equalizerPreferences.exportCustomEqJson(equalizer.value)
    }

    fun importCustomEqJson(jsonString: String) {
        val imported = equalizerPreferences.parseCustomEqJson(jsonString)
        if (imported != null) {
            launchSettingsAction("import EQ profile") {
                equalizerPreferences.applyCustomSettings(imported)
                _uiState.update { it.copy(toastMessage = "EQ Profile '${imported.presetName}' imported!") }
            }
        } else {
            _uiState.update { it.copy(toastMessage = "Invalid EQ Profile JSON format") }
        }
    }

    fun setFilterQ(q: Float) = launchSettingsAction("update equalizer filter Q") {
        equalizerPreferences.setFilterQ(q)
    }

    // ── Data management (§8.5) ──

    fun clearRecommendationExclusions() {
        launchSettingsAction("clear exclusions") {
            discoverRepository.clearRecommendationExclusions()
            refreshRecommendationExclusionCount()
            _uiState.update { it.copy(toastMessage = "Exclusion history cleared") }
        }
    }

    fun requestResetStats() = _uiState.update { it.copy(showResetStatsConfirm = true) }
    fun dismissResetStatsConfirm() = _uiState.update { it.copy(showResetStatsConfirm = false) }
    fun confirmResetStats() {
        launchSettingsAction("reset listening statistics") {
            songPlayStatsRepository.resetStats()
            _uiState.update { it.copy(showResetStatsConfirm = false, toastMessage = "Listening statistics reset") }
        }
    }

    fun requestClearAllData() = _uiState.update { it.copy(showClearAllConfirm = true) }
    fun dismissClearAllConfirm() = _uiState.update { it.copy(showClearAllConfirm = false) }
    fun confirmClearAllData(onComplete: () -> Unit) {
        launchSettingsAction("clear saved data") {
            sessionPreferences.clearAll()
            discoverRepository.clearRecommendationExclusions()
            playlistRepository.clearAll()
            songPlayStatsRepository.resetStats()
            _uiState.update { it.copy(showClearAllConfirm = false) }
            onComplete()
        }
    }

    // ── Backup & Restore (§8.6) ──

    fun exportBackup(uri: android.net.Uri, appVersionName: String) {
        viewModelScope.launch {
            try {
                val json = backupRepository.buildBackup(appVersionName)
                if (json.isBlank()) {
                    _uiState.update { it.copy(toastMessage = "Backup creation failed: empty data") }
                    return@launch
                }
                val bytesWritten = fileExportHelper.writeTextToUri(uri, json)
                _uiState.update { it.copy(toastMessage = "Backup saved successfully (${bytesWritten / 1024} KB)") }
            } catch (e: Exception) {
                _uiState.update { it.copy(toastMessage = "Backup failed: ${e.localizedMessage ?: e.message}") }
            }
        }
    }

    fun handleRestorePicked(uri: android.net.Uri) {
        viewModelScope.launch {
            try {
                val content = fileExportHelper.readTextFromUri(uri)
                if (content.isNullOrBlank()) {
                    _uiState.update { it.copy(toastMessage = "Selected file is empty or unreadable") }
                    return@launch
                }
                stagePendingRestore(content, uri)
            } catch (e: Exception) {
                _uiState.update { it.copy(toastMessage = "Restore read error: ${e.localizedMessage ?: e.message}") }
            }
        }
    }

    fun handleCsvPicked(uri: android.net.Uri) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                // Extract filename
                val cursor = context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                val displayName = cursor?.use {
                    if (it.moveToFirst()) it.getString(0) else null
                } ?: "Imported Playlist"

                val fileType = displayName.substringAfterLast('.', "File").uppercase()
                _uiState.update { it.copy(toastMessage = "Matching and importing $fileType songs...") }

                val inputStream = context.contentResolver.openInputStream(uri)
                    ?: error("Could not open selected playlist file")

                val (saved, result) = inputStream.use { playlistImportManager.importCsvStream(it, displayName) }
                _uiState.update {
                    it.copy(toastMessage = "Imported \"${saved.title}\": ${result.matchedCount} tracks, ${result.totalRows - result.matchedCount} skipped")
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(toastMessage = "Import failed: ${e.localizedMessage ?: e.message}")
                }
            }
        }
    }

    /** Called once the file picker returns raw file content — validates and
     *  stages the restore, showing a confirm dialog with the item count
     *  before actually applying anything (§8.6). */
    fun stagePendingRestore(content: String, uri: android.net.Uri) {
        launchSettingsAction("stage the restore") {
            val backup = try {
                kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
                    .decodeFromString(com.specttre404.lastxwave.data.backup.BackupFile.serializer(), content)
                    .takeIf { it.type == "lastwave-backup" }
            } catch (e: Exception) { null }
            val mirrorCount = playlistRepository.publicMirrorPlaylistCount(content)
            if (backup == null && mirrorCount == null) {
                _uiState.update { it.copy(toastMessage = "That isn't a LastWave backup or playlist JSON") }
                return@launchSettingsAction
            }
            _uiState.update {
                it.copy(
                    showRestoreConfirm = true,
                    pendingRestoreContent = content,
                    pendingRestorePlaylistCount = backup?.playlists?.size ?: mirrorCount,
                    pendingRestoreKind = if (backup != null) PendingRestoreKind.FULL_BACKUP else PendingRestoreKind.PLAYLIST_MIRROR,
                    pendingRestoreUri = uri,
                )
            }
        }
    }

    fun dismissRestoreConfirm() = _uiState.update {
        it.copy(
            showRestoreConfirm = false,
            pendingRestoreContent = null,
            pendingRestorePlaylistCount = null,
            pendingRestoreKind = null,
            pendingRestoreUri = null,
        )
    }

    fun confirmRestore(onComplete: () -> Unit) {
        val pending = _uiState.value
        val content = pending.pendingRestoreContent ?: return
        launchSettingsAction("restore the backup") {
            if (pending.pendingRestoreKind == PendingRestoreKind.PLAYLIST_MIRROR) {
                pending.pendingRestoreUri?.let(fileExportHelper::rememberPlaylistMirrorUri)
                playlistRepository.importPublicMirror(content)
                    .onSuccess { count ->
                        _uiState.update {
                            it.copy(
                                showRestoreConfirm = false,
                                pendingRestoreContent = null,
                                pendingRestoreKind = null,
                                pendingRestoreUri = null,
                                toastMessage = "Synced $count playlist(s) from local JSON",
                            )
                        }
                        kotlinx.coroutines.delay(900)
                        onComplete()
                    }
                    .onFailure { error ->
                        _uiState.update {
                            it.copy(showRestoreConfirm = false, toastMessage = "Playlist sync failed: ${error.message}")
                        }
                    }
                return@launchSettingsAction
            }

            when (val result = backupRepository.restore(content)) {
                is RestoreResult.Success -> {
                    generateRepository.invalidateRecommendationExclusionCache()
                    discoverRepository.reset()
                    refreshRecommendationExclusionCount()
                    val exclusionNote = if (result.exclusionCount > 0) " and recommendation exclusions" else ""
                    _uiState.update {
                        it.copy(
                            showRestoreConfirm = false,
                            pendingRestoreContent = null,
                            toastMessage = "Restored ${result.playlistCount} playlist(s)$exclusionNote",
                        )
                    }
                    kotlinx.coroutines.delay(900)
                    onComplete()
                }
                RestoreResult.UnsupportedSchema -> _uiState.update { it.copy(showRestoreConfirm = false, toastMessage = "This backup was made with a newer version of LastWave") }
                RestoreResult.InvalidFile -> _uiState.update { it.copy(showRestoreConfirm = false, toastMessage = "That file doesn't look like a LastWave backup") }
                is RestoreResult.Failed -> _uiState.update { it.copy(showRestoreConfirm = false, toastMessage = "Restore failed: ${result.message}") }
            }
        }
    }

    fun showToast(message: String) = _uiState.update { it.copy(toastMessage = message) }

    fun dismissToast() = _uiState.update { it.copy(toastMessage = null) }

    // ── Diagnostics ──

    /** Builds a troubleshooting report (app/device info, notification-listener
     *  grant, and this process's own logcat — readable without any permission)
     *  and opens the system share sheet for it via the existing FileProvider
     *  export path. Runs off the main thread; failures surface as a toast
     *  through [launchSettingsAction]. */
    fun exportDiagnostics() {
        launchSettingsAction("export diagnostics") {
            val report = withContext(Dispatchers.IO) { buildDiagnosticsReport() }
            val filename = "lastwave-diagnostics-${System.currentTimeMillis()}.txt"
            fileExportHelper.shareFile(filename, report, "text/plain")
            _uiState.update { it.copy(toastMessage = "Diagnostics ready to share") }
        }
    }

    private suspend fun buildDiagnosticsReport(): String = withContext(Dispatchers.IO) {
        val sb = StringBuilder()
        sb.appendLine("LastWave diagnostics")
        sb.appendLine("time=${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US).format(java.util.Date())}")
        val versionName = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "unknown"
        val versionCode = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode.toString()
        }.getOrNull() ?: "unknown"
        sb.appendLine("app=${context.packageName} version=$versionName ($versionCode)")
        sb.appendLine("device=${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL} sdk=${android.os.Build.VERSION.SDK_INT}")
        val hasNotificationAccess = runCatching {
            androidx.core.app.NotificationManagerCompat.getEnabledListenerPackages(context)
                .contains(context.packageName)
        }.getOrDefault(false)
        sb.appendLine("notificationListenerAccess=$hasNotificationAccess")
        sb.appendLine()
        sb.appendLine(com.specttre404.lastxwave.util.LocalCrashDiagnostics.generateSummary(context))
        sb.appendLine()
        sb.appendLine(providerStatusTester.get().generateDiagnosticSummary())
        sb.appendLine("---- logcat (this process) ----")
        sb.append(readOwnLogcat())
        sb.appendLine("---- end ----")
        sb.toString()
    }

    /** Dumps this process's logcat ring buffer. An app may always read its
     *  own logs without any permission; capped to the newest lines so the
     *  share sheet stays responsive. Never throws — failures become a
     *  one-line note. */
    private fun readOwnLogcat(): String = runCatching {
        val pid = android.os.Process.myPid().toString()
        val process = ProcessBuilder("logcat", "-d", "-v", "threadtime", "--pid", pid)
            .redirectErrorStream(true)
            .start()
        val lines = ArrayDeque<String>()
        process.inputStream.bufferedReader(Charsets.UTF_8).useLines { seq ->
            seq.forEach { line ->
                lines.addLast(line)
                if (lines.size > LOGCAT_MAX_LINES) lines.removeFirst()
            }
        }
        if (!process.waitFor(LOGCAT_TIMEOUT_SEC, java.util.concurrent.TimeUnit.SECONDS)) {
            val _ = runCatching { process.destroy() }
        }
        lines.joinToString("\n").ifBlank { "(empty log buffer)" }
    }.getOrElse { "(logcat unavailable: ${it.message})" }

    private companion object {
        const val LOGCAT_MAX_LINES = 3000
        const val LOGCAT_TIMEOUT_SEC = 8L
    }

    // ── Scrobbler ──

    /** The master toggle only turns scrobbling on if a session key already
     *  exists — track.scrobble/updateNowPlaying are signed calls this app
     *  can't make without one. If it's missing, this opens the password
     *  dialog instead of silently flipping a switch that wouldn't actually
     *  do anything yet; the toggle itself gets set once that succeeds. */
    fun setScrobblerEnabled(enabled: Boolean) {
        if (enabled && session.value.sessionKey.isBlank()) {
            _uiState.update { it.copy(showSessionKeyDialog = true) }
            return
        }
        launchSettingsAction("update scrobbling") { scrobblerPreferences.setEnabled(enabled) }
    }

    fun setSubmitNowPlaying(enabled: Boolean) = launchSettingsAction("update Now Playing submission") { scrobblerPreferences.setSubmitNowPlaying(enabled) }
    fun setScrobblePercent(percent: Int) = launchSettingsAction("update the scrobble threshold") { scrobblerPreferences.setScrobblePercent(percent) }

    // ── YouTube Music account ──

    /** Sync only turns on with a connected account; flipping it on triggers
     *  an immediate first mirror pass instead of waiting for the next tick. */
    fun setYtSyncEnabled(enabled: Boolean) {
        if (enabled && !ytConnection.value.isConnected) return
        launchSettingsAction("update YouTube sync") {
            ytMusicPreferences.setSyncEnabled(enabled)
            if (enabled) runCatching { ytMusicSyncManager.syncNow("enabled") }
        }
    }

    /** History sync only turns on with a connected account. Turning it off
     *  stops new submissions and cancels pending sync work (handled by
     *  YtMusicHistorySyncManager); the explicit choice itself is preserved
     *  across disconnects by YtMusicPreferences. */
    fun setYtHistorySyncEnabled(enabled: Boolean) {
        if (enabled && !ytConnection.value.isConnected) return
        launchSettingsAction("update YouTube history sync") {
            ytMusicPreferences.setHistorySyncEnabled(enabled)
        }
    }

    fun disconnectYouTube() {
        launchSettingsAction("disconnect YouTube Music") {
            ytMusicPreferences.setSyncEnabled(false)
            ytAuthManager.signOut()
            _uiState.update { it.copy(toastMessage = "YouTube Music disconnected") }
        }
    }

    fun togglePlaylistSync(playlistId: Long, enabled: Boolean) {
        launchSettingsAction("update playlist sync") {
            val allIds = allPlaylists.value.map { it.id }
            ytMusicPreferences.togglePlaylistSync(allIds, playlistId, enabled)
            if (ytSyncEnabled.value) {
                val _ = runCatching { ytMusicSyncManager.syncNow("selection_change") }
            }
        }
    }

    fun selectAllPlaylistsForSync(select: Boolean) {
        launchSettingsAction("update playlist sync") {
            val allIds = if (select) allPlaylists.value.map { it.id }.toSet() else emptySet()
            ytMusicPreferences.setSyncedPlaylistIds(allIds)
            if (ytSyncEnabled.value) {
                val _ = runCatching { ytMusicSyncManager.syncNow("selection_change") }
            }
        }
    }

    fun setYtLibraryPlaylistVisible(playlistId: String, visible: Boolean) {
        launchSettingsAction("update YouTube playlist visibility") {
            ytMusicPreferences.setLibraryPlaylistVisible(playlistId, visible)
        }
    }

    fun setAllYtLibraryPlaylistsVisible(visible: Boolean) {
        launchSettingsAction("update YouTube playlist visibility") {
            ytMusicPreferences.setAllLibraryPlaylistsVisible(
                playlistIds = ytAccountPlaylists.value.mapTo(mutableSetOf()) { it.id },
                visible = visible,
            )
        }
    }

    fun syncYouTubeNow() {
        launchSettingsAction("sync YouTube Music") { ytMusicSyncManager.syncNow("manual") }
    }

    fun dismissSessionKeyDialog() = _uiState.update { it.copy(showSessionKeyDialog = false, sessionKeyError = null) }

    fun submitPassword(password: String) {
        _uiState.update { it.copy(sessionKeyLoading = true, sessionKeyError = null) }
        launchSettingsAction("enable scrobbling") {
            when (val result = authRepository.obtainSessionKey(password)) {
                AuthRepository.SessionKeyResult.Success -> {
                    scrobblerPreferences.setEnabled(true)
                    _uiState.update { it.copy(showSessionKeyDialog = false, sessionKeyLoading = false, toastMessage = "Scrobbling enabled") }
                }
                is AuthRepository.SessionKeyResult.Failed -> {
                    _uiState.update { it.copy(sessionKeyLoading = false, sessionKeyError = result.message) }
                }
            }
        }
    }

    fun addCustomScanFolder(folderPathOrUri: String) {
        launchSettingsAction("add custom scan folder") {
            settingsPreferences.addCustomScanFolder(folderPathOrUri)
        }
    }

    fun removeCustomScanFolder(folderPathOrUri: String) {
        launchSettingsAction("remove custom scan folder") {
            settingsPreferences.removeCustomScanFolder(folderPathOrUri)
        }
    }

    fun addCustomExcludedFolder(folderPathOrUri: String) {
        launchSettingsAction("add custom excluded folder") {
            settingsPreferences.addCustomExcludedFolder(folderPathOrUri)
        }
    }

    fun removeCustomExcludedFolder(folderPathOrUri: String) {
        launchSettingsAction("remove custom excluded folder") {
            settingsPreferences.removeCustomExcludedFolder(folderPathOrUri)
        }
    }

    fun setExpressiveNotificationEnabled(enabled: Boolean) = launchSettingsAction("update notification style") {
        settingsPreferences.setExpressiveNotificationEnabled(enabled)
    }

    fun setScreenOffBatterySaver(enabled: Boolean) = launchSettingsAction("update power saver") {
        settingsPreferences.setScreenOffBatterySaver(enabled)
    }

    fun setMetroHubEnabled(enabled: Boolean) = launchSettingsAction("update metro hub") {
        settingsPreferences.setMetroHubEnabled(enabled)
    }

    fun setCrossfeedPreset(preset: String) = launchSettingsAction("update crossfeed preset") {
        settingsPreferences.setCrossfeedPreset(preset)
    }

    fun setAutomixEnabled(enabled: Boolean) = launchSettingsAction("update automix") {
        settingsPreferences.setAutomixEnabled(enabled)
    }

    fun setAutomixPhraseBars(bars: Int) = launchSettingsAction("update automix phrase bars") {
        settingsPreferences.setAutomixPhraseBars(bars)
    }

    fun setScreenPrivacyLock(enabled: Boolean) = launchSettingsAction("update screen privacy lock") {
        settingsPreferences.setScreenPrivacyLock(enabled)
    }

    fun setFlagSecureAlwaysOn(enabled: Boolean) = launchSettingsAction("update always-on screen shield") {
        settingsPreferences.setFlagSecureAlwaysOn(enabled)
    }

    fun setAccentIntensity(intensity: Float) = launchSettingsAction("update accent intensity") {
        settingsPreferences.setAccentIntensity(intensity)
    }

    fun setTranslucentMaterialStyle(style: com.specttre404.lastxwave.ui.theme.fusion.TranslucentMaterialStyle) =
        launchSettingsAction("update translucent material style") {
            settingsPreferences.setTranslucentMaterialStyle(style)
        }

    fun setGlassTintBalance(balance: Float) =
        launchSettingsAction("update glass tint balance") {
            settingsPreferences.setGlassTintBalance(balance)
        }

    fun setPitchBlackMonochrome(enabled: Boolean) =
        launchSettingsAction("update pitch-black monochrome mode") {
            settingsPreferences.setPitchBlackMonochrome(enabled)
        }

    fun setCompactFourColumnGrid(enabled: Boolean) =
        launchSettingsAction("update compact four column grid") {
            settingsPreferences.setCompactFourColumnGrid(enabled)
        }

    fun setAmbientBriefEnabled(enabled: Boolean) =
        launchSettingsAction("update listening brief") {
            settingsPreferences.setAmbientBriefEnabled(enabled)
        }

    fun setUserDisplayName(name: String) =
        launchSettingsAction("update user display name") {
            settingsPreferences.setUserDisplayName(name)
        }

    fun setFestiveGreetingsEnabled(enabled: Boolean) =
        launchSettingsAction("update festive greetings") {
            settingsPreferences.setFestiveGreetingsEnabled(enabled)
        }

    private val _hasExternalApiKey = MutableStateFlow(false)
    val hasExternalApiKey: StateFlow<Boolean> = _hasExternalApiKey.asStateFlow()

    init {
        refreshExternalApiKeyStatus()
    }

    fun refreshExternalApiKeyStatus() {
        viewModelScope.launch(Dispatchers.IO) {
            val prefs = context.getSharedPreferences("lastxwave_encrypted_keys", android.content.Context.MODE_PRIVATE)
            val savedEncrypted = prefs.getString("lw_external_api_key", "").orEmpty()
            val exists = if (savedEncrypted.isBlank()) false else com.specttre404.lastxwave.util.SecureVault.decrypt(context, savedEncrypted).isNotBlank()
            _hasExternalApiKey.value = exists
        }
    }

    private val _apiTestStatus = MutableStateFlow<String?>(null)
    val apiTestStatus: StateFlow<String?> = _apiTestStatus.asStateFlow()

    private val _apiTestInProgress = MutableStateFlow(false)
    val apiTestInProgress: StateFlow<Boolean> = _apiTestInProgress.asStateFlow()

    fun setExternalApiProvider(provider: com.specttre404.lastxwave.data.api.ExternalApiProvider) =
        launchSettingsAction("update external API provider") {
            settingsPreferences.setExternalApiProvider(provider)
        }

    fun setExternalApiModelId(modelId: String) =
        launchSettingsAction("update external API model ID") {
            settingsPreferences.setExternalApiModelId(modelId)
        }

    fun setExternalApiBaseUrl(baseUrl: String) =
        launchSettingsAction("update external API base URL") {
            settingsPreferences.setExternalApiBaseUrl(baseUrl)
        }

    fun setExternalApiKey(apiKey: String) =
        launchSettingsAction("save encrypted external API key") {
            val encrypted = com.specttre404.lastxwave.util.SecureVault.encrypt(context, apiKey.trim())
            val prefs = context.getSharedPreferences("lastxwave_encrypted_keys", android.content.Context.MODE_PRIVATE)
            prefs.edit().putString("lw_external_api_key", encrypted).apply()
            refreshExternalApiKeyStatus()
            showToast("API key encrypted & saved locally")
        }

    fun clearExternalApiKey() =
        launchSettingsAction("clear external API key") {
            val prefs = context.getSharedPreferences("lastxwave_encrypted_keys", android.content.Context.MODE_PRIVATE)
            prefs.edit().remove("lw_external_api_key").apply()
            _apiTestStatus.value = null
            refreshExternalApiKeyStatus()
            showToast("External API key cleared")
        }

    fun setExternalApiLyricsTranslation(enabled: Boolean) =
        launchSettingsAction("update external API lyrics translation") {
            settingsPreferences.setExternalApiLyricsTranslation(enabled)
        }

    fun setExternalApiTrackInsights(enabled: Boolean) =
        launchSettingsAction("update external API track insights") {
            settingsPreferences.setExternalApiTrackInsights(enabled)
        }

    fun testExternalApiConnection(apiKeyInput: String) {
        viewModelScope.launch {
            val currentMisc = misc.value
            val provider = currentMisc.externalApiProvider
            if (provider == com.specttre404.lastxwave.data.api.ExternalApiProvider.NONE) {
                _apiTestStatus.value = "Select a provider first"
                return@launch
            }

            val prefs = context.getSharedPreferences("lastxwave_encrypted_keys", android.content.Context.MODE_PRIVATE)
            val savedEncrypted = prefs.getString("lw_external_api_key", "").orEmpty()
            val effectiveKey = apiKeyInput.trim().ifBlank {
                if (savedEncrypted.isNotBlank()) com.specttre404.lastxwave.util.SecureVault.decrypt(context, savedEncrypted) else ""
            }

            _apiTestInProgress.value = true
            _apiTestStatus.value = "Testing connection to ${provider.displayName}..."

            val result = externalApiClient.testConnection(
                provider = provider,
                baseUrl = currentMisc.externalApiBaseUrl,
                modelId = currentMisc.externalApiModelId,
                apiKey = effectiveKey,
            )

            _apiTestInProgress.value = false
            _apiTestStatus.value = result.getOrElse { it.message ?: "Connection failed" }
        }
    }

    fun setPeqEnabled(enabled: Boolean) = launchSettingsAction("toggle parametric EQ") {
        settingsPreferences.setPeqEnabled(enabled)
        syncPeqToNative(enabled, com.specttre404.lastxwave.data.audio.ParametricEqParser.decodeProfile(misc.value.peqProfileJson))
    }

    fun savePeqProfile(profile: com.specttre404.lastxwave.data.audio.PeqProfile, autoEnable: Boolean = true) =
        launchSettingsAction("save parametric EQ curve") {
            val encoded = com.specttre404.lastxwave.data.audio.ParametricEqParser.encodeProfile(profile)
            settingsPreferences.setPeqProfileJson(encoded)
            if (autoEnable) settingsPreferences.setPeqEnabled(true)
            syncPeqToNative(autoEnable || misc.value.peqEnabled, profile)
        }

    fun resetPeqProfile() = launchSettingsAction("reset parametric EQ") {
        val flat = com.specttre404.lastxwave.data.audio.PeqProfile(
            name = "Flat Studio",
            preampDb = 0f,
            bands = com.specttre404.lastxwave.data.audio.ParametricEqParser.defaultStudioBands(),
        )
        settingsPreferences.setPeqProfileJson(com.specttre404.lastxwave.data.audio.ParametricEqParser.encodeProfile(flat))
        settingsPreferences.setPeqEnabled(false)
        syncPeqToNative(false, flat)
    }

    fun importAutoEqTxt(uri: android.net.Uri) {
        viewModelScope.launch {
            val res = SettingsDspController.importAutoEqTxt(context, uri, audioEngine.get())
            if (res.profile != null) {
                settingsPreferences.setPeqProfileJson(com.specttre404.lastxwave.data.audio.ParametricEqParser.encodeProfile(res.profile))
                settingsPreferences.setPeqEnabled(true)
            }
            showToast(res.statusMessage)
        }
    }

    private fun syncPeqToNative(enabled: Boolean, profile: com.specttre404.lastxwave.data.audio.PeqProfile) {
        val _ = runCatching<Unit> {
            audioEngine.get().setParametricEq(enabled, profile.preampDb, profile.bands)
        }
    }

    fun setStereoChannelControls(
        balance: Float = misc.value.stereoBalance,
        monoDownmix: Boolean = misc.value.monoDownmix,
        channelSwap: Boolean = misc.value.channelSwap,
        phaseInvert: Boolean = misc.value.phaseInvert,
    ) = launchSettingsAction("update stereo rig") {
        settingsPreferences.setStereoBalance(balance)
        settingsPreferences.setMonoDownmix(monoDownmix)
        settingsPreferences.setChannelSwap(channelSwap)
        settingsPreferences.setPhaseInvert(phaseInvert)
        audioEngine.get().setStereoChannelControls(balance, monoDownmix, channelSwap, phaseInvert)
    }

    fun setVinylVarispeedLock(enabled: Boolean) = launchSettingsAction("toggle vinyl varispeed lock") {
        settingsPreferences.setVinylVarispeedLock(enabled)
    }

    fun setAnalogDynamics(
        nightEnabled: Boolean = misc.value.nightCompressorEnabled,
        nightStrength: Float = misc.value.nightCompressorStrength,
        tubeWarmth: Float = misc.value.tubeWarmthAmount,
        subBassHarmonics: Float = misc.value.subBassHarmonicsAmount,
    ) = launchSettingsAction("update analog dynamics rig") {
        settingsPreferences.setNightCompressorEnabled(nightEnabled)
        settingsPreferences.setNightCompressorStrength(nightStrength)
        settingsPreferences.setTubeWarmthAmount(tubeWarmth)
        settingsPreferences.setSubBassHarmonicsAmount(subBassHarmonics)
        audioEngine.get().setAnalogDynamics(nightEnabled, nightStrength, tubeWarmth, subBassHarmonics)
    }

    fun setCrossfadeDurationSec(sec: Int) = launchSettingsAction("update crossfade duration") {
        settingsPreferences.setCrossfadeDurationSec(sec)
    }

    fun setCrossfadeCurve(curve: com.specttre404.lastxwave.playback.CrossfadeCurve) = launchSettingsAction("update crossfade curve") {
        settingsPreferences.setCrossfadeCurve(curve.id)
    }

    fun setKeepAlbumTracksGapless(enabled: Boolean) = launchSettingsAction("toggle album gapless guard") {
        settingsPreferences.setKeepAlbumTracksGapless(enabled)
    }

    fun setMicroFadeMs(ms: Int) = launchSettingsAction("update micro-fade") {
        settingsPreferences.setMicroFadeMs(ms)
    }

    fun setMediaButtonDoubleTapAction(action: com.specttre404.lastxwave.playback.MediaButtonAction) =
        launchSettingsAction("update double-tap media button") {
            settingsPreferences.setMediaButtonDoubleTapAction(action.id)
        }

    fun setMediaButtonTripleTapAction(action: com.specttre404.lastxwave.playback.MediaButtonAction) =
        launchSettingsAction("update triple-tap media button") {
            settingsPreferences.setMediaButtonTripleTapAction(action.id)
        }

    fun setAutoQueueInfiniteRadio(enabled: Boolean) =
        launchSettingsAction("update infinite radio auto-queue") {
            settingsPreferences.setAutoQueueInfiniteRadio(enabled)
        }

    fun setRadioDiscoveryBias(bias: com.specttre404.lastxwave.playback.RadioDiscoveryBias) =
        launchSettingsAction("update radio discovery bias") {
            settingsPreferences.setRadioDiscoveryBias(bias.id)
        }

    fun setShowDualLanguageLyrics(enabled: Boolean) =
        launchSettingsAction("update dual-language lyrics") {
            settingsPreferences.setShowDualLanguageLyrics(enabled)
        }

    fun setSelectedFontFamily(family: com.specttre404.lastxwave.ui.theme.AppFontFamily) =
        launchSettingsAction("update app font family") {
            settingsPreferences.setSelectedFontFamily(family.id)
        }

    fun setSovereignOfflineMode(enabled: Boolean) =
        launchSettingsAction("update sovereign offline mode") {
            settingsPreferences.setSovereignOfflineMode(enabled)
            showToast(if (enabled) "Sovereign Offline LOCKED — outbound severed" else "Signal restored")
        }

    fun setWifiStreamQualityTier(tier: String) =
        launchSettingsAction("update wifi stream quality") {
            settingsPreferences.setWifiStreamQualityTier(tier)
        }

    fun setCellularStreamQualityTier(tier: String) =
        launchSettingsAction("update cellular stream quality") {
            settingsPreferences.setCellularStreamQualityTier(tier)
        }

    fun setMaxConcurrentDownloads(count: Int) =
        launchSettingsAction("update max concurrent downloads") {
            settingsPreferences.setMaxConcurrentDownloads(count)
        }

    fun setWifiOnlyDownloads(enabled: Boolean) =
        launchSettingsAction("update wifi-only downloads") {
            settingsPreferences.setWifiOnlyDownloads(enabled)
        }

    fun setPauseDownloadsLowBattery(enabled: Boolean) =
        launchSettingsAction("update low battery download pause") {
            settingsPreferences.setPauseDownloadsLowBattery(enabled)
        }

    fun setAutoStashLikedBops(enabled: Boolean) =
        launchSettingsAction("update auto-stash liked") {
            settingsPreferences.setAutoStashLikedBops(enabled)
        }

    fun setAutoStashPinnedCrates(enabled: Boolean) =
        launchSettingsAction("update auto-stash pinned crates") {
            settingsPreferences.setAutoStashPinnedCrates(enabled)
        }
}
