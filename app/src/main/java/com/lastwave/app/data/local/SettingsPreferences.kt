package com.lastwave.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

object UiScaleSafety {
    const val MIN = 0.85f
    const val MAX = 1.15f
    fun clampScale(v: Float) = v.coerceIn(MIN, MAX)
}

enum class LyricsUiVersion(val id: String, val title: String) {
    CLASSIC("classic", "Classic"),
    MODERN("modern", "Modern");

    companion object {
        fun fromId(id: String?): LyricsUiVersion =
            entries.firstOrNull { it.id == id } ?: MODERN
    }
}

enum class PlayerCoverStyle(val id: String, val title: String) {
    SQUARE_COVER("square", "Standard Square Cover");

    companion object {
        fun fromId(id: String?): PlayerCoverStyle =
            if (id == "vinyl") SQUARE_COVER else entries.firstOrNull { it.id == id } ?: SQUARE_COVER
    }
}

enum class AppIconTheme(val id: String, val title: String) {
    DARK("dark", "Expressive Dark (Obsidian)"),
    LIGHT("light", "Expressive Light (Porcelain)");

    companion object {
        fun fromId(id: String?): AppIconTheme =
            entries.firstOrNull { it.id == id } ?: DARK
    }
}

enum class PreferredAudioCodec(val id: String, val label: String) {
    AUTO("auto", "Auto (Highest Bitrate)"),
    FORCE_OPUS("force_opus", "Force Opus / WebM (160–256 kbps)"),
    FORCE_AAC("force_aac", "Force AAC / M4A (128–256 kbps)"),
    FORCE_LOSSLESS("force_lossless", "Force Lossless / FLAC Direct");

    companion object {
        fun fromId(id: String?): PreferredAudioCodec =
            entries.firstOrNull { it.id == id } ?: AUTO
    }
}

enum class BitPerfectRoutingMode(val id: String, val title: String, val description: String) {
    USB_DIRECT_DRIVER("usb_direct", "Direct USB DAC", "Bypass system mixer for external USB-C DACs."),
    ANDROID_14_BIT_PERFECT("android_14_bp", "Bit-Perfect Output", "Native unresampled stream on Android 14+."),
    EXCLUSIVE_DAP("exclusive_dap", "Exclusive Hardware Mode", "Dedicated audio path for hi-res players.");

    companion object {
        fun fromId(id: String?): BitPerfectRoutingMode =
            entries.firstOrNull { it.id == id } ?: USB_DIRECT_DRIVER
    }
}

enum class MiniPlayerSwipeStyle(val id: String, val title: String) {
    SKIP_TRACKS("skip_tracks", "Swipe Left/Right to Skip Tracks"),
    OPEN_QUEUE("open_queue", "Swipe Up to Open Queue"),
    DISMISS_PLAYER("dismiss_player", "Swipe Down to Dismiss Player");

    companion object {
        fun fromId(id: String?): MiniPlayerSwipeStyle =
            entries.firstOrNull { it.id == id } ?: SKIP_TRACKS
    }
}

enum class SeekbarStyle(val id: String, val title: String, val description: String) {
    WAVY_FLUID("wavy_fluid", "Wavy Fluid", "Live sine-wave harmonic oscillation flattening to a straight needle on pause."),
    STUDIO_CONSOLE("studio_console", "Studio Console", "Real-time hardware console fader with discrete channel telemetry."),
    SEGMENTED_DASH("segmented_dash", "Segmented Dash", "Discrete time blocks with micro-gap precision tracking."),
    NUVIA_WAVEFORM("nuvia_waveform", "Wave Bars", "Real-time acoustic audio spectrum bars and dynamic playhead.");

    companion object {
        fun fromId(id: String?): SeekbarStyle = when (id?.lowercase()) {
            "studio_console" -> STUDIO_CONSOLE
            "segmented_dash" -> SEGMENTED_DASH
            "nuvia_waveform" -> NUVIA_WAVEFORM
            else -> WAVY_FLUID
        }
        fun fromName(name: String?): SeekbarStyle = when (name?.uppercase()) {
            "STUDIO_CONSOLE" -> STUDIO_CONSOLE
            "SEGMENTED_DASH" -> SEGMENTED_DASH
            "NUVIA_WAVEFORM" -> NUVIA_WAVEFORM
            else -> WAVY_FLUID
        }
    }
}

enum class PlayerStyle(val id: String, val title: String, val description: String) {
    MODERN_M3("modern_m3", "Modern Glass", "Balanced frosted card framing with standard artwork radius"),
    IMMERSIVE_FULLSCREEN("immersive_fullscreen", "Immersive", "Edge-to-edge artwork presentation with floating translucent controls"),
    MINIMALIST("minimalist", "Minimal", "Typography-first distraction-free mode with essential controls only"),
    COMPACT_DOCK("compact_dock", "Compact Studio", "Tight vertical rhythm with compact header & immediate controls");

    companion object {
        fun fromId(id: String?): PlayerStyle = when (id?.lowercase()) {
            "immersive_fullscreen" -> IMMERSIVE_FULLSCREEN
            "minimalist" -> MINIMALIST
            "compact_dock" -> COMPACT_DOCK
            else -> MODERN_M3
        }
        fun fromName(name: String?): PlayerStyle = when (name?.uppercase()) {
            "IMMERSIVE_FULLSCREEN" -> IMMERSIVE_FULLSCREEN
            "MINIMALIST" -> MINIMALIST
            "COMPACT_DOCK" -> COMPACT_DOCK
            else -> MODERN_M3
        }
    }
}

enum class PlayerBackgroundStyle(val id: String, val title: String, val description: String) {
    BLURRED_GLASS("blurred_glass", "Blurred Art", "Heavily blurred album artwork with liquid-glass depth"),
    FLUID_GRADIENT("fluid_gradient", "Fluid Mesh", "Multi-stop organic color mesh that subtly shifts with audio transients"),
    DYNAMIC_MONET("dynamic_monet", "Dynamic Surface", "Adaptive Material You surface gradient derived from artwork");

    companion object {
        fun fromId(id: String?): PlayerBackgroundStyle = when (id?.lowercase()) {
            "fluid_gradient" -> FLUID_GRADIENT
            "dynamic_monet" -> DYNAMIC_MONET
            "amoled_black" -> FLUID_GRADIENT
            else -> BLURRED_GLASS
        }
        fun fromName(name: String?): PlayerBackgroundStyle = when (name?.uppercase()) {
            "FLUID_GRADIENT" -> FLUID_GRADIENT
            "DYNAMIC_MONET" -> DYNAMIC_MONET
            "AMOLED_BLACK" -> FLUID_GRADIENT
            else -> BLURRED_GLASS
        }
    }
}

enum class LyricsAnimation(val id: String, val title: String, val description: String) {
    APPLE_FLUID("apple_fluid", "Fluid Karaoke", "Word-by-word karaoke lyrics with smooth vertical edge fade"),
    CINEMATIC_BLUR("cinematic_blur", "Depth Blur", "Active line is bright & crisp, inactive lines dim to 0.38 alpha with depth blur"),
    KINETIC_SLIDE("kinetic_slide", "Kinetic Slide", "Active line springs inward with horizontal slide-in & accent highlight"),
    CARD_POP("card_pop", "Frosted Focus Card", "Active line pops inside a frosted translucent highlight card"),
    CONSTELLATIONS("constellations", "Aether Constellations", "OLED starfield canvas with glowing starburst flares and star-segment connections"),
    INK_PATH("ink_path", "Aether Ink Path", "Calligraphic live cursive ink-stroke revelation with glowing nib and sweeping flourishment");

    companion object {
        fun fromId(id: String?): LyricsAnimation = when (id?.lowercase()) {
            "cinematic_blur" -> CINEMATIC_BLUR
            "kinetic_slide" -> KINETIC_SLIDE
            "card_pop" -> CARD_POP
            "constellations" -> CONSTELLATIONS
            "ink_path" -> INK_PATH
            else -> APPLE_FLUID
        }
        fun fromName(name: String?): LyricsAnimation = when (name?.uppercase()) {
            "CINEMATIC_BLUR" -> CINEMATIC_BLUR
            "KINETIC_SLIDE" -> KINETIC_SLIDE
            "CARD_POP" -> CARD_POP
            "CONSTELLATIONS" -> CONSTELLATIONS
            "INK_PATH" -> INK_PATH
            else -> APPLE_FLUID
        }
    }
}

enum class LyricsSourceMode(val id: String, val title: String, val description: String) {
    AUTO_FALLBACK("auto_fallback", "Multi-Source Fallback", "Query LRCLIB first, then fallback to LRC.red and SyncLRC automatically."),
    LRCLIB_ONLY("lrclib_only", "LRCLIB Only", "Query https://lrclib.net only."),
    LRC_RED_ONLY("lrc_red_only", "LRC.red Only", "Query https://lrc.red only."),
    SYNC_LRC_ONLY("sync_lrc_only", "SyncLRC Only", "Query https://synclrc.dev only.");

    companion object {
        fun fromId(id: String?): LyricsSourceMode = entries.firstOrNull { it.id == id } ?: AUTO_FALLBACK
    }
}

enum class HyperLocalRegion(val id: String, val displayName: String, val queryHint: String, val isIndiaRegional: Boolean) {
    INDIA_HINDI("in_hi", "India • Hindi", "Top Hindi Songs India", true),
    INDIA_PUNJABI("in_pa", "India • Punjabi", "Top Punjabi Hits", true),
    INDIA_TAMIL("in_ta", "India • Tamil", "Top Tamil Songs", true),
    INDIA_TELUGU("in_te", "India • Telugu", "Top Telugu Songs", true),
    INDIA_KANNADA("in_kn", "India • Kannada", "Top Kannada Songs", true),
    INDIA_BENGALI("in_bn", "India • Bengali", "Top Bengali Songs", true),
    INDIA_MARATHI("in_mr", "India • Marathi", "Top Marathi Songs", true),
    GLOBAL("global", "Global Charts", "Global Top 50 Songs", false),
    US("us", "United States", "Top US Songs", false),
    UK("uk", "United Kingdom", "Top UK Songs", false),
    JP("jp", "Japan", "Top Japan J-Pop Songs", false),
    KR("kr", "South Korea", "Top Korea K-Pop Songs", false);

    companion object {
        fun fromId(id: String?): HyperLocalRegion =
            entries.firstOrNull { it.id == id?.lowercase() } ?: INDIA_HINDI
    }
}

