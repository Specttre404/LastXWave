package com.lastwave.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.lifecycleScope

import androidx.compose.foundation.layout.fillMaxSize
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lastwave.app.util.AppLocaleManager
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import com.lastwave.app.data.repository.LastFmAuthCallbackCoordinator
import com.lastwave.app.ui.navigation.LastWaveNavHost
import com.lastwave.app.ui.navigation.Screen
import com.lastwave.app.ui.player.PlayerHost
import com.lastwave.app.ui.theme.LastWaveTheme
import com.lastwave.app.ui.theme.SymbioteThemeTransition
import com.lastwave.app.ui.theme.ThemeViewModel
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

// Last.fm redirects its Custom Tab to this Activity after approval.
@AndroidEntryPoint
class MainActivity : androidx.fragment.app.FragmentActivity() {

    @Inject
    lateinit var lastFmAuthCallback: LastFmAuthCallbackCoordinator

    @Inject
    lateinit var linkPlaybackResolver: dagger.Lazy<com.lastwave.app.playback.LinkPlaybackResolver>

    @Inject
    lateinit var appRouteNavigator: dagger.Lazy<com.lastwave.app.ui.navigation.AppRouteNavigator>

    @Inject
    lateinit var settingsPreferences: com.lastwave.app.data.local.SettingsPreferences

    @Inject
    lateinit var appLocaleManager: AppLocaleManager

    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
    private val displayOpticsState = kotlinx.coroutines.flow.MutableStateFlow(com.lastwave.app.ui.theme.DisplayOpticsState())
    private var currentPitchBlackMonochrome: Boolean = false
    private var displayListener: android.hardware.display.DisplayManager.DisplayListener? = null