data class MiscSettings(
    /** When on, the app's accent color follows the dominant color of the
     *  currently-scrobbling track's artwork (Home's "now playing" track),
     *  updating live as that track changes. Falls back to the user's
     *  regular selected accent whenever nothing is playing or artwork
     *  colors can't be extracted — see ThemeRepository.updateNowPlayingArtwork. */
    val dynamicNowPlayingEnabled: Boolean = false,
    /** "Use Application Font" — on: the bundled Google Sans Flex variable
     *  font (see ui/theme/Type.kt); off: the device's own system font.
     *  Defaults on so the app ships with its own identity out of the box. */
    val useCustomFont: Boolean = true,
    /** Last.fm usernames pinned to the top of Home's friend-switcher sheet
     *  (long-press a friend row to toggle). Order among pinned friends
     *  follows whatever order user.getfriends itself returns them in —
     *  just filtered to the front, not independently reorderable. */
    val pinnedFriends: Set<String> = emptySet(),
    /** When true, the player attempts to resolve and stream lossless / Hi-Res audio
     *  directly from lossless CDN when a high-confidence match exists. Falls back to YouTube Music. */
    val preferLosslessStreaming: Boolean = true,
    /** When true, the player also queries installed provider modules in
     *  parallel with the backend; a module hit plays instantly on miss. */
    val preferProviderModules: Boolean = true,
    /** Preferred quality preset for lossless streaming (27: 24/192, 7: 24/96, 6: 16/44.1, 5: 320k).
     *  If a track does not support the requested quality, the worker automatically selects the highest available. */
    val losslessQuality: Int = 27,
    /** Preferred quality preset for cellular data streaming (-1: Data Saver 160k, 5: High 320k, 6/27: Lossless). */
    val cellularStreamingQuality: Int = -1,
    /** Preferred quality preset for Wi-Fi streaming (27: 24/192 Lossless, 7: 24/96, 6: 16/44.1, 5: 320k). */
    val wifiStreamingQuality: Int = 27,
    /** When true (default), automatically switches quality presets based on active network connection. */
    val autoDataSaverEnabled: Boolean = true,
    /** Preferred quality preset for downloads (27: 24/192, 7: 24/96, 6: 16/44.1, 5: 320k, -1: YouTube Music). */
    val downloadQuality: Int = 27,
    /** Optional studio-clarity curve. On by default; Bit-Perfect disables it. */
    val isStudioMasterClarityEnabled: Boolean = true,
    /** When true, completely bypasses DSP, EQ, tone effects, and software volume ducking for bit-exact audio. */
    val isBitPerfectEnabled: Boolean = false,
    /** Lyrics UI layout version (Classic or Modern). */
    val lyricsUiVersion: LyricsUiVersion = LyricsUiVersion.MODERN,
    val wordByWordLyrics: Boolean = true,
    val showLyricsTranslation: Boolean = true,
    val showLyricsPhonetic: Boolean = true,
    val statusBarLyricsEnabled: Boolean = false,
    val glassClarity: Float = 0.45f,
    val reduceTransparency: Boolean = false,
    val highContrastEnabled: Boolean = false,
    val startPage: com.lastwave.app.util.StartPageOption = com.lastwave.app.util.StartPageOption.FEED,
    val showDownloadsNavTab: Boolean = false,
    val hideNavLabels: Boolean = false,
    val listCoverSize: com.lastwave.app.util.ListCoverSize = com.lastwave.app.util.ListCoverSize.STANDARD,
    val rememberLastFeedFilter: Boolean = true,
    val lastFeedFilter: String = "ALL",
    val disableDynamicPlayerColor: Boolean = false,
    val disableSwipeToChangeTrack: Boolean = false,
    val permanentRepeatMode: Int = 0,
    val rememberRepeatMode: Boolean = true,
    val sanitizeSharedLinks: Boolean = true,
    val forcePortraitOrientation: Boolean = false,
    val uiScaleFactor: Float = 1.0f,
    /** Experimental lyrics animation style (Settings -> Experimental -> Lyrics Animation). */
    val lyricsAnimation: LyricsAnimation = LyricsAnimation.APPLE_FLUID,
    /** Blend the end of one queued track into the beginning of the next. */
    val crossfadeEnabled: Boolean = false,
    /** Crossfade length in seconds; kept within the native settings slider range. */
    val crossfadeSeconds: Int = 4,
    /** Automatically skip silent periods during audio playback. */
    val skipSilenceEnabled: Boolean = false,
    /** Balance volume levels across different tracks to prevent volume spikes. */
    val loudnessNormalizationEnabled: Boolean = true,
    /** Automatically skip non-music video intros, outros, and chatter using SponsorBlock. */
    val sponsorBlockEnabled: Boolean = true,
    /** Skip music video intro commentary and non-music segments. */
    val skipMusicVideoIntros: Boolean = true,
    /** Share current track, artist & progress status on Discord. */
    val discordRpcEnabled: Boolean = false,
    val discordUserToken: String = "",
    val discordConnectedUsername: String = "",
    /** Binaural Headphone Crossfeed Acoustic Room Tuning. */
    val crossfeedEnabled: Boolean = false,
    val crossfeedLevelDb: Float = 4.5f,
    val crossfeedCutoffHz: Float = 700f,
    /** Shake device to skip to next track during playback. */
    val shakeToSkipEnabled: Boolean = false,
    /** Player Now Playing artwork style (Square Cover). */
    val playerCoverStyle: PlayerCoverStyle = PlayerCoverStyle.SQUARE_COVER,
    /** Player UI layout style architecture (9 options). */
    val playerStyle: PlayerStyle = PlayerStyle.MODERN_M3,
    /** Player backdrop canvas rendering style (8 options). */
    val playerBackgroundStyle: PlayerBackgroundStyle = PlayerBackgroundStyle.BLURRED_GLASS,
    /** When true (default), uses the multi-layer dynamic wavy seekbar.
     *  When false, uses the classic standard progress slider in the player tab. */
    val wavySeekbarEnabled: Boolean = true,
    /** Selectable seekbar style (Wavy Fluid, Segmented Dash, Minimal Pill, Studio Console). */
    val seekbarStyle: SeekbarStyle = SeekbarStyle.WAVY_FLUID,
    /** When true (default), downloads fetch and save synced lyrics (.lrc companion files and embedded tags). */
    val downloadLyrics: Boolean = true,
    /** In-app language override tag: "system" (default), "en", "tr", "zh-Hans". */
    val appLanguageTag: String = AppLanguage.SYSTEM.tag,
    /** Subfolder name under public Music/ where downloads are saved.
     *  Default "LastWave" -> Music/LastWave. Scoped storage (API 35+)
     *  forbids arbitrary paths, so only the leaf folder name is configurable. */
    val downloadFolder: String = DEFAULT_DOWNLOAD_FOLDER,
    /** Subfolder layout under Music/<downloadFolder>/ (flat by default). */
    val downloadStructure: DownloadFolderStructure = DownloadFolderStructure.FLAT,
    /** When true, folder names use the album-artist tag when available (falls back to track artist). */
    val useAlbumArtistForFolders: Boolean = true,
    /** When true, folder names use only the primary artist (strips feat./collaborators). */
    val primaryArtistOnly: Boolean = true,
    /** Ids of Home tab sections the user hid ([HomeSection.id]).
     *  Empty = everything visible. Unknown ids are dropped on read. */
    val hiddenHomeSections: Set<String> = emptySet(),
    /** Optional floating dynamic island capsule/notch overlay settings. */
    val enableDynamicIslandNotch: Boolean = false,
    val notchTopMarginDp: Int = 4,
    val notchCapsuleWidthDp: Int = 220,
    val notchAutoDismissSec: Int = 4,
    /** Local disk cache quota in MB (default 2048 MB, -1 for unlimited). */
    val cacheQuotaMb: Long = 2048L,
    /** ExoPlayer LoadControl buffer preferences (in milliseconds). */
    val minBufferMs: Int = 15_000,
    val maxBufferMs: Int = 50_000,
    val bufferForPlaybackMs: Int = 2_500,
    val bufferForPlaybackAfterRebufferMs: Int = 5_000,
    /** Hardware Audio Offload / Direct SoC Tunneling mode. */
    val audioOffloadEnabled: Boolean = false,
    /** Mini player swipe action behavior. */
    val miniPlayerSwipeStyle: MiniPlayerSwipeStyle = MiniPlayerSwipeStyle.SKIP_TRACKS,
    /** Global lyrics sync calibration offset in milliseconds (-2000ms to +2000ms). */
    val lyricsOffsetMs: Long = 0L,
    /** Stream codec & container forcing preference. */
    val preferredAudioCodec: PreferredAudioCodec = PreferredAudioCodec.AUTO,
    /** Silence trimming parameters. */
    val silenceThresholdDb: Float = -40.0f,
    val minSilenceDurationMs: Long = 250L,
    /** Incognito / Private listening session. */
    val isIncognitoMode: Boolean = false,
    /** LRC.red & SyncLRC synchronized lyrics provider preferences. */
    val lrcRedEnabled: Boolean = true,
    val syncLrcEnabled: Boolean = true,
    val lyricsSourceMode: LyricsSourceMode = LyricsSourceMode.AUTO_FALLBACK,
    /** Convolution IR wet level (0.0f to 1.0f). */
    val bitPerfectRoutingMode: BitPerfectRoutingMode = BitPerfectRoutingMode.USB_DIRECT_DRIVER,
    val offloadFailedFingerprints: Set<String> = emptySet(),
    val convolutionWetLevel: Float = 0.35f,
    /** InnerTube spoofing client name. */
    val innerTubeClientName: String = "ANDROID_VR",
    /** DoH provider name. */
    val dohProviderName: String = "System",
    /** ListenBrainz user token. */
    val listenBrainzToken: String = "",
    /** Lyrics typography customization. */
    val lyricsFontSize: Int = 24,
    val lyricsLineSpacing: Int = 14,
    val lyricsInactiveBlurRadius: Int = 3,
    /** Blacklisted muted track IDs and blocked artists. */
    val mutedTrackIds: Set<String> = emptySet(),
    val blockedArtists: Set<String> = emptySet(),
    /** Visible bottom navigation bar tabs. */
    val visibleNavTabs: Set<String> = setOf("feed", "discover", "playlists"),
    /** Parallel download concurrency and network constraint. */
    val downloadConcurrency: Int = 2,
    val downloadWifiOnly: Boolean = false,
    /** Whitelisted & blacklisted SAF library folders. */
    val customScanFolders: Set<String> = emptySet(),
    val customExcludedFolders: Set<String> = emptySet(),
    /** Expressive Android 16/17 Media Notification & screen-off power guard. */
    val expressiveNotificationEnabled: Boolean = true,
    val screenOffBatterySaver: Boolean = true,
    /** Windows Phone Metro-style panoramic interface. */
    val metroHubEnabled: Boolean = false,
    /** Anti-AI Music Shield local blocklist & filter preferences. */
    val aiMusicShieldEnabled: Boolean = true,
    val aiShieldStrictSearch: Boolean = true,
    val hideAiTracksInSearch: Boolean = true,
    val hardPurgeAiTracks: Boolean = false,
    val aiBlockedArtists: Set<String> = emptySet(),
    val aiWhitelistedArtists: Set<String> = emptySet(),
    /** Bauer BS2B crossfeed preset ("bauer_default", "chu_moy", "jan_meier", "custom"). */
    val crossfeedPreset: String = "bauer_default",
    /** Beat Wave Phrase-Aligned DJ Automix. */
    val automixEnabled: Boolean = false,
    val automixPhraseBars: Int = 8,
    /** Screen Privacy Lock (FLAG_SECURE) to block screenshots and recents preview. */
    val screenPrivacyLock: Boolean = false,
    val flagSecureAlwaysOn: Boolean = false,
    /** Chroma accent intensity scale (0.55f..1.35f, default 1.0f). */
    val accentIntensity: Float = 1.0f,
    /** Wave M9: Unified Optics & Theme Tokens. */
    val translucentMaterialStyle: com.lastwave.app.ui.theme.fusion.TranslucentMaterialStyle = com.lastwave.app.ui.theme.fusion.TranslucentMaterialStyle.NATURAL,
    val glassTintBalance: Float = 0.35f,
    val pitchBlackMonochrome: Boolean = false,
    val compactFourColumnGrid: Boolean = false,
    val ambientBriefEnabled: Boolean = true,
    val userDisplayName: String = "",
    val festiveGreetingsEnabled: Boolean = true,
    val hyperLocalRegion: HyperLocalRegion = HyperLocalRegion.INDIA_HINDI,
    val playlistNotes: Map<Long, String> = emptyMap(),
    val mbcPreset: Int = 0,
    val stereoBalance: Float = 0f,
    val monoDownmix: Boolean = false,
    val hearingGuardLimitDb: Float = 0f,
    val externalApiProvider: com.lastwave.app.data.api.ExternalApiProvider = com.lastwave.app.data.api.ExternalApiProvider.NONE,
    val externalApiModelId: String = "",
    val externalApiBaseUrl: String = "",
    val externalApiLyricsTranslation: Boolean = false,
    val externalApiTrackInsights: Boolean = false,
    val bassHapticsEnabled: Boolean = false,
    val bassHapticsIntensity: Float = 0.7f,
    val sleepTimerFadeOutEnabled: Boolean = true,
    val prismReflectionsEnabled: Boolean = true,
    val touchCausticRipplesEnabled: Boolean = true,
    val prismBokehDensity: Float = 0.75f,
    val convolutionPresetId: String = "off",
    val convolutionPreDelayMs: Float = 15.0f,
    val outputProfilesJson: String = "",
    val autoSwitchOutputProfile: Boolean = true,
    val pauseOnOutputUnplug: Boolean = true,
    val autoResumeOnReconnect: Boolean = false,
    val audioFocusMode: String = "pause",
    val volumeBoostDb: Float = 0.0f,
    val hardwareVolumeSteps: Int = 30,
    val replayGainMode: String = "off",
    val replayGainTargetLufs: Float = -14.0f,
    val replayGainFallbackPreampDb: Float = 0.0f,
    val gaplessPrebufferMs: Int = 1500,
    val showRealtimeAudioMeters: Boolean = true,
    val doubleTapSeekSeconds: Int = 10,
    val playerDismissSensitivity: String = "balanced",
    val keepScreenOnInPlayer: Boolean = false,
    val trackSwipeLeftAction: String = "add_to_queue",
    val trackSwipeRightAction: String = "play_next",
    val sleepShakeToExtend: Boolean = false,
    val pauseOnFaceDownPocket: Boolean = false,
    val lyricsSyncOffsetsJson: String = "",
    val lyricsFontSizeScale: Float = 1.0f,
    val lyricsFontWeight: String = "bold",
    val lyricsAlignment: String = "center",
    val lyricsBlurInactiveLines: Boolean = false,
    val glassPerformanceMode: String = "balanced",
    val appIconStyle: String = "prism_default",
    val symbioteSpeedStyle: String = "cinematic",
    val customAccentColorArgb: Long = 0L,
    val uiDensityMode: String = "cozy",
    val prismCornerScale: String = "balanced",
    val hideMiniPlayerOnScrollDown: Boolean = false,
    val lockscreenCoverBlurEnabled: Boolean = true,
    val codecPillStyle: String = "full",
    val ignoreShortClipsSec: Int = 30,
    val pinnedCrateIds: List<String> = emptyList(),
    val homeSectionOrder: List<String> = emptyList(),
    val autoBackupEnabled: Boolean = false,
    val lastAutoBackupEpochMs: Long = 0L,
    val autoBackupRetentionCount: Int = 5,
    val audioCacheQuotaMb: Int = 1024,
    val artworkCacheQuotaMb: Int = 64,
    val autoClearCacheOnExit: Boolean = false,
    val wifiOnlyPrefetch: Boolean = false,
    val vaultLockAppEnabled: Boolean = false,
    val vaultLockCratesEnabled: Boolean = false,
    val vaultLockKeysEnabled: Boolean = false,
    val customDohUrl: String = "",
    val proxyType: String = "none",
    val proxyHost: String = "",
    val proxyPort: Int = 0,
    val sponsorBlockEnabledCategories: Set<String> = com.lastwave.app.data.sponsorblock.SponsorBlockCategory.DEFAULT_ENABLED_IDS,
    val sponsorBlockTimeSavedMs: Long = 0L,
    val peqEnabled: Boolean = false,
    val peqProfileJson: String = "",
    val channelSwap: Boolean = false,
    val phaseInvert: Boolean = false,
    val vinylVarispeedLock: Boolean = false,
    val nightCompressorEnabled: Boolean = false,
    val nightCompressorStrength: Float = 0.5f,
    val tubeWarmthAmount: Float = 0f,
    val subBassHarmonicsAmount: Float = 0f,
    val crossfadeDurationSec: Int = 5,
    val crossfadeCurve: String = "equal_power",
    val keepAlbumTracksGapless: Boolean = true,
    val microFadeMs: Int = 80,
    val trackTrimMapJson: String = "",
    val mediaButtonDoubleTapAction: String = "skip_next",
    val mediaButtonTripleTapAction: String = "heart_bop",
    val trackBookmarksJson: String = "",
    val autoQueueInfiniteRadio: Boolean = true,
    val radioDiscoveryBias: String = "comfort",
    val showDualLanguageLyrics: Boolean = false,
    val maxConcurrentDownloads: Int = 2,
    val wifiOnlyDownloads: Boolean = true,
    val pauseDownloadsLowBattery: Boolean = true,
    val autoStashLikedBops: Boolean = false,
    val autoStashPinnedCrates: Boolean = false,
    val wifiStreamQualityTier: String = "LOSSLESS_MAX",
    val cellularStreamQualityTier: String = "OPUS_128K",
    val sovereignOfflineMode: Boolean = false,
    val selectedFontFamily: String = "google_sans_flex",
    val autoBackupPassphrase: String = "",
) {
    val cellularQuality: Int get() = cellularStreamingQuality
    val wifiQuality: Int get() = wifiStreamingQuality
    val autoNetworkQualityEnabled: Boolean get() = autoDataSaverEnabled
}

/** Toggleable sections of the Home tab (see FeedScreen). Hero greeting and
 *  footer are structural; everything listed here can be hidden by the user.
 *  Titles are string resources so HomeSectionsScreen follows the app language. */
enum class HomeSection(val id: String, val titleRes: Int, val subtitleRes: Int) {
    HERO("hero", com.lastwave.app.R.string.home_section_hero_title, com.lastwave.app.R.string.home_section_hero_sub),
    QUICK_TILES("quick_tiles", com.lastwave.app.R.string.home_section_quick_tiles_title, com.lastwave.app.R.string.home_section_quick_tiles_sub),
    TASTE_STRIP("taste_strip", com.lastwave.app.R.string.home_section_taste_strip_title, com.lastwave.app.R.string.home_section_taste_strip_sub),
    QUICK_PICKS("quick_picks", com.lastwave.app.R.string.home_section_quick_picks_title, com.lastwave.app.R.string.home_section_quick_picks_sub),
    BECAUSE_YOU_LISTEN_TO("because_you_listen_to", com.lastwave.app.R.string.home_section_because_title, com.lastwave.app.R.string.home_section_because_sub),
    FRESH_FINDS("fresh_finds", com.lastwave.app.R.string.home_section_fresh_title, com.lastwave.app.R.string.home_section_fresh_sub),
    JUMP_BACK_IN("jump_back_in", com.lastwave.app.R.string.home_section_jump_title, com.lastwave.app.R.string.home_section_jump_sub),
    MIXES("mixed_for_you", com.lastwave.app.R.string.home_section_mixes_title, com.lastwave.app.R.string.home_section_mixes_sub),
    SPOTLIGHT("spotlight_hero", com.lastwave.app.R.string.home_section_spotlight_title, com.lastwave.app.R.string.home_section_spotlight_sub),
    TOP_ARTISTS("top_artists", com.lastwave.app.R.string.home_section_artists_title, com.lastwave.app.R.string.home_section_artists_sub),
    HEAVY_ROTATION("heavy_rotation", com.lastwave.app.R.string.home_section_heavy_title, com.lastwave.app.R.string.home_section_heavy_sub),
    ALBUMS("albums_in_rotation", com.lastwave.app.R.string.home_section_albums_title, com.lastwave.app.R.string.home_section_albums_sub),
    CHARTS("trending_charts", com.lastwave.app.R.string.home_section_charts_title, com.lastwave.app.R.string.home_section_charts_sub),
    NEW_RELEASES("new_releases", com.lastwave.app.R.string.home_section_releases_title, com.lastwave.app.R.string.home_section_releases_sub),
    FRIENDS("friends_activity", com.lastwave.app.R.string.home_section_friends_title, com.lastwave.app.R.string.home_section_friends_sub);

    companion object {
        fun fromId(id: String?): HomeSection? =
            entries.firstOrNull { it.id == id }
    }
}

/** Subfolder layout for downloaded tracks under Music/<downloadFolder>/.
 *  Titles are string resources; [example] stays raw (filesystem paths are universal). */
enum class DownloadFolderStructure(val id: String, val titleRes: Int, val example: String, val shortLabelRes: Int) {
    FLAT("flat", com.lastwave.app.R.string.dl_struct_flat_title, "Music/<dir>/song.flac", com.lastwave.app.R.string.dl_struct_flat_short),
    ARTIST_ALBUM("artist_album", com.lastwave.app.R.string.dl_struct_artist_album_title, "Artist/Album/", com.lastwave.app.R.string.dl_struct_artist_album_short),
    ARTIST_YEAR_ALBUM("artist_year_album", com.lastwave.app.R.string.dl_struct_artist_year_album_title, "Artist/[2025] Album/", com.lastwave.app.R.string.dl_struct_artist_year_album_short),
    ALBUM_ONLY("album_only", com.lastwave.app.R.string.dl_struct_album_only_title, "Album/", com.lastwave.app.R.string.dl_struct_album_only_short),
    YEAR_ALBUM("year_album", com.lastwave.app.R.string.dl_struct_year_album_title, "[2025] Album/", com.lastwave.app.R.string.dl_struct_year_album_short),
    ARTIST_ALBUM_SINGLES("artist_album_singles", com.lastwave.app.R.string.dl_struct_artist_album_singles_title, "Artist/Album/ and Artist/Singles/", com.lastwave.app.R.string.dl_struct_artist_album_singles_short),
    ARTIST_ALBUM_SINGLES_FLAT("artist_album_singles_flat", com.lastwave.app.R.string.dl_struct_artist_album_singles_flat_title, "Artist/Album/ and Artist/song.flac", com.lastwave.app.R.string.dl_struct_artist_album_singles_flat_short);

    companion object {
        fun fromId(id: String?): DownloadFolderStructure =
            entries.firstOrNull { it.id == id } ?: FLAT
    }
}

/** Default subfolder under Music/ for offline tracks (Music/LastWave). */
const val DEFAULT_DOWNLOAD_FOLDER = "LastWave"

/** Sanitize a user-entered download folder to a safe single path segment:
 *  no separators, no traversal, max 40 chars, fallback to default. */
fun sanitizeDownloadFolderName(raw: String?): String {
    var name = raw?.trim().orEmpty()
    // Prevent path traversal: keep only the last segment.
    name = name.split('/', '\\').lastOrNull()?.trim().orEmpty()
    name = name.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().trim('.', '_').trim()
    if (name.length > 40) name = name.take(40).trim()
    if (name.isBlank() || name == "." || name == "..") return DEFAULT_DOWNLOAD_FOLDER
    return name
}

/** Small dedicated prefs object for settings that don't fit ThemePreferences
 *  or SessionPreferences semantically — shares the app's single DataStore. */