    override fun attachBaseContext(newBase: Context) {
        // FragmentActivity gets no AppCompat locale backport, so pin the
        // selected locale here on every creation (all API levels).
        super.attachBaseContext(AppLocaleManager.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Must be called before super.onCreate() and before setContent().
        val splashScreen = runCatching { installSplashScreen() }
            .onFailure { android.util.Log.e(STARTUP_TAG, "Splash compatibility layer unavailable", it) }
            .getOrNull()
        super.onCreate(savedInstanceState)
        displayOpticsState.value = com.lastwave.app.ui.theme.DisplayCapabilities.configureUltraDisplay(this)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                if (resources.configuration.isScreenHdr) {
                    window.colorMode = android.content.pm.ActivityInfo.COLOR_MODE_HDR
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                        window.desiredHdrHeadroom = 1.45f
                    }
                } else if (resources.configuration.isScreenWideColorGamut) {
                    window.colorMode = android.content.pm.ActivityInfo.COLOR_MODE_WIDE_COLOR_GAMUT
                }
            } else if (resources.configuration.isScreenWideColorGamut) {
                window.colorMode = android.content.pm.ActivityInfo.COLOR_MODE_WIDE_COLOR_GAMUT
            }
        }

        val displayManager = getSystemService(Context.DISPLAY_SERVICE) as? android.hardware.display.DisplayManager
        displayListener = object : android.hardware.display.DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) {}
            override fun onDisplayRemoved(displayId: Int) {}
            override fun onDisplayChanged(displayId: Int) {
                displayOpticsState.value = com.lastwave.app.ui.theme.DisplayCapabilities.configureUltraDisplay(
                    this@MainActivity,
                    pitchBlackMonochrome = currentPitchBlackMonochrome,
                )
            }
        }
        displayManager?.registerDisplayListener(displayListener, null)
        if (intent?.getBooleanExtra("EXTRA_LAUNCH_RECOGNITION", false) == true) {
            com.lastwave.app.util.QuickLaunchTriggers.launchRecognition.value = true
        }
        lifecycleScope.launch {
            runCatching {
                settingsPreferences.settings
                    .map { it.forcePortraitOrientation }
                    .distinctUntilChanged()
                    .collect { forcePortrait ->
                        requestedOrientation = if (forcePortrait) {
                            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                        } else {
                            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                        }
                    }
            }
        }
        lifecycleScope.launch {
            runCatching {
                settingsPreferences.settings
                    .map { it.screenPrivacyLock }
                    .distinctUntilChanged()
                    .collect { lockEnabled ->
                        if (lockEnabled) {
                            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
                        } else {
                            window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
                        }
                    }
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Adopt choices made via system Settings -> App languages so the
            // in-app picker shows the truth. The framework recreates us itself.
            lifecycleScope.launch {
                runCatching { appLocaleManager.syncFromSystemIfNeeded() }
            }
        } else {
            // No framework per-app locales here: recreate once per language
            // change so attachBaseContext re-wraps with the new locale.
            // drop(1) skips the initial emission — recreation never loops.
            lifecycleScope.launch {
                runCatching {
                    settingsPreferences.settings
                        .map { it.appLanguageTag }
                        .distinctUntilChanged()
                        .drop(1)
                        .collect { recreate() }
                }
            }
        }
        runCatching { lastFmAuthCallback.capture(intent) }
            .onFailure { android.util.Log.e(STARTUP_TAG, "Auth callback ignored during startup", it) }
        handlePlaybackIntent(intent)
        handleNavigationIntent(intent)
        splashScreen?.setOnExitAnimationListener { splashScreenViewProvider ->
            val splashView = splashScreenViewProvider.view
            val scaleX = android.animation.ObjectAnimator.ofFloat(splashView, android.view.View.SCALE_X, 1.0f, 1.12f)
            val scaleY = android.animation.ObjectAnimator.ofFloat(splashView, android.view.View.SCALE_Y, 1.0f, 1.12f)
            val alpha = android.animation.ObjectAnimator.ofFloat(splashView, android.view.View.ALPHA, 1.0f, 0.0f)
            android.animation.AnimatorSet().apply {
                interpolator = android.view.animation.DecelerateInterpolator()
                duration = 280L
                playTogether(scaleX, scaleY, alpha)
                addListener(object : android.animation.AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: android.animation.Animator) {
                        splashScreenViewProvider.remove()
                    }
                })
                start()
            }
        }
        runCatching {
            androidx.core.view.WindowCompat.enableEdgeToEdge(window)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            runCatching { notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }
                .onFailure { android.util.Log.w(STARTUP_TAG, "Notification permission request skipped", it) }
        }

        setContent {
            val themeViewModel: ThemeViewModel = hiltViewModel()
            val themeState by themeViewModel.uiState.collectAsStateWithLifecycle()
            val displayOptics by displayOpticsState.collectAsStateWithLifecycle()

            androidx.compose.runtime.LaunchedEffect(Unit) {
                runCatching {
                    settingsPreferences.settings
                        .map { it.pitchBlackMonochrome }
                        .distinctUntilChanged()
                        .collect { pitchBlack ->
                            currentPitchBlackMonochrome = pitchBlack
                            displayOpticsState.value = com.lastwave.app.ui.theme.DisplayCapabilities.configureUltraDisplay(
                                this@MainActivity,
                                pitchBlackMonochrome = pitchBlack,
                            )
                        }
                }
            }

            val systemInDark = androidx.compose.foundation.isSystemInDarkTheme()
            val isDarkTheme = when (themeState.themeMode) {
                com.lastwave.app.data.local.ThemeMode.SYSTEM -> systemInDark
                com.lastwave.app.data.local.ThemeMode.DARK -> true
                com.lastwave.app.data.local.ThemeMode.LIGHT -> false
            }
            androidx.compose.runtime.SideEffect {
                androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !isDarkTheme
                    isAppearanceLightNavigationBars = !isDarkTheme
                }
            }

            androidx.compose.runtime.CompositionLocalProvider(
                com.lastwave.app.ui.theme.LocalDisplayOptics provides displayOptics,
            ) {
                SymbioteThemeTransition(isDark = isDarkTheme) {
                    LastWaveTheme(themeState = themeState) {
                        val backStack = androidx.navigation3.runtime.rememberNavBackStack(Screen.Splash)
                        val hasBottomNavigation = backStack.lastOrNull() == Screen.MainShell

                        androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.fillMaxSize()) {
                            PlayerHost(hasBottomNavigation = hasBottomNavigation) {
                                LastWaveNavHost(backStack = backStack)
                            }
                            com.lastwave.app.ui.common.LaunchBrandAnimationOverlay()
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        displayOpticsState.value = com.lastwave.app.ui.theme.DisplayCapabilities.configureUltraDisplay(this, currentPitchBlackMonochrome)
        runCatching {
            val hasAccess = androidx.core.app.NotificationManagerCompat
                .getEnabledListenerPackages(this)
                .contains(packageName)
            if (hasAccess) {
                android.service.notification.NotificationListenerService.requestRebind(
                    android.content.ComponentName(this, com.lastwave.app.service.MediaScrobbleListenerService::class.java),
                )
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        displayListener?.let {
            (getSystemService(Context.DISPLAY_SERVICE) as? android.hardware.display.DisplayManager)?.unregisterDisplayListener(it)
        }
    }



    private fun handlePlaybackIntent(intent: Intent?) {
        if (intent?.action == android.provider.MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH) {
            val playbackIntent = Intent(this, com.lastwave.app.playback.MusicPlaybackService::class.java)
                .setAction(intent.action)
            intent.extras?.let { playbackIntent.putExtras(it) }
            androidx.core.content.ContextCompat.startForegroundService(this, playbackIntent)
            return
        }
        val uri = intent?.data
        val host = uri?.host.orEmpty().lowercase()
        val isSupportedMusicLink = intent?.action == Intent.ACTION_VIEW &&
            (uri?.scheme == "http" || uri?.scheme == "https") &&
            (host == "youtube.com" || host == "www.youtube.com" ||
                host == "m.youtube.com" || host == "music.youtube.com" || host == "youtu.be" ||
                host == "open.spotify.com" || host == "spotify.link")
        val hasPlaybackTarget = isSupportedMusicLink || intent?.action == Intent.ACTION_SEND
        if (hasPlaybackTarget) {
            runCatching { linkPlaybackResolver.get().handleIntent(intent) }
        }
    }

    private fun handleNavigationIntent(intent: Intent?) {
        if (intent == null) return
        val isDownloadsTarget = intent.action == com.lastwave.app.data.download.TrackDownloadManager.ACTION_VIEW_DOWNLOADS ||
            intent.getStringExtra(com.lastwave.app.data.download.TrackDownloadManager.EXTRA_NAVIGATE_TO) == Screen.Downloads.route
        if (isDownloadsTarget) {
            runCatching { appRouteNavigator.get().navigateTo(Screen.Downloads.route) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra("EXTRA_LAUNCH_RECOGNITION", false)) {
            com.lastwave.app.util.QuickLaunchTriggers.launchRecognition.value = true
        }
        runCatching { lastFmAuthCallback.capture(intent) }
        handlePlaybackIntent(intent)
        handleNavigationIntent(intent)
    }

    private companion object {
        const val STARTUP_TAG = "LastWaveStartup"
    }
}