@Singleton
class SettingsPreferences @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    @ApplicationContext private val appContext: Context,
) {
    private val Keys = SettingsPreferencesKeys

    val settings: Flow<MiscSettings> = dataStore.data
        .recoverPreferences("SettingsPreferences")
        .map { p ->
            MiscSettings(
                dynamicNowPlayingEnabled = p.readSafely(Keys.DYNAMIC_NOW_PLAYING) ?: false,
                useCustomFont = p.readSafely(Keys.USE_CUSTOM_FONT) ?: true,
                pinnedFriends = p.readSafely(Keys.PINNED_FRIENDS) ?: emptySet(),
                preferLosslessStreaming = p.readSafely(Keys.PREFER_LOSSLESS_STREAMING) ?: true,
                preferProviderModules = p.readSafely(Keys.PREFER_PROVIDER_MODULES) ?: true,
                losslessQuality = p.readSafely(Keys.LOSSLESS_QUALITY)?.takeIf { it in LOSSLESS_QUALITIES } ?: 27,
                cellularStreamingQuality = p.readSafely(Keys.CELLULAR_STREAMING_QUALITY)?.takeIf { it in LOSSLESS_QUALITIES } ?: -1,
                wifiStreamingQuality = p.readSafely(Keys.WIFI_STREAMING_QUALITY)?.takeIf { it in LOSSLESS_QUALITIES } ?: 27,
                autoDataSaverEnabled = p.readSafely(Keys.AUTO_DATA_SAVER_ENABLED) ?: true,
                downloadQuality = p.readSafely(Keys.DOWNLOAD_QUALITY)?.takeIf { it in DOWNLOAD_QUALITIES } ?: 27,
                isStudioMasterClarityEnabled = p.readSafely(Keys.MUSIC_ENHANCER) ?: true,
                isBitPerfectEnabled = p.readSafely(Keys.BIT_PERFECT_ENABLED) ?: false,
                bitPerfectRoutingMode = BitPerfectRoutingMode.fromId(p.readSafely(Keys.BIT_PERFECT_ROUTING_MODE)),
                offloadFailedFingerprints = p.readSafely(Keys.OFFLOAD_FAILED_FINGERPRINTS) ?: emptySet(),
                lyricsUiVersion = LyricsUiVersion.fromId(p.readSafely(Keys.LYRICS_UI_VERSION)),
                wordByWordLyrics = p.readSafely(Keys.WORD_BY_WORD_LYRICS) ?: true,
                showLyricsTranslation = p.readSafely(Keys.SHOW_LYRICS_TRANSLATION) ?: true,
                showLyricsPhonetic = p.readSafely(Keys.SHOW_LYRICS_PHONETIC) ?: true,
                statusBarLyricsEnabled = p.readSafely(Keys.STATUS_BAR_LYRICS_ENABLED) ?: false,
                glassClarity = p.readSafely(Keys.GLASS_CLARITY) ?: 0.45f,
                reduceTransparency = p.readSafely(Keys.REDUCE_TRANSPARENCY) ?: false,
                highContrastEnabled = p.readSafely(Keys.HIGH_CONTRAST_ENABLED) ?: false,
                startPage = com.lastwave.app.util.StartPageOption.fromId(p.readSafely(Keys.START_PAGE)),
                showDownloadsNavTab = p.readSafely(Keys.SHOW_DOWNLOADS_NAV_TAB) ?: false,
                hideNavLabels = p.readSafely(Keys.HIDE_NAV_LABELS) ?: false,
                listCoverSize = com.lastwave.app.util.ListCoverSize.fromId(p.readSafely(Keys.LIST_COVER_SIZE)),
                rememberLastFeedFilter = p.readSafely(Keys.REMEMBER_LAST_FEED_FILTER) ?: true,
                lastFeedFilter = p.readSafely(Keys.LAST_FEED_FILTER) ?: "ALL",
                disableDynamicPlayerColor = p.readSafely(Keys.DISABLE_DYNAMIC_PLAYER_COLOR) ?: false,
                disableSwipeToChangeTrack = p.readSafely(Keys.DISABLE_SWIPE_TO_CHANGE_TRACK) ?: false,
                permanentRepeatMode = p.readSafely(Keys.PERMANENT_REPEAT_MODE) ?: 0,
                rememberRepeatMode = p.readSafely(Keys.REMEMBER_REPEAT_MODE) ?: true,
                sanitizeSharedLinks = p.readSafely(Keys.SANITIZE_SHARED_LINKS) ?: true,
                forcePortraitOrientation = p.readSafely(Keys.FORCE_PORTRAIT_ORIENTATION) ?: false,
                uiScaleFactor = p.readSafely(Keys.UI_SCALE_FACTOR) ?: 1.0f,
                lyricsAnimation = LyricsAnimation.fromId(p.readSafely(Keys.LYRICS_ANIMATION)),
                crossfadeEnabled = p.readSafely(Keys.CROSSFADE_ENABLED) ?: false,
                crossfadeSeconds = (p.readSafely(Keys.CROSSFADE_SECONDS) ?: 4).coerceIn(1, 12),
                skipSilenceEnabled = p.readSafely(Keys.SKIP_SILENCE_ENABLED) ?: false,
                loudnessNormalizationEnabled = p.readSafely(Keys.LOUDNESS_NORMALIZATION_ENABLED) ?: true,
                sponsorBlockEnabled = p.readSafely(Keys.SPONSOR_BLOCK_ENABLED) ?: true,
                skipMusicVideoIntros = p.readSafely(Keys.SKIP_MUSIC_VIDEO_INTROS) ?: true,
                discordRpcEnabled = p.readSafely(Keys.DISCORD_RPC_ENABLED) ?: false,
                discordUserToken = readSecureToken(p.readSafely(Keys.DISCORD_USER_TOKEN)),
                discordConnectedUsername = p.readSafely(Keys.DISCORD_CONNECTED_USERNAME).orEmpty(),
                crossfeedEnabled = p.readSafely(Keys.CROSSFEED_ENABLED) ?: false,
                crossfeedLevelDb = p.readSafely(Keys.CROSSFEED_LEVEL_DB)?.takeIf { it.isFinite() }?.coerceIn(3.0f, 9.5f) ?: 4.5f,
                crossfeedCutoffHz = p.readSafely(Keys.CROSSFEED_CUTOFF_HZ)?.takeIf { it.isFinite() } ?: 700.0f,
                shakeToSkipEnabled = p.readSafely(Keys.SHAKE_TO_SKIP_ENABLED) ?: false,
                playerCoverStyle = PlayerCoverStyle.fromId(p.readSafely(Keys.PLAYER_COVER_STYLE)),
                playerStyle = PlayerStyle.fromId(p.readSafely(Keys.PLAYER_STYLE)),
                playerBackgroundStyle = p.readSafely(Keys.BACKGROUND_STYLE_INDEX)?.let { PlayerBackgroundStyle.entries.getOrNull(it) }
                    ?: PlayerBackgroundStyle.fromId(p.readSafely(Keys.PLAYER_BACKGROUND_STYLE)),
                wavySeekbarEnabled = p.readSafely(Keys.WAVY_SEEKBAR_ENABLED) ?: true,
                seekbarStyle = SeekbarStyle.fromId(p.readSafely(Keys.SEEKBAR_STYLE)),
                downloadLyrics = p.readSafely(Keys.DOWNLOAD_LYRICS) ?: true,
                appLanguageTag = AppLanguage.fromTag(p.readSafely(Keys.APP_LANGUAGE)).tag,
                downloadFolder = sanitizeDownloadFolderName(p.readSafely(Keys.DOWNLOAD_FOLDER)),
                downloadStructure = DownloadFolderStructure.fromId(p.readSafely(Keys.DOWNLOAD_STRUCTURE)),
                useAlbumArtistForFolders = p.readSafely(Keys.USE_ALBUM_ARTIST_FOLDERS) ?: true,
                primaryArtistOnly = p.readSafely(Keys.PRIMARY_ARTIST_ONLY) ?: true,
                hiddenHomeSections = p.readSafely(Keys.HIDDEN_HOME_SECTIONS)
                    ?.filter { id -> HomeSection.entries.any { it.id == id } }?.toSet()
                    ?: emptySet(),
                enableDynamicIslandNotch = p.readSafely(Keys.ENABLE_DYNAMIC_ISLAND_NOTCH) ?: false,
                notchTopMarginDp = (p.readSafely(Keys.NOTCH_TOP_MARGIN_DP) ?: 4).coerceIn(0, 24),
                notchCapsuleWidthDp = (p.readSafely(Keys.NOTCH_CAPSULE_WIDTH_DP) ?: 220).coerceIn(180, 320),
                notchAutoDismissSec = (p.readSafely(Keys.NOTCH_AUTO_DISMISS_SEC) ?: 4).coerceIn(2, 6),
                cacheQuotaMb = p.readSafely(Keys.CACHE_QUOTA_MB) ?: 2048L,
                minBufferMs = (p.readSafely(Keys.MIN_BUFFER_MS) ?: 15_000).coerceIn(5_000, 60_000),
                maxBufferMs = (p.readSafely(Keys.MAX_BUFFER_MS) ?: 50_000).coerceIn(15_000, 120_000),
                bufferForPlaybackMs = (p.readSafely(Keys.BUFFER_FOR_PLAYBACK_MS) ?: 2_500).coerceIn(500, 10_000),
                bufferForPlaybackAfterRebufferMs = (p.readSafely(Keys.BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS) ?: 5_000).coerceIn(1_000, 15_000),
                audioOffloadEnabled = p.readSafely(Keys.AUDIO_OFFLOAD_ENABLED) ?: false,
                lyricsOffsetMs = (p.readSafely(Keys.LYRICS_OFFSET_MS) ?: 0L).coerceIn(-5000L, 5000L),
                miniPlayerSwipeStyle = MiniPlayerSwipeStyle.fromId(p.readSafely(Keys.MINI_PLAYER_SWIPE_STYLE)),
                preferredAudioCodec = PreferredAudioCodec.fromId(p.readSafely(Keys.PREFERRED_AUDIO_CODEC)),
                silenceThresholdDb = (p.readSafely(Keys.SILENCE_THRESHOLD_DB) ?: -40.0f).coerceIn(-50.0f, -30.0f),
                minSilenceDurationMs = (p.readSafely(Keys.MIN_SILENCE_DURATION_MS) ?: 250L).coerceIn(150L, 1000L),
                isIncognitoMode = p.readSafely(Keys.IS_INCOGNITO_MODE) ?: false,
                lrcRedEnabled = p.readSafely(Keys.LRC_RED_ENABLED) ?: true,
                syncLrcEnabled = p.readSafely(Keys.SYNC_LRC_ENABLED) ?: true,
                lyricsSourceMode = LyricsSourceMode.fromId(p.readSafely(Keys.LYRICS_SOURCE_MODE)),
                convolutionWetLevel = (p.readSafely(Keys.CONVOLUTION_WET_LEVEL) ?: 0.35f).coerceIn(0.0f, 1.0f),
                innerTubeClientName = p.readSafely(Keys.INNERTUBE_CLIENT_NAME) ?: "ANDROID_VR",
                dohProviderName = p.readSafely(Keys.DOH_PROVIDER_NAME) ?: "System",
                listenBrainzToken = readSecureToken(p.readSafely(Keys.LISTENBRAINZ_TOKEN)),
                lyricsFontSize = (p.readSafely(Keys.LYRICS_FONT_SIZE) ?: 24).coerceIn(18, 36),
                lyricsLineSpacing = (p.readSafely(Keys.LYRICS_LINE_SPACING) ?: 14).coerceIn(8, 24),
                lyricsInactiveBlurRadius = (p.readSafely(Keys.LYRICS_INACTIVE_BLUR_RADIUS) ?: 3).coerceIn(0, 8),
                mutedTrackIds = p.readSafely(Keys.MUTED_TRACK_IDS) ?: emptySet(),
                blockedArtists = p.readSafely(Keys.BLOCKED_ARTISTS) ?: emptySet(),
                visibleNavTabs = p.readSafely(Keys.VISIBLE_NAV_TABS) ?: setOf("feed", "discover", "playlists"),
                downloadConcurrency = (p.readSafely(Keys.DOWNLOAD_CONCURRENCY) ?: 2).coerceIn(1, 5),
                downloadWifiOnly = p.readSafely(Keys.DOWNLOAD_WIFI_ONLY) ?: false,
                customScanFolders = p.readSafely(Keys.CUSTOM_SCAN_FOLDERS) ?: emptySet(),
                customExcludedFolders = p.readSafely(Keys.CUSTOM_EXCLUDED_FOLDERS) ?: emptySet(),
                expressiveNotificationEnabled = p.readSafely(Keys.EXPRESSIVE_NOTIFICATION_ENABLED) ?: true,
                screenOffBatterySaver = p.readSafely(Keys.SCREEN_OFF_BATTERY_SAVER) ?: true,
                metroHubEnabled = p.readSafely(Keys.METRO_HUB_ENABLED) ?: false,
                crossfeedPreset = p.readSafely(Keys.CROSSFEED_PRESET) ?: "bauer_default",
                automixEnabled = p.readSafely(Keys.AUTOMIX_ENABLED) ?: false,
                automixPhraseBars = (p.readSafely(Keys.AUTOMIX_PHRASE_BARS) ?: 8).coerceIn(4, 16),
                screenPrivacyLock = p.readSafely(Keys.SCREEN_PRIVACY_LOCK) ?: false,
        flagSecureAlwaysOn = p.readSafely(Keys.FLAG_SECURE_ALWAYS_ON) ?: false,
                accentIntensity = (p.readSafely(Keys.ACCENT_INTENSITY) ?: 1.0f).coerceIn(0.55f, 1.35f),
                aiMusicShieldEnabled = p.readSafely(Keys.AI_MUSIC_SHIELD_ENABLED) ?: true,
                aiShieldStrictSearch = p.readSafely(Keys.AI_SHIELD_STRICT_SEARCH) ?: true,
                hideAiTracksInSearch = p.readSafely(Keys.HIDE_AI_TRACKS_IN_SEARCH) ?: true,
                hardPurgeAiTracks = p.readSafely(Keys.HARD_PURGE_AI_TRACKS) ?: false,
                aiBlockedArtists = p.readSafely(Keys.AI_BLOCKED_ARTISTS) ?: emptySet(),
                aiWhitelistedArtists = p.readSafely(Keys.AI_WHITELISTED_ARTISTS) ?: emptySet(),
                translucentMaterialStyle = com.lastwave.app.ui.theme.fusion.TranslucentMaterialStyle.fromId(p.readSafely(Keys.TRANSLUCENT_MATERIAL_STYLE)),
                glassTintBalance = (p.readSafely(Keys.GLASS_TINT_BALANCE) ?: 0.35f).coerceIn(0.0f, 1.0f),
                pitchBlackMonochrome = p.readSafely(Keys.PITCH_BLACK_MONOCHROME) ?: false,
                compactFourColumnGrid = p.readSafely(Keys.COMPACT_FOUR_COLUMN_GRID) ?: false,
                ambientBriefEnabled = p.readSafely(Keys.AMBIENT_BRIEF_ENABLED) ?: true,
                userDisplayName = p.readSafely(Keys.USER_DISPLAY_NAME).orEmpty(),
                festiveGreetingsEnabled = p.readSafely(Keys.FESTIVE_GREETINGS_ENABLED) ?: true,
                hyperLocalRegion = HyperLocalRegion.fromId(p.readSafely(Keys.HYPER_LOCAL_REGION)),
                playlistNotes = runCatching {
                    p.readSafely(Keys.PLAYLIST_NOTES)?.let { raw ->
                        kotlinx.serialization.json.Json.decodeFromString<Map<String, String>>(raw)
                            .mapNotNull { (k, v) -> k.toLongOrNull()?.let { it to v } }.toMap()
                    }
                }.getOrNull() ?: emptyMap(),
                mbcPreset = p.readSafely(Keys.MBC_PRESET) ?: 0,
                stereoBalance = p.readSafely(Keys.STEREO_BALANCE) ?: 0f,
                monoDownmix = p.readSafely(Keys.MONO_DOWNMIX) ?: false,
                hearingGuardLimitDb = p.readSafely(Keys.HEARING_GUARD_LIMIT_DB) ?: 0f,
                externalApiProvider = com.lastwave.app.data.api.ExternalApiProvider.fromId(p.readSafely(Keys.EXTERNAL_API_PROVIDER)),
                externalApiModelId = p.readSafely(Keys.EXTERNAL_API_MODEL_ID).orEmpty(),
                externalApiBaseUrl = p.readSafely(Keys.EXTERNAL_API_BASE_URL).orEmpty(),
                externalApiLyricsTranslation = p.readSafely(Keys.EXTERNAL_API_LYRICS_TRANSLATION) ?: false,
                externalApiTrackInsights = p.readSafely(Keys.EXTERNAL_API_TRACK_INSIGHTS) ?: false,
                bassHapticsEnabled = p.readSafely(Keys.BASS_HAPTICS_ENABLED) ?: false,
                bassHapticsIntensity = (p.readSafely(Keys.BASS_HAPTICS_INTENSITY) ?: 0.7f).coerceIn(0.2f, 1.0f),
                sleepTimerFadeOutEnabled = p.readSafely(Keys.SLEEP_TIMER_FADE_OUT_ENABLED) ?: true,
                prismReflectionsEnabled = p.readSafely(Keys.PRISM_REFLECTIONS_ENABLED) ?: true,
                touchCausticRipplesEnabled = p.readSafely(Keys.TOUCH_CAUSTIC_RIPPLES_ENABLED) ?: true,
                prismBokehDensity = (p.readSafely(Keys.PRISM_BOKEH_DENSITY) ?: 0.75f).coerceIn(0.2f, 1.0f),
                convolutionPresetId = p.readSafely(Keys.CONVOLUTION_PRESET_ID) ?: "off",
                convolutionPreDelayMs = (p.readSafely(Keys.CONVOLUTION_PRE_DELAY_MS) ?: 15.0f).coerceIn(0.0f, 100.0f),
                outputProfilesJson = p.readSafely(Keys.OUTPUT_PROFILES_JSON).orEmpty(),
                autoSwitchOutputProfile = p.readSafely(Keys.AUTO_SWITCH_OUTPUT_PROFILE) ?: true,
                pauseOnOutputUnplug = p.readSafely(Keys.PAUSE_ON_OUTPUT_UNPLUG) ?: true,
                autoResumeOnReconnect = p.readSafely(Keys.AUTO_RESUME_ON_RECONNECT) ?: false,
                audioFocusMode = p.readSafely(Keys.AUDIO_FOCUS_MODE) ?: "pause",
                volumeBoostDb = (p.readSafely(Keys.VOLUME_BOOST_DB) ?: 0.0f).coerceIn(0.0f, 12.0f),
                hardwareVolumeSteps = (p.readSafely(Keys.HARDWARE_VOLUME_STEPS) ?: 30).let { if (it in setOf(15, 30, 50)) it else 30 },
                replayGainMode = p.readSafely(Keys.REPLAY_GAIN_MODE) ?: "off",
                replayGainTargetLufs = (p.readSafely(Keys.REPLAY_GAIN_TARGET_LUFS) ?: -14.0f).coerceIn(-18.0f, -11.0f),
                replayGainFallbackPreampDb = (p.readSafely(Keys.REPLAY_GAIN_FALLBACK_PREAMP_DB) ?: 0.0f).coerceIn(-6.0f, 6.0f),
                gaplessPrebufferMs = (p.readSafely(Keys.GAPLESS_PREBUFFER_MS) ?: 1500).let { if (it in setOf(0, 500, 1500, 3000)) it else 1500 },
                showRealtimeAudioMeters = p.readSafely(Keys.SHOW_REALTIME_AUDIO_METERS) ?: true,
                doubleTapSeekSeconds = (p.readSafely(Keys.DOUBLE_TAP_SEEK_SECONDS) ?: 10).let { if (it in setOf(5, 10, 15, 30)) it else 10 },
                playerDismissSensitivity = p.readSafely(Keys.PLAYER_DISMISS_SENSITIVITY) ?: "balanced",
                keepScreenOnInPlayer = p.readSafely(Keys.KEEP_SCREEN_ON_IN_PLAYER) ?: false,
                trackSwipeLeftAction = p.readSafely(Keys.TRACK_SWIPE_LEFT_ACTION) ?: "add_to_queue",
                trackSwipeRightAction = p.readSafely(Keys.TRACK_SWIPE_RIGHT_ACTION) ?: "play_next",
                sleepShakeToExtend = p.readSafely(Keys.SLEEP_SHAKE_TO_EXTEND) ?: false,
                pauseOnFaceDownPocket = p.readSafely(Keys.PAUSE_ON_FACE_DOWN_POCKET) ?: false,
                lyricsSyncOffsetsJson = p.readSafely(Keys.LYRICS_SYNC_OFFSETS_JSON).orEmpty(),
                lyricsFontSizeScale = (p.readSafely(Keys.LYRICS_FONT_SIZE_SCALE) ?: 1.0f).coerceIn(0.85f, 1.35f),
                lyricsFontWeight = p.readSafely(Keys.LYRICS_FONT_WEIGHT) ?: "bold",
                lyricsAlignment = p.readSafely(Keys.LYRICS_ALIGNMENT) ?: "center",
                lyricsBlurInactiveLines = p.readSafely(Keys.LYRICS_BLUR_INACTIVE_LINES) ?: false,
                glassPerformanceMode = p.readSafely(Keys.GLASS_PERFORMANCE_MODE) ?: "balanced",
                appIconStyle = p.readSafely(Keys.APP_ICON_STYLE) ?: "prism_default",
                symbioteSpeedStyle = p.readSafely(Keys.SYMBIOTE_SPEED_STYLE) ?: "cinematic",
                customAccentColorArgb = p.readSafely(Keys.CUSTOM_ACCENT_COLOR_ARGB) ?: 0L,
                uiDensityMode = p.readSafely(Keys.UI_DENSITY_MODE) ?: "cozy",
                prismCornerScale = p.readSafely(Keys.PRISM_CORNER_SCALE) ?: "balanced",
                hideMiniPlayerOnScrollDown = p.readSafely(Keys.HIDE_MINI_PLAYER_ON_SCROLL) ?: false,
                lockscreenCoverBlurEnabled = p.readSafely(Keys.LOCKSCREEN_COVER_BLUR_ENABLED) ?: true,
                codecPillStyle = p.readSafely(Keys.CODEC_PILL_STYLE) ?: "full",
                ignoreShortClipsSec = (p.readSafely(Keys.IGNORE_SHORT_CLIPS_SEC) ?: 30).let { if (it in setOf(0, 15, 30, 60)) it else 30 },
                pinnedCrateIds = LibraryOrganizationHelpers.decodeOrderList(p.readSafely(Keys.PINNED_CRATE_IDS_CSV)),
                homeSectionOrder = LibraryOrganizationHelpers.decodeOrderList(p.readSafely(Keys.HOME_SECTION_ORDER_CSV)),
                autoBackupEnabled = p.readSafely(Keys.AUTO_BACKUP_ENABLED) ?: false,
                lastAutoBackupEpochMs = p.readSafely(Keys.LAST_AUTO_BACKUP_EPOCH_MS) ?: 0L,
                autoBackupRetentionCount = (p.readSafely(Keys.AUTO_BACKUP_RETENTION_COUNT) ?: 5).coerceIn(1, 20),
                audioCacheQuotaMb = (p.readSafely(Keys.AUDIO_CACHE_QUOTA_MB) ?: 1024).let { if (it in setOf(256, 512, 1024, 2048, 4096)) it else 1024 },
                artworkCacheQuotaMb = (p.readSafely(Keys.ARTWORK_CACHE_QUOTA_MB) ?: 64).let { if (it in setOf(16, 32, 64, 128, 256)) it else 64 },
                autoClearCacheOnExit = p.readSafely(Keys.AUTO_CLEAR_CACHE_ON_EXIT) ?: false,
                wifiOnlyPrefetch = p.readSafely(Keys.WIFI_ONLY_PREFETCH) ?: false,
                vaultLockAppEnabled = p.readSafely(Keys.VAULT_LOCK_APP_ENABLED) ?: false,
                vaultLockCratesEnabled = p.readSafely(Keys.VAULT_LOCK_CRATES_ENABLED) ?: false,
                vaultLockKeysEnabled = p.readSafely(Keys.VAULT_LOCK_KEYS_ENABLED) ?: false,
                customDohUrl = readSecureToken(p.readSafely(Keys.CUSTOM_DOH_URL)),
                proxyType = p.readSafely(Keys.PROXY_TYPE) ?: "none",
                proxyHost = readSecureToken(p.readSafely(Keys.PROXY_HOST)),
                proxyPort = (p.readSafely(Keys.PROXY_PORT) ?: 0).coerceIn(0, 65535),
                sponsorBlockEnabledCategories = p.readSafely(Keys.SPONSOR_BLOCK_ENABLED_CATEGORIES)
                    ?: com.lastwave.app.data.sponsorblock.SponsorBlockCategory.DEFAULT_ENABLED_IDS,
                sponsorBlockTimeSavedMs = (p.readSafely(Keys.SPONSOR_BLOCK_TIME_SAVED_MS) ?: 0L).coerceAtLeast(0L),
                peqEnabled = p.readSafely(Keys.PEQ_ENABLED) ?: false,
                peqProfileJson = p.readSafely(Keys.PEQ_PROFILE_JSON).orEmpty(),
                channelSwap = p.readSafely(Keys.CHANNEL_SWAP) ?: false,
                phaseInvert = p.readSafely(Keys.PHASE_INVERT) ?: false,
                vinylVarispeedLock = p.readSafely(Keys.VINYL_VARISPEED_LOCK) ?: false,
                nightCompressorEnabled = p.readSafely(Keys.NIGHT_COMPRESSOR_ENABLED) ?: false,
                nightCompressorStrength = (p.readSafely(Keys.NIGHT_COMPRESSOR_STRENGTH) ?: 0.5f).coerceIn(0f, 1f),
                tubeWarmthAmount = (p.readSafely(Keys.TUBE_WARMTH_AMOUNT) ?: 0f).coerceIn(0f, 1f),
                subBassHarmonicsAmount = (p.readSafely(Keys.SUB_BASS_HARMONICS_AMOUNT) ?: 0f).coerceIn(0f, 1f),
                crossfadeDurationSec = (p.readSafely(Keys.CROSSFADE_DURATION_SEC) ?: 5).coerceIn(0, 12),
                crossfadeCurve = p.readSafely(Keys.CROSSFADE_CURVE) ?: "equal_power",
                keepAlbumTracksGapless = p.readSafely(Keys.KEEP_ALBUM_TRACKS_GAPLESS) ?: true,
                microFadeMs = (p.readSafely(Keys.MICRO_FADE_MS) ?: 80).let { if (it in setOf(0, 80, 200, 400)) it else 80 },
                trackTrimMapJson = p.readSafely(Keys.TRACK_TRIM_MAP_JSON).orEmpty(),
                mediaButtonDoubleTapAction = com.lastwave.app.playback.MediaButtonAction.fromId(p.readSafely(Keys.MEDIA_BUTTON_DOUBLE_TAP)).id,
                mediaButtonTripleTapAction = com.lastwave.app.playback.MediaButtonAction.fromId(p.readSafely(Keys.MEDIA_BUTTON_TRIPLE_TAP)).id,
                trackBookmarksJson = p.readSafely(Keys.TRACK_BOOKMARKS_JSON).orEmpty(),
                autoQueueInfiniteRadio = p.readSafely(Keys.AUTO_QUEUE_INFINITE_RADIO) ?: true,
                radioDiscoveryBias = com.lastwave.app.playback.RadioDiscoveryBias.fromId(p.readSafely(Keys.RADIO_DISCOVERY_BIAS)).id,
                showDualLanguageLyrics = p.readSafely(Keys.SHOW_DUAL_LANGUAGE_LYRICS) ?: false,
                maxConcurrentDownloads = (p.readSafely(Keys.MAX_CONCURRENT_DOWNLOADS) ?: 2).coerceIn(1, 4),
                wifiOnlyDownloads = p.readSafely(Keys.WIFI_ONLY_DOWNLOADS) ?: true,
                pauseDownloadsLowBattery = p.readSafely(Keys.PAUSE_DOWNLOADS_LOW_BATTERY) ?: true,
                autoStashLikedBops = p.readSafely(Keys.AUTO_STASH_LIKED_BOPS) ?: false,
                autoStashPinnedCrates = p.readSafely(Keys.AUTO_STASH_PINNED_CRATES) ?: false,
                wifiStreamQualityTier = p.readSafely(Keys.WIFI_STREAM_QUALITY_TIER) ?: "LOSSLESS_MAX",
                cellularStreamQualityTier = p.readSafely(Keys.CELLULAR_STREAM_QUALITY_TIER) ?: "OPUS_128K",
                sovereignOfflineMode = p.readSafely(Keys.SOVEREIGN_OFFLINE_MODE) ?: false,
                selectedFontFamily = p.readSafely(Keys.SELECTED_FONT_FAMILY) ?: "google_sans_flex",
                autoBackupPassphrase = readSecureToken(p.readSafely(Keys.AUTO_BACKUP_PASSPHRASE_ENC)),
            )
        }

    suspend fun setExternalApiProvider(provider: com.lastwave.app.data.api.ExternalApiProvider) {
        dataStore.edit { it[Keys.EXTERNAL_API_PROVIDER] = provider.id }
    }

    suspend fun setExternalApiModelId(modelId: String) {
        dataStore.edit { it[Keys.EXTERNAL_API_MODEL_ID] = modelId.trim() }
    }

    suspend fun setExternalApiBaseUrl(baseUrl: String) {
        dataStore.edit { it[Keys.EXTERNAL_API_BASE_URL] = baseUrl.trim() }
    }

    suspend fun setExternalApiLyricsTranslation(enabled: Boolean) {
        dataStore.edit { it[Keys.EXTERNAL_API_LYRICS_TRANSLATION] = enabled }
    }

    suspend fun setExternalApiTrackInsights(enabled: Boolean) {
        dataStore.edit { it[Keys.EXTERNAL_API_TRACK_INSIGHTS] = enabled }
    }

    suspend fun setMbcPreset(preset: Int) {
        dataStore.edit { it[Keys.MBC_PRESET] = preset }
    }

    suspend fun setStereoBalance(balance: Float) {
        dataStore.edit { it[Keys.STEREO_BALANCE] = balance }
    }

    suspend fun setMonoDownmix(enabled: Boolean) {
        dataStore.edit { it[Keys.MONO_DOWNMIX] = enabled }
    }

    suspend fun setHearingGuardLimitDb(limitDb: Float) {
        dataStore.edit { it[Keys.HEARING_GUARD_LIMIT_DB] = limitDb }
    }

    suspend fun setUserDisplayName(name: String) {
        dataStore.edit { it[Keys.USER_DISPLAY_NAME] = name.trim() }
    }

    suspend fun setHyperLocalRegion(region: HyperLocalRegion) {
        dataStore.edit { it[Keys.HYPER_LOCAL_REGION] = region.id }
    }

    suspend fun setPlaylistNote(playlistId: Long, note: String) {
        dataStore.edit { prefs ->
            val raw = prefs[Keys.PLAYLIST_NOTES].orEmpty()
            val map = runCatching {
                kotlinx.serialization.json.Json.decodeFromString<Map<String, String>>(raw)
            }.getOrDefault(emptyMap()).toMutableMap()
            map[playlistId.toString()] = note.trim()
            prefs[Keys.PLAYLIST_NOTES] = kotlinx.serialization.json.Json.encodeToString(
                kotlinx.serialization.serializer(),
                map,
            )
        }
    }

    suspend fun setFestiveGreetingsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.FESTIVE_GREETINGS_ENABLED] = enabled }
    }

    suspend fun setTranslucentMaterialStyle(style: com.lastwave.app.ui.theme.fusion.TranslucentMaterialStyle) {
        dataStore.edit { it[Keys.TRANSLUCENT_MATERIAL_STYLE] = style.id }
    }

    suspend fun setGlassTintBalance(balance: Float) {
        dataStore.edit { it[Keys.GLASS_TINT_BALANCE] = balance.coerceIn(0.0f, 1.0f) }
    }

    suspend fun setPitchBlackMonochrome(enabled: Boolean) {
        dataStore.edit { it[Keys.PITCH_BLACK_MONOCHROME] = enabled }
    }

    suspend fun setCompactFourColumnGrid(enabled: Boolean) {
        dataStore.edit { it[Keys.COMPACT_FOUR_COLUMN_GRID] = enabled }
    }

    suspend fun setAmbientBriefEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.AMBIENT_BRIEF_ENABLED] = enabled }
    }

    suspend fun setAccentIntensity(intensity: Float) {
        dataStore.edit { it[Keys.ACCENT_INTENSITY] = intensity.coerceIn(0.55f, 1.35f) }
    }

    suspend fun setScreenPrivacyLock(enabled: Boolean) {
        dataStore.edit { it[Keys.SCREEN_PRIVACY_LOCK] = enabled }
    }

    suspend fun setFlagSecureAlwaysOn(enabled: Boolean) {
        dataStore.edit { it[Keys.FLAG_SECURE_ALWAYS_ON] = enabled }
    }

    suspend fun setDynamicNowPlaying(enabled: Boolean) {
        dataStore.edit { it[Keys.DYNAMIC_NOW_PLAYING] = enabled }
    }

    suspend fun setUseCustomFont(enabled: Boolean) {
        dataStore.edit { it[Keys.USE_CUSTOM_FONT] = enabled }
    }

    suspend fun setPreferLosslessStreaming(enabled: Boolean) {
        dataStore.edit {
            it[Keys.PREFER_LOSSLESS_STREAMING] = enabled
        }
    }

    suspend fun setPreferProviderModules(enabled: Boolean) {
        dataStore.edit {
            it[Keys.PREFER_PROVIDER_MODULES] = enabled
        }
    }

    suspend fun setLosslessQuality(quality: Int) {
        dataStore.edit {
            val q = quality.takeIf { it in LOSSLESS_QUALITIES } ?: 27
            it[Keys.LOSSLESS_QUALITY] = q
        }
    }

    suspend fun setCellularStreamingQuality(quality: Int) {
        dataStore.edit {
            val q = quality.takeIf { it in LOSSLESS_QUALITIES } ?: -1
            it[Keys.CELLULAR_STREAMING_QUALITY] = q
        }
    }

    suspend fun setWifiStreamingQuality(quality: Int) {
        dataStore.edit {
            val q = quality.takeIf { it in LOSSLESS_QUALITIES } ?: 27
            it[Keys.WIFI_STREAMING_QUALITY] = q
        }
    }

    suspend fun setAutoDataSaverEnabled(enabled: Boolean) {
        dataStore.edit {
            it[Keys.AUTO_DATA_SAVER_ENABLED] = enabled
        }
    }

    suspend fun setCellularQuality(quality: Int) = setCellularStreamingQuality(quality)
    suspend fun setWifiQuality(quality: Int) = setWifiStreamingQuality(quality)
    suspend fun setAutoNetworkQualityEnabled(enabled: Boolean) = setAutoDataSaverEnabled(enabled)

    suspend fun setDownloadQuality(quality: Int) {
        dataStore.edit {
            val q = quality.takeIf { it in DOWNLOAD_QUALITIES } ?: 27
            it[Keys.DOWNLOAD_QUALITY] = q
        }
    }

    suspend fun setStudioMasterClarity(enabled: Boolean) {
        dataStore.edit { it[Keys.MUSIC_ENHANCER] = enabled }
    }

    suspend fun setLyricsUiVersion(version: LyricsUiVersion) {
        dataStore.edit { it[Keys.LYRICS_UI_VERSION] = version.id }
    }

    suspend fun setBitPerfectEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.BIT_PERFECT_ENABLED] = enabled }
    }

    suspend fun setWordByWordLyrics(enabled: Boolean) {
        dataStore.edit { it[Keys.WORD_BY_WORD_LYRICS] = enabled }
    }

    suspend fun setShowLyricsTranslation(enabled: Boolean) {
        dataStore.edit { it[Keys.SHOW_LYRICS_TRANSLATION] = enabled }
    }

    suspend fun setShowLyricsPhonetic(enabled: Boolean) {
        dataStore.edit { it[Keys.SHOW_LYRICS_PHONETIC] = enabled }
    }

    suspend fun setLyricsAnimation(animation: LyricsAnimation) {
        dataStore.edit { it[Keys.LYRICS_ANIMATION] = animation.id }
    }

    suspend fun setCrossfadeEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.CROSSFADE_ENABLED] = enabled }
    }

    suspend fun setCrossfadeSeconds(seconds: Int) {
        dataStore.edit { it[Keys.CROSSFADE_SECONDS] = seconds.coerceIn(1, 12) }
    }

    suspend fun setSkipSilenceEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.SKIP_SILENCE_ENABLED] = enabled }
    }

    suspend fun setLoudnessNormalizationEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.LOUDNESS_NORMALIZATION_ENABLED] = enabled }
    }

    suspend fun setSponsorBlockEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.SPONSOR_BLOCK_ENABLED] = enabled }
    }

    suspend fun setSkipMusicVideoIntros(enabled: Boolean) {
        dataStore.edit { it[Keys.SKIP_MUSIC_VIDEO_INTROS] = enabled }
    }

    suspend fun setDiscordRpcEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.DISCORD_RPC_ENABLED] = enabled }
    }

    private fun readSecureToken(rawToken: String?): String =
        EncryptedPreferenceCodec.decryptFromStorage(appContext, rawToken)

    suspend fun setDiscordUserToken(token: String) {
        val trimmed = token.trim()
        val stored = EncryptedPreferenceCodec.encryptForStorage(appContext, trimmed)
        dataStore.edit { it[Keys.DISCORD_USER_TOKEN] = stored }
    }

    suspend fun setDiscordConnectedUsername(username: String) {
        dataStore.edit { it[Keys.DISCORD_CONNECTED_USERNAME] = username.trim() }
    }

    suspend fun setCrossfeedEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.CROSSFEED_ENABLED] = enabled }
    }

    suspend fun setCrossfeedLevelDb(levelDb: Float) {
        dataStore.edit { it[Keys.CROSSFEED_LEVEL_DB] = levelDb.coerceIn(3.0f, 9.5f) }
    }

    suspend fun setCrossfeedCutoffHz(cutoffHz: Float) {
        dataStore.edit { it[Keys.CROSSFEED_CUTOFF_HZ] = cutoffHz.coerceIn(300.0f, 1200.0f) }
    }

    suspend fun setShakeToSkipEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.SHAKE_TO_SKIP_ENABLED] = enabled }
    }

    suspend fun setPlayerCoverStyle(style: PlayerCoverStyle) {
        dataStore.edit { it[Keys.PLAYER_COVER_STYLE] = style.id }
    }

    suspend fun setPlayerStyle(style: PlayerStyle) {
        dataStore.edit { it[Keys.PLAYER_STYLE] = style.id }
    }



    suspend fun setBufferTuning(minBufferMs: Int, maxBufferMs: Int, bufferForPlaybackMs: Int, bufferForPlaybackAfterRebufferMs: Int) {
        dataStore.edit {
            it[Keys.MIN_BUFFER_MS] = minBufferMs.coerceIn(5_000, 60_000)
            it[Keys.MAX_BUFFER_MS] = maxBufferMs.coerceIn(15_000, 120_000)
            it[Keys.BUFFER_FOR_PLAYBACK_MS] = bufferForPlaybackMs.coerceIn(500, 10_000)
            it[Keys.BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS] = bufferForPlaybackAfterRebufferMs.coerceIn(1_000, 15_000)
        }
    }

    suspend fun setEnableDynamicIslandNotch(enabled: Boolean) {
        dataStore.edit { it[Keys.ENABLE_DYNAMIC_ISLAND_NOTCH] = enabled }
    }

    suspend fun setDynamicNotchSettings(enabled: Boolean, topMarginDp: Int, widthDp: Int, dismissSec: Int) {
        dataStore.edit {
            it[Keys.ENABLE_DYNAMIC_ISLAND_NOTCH] = enabled
            it[Keys.NOTCH_TOP_MARGIN_DP] = topMarginDp.coerceIn(0, 24)
            it[Keys.NOTCH_CAPSULE_WIDTH_DP] = widthDp.coerceIn(180, 320)
            it[Keys.NOTCH_AUTO_DISMISS_SEC] = dismissSec.coerceIn(2, 6)
        }
    }

    suspend fun setCacheQuotaMb(quotaMb: Long) {
        dataStore.edit { it[Keys.CACHE_QUOTA_MB] = quotaMb }
    }

    suspend fun setLyricsOffsetMs(offsetMs: Long) {
        dataStore.edit { it[Keys.LYRICS_OFFSET_MS] = offsetMs.coerceIn(-5000L, 5000L) }
    }

    suspend fun setMiniPlayerSwipeStyle(style: MiniPlayerSwipeStyle) {
        dataStore.edit { it[Keys.MINI_PLAYER_SWIPE_STYLE] = style.id }
    }

    suspend fun setConvolutionWetLevel(level: Float) {
        dataStore.edit { it[Keys.CONVOLUTION_WET_LEVEL] = level.coerceIn(0.0f, 1.0f) }
    }

    suspend fun setInnerTubeClientName(name: String) {
        dataStore.edit { it[Keys.INNERTUBE_CLIENT_NAME] = name }
    }

    suspend fun setDohProviderName(name: String) {
        dataStore.edit { it[Keys.DOH_PROVIDER_NAME] = name }
    }

    suspend fun setListenBrainzToken(token: String) {
        val trimmed = token.trim()
        val stored = EncryptedPreferenceCodec.encryptForStorage(appContext, trimmed)
        dataStore.edit { it[Keys.LISTENBRAINZ_TOKEN] = stored }
    }

    suspend fun setLyricsTypographySettings(fontSize: Int, lineSpacing: Int, blurRadius: Int) {
        dataStore.edit {
            it[Keys.LYRICS_FONT_SIZE] = fontSize.coerceIn(18, 36)
            it[Keys.LYRICS_LINE_SPACING] = lineSpacing.coerceIn(8, 24)
            it[Keys.LYRICS_INACTIVE_BLUR_RADIUS] = blurRadius.coerceIn(0, 8)
        }
    }

    suspend fun muteTrack(videoId: String) {
        if (videoId.isBlank()) return
        dataStore.edit { it[Keys.MUTED_TRACK_IDS] = (it[Keys.MUTED_TRACK_IDS] ?: emptySet()) + videoId }
    }

    suspend fun blockArtist(artist: String) {
        val clean = artist.trim().lowercase()
        if (clean.isBlank()) return
        dataStore.edit { it[Keys.BLOCKED_ARTISTS] = (it[Keys.BLOCKED_ARTISTS] ?: emptySet()) + clean }
    }

    suspend fun setVisibleNavTabs(tabs: Set<String>) {
        dataStore.edit { it[Keys.VISIBLE_NAV_TABS] = tabs }
    }

    suspend fun setDownloadConcurrency(threads: Int) {
        dataStore.edit { it[Keys.DOWNLOAD_CONCURRENCY] = threads.coerceIn(1, 5) }
    }

    suspend fun setDownloadWifiOnly(wifiOnly: Boolean) {
        dataStore.edit { it[Keys.DOWNLOAD_WIFI_ONLY] = wifiOnly }
    }

    suspend fun setPreferredAudioCodec(codec: PreferredAudioCodec) {
        dataStore.edit { it[Keys.PREFERRED_AUDIO_CODEC] = codec.id }
    }

    suspend fun setSilenceSettings(thresholdDb: Float, minDurationMs: Long) {
        dataStore.edit {
            it[Keys.SILENCE_THRESHOLD_DB] = thresholdDb.coerceIn(-60.0f, -25.0f)
            it[Keys.MIN_SILENCE_DURATION_MS] = minDurationMs.coerceIn(50L, 1500L)
        }
    }

    suspend fun setIncognitoMode(enabled: Boolean) {
        dataStore.edit { it[Keys.IS_INCOGNITO_MODE] = enabled }
    }

    suspend fun setAudioOffloadEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.AUDIO_OFFLOAD_ENABLED] = enabled }
    }

    suspend fun setPlayerBackgroundStyle(style: PlayerBackgroundStyle) {
        dataStore.edit {
            it[Keys.PLAYER_BACKGROUND_STYLE] = style.id
            it[Keys.BACKGROUND_STYLE_INDEX] = PlayerBackgroundStyle.entries.indexOf(style)
        }
    }

    suspend fun setBackgroundStyleIndex(index: Int) {
        dataStore.edit {
            val idx = index.coerceIn(PlayerBackgroundStyle.entries.indices)
            it[Keys.BACKGROUND_STYLE_INDEX] = idx
            PlayerBackgroundStyle.entries.getOrNull(idx)?.let { style ->
                it[Keys.PLAYER_BACKGROUND_STYLE] = style.id
            }
        }
    }

    suspend fun setWavySeekbarEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.WAVY_SEEKBAR_ENABLED] = enabled }
    }

    suspend fun setSeekbarStyle(style: SeekbarStyle) {
        dataStore.edit { it[Keys.SEEKBAR_STYLE] = style.id }
    }

    suspend fun setDownloadLyrics(enabled: Boolean) {
        dataStore.edit { it[Keys.DOWNLOAD_LYRICS] = enabled }
    }

    suspend fun setDownloadFolder(name: String) {
        dataStore.edit { it[Keys.DOWNLOAD_FOLDER] = sanitizeDownloadFolderName(name) }
    }

    suspend fun setDownloadStructure(structure: DownloadFolderStructure) {
        dataStore.edit { it[Keys.DOWNLOAD_STRUCTURE] = structure.id }
    }

    suspend fun setUseAlbumArtistForFolders(enabled: Boolean) {
        dataStore.edit { it[Keys.USE_ALBUM_ARTIST_FOLDERS] = enabled }
    }

    suspend fun setPrimaryArtistOnly(enabled: Boolean) {
        dataStore.edit { it[Keys.PRIMARY_ARTIST_ONLY] = enabled }
    }

    suspend fun setStartPage(option: com.lastwave.app.util.StartPageOption) {
        dataStore.edit { it[Keys.START_PAGE] = option.id }
    }

    suspend fun setShowDownloadsNavTab(enabled: Boolean) {
        dataStore.edit { it[Keys.SHOW_DOWNLOADS_NAV_TAB] = enabled }
    }

    suspend fun setHideNavLabels(enabled: Boolean) {
        dataStore.edit { it[Keys.HIDE_NAV_LABELS] = enabled }
    }

    suspend fun setListCoverSize(size: com.lastwave.app.util.ListCoverSize) {
        dataStore.edit { it[Keys.LIST_COVER_SIZE] = size.id }
    }

    suspend fun setRememberLastFeedFilter(enabled: Boolean) {
        dataStore.edit { it[Keys.REMEMBER_LAST_FEED_FILTER] = enabled }
    }

    suspend fun setLastFeedFilter(filter: String) {
        dataStore.edit { it[Keys.LAST_FEED_FILTER] = filter }
    }

    suspend fun setDisableDynamicPlayerColor(disabled: Boolean) {
        dataStore.edit {
            it[Keys.DISABLE_DYNAMIC_PLAYER_COLOR] = disabled
            it[Keys.DYNAMIC_NOW_PLAYING] = !disabled
        }
    }

    suspend fun setDisableSwipeToChangeTrack(disabled: Boolean) {
        dataStore.edit { it[Keys.DISABLE_SWIPE_TO_CHANGE_TRACK] = disabled }
    }

    suspend fun setPermanentRepeatMode(mode: Int) {
        dataStore.edit { it[Keys.PERMANENT_REPEAT_MODE] = mode }
    }

    suspend fun setRememberRepeatMode(enabled: Boolean) {
        dataStore.edit { it[Keys.REMEMBER_REPEAT_MODE] = enabled }
    }

    suspend fun setSanitizeSharedLinks(enabled: Boolean) {
        dataStore.edit { it[Keys.SANITIZE_SHARED_LINKS] = enabled }
    }

    suspend fun setForcePortraitOrientation(enabled: Boolean) {
        dataStore.edit { it[Keys.FORCE_PORTRAIT_ORIENTATION] = enabled }
    }

    suspend fun setUiScaleFactor(scale: Float) {
        dataStore.edit { it[Keys.UI_SCALE_FACTOR] = UiScaleSafety.clampScale(scale) }
    }

    suspend fun setHomeSectionVisible(id: String, visible: Boolean) {
        if (HomeSection.entries.none { it.id == id }) return
        dataStore.edit { prefs ->
            val current = prefs.readSafely(Keys.HIDDEN_HOME_SECTIONS) ?: emptySet()
            prefs[Keys.HIDDEN_HOME_SECTIONS] = if (visible) current - id else current + id
        }
    }

    suspend fun showAllHomeSections() {
        dataStore.edit { it.remove(Keys.HIDDEN_HOME_SECTIONS) }
    }

    suspend fun setBitPerfectRoutingMode(mode: BitPerfectRoutingMode) {
        dataStore.edit { it[Keys.BIT_PERFECT_ROUTING_MODE] = mode.id }
    }

    suspend fun setStatusBarLyricsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.STATUS_BAR_LYRICS_ENABLED] = enabled }
    }

    suspend fun setGlassClarity(clarity: Float) {
        dataStore.edit { it[Keys.GLASS_CLARITY] = clarity.coerceIn(0.0f, 1.0f) }
    }

    suspend fun setReduceTransparency(enabled: Boolean) {
        dataStore.edit { it[Keys.REDUCE_TRANSPARENCY] = enabled }
    }

    suspend fun setHighContrastEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.HIGH_CONTRAST_ENABLED] = enabled }
    }

    suspend fun setBassHapticsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.BASS_HAPTICS_ENABLED] = enabled }
    }

    suspend fun setBassHapticsIntensity(intensity: Float) {
        dataStore.edit { it[Keys.BASS_HAPTICS_INTENSITY] = intensity.coerceIn(0.2f, 1.0f) }
    }

    suspend fun setSleepTimerFadeOutEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.SLEEP_TIMER_FADE_OUT_ENABLED] = enabled }
    }

    suspend fun setPrismReflectionsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.PRISM_REFLECTIONS_ENABLED] = enabled }
    }

    suspend fun setTouchCausticRipplesEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.TOUCH_CAUSTIC_RIPPLES_ENABLED] = enabled }
    }

    suspend fun setPrismBokehDensity(density: Float) {
        dataStore.edit { it[Keys.PRISM_BOKEH_DENSITY] = density.coerceIn(0.2f, 1.0f) }
    }

    suspend fun recordOffloadFailure(fingerprint: String) {
        dataStore.edit { prefs ->
            val current = prefs.readSafely(Keys.OFFLOAD_FAILED_FINGERPRINTS) ?: emptySet()
            prefs[Keys.OFFLOAD_FAILED_FINGERPRINTS] = current + fingerprint
        }
    }

    /**
     * Synchronous mirror for `attachBaseContext`, which runs before DataStore
     * can deliver a value. commit() on IO: immune to process-kill races and
     * never blocks the UI thread.
     */
    fun readLanguageTagSync(): String =
        runCatching {
            appContext.getSharedPreferences(AppLanguage.SYNC_FILE, Context.MODE_PRIVATE)
                .getString(AppLanguage.SYNC_KEY, AppLanguage.SYSTEM.tag)
        }.getOrNull().let { AppLanguage.fromTag(it).tag }

    suspend fun setAppLanguage(language: AppLanguage) {
        dataStore.edit { it[Keys.APP_LANGUAGE] = language.tag }
        withContext(Dispatchers.IO) {
            runCatching {
                appContext.getSharedPreferences(AppLanguage.SYNC_FILE, Context.MODE_PRIVATE)
                    .edit()
                    .putString(AppLanguage.SYNC_KEY, language.tag)
                    .commit()
            }
        }
    }

    suspend fun toggleFriendPinned(username: String) {
        dataStore.edit { prefs ->
            val current = prefs.readSafely(Keys.PINNED_FRIENDS) ?: emptySet()
            prefs[Keys.PINNED_FRIENDS] = if (username in current) current - username else current + username
        }
    }

    suspend fun addCustomScanFolder(folderPathOrUri: String) {
        dataStore.edit { prefs ->
            val current = prefs.readSafely(Keys.CUSTOM_SCAN_FOLDERS) ?: emptySet()
            prefs[Keys.CUSTOM_SCAN_FOLDERS] = current + folderPathOrUri
        }
    }

    suspend fun removeCustomScanFolder(folderPathOrUri: String) {
        dataStore.edit { prefs ->
            val current = prefs.readSafely(Keys.CUSTOM_SCAN_FOLDERS) ?: emptySet()
            prefs[Keys.CUSTOM_SCAN_FOLDERS] = current - folderPathOrUri
        }
    }

    suspend fun addCustomExcludedFolder(folderPathOrUri: String) {
        dataStore.edit { prefs ->
            val current = prefs.readSafely(Keys.CUSTOM_EXCLUDED_FOLDERS) ?: emptySet()
            prefs[Keys.CUSTOM_EXCLUDED_FOLDERS] = current + folderPathOrUri
        }
    }

    suspend fun removeCustomExcludedFolder(folderPathOrUri: String) {
        dataStore.edit { prefs ->
            val current = prefs.readSafely(Keys.CUSTOM_EXCLUDED_FOLDERS) ?: emptySet()
            prefs[Keys.CUSTOM_EXCLUDED_FOLDERS] = current - folderPathOrUri
        }
    }

    suspend fun setExpressiveNotificationEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.EXPRESSIVE_NOTIFICATION_ENABLED] = enabled }
    }

    suspend fun setScreenOffBatterySaver(enabled: Boolean) {
        dataStore.edit { it[Keys.SCREEN_OFF_BATTERY_SAVER] = enabled }
    }

    suspend fun setMetroHubEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.METRO_HUB_ENABLED] = enabled }
    }

    suspend fun setLrcRedEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.LRC_RED_ENABLED] = enabled }
    }

    suspend fun setSyncLrcEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.SYNC_LRC_ENABLED] = enabled }
    }

    suspend fun setLyricsSourceMode(mode: LyricsSourceMode) {
        dataStore.edit { it[Keys.LYRICS_SOURCE_MODE] = mode.id }
    }

    suspend fun setCrossfeedPreset(preset: String) {
        dataStore.edit { it[Keys.CROSSFEED_PRESET] = preset }
    }

    suspend fun setAutomixEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTOMIX_ENABLED] = enabled }
    }

    suspend fun setAutomixPhraseBars(bars: Int) {
        dataStore.edit { it[Keys.AUTOMIX_PHRASE_BARS] = bars.coerceIn(4, 16) }
    }

    suspend fun setAiMusicShieldEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.AI_MUSIC_SHIELD_ENABLED] = enabled }
    }

    suspend fun setAiShieldStrictSearch(enabled: Boolean) {
        dataStore.edit { it[Keys.AI_SHIELD_STRICT_SEARCH] = enabled }
    }

    suspend fun setHideAiTracksInSearch(enabled: Boolean) {
        dataStore.edit { it[Keys.HIDE_AI_TRACKS_IN_SEARCH] = enabled }
    }

    suspend fun setHardPurgeAiTracks(enabled: Boolean) {
        dataStore.edit { it[Keys.HARD_PURGE_AI_TRACKS] = enabled }
    }

    suspend fun addBlockedAiArtist(artist: String) {
        val trimmed = artist.trim()
        if (trimmed.isBlank()) return
        dataStore.edit { prefs ->
            val current = prefs[Keys.AI_BLOCKED_ARTISTS].orEmpty()
            prefs[Keys.AI_BLOCKED_ARTISTS] = current + trimmed
        }
    }

    suspend fun removeBlockedAiArtist(artist: String) {
        val trimmed = artist.trim()
        dataStore.edit { prefs ->
            val current = prefs[Keys.AI_BLOCKED_ARTISTS].orEmpty()
            prefs[Keys.AI_BLOCKED_ARTISTS] = current - trimmed
        }
    }

    suspend fun addWhitelistedHumanArtist(artist: String) {
        val trimmed = artist.trim()
        if (trimmed.isBlank()) return
        dataStore.edit { prefs ->
            val current = prefs[Keys.AI_WHITELISTED_ARTISTS].orEmpty()
            prefs[Keys.AI_WHITELISTED_ARTISTS] = current + trimmed
        }
    }

    suspend fun removeWhitelistedHumanArtist(artist: String) {
        val trimmed = artist.trim()
        dataStore.edit { prefs ->
            val current = prefs[Keys.AI_WHITELISTED_ARTISTS].orEmpty()
            prefs[Keys.AI_WHITELISTED_ARTISTS] = current - trimmed
        }
    }

    suspend fun setConvolutionPresetId(presetId: String) {
        dataStore.edit { it[Keys.CONVOLUTION_PRESET_ID] = presetId }
    }

    suspend fun setConvolutionPreDelayMs(delayMs: Float) {
        dataStore.edit { it[Keys.CONVOLUTION_PRE_DELAY_MS] = delayMs.coerceIn(0.0f, 100.0f) }
    }

    suspend fun setOutputProfilesJson(json: String) {
        dataStore.edit { it[Keys.OUTPUT_PROFILES_JSON] = json }
    }

    suspend fun setAutoSwitchOutputProfile(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_SWITCH_OUTPUT_PROFILE] = enabled }
    }

    suspend fun setPauseOnOutputUnplug(enabled: Boolean) {
        dataStore.edit { it[Keys.PAUSE_ON_OUTPUT_UNPLUG] = enabled }
    }

    suspend fun setAutoResumeOnReconnect(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_RESUME_ON_RECONNECT] = enabled }
    }

    suspend fun setAudioFocusMode(modeId: String) {
        dataStore.edit { it[Keys.AUDIO_FOCUS_MODE] = modeId }
    }

    suspend fun setVolumeBoostDb(boostDb: Float) {
        dataStore.edit { it[Keys.VOLUME_BOOST_DB] = boostDb.coerceIn(0.0f, 12.0f) }
    }

    suspend fun setHardwareVolumeSteps(steps: Int) {
        val safe = if (steps in setOf(15, 30, 50)) steps else 30
        dataStore.edit { it[Keys.HARDWARE_VOLUME_STEPS] = safe }
    }

    suspend fun setReplayGainMode(modeId: String) {
        dataStore.edit { it[Keys.REPLAY_GAIN_MODE] = modeId }
    }

    suspend fun setReplayGainTargetLufs(targetLufs: Float) {
        dataStore.edit { it[Keys.REPLAY_GAIN_TARGET_LUFS] = targetLufs.coerceIn(-18.0f, -11.0f) }
    }

    suspend fun setReplayGainFallbackPreampDb(preampDb: Float) {
        dataStore.edit { it[Keys.REPLAY_GAIN_FALLBACK_PREAMP_DB] = preampDb.coerceIn(-6.0f, 6.0f) }
    }

    suspend fun setGaplessPrebufferMs(ms: Int) {
        val safe = if (ms in setOf(0, 500, 1500, 3000)) ms else 1500
        dataStore.edit { it[Keys.GAPLESS_PREBUFFER_MS] = safe }
    }

    suspend fun setShowRealtimeAudioMeters(enabled: Boolean) {
        dataStore.edit { it[Keys.SHOW_REALTIME_AUDIO_METERS] = enabled }
    }

    suspend fun setDoubleTapSeekSeconds(seconds: Int) {
        val safe = if (seconds in setOf(5, 10, 15, 30)) seconds else 10
        dataStore.edit { it[Keys.DOUBLE_TAP_SEEK_SECONDS] = safe }
    }

    suspend fun setPlayerDismissSensitivity(level: String) {
        val safe = if (level in setOf("snappy", "balanced", "relaxed")) level else "balanced"
        dataStore.edit { it[Keys.PLAYER_DISMISS_SENSITIVITY] = safe }
    }

    suspend fun setKeepScreenOnInPlayer(enabled: Boolean) {
        dataStore.edit { it[Keys.KEEP_SCREEN_ON_IN_PLAYER] = enabled }
    }

    suspend fun setTrackSwipeLeftAction(actionId: String) {
        dataStore.edit { it[Keys.TRACK_SWIPE_LEFT_ACTION] = actionId }
    }

    suspend fun setTrackSwipeRightAction(actionId: String) {
        dataStore.edit { it[Keys.TRACK_SWIPE_RIGHT_ACTION] = actionId }
    }

    suspend fun setSleepShakeToExtend(enabled: Boolean) {
        dataStore.edit { it[Keys.SLEEP_SHAKE_TO_EXTEND] = enabled }
    }

    suspend fun setPauseOnFaceDownPocket(enabled: Boolean) {
        dataStore.edit { it[Keys.PAUSE_ON_FACE_DOWN_POCKET] = enabled }
    }

    suspend fun saveLyricSyncOffsetForTrack(trackId: String, offsetMs: Long) {
        dataStore.edit { prefs ->
            val existing = com.lastwave.app.data.lyrics.LyricsEnhancements.decodeSyncOffsets(prefs[Keys.LYRICS_SYNC_OFFSETS_JSON])
            val updated = com.lastwave.app.data.lyrics.LyricsEnhancements.putSyncOffset(existing, trackId, offsetMs)
            prefs[Keys.LYRICS_SYNC_OFFSETS_JSON] = com.lastwave.app.data.lyrics.LyricsEnhancements.encodeSyncOffsets(updated)
        }
    }

    suspend fun setLyricsFontSizeScale(scale: Float) {
        dataStore.edit { it[Keys.LYRICS_FONT_SIZE_SCALE] = scale.coerceIn(0.85f, 1.35f) }
    }

    suspend fun setLyricsFontWeight(weight: String) {
        val safe = if (weight in setOf("normal", "medium", "bold")) weight else "bold"
        dataStore.edit { it[Keys.LYRICS_FONT_WEIGHT] = safe }
    }

    suspend fun setLyricsAlignment(align: String) {
        val safe = if (align in setOf("start", "center")) align else "center"
        dataStore.edit { it[Keys.LYRICS_ALIGNMENT] = safe }
    }

    suspend fun setLyricsBlurInactiveLines(enabled: Boolean) {
        dataStore.edit { it[Keys.LYRICS_BLUR_INACTIVE_LINES] = enabled }
    }

    suspend fun setGlassPerformanceMode(modeId: String) {
        dataStore.edit { it[Keys.GLASS_PERFORMANCE_MODE] = com.lastwave.app.ui.theme.fusion.GlassPerformanceMode.fromId(modeId).id }
    }

    suspend fun setAppIconStyle(iconId: String) {
        dataStore.edit { it[Keys.APP_ICON_STYLE] = com.lastwave.app.ui.theme.AppIconStyle.fromId(iconId).id }
    }

    suspend fun setSymbioteSpeedStyle(speedId: String) {
        dataStore.edit { it[Keys.SYMBIOTE_SPEED_STYLE] = com.lastwave.app.ui.theme.fusion.SymbioteSpeedStyle.fromId(speedId).id }
    }

    suspend fun setCustomAccentColorArgb(argb: Long) {
        dataStore.edit { it[Keys.CUSTOM_ACCENT_COLOR_ARGB] = argb }
    }

    suspend fun setUiDensityMode(modeId: String) {
        dataStore.edit { it[Keys.UI_DENSITY_MODE] = com.lastwave.app.ui.theme.fusion.UiDensityMode.fromId(modeId).id }
    }

    suspend fun setPrismCornerScale(scaleId: String) {
        dataStore.edit { it[Keys.PRISM_CORNER_SCALE] = com.lastwave.app.ui.theme.fusion.PrismCornerScale.fromId(scaleId).id }
    }

    suspend fun setHideMiniPlayerOnScrollDown(enabled: Boolean) {
        dataStore.edit { it[Keys.HIDE_MINI_PLAYER_ON_SCROLL] = enabled }
    }

    suspend fun setLockscreenCoverBlurEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.LOCKSCREEN_COVER_BLUR_ENABLED] = enabled }
    }

    suspend fun setCodecPillStyle(styleId: String) {
        dataStore.edit { it[Keys.CODEC_PILL_STYLE] = com.lastwave.app.ui.theme.fusion.CodecPillStyle.fromId(styleId).id }
    }

    suspend fun setIgnoreShortClipsSec(seconds: Int) {
        val safe = if (seconds in setOf(0, 15, 30, 60)) seconds else 30
        dataStore.edit { it[Keys.IGNORE_SHORT_CLIPS_SEC] = safe }
    }

    suspend fun togglePinnedCrateId(crateId: String) {
        dataStore.edit { prefs ->
            val current = LibraryOrganizationHelpers.decodeOrderList(prefs[Keys.PINNED_CRATE_IDS_CSV])
            val next = LibraryOrganizationHelpers.togglePinnedCrate(current, crateId)
            prefs[Keys.PINNED_CRATE_IDS_CSV] = LibraryOrganizationHelpers.encodeOrderList(next)
        }
    }

    suspend fun setHomeSectionOrder(order: List<String>) {
        dataStore.edit { prefs ->
            prefs[Keys.HOME_SECTION_ORDER_CSV] = LibraryOrganizationHelpers.encodeOrderList(order)
        }
    }

    suspend fun setAutoBackupEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_BACKUP_ENABLED] = enabled }
    }

    suspend fun setLastAutoBackupEpochMs(epochMs: Long) {
        dataStore.edit { it[Keys.LAST_AUTO_BACKUP_EPOCH_MS] = epochMs.coerceAtLeast(0L) }
    }

    suspend fun setAutoBackupRetentionCount(count: Int) {
        dataStore.edit { it[Keys.AUTO_BACKUP_RETENTION_COUNT] = count.coerceIn(1, 20) }
    }

    suspend fun setAudioCacheQuotaMb(quotaMb: Int) {
        val safe = if (quotaMb in setOf(256, 512, 1024, 2048, 4096)) quotaMb else 1024
        dataStore.edit {
            it[Keys.AUDIO_CACHE_QUOTA_MB] = safe
            it[Keys.CACHE_QUOTA_MB] = safe.toLong()
        }
    }

    suspend fun setArtworkCacheQuotaMb(quotaMb: Int) {
        val safe = if (quotaMb in setOf(16, 32, 64, 128, 256)) quotaMb else 64
        dataStore.edit { it[Keys.ARTWORK_CACHE_QUOTA_MB] = safe }
    }

    suspend fun setAutoClearCacheOnExit(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_CLEAR_CACHE_ON_EXIT] = enabled }
    }

    suspend fun setWifiOnlyPrefetch(enabled: Boolean) {
        dataStore.edit { it[Keys.WIFI_ONLY_PREFETCH] = enabled }
    }

    suspend fun setVaultLockAppEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.VAULT_LOCK_APP_ENABLED] = enabled }
    }

    suspend fun setVaultLockCratesEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.VAULT_LOCK_CRATES_ENABLED] = enabled }
    }

    suspend fun setVaultLockKeysEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.VAULT_LOCK_KEYS_ENABLED] = enabled }
    }

    suspend fun setCustomDohUrl(url: String) {
        val clean = url.trim()
        val stored = if (clean.isBlank()) "" else EncryptedPreferenceCodec.encryptForStorage(appContext, clean)
        dataStore.edit { it[Keys.CUSTOM_DOH_URL] = stored }
    }

    suspend fun setProxyConfig(type: String, host: String, port: Int) {
        val cleanHost = host.trim()
        val storedHost = if (cleanHost.isBlank()) "" else EncryptedPreferenceCodec.encryptForStorage(appContext, cleanHost)
        dataStore.edit {
            it[Keys.PROXY_TYPE] = type.trim().lowercase()
            it[Keys.PROXY_HOST] = storedHost
            it[Keys.PROXY_PORT] = port.coerceIn(0, 65535)
        }
    }

    suspend fun setSponsorBlockEnabledCategories(categories: Set<String>) {
        dataStore.edit { it[Keys.SPONSOR_BLOCK_ENABLED_CATEGORIES] = categories }
    }

    suspend fun addSponsorBlockTimeSavedMs(deltaMs: Long) {
        if (deltaMs <= 0L) return
        dataStore.edit { prefs ->
            val current = (prefs[Keys.SPONSOR_BLOCK_TIME_SAVED_MS] ?: 0L).coerceAtLeast(0L)
            prefs[Keys.SPONSOR_BLOCK_TIME_SAVED_MS] = current + deltaMs
        }
    }

    suspend fun resetSponsorBlockTimeSaved() {
        dataStore.edit { it[Keys.SPONSOR_BLOCK_TIME_SAVED_MS] = 0L }
    }

    suspend fun setPeqEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.PEQ_ENABLED] = enabled }
    }

    suspend fun setPeqProfileJson(json: String) {
        dataStore.edit { it[Keys.PEQ_PROFILE_JSON] = json }
    }

    suspend fun setChannelSwap(enabled: Boolean) {
        dataStore.edit { it[Keys.CHANNEL_SWAP] = enabled }
    }

    suspend fun setPhaseInvert(enabled: Boolean) {
        dataStore.edit { it[Keys.PHASE_INVERT] = enabled }
    }

    suspend fun setVinylVarispeedLock(enabled: Boolean) {
        dataStore.edit { it[Keys.VINYL_VARISPEED_LOCK] = enabled }
    }

    suspend fun setNightCompressorEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.NIGHT_COMPRESSOR_ENABLED] = enabled }
    }

    suspend fun setNightCompressorStrength(strength: Float) {
        dataStore.edit { it[Keys.NIGHT_COMPRESSOR_STRENGTH] = strength.coerceIn(0f, 1f) }
    }

    suspend fun setTubeWarmthAmount(amount: Float) {
        dataStore.edit { it[Keys.TUBE_WARMTH_AMOUNT] = amount.coerceIn(0f, 1f) }
    }

    suspend fun setSubBassHarmonicsAmount(amount: Float) {
        dataStore.edit { it[Keys.SUB_BASS_HARMONICS_AMOUNT] = amount.coerceIn(0f, 1f) }
    }

    suspend fun setCrossfadeDurationSec(sec: Int) {
        dataStore.edit { it[Keys.CROSSFADE_DURATION_SEC] = sec.coerceIn(0, 12) }
    }

    suspend fun setCrossfadeCurve(curveId: String) {
        dataStore.edit { it[Keys.CROSSFADE_CURVE] = com.lastwave.app.playback.CrossfadeCurve.fromId(curveId).id }
    }

    suspend fun setKeepAlbumTracksGapless(enabled: Boolean) {
        dataStore.edit { it[Keys.KEEP_ALBUM_TRACKS_GAPLESS] = enabled }
    }

    suspend fun setMicroFadeMs(ms: Int) {
        val safe = if (ms in setOf(0, 80, 200, 400)) ms else 80
        dataStore.edit { it[Keys.MICRO_FADE_MS] = safe }
    }

    suspend fun saveTrackTrimRange(trackKey: String, range: com.lastwave.app.data.audio.TrackTrimRange) {
        dataStore.edit { prefs ->
            val current = com.lastwave.app.data.audio.TrackTrimStore.decodeTrimMap(prefs[Keys.TRACK_TRIM_MAP_JSON])
            val updated = com.lastwave.app.data.audio.TrackTrimStore.putWithLruCap(current, trackKey, range)
            prefs[Keys.TRACK_TRIM_MAP_JSON] = com.lastwave.app.data.audio.TrackTrimStore.encodeTrimMap(updated)
        }
    }

    suspend fun setMediaButtonDoubleTapAction(actionId: String) {
        dataStore.edit { it[Keys.MEDIA_BUTTON_DOUBLE_TAP] = com.lastwave.app.playback.MediaButtonAction.fromId(actionId).id }
    }

    suspend fun setMediaButtonTripleTapAction(actionId: String) {
        dataStore.edit { it[Keys.MEDIA_BUTTON_TRIPLE_TAP] = com.lastwave.app.playback.MediaButtonAction.fromId(actionId).id }
    }

    suspend fun setTrackBookmarksJson(json: String) {
        dataStore.edit { it[Keys.TRACK_BOOKMARKS_JSON] = json }
    }

    suspend fun setAutoQueueInfiniteRadio(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_QUEUE_INFINITE_RADIO] = enabled }
    }

    suspend fun setRadioDiscoveryBias(biasId: String) {
        dataStore.edit { it[Keys.RADIO_DISCOVERY_BIAS] = com.lastwave.app.playback.RadioDiscoveryBias.fromId(biasId).id }
    }

    suspend fun setShowDualLanguageLyrics(enabled: Boolean) {
        dataStore.edit { it[Keys.SHOW_DUAL_LANGUAGE_LYRICS] = enabled }
    }

    suspend fun setMaxConcurrentDownloads(count: Int) {
        dataStore.edit { it[Keys.MAX_CONCURRENT_DOWNLOADS] = count.coerceIn(1, 4) }
    }

    suspend fun setWifiOnlyDownloads(enabled: Boolean) {
        dataStore.edit { it[Keys.WIFI_ONLY_DOWNLOADS] = enabled }
    }

    suspend fun setPauseDownloadsLowBattery(enabled: Boolean) {
        dataStore.edit { it[Keys.PAUSE_DOWNLOADS_LOW_BATTERY] = enabled }
    }

    suspend fun setAutoStashLikedBops(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_STASH_LIKED_BOPS] = enabled }
    }

    suspend fun setAutoStashPinnedCrates(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_STASH_PINNED_CRATES] = enabled }
    }

    suspend fun setWifiStreamQualityTier(tier: String) {
        dataStore.edit { it[Keys.WIFI_STREAM_QUALITY_TIER] = tier.ifBlank { "LOSSLESS_MAX" } }
    }

    suspend fun setCellularStreamQualityTier(tier: String) {
        dataStore.edit { it[Keys.CELLULAR_STREAM_QUALITY_TIER] = tier.ifBlank { "OPUS_128K" } }
    }

    suspend fun setSovereignOfflineMode(enabled: Boolean) {
        com.lastwave.app.network.SovereignOfflineSwitch.setOfflineLocked(enabled)
        dataStore.edit { it[Keys.SOVEREIGN_OFFLINE_MODE] = enabled }
    }

    suspend fun setSelectedFontFamily(id: String) {
        dataStore.edit { it[Keys.SELECTED_FONT_FAMILY] = com.lastwave.app.ui.theme.AppFontFamily.fromId(id).id }
    }

    suspend fun setAutoBackupPassphrase(passphrase: String) {
        val clean = passphrase.trim()
        val enc = if (clean.isBlank()) "" else EncryptedPreferenceCodec.encryptForStorage(appContext, clean)
        dataStore.edit { it[Keys.AUTO_BACKUP_PASSPHRASE_ENC] = enc }
    }

    private companion object {
        val LOSSLESS_QUALITIES = setOf(-1, 5, 6, 7, 27)
        val DOWNLOAD_QUALITIES = setOf(-1, 5, 6, 7, 27)
    }
}
