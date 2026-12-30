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
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.lifecycleScope

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.unit.dp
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
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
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

    @Inject
    lateinit var nativeAudioEngine: dagger.Lazy<com.lastwave.app.playback.NativeAudioEngine>

    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
    private val displayOpticsState = kotlinx.coroutines.flow.MutableStateFlow(com.lastwave.app.ui.theme.DisplayOpticsState())
    private var currentPitchBlackMonochrome: Boolean = false
    private var displayListener: android.hardware.display.DisplayManager.DisplayListener? = null
    private val vaultResumeTick = kotlinx.coroutines.flow.MutableStateFlow(0L)

    private var dacVolumeToast: android.widget.Toast? = null

    override fun attachBaseContext(newBase: Context) {
        // FragmentActivity gets no AppCompat locale backport, so pin the
        // selected locale here on every creation (all API levels).
        super.attachBaseContext(AppLocaleManager.wrap(newBase))
    }

    @OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        val _ = runCatching {
            val flagsClass = Class.forName("androidx.compose.ui.ComposeUiFlags")
            val field = flagsClass.getField("isAdaptiveRefreshRateEnabled")
            field.setBoolean(null, false)
        }
        var isFirstFrameComposed by androidx.compose.runtime.mutableStateOf(false)
        val splashScreen = runCatching { installSplashScreen() }
            .onFailure { android.util.Log.e(STARTUP_TAG, "Splash compatibility layer unavailable", it) }
            .getOrNull()
        splashScreen?.setKeepOnScreenCondition { !isFirstFrameComposed }
        splashScreen?.setOnExitAnimationListener { it.remove() }
        lifecycleScope.launch {
            kotlinx.coroutines.delay(2000L)
            isFirstFrameComposed = true
        }
        super.onCreate(savedInstanceState)
        displayOpticsState.value = com.lastwave.app.ui.theme.DisplayCapabilities.configureUltraDisplay(this)
        val _ = runCatching {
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
            val _ = runCatching {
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
        // FLAG_SECURE is enforced dynamically inside setContent from screenPrivacyLock,
        // flagSecureAlwaysOn, incognitoGhostMode, and appLocked state.
        lifecycleScope.launch {
            val _ = runCatching {
                settingsPreferences.settings
                    .map { it.isBitPerfectEnabled }
                    .distinctUntilChanged()
                    .collect { bitPerfect ->
                        com.lastwave.app.playback.UsbDacVolumeController.isBitPerfectUsbActive = bitPerfect
                        if (bitPerfect) {
                            com.lastwave.app.playback.UsbDacVolumeController.onDacGainChanged = { dacGainDb ->
                                val _ = runCatching {
                                    val linearGain = Math.pow(10.0, dacGainDb / 20.0).toFloat().coerceIn(0.004f, 1.0f)
                                    nativeAudioEngine.get().setOutputVolume(linearGain)
                                }
                                runOnUiThread {
                                    com.lastwave.app.ui.common.ExpressiveHaptics.tick(window.decorView)
                                    dacVolumeToast?.cancel()
                                    dacVolumeToast = android.widget.Toast.makeText(
                                        this@MainActivity,
                                        com.lastwave.app.playback.UsbDacVolumeController.formatGainReadout(dacGainDb),
                                        android.widget.Toast.LENGTH_SHORT,
                                    ).also { it.show() }
                                }
                            }
                        } else {
                            com.lastwave.app.playback.UsbDacVolumeController.onDacGainChanged = null
                        }
                    }
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            lifecycleScope.launch {
                val _ = runCatching { appLocaleManager.syncFromSystemIfNeeded() }
            }
        } else {
            lifecycleScope.launch {
                val _ = runCatching {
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
        handleShortcutAction(intent)
        handlePlaybackIntent(intent)
        handleNavigationIntent(intent)
        com.lastwave.app.debug.PressKitSeedBridge.onLaunchIntent(this, intent)
        val _ = runCatching {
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
            var prismReflectionsEnabled by remember { androidx.compose.runtime.mutableStateOf(true) }
            var touchCausticRipplesEnabled by remember { androidx.compose.runtime.mutableStateOf(true) }
            var prismBokehDensity by remember { androidx.compose.runtime.mutableFloatStateOf(0.75f) }
            var vaultLockAppEnabled by remember { androidx.compose.runtime.mutableStateOf(false) }
            var screenPrivacyLock by remember { androidx.compose.runtime.mutableStateOf(false) }
            var flagSecureAlwaysOn by remember { androidx.compose.runtime.mutableStateOf(false) }
            var incognitoGhostMode by remember { androidx.compose.runtime.mutableStateOf(false) }
            var vaultErrorMsg by remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
            val unlockedScopes by com.lastwave.app.security.VaultBiometricLock.unlockedScopes.collectAsStateWithLifecycle()
            val resumeTick by vaultResumeTick.collectAsStateWithLifecycle()

            androidx.compose.runtime.LaunchedEffect(Unit) {
                val _ = runCatching {
                    settingsPreferences.settings
                        .collect { misc ->
                            prismReflectionsEnabled = misc.prismReflectionsEnabled
                            touchCausticRipplesEnabled = misc.touchCausticRipplesEnabled
                            prismBokehDensity = misc.prismBokehDensity
                            vaultLockAppEnabled = misc.vaultLockAppEnabled
                            screenPrivacyLock = misc.screenPrivacyLock
                            flagSecureAlwaysOn = misc.flagSecureAlwaysOn
                            incognitoGhostMode = misc.isIncognitoMode
                            if (currentPitchBlackMonochrome != misc.pitchBlackMonochrome) {
                                currentPitchBlackMonochrome = misc.pitchBlackMonochrome
                                displayOpticsState.value = com.lastwave.app.ui.theme.DisplayCapabilities.configureUltraDisplay(
                                    this@MainActivity,
                                    pitchBlackMonochrome = misc.pitchBlackMonochrome,
                                )
                            }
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
                isFirstFrameComposed = true
                val _ = runCatching {
                    androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = !isDarkTheme
                        isAppearanceLightNavigationBars = !isDarkTheme
                    }
                }
            }

            val symbioteController = androidx.compose.runtime.remember { com.lastwave.app.ui.theme.SymbioteToggleController() }
            val prismTouchController = androidx.compose.runtime.remember { com.lastwave.app.ui.theme.fusion.PrismTouchController() }
            val rootView = androidx.compose.ui.platform.LocalView.current
            val backdropFreezeState = remember { com.lastwave.app.ui.theme.fusion.BackdropFreezeState() }
            val freezeConnection = com.lastwave.app.ui.theme.fusion.rememberBackdropScrollFreezeConnection(backdropFreezeState)
            var miniPlayerHiddenByScroll by remember { androidx.compose.runtime.mutableStateOf(false) }
            val hideMiniOnScrollEnabled = themeState.hideMiniPlayerOnScrollDown
            val miniHideScrollConnection = remember(hideMiniOnScrollEnabled) {
                object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
                    override fun onPreScroll(
                        available: androidx.compose.ui.geometry.Offset,
                        source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
                    ): androidx.compose.ui.geometry.Offset {
                        if (hideMiniOnScrollEnabled && source == androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput) {
                            if (available.y < -12f) miniPlayerHiddenByScroll = true
                            else if (available.y > 10f) miniPlayerHiddenByScroll = false
                        } else if (!hideMiniOnScrollEnabled && miniPlayerHiddenByScroll) {
                            miniPlayerHiddenByScroll = false
                        }
                        return androidx.compose.ui.geometry.Offset.Zero
                    }
                }
            }
            androidx.compose.runtime.CompositionLocalProvider(
                com.lastwave.app.ui.theme.LocalDisplayOptics provides displayOptics,
                com.lastwave.app.ui.theme.fusion.LocalPrismReflectionsEnabled provides prismReflectionsEnabled,
                com.lastwave.app.ui.theme.fusion.LocalTouchCausticRipplesEnabled provides touchCausticRipplesEnabled,
                com.lastwave.app.ui.theme.fusion.LocalPrismBokehDensity provides prismBokehDensity,
                com.lastwave.app.ui.theme.fusion.LocalSymbioteSpeedStyle provides themeState.symbioteSpeedStyle,
                com.lastwave.app.ui.theme.LocalSymbioteToggleController provides symbioteController,
                com.lastwave.app.ui.theme.fusion.LocalPrismTouchController provides prismTouchController,
                com.lastwave.app.ui.theme.fusion.LocalLiquidGlassBackdrop provides null,
                com.lastwave.app.ui.theme.fusion.LocalBackdropFreezeState provides backdropFreezeState,
                com.lastwave.app.ui.theme.fusion.LocalBackdropFrozen provides backdropFreezeState.isFrozen,
            ) {
                SymbioteThemeTransition(isDark = isDarkTheme) {
                    LastWaveTheme(themeState = themeState) {
                        val backStack = androidx.navigation3.runtime.rememberNavBackStack(Screen.Splash)
                        val hasBottomNavigation = backStack.lastOrNull() == Screen.MainShell
                        val isReducedMotion = com.lastwave.app.ui.theme.LocalReducedMotion.current

                        val reveal = remember { androidx.compose.animation.core.Animatable(0f) }
                        androidx.compose.runtime.LaunchedEffect(Unit) {
                            reveal.animateTo(1f, animationSpec = androidx.compose.animation.core.tween(260, easing = androidx.compose.animation.core.FastOutSlowInEasing))
                        }
                        val revealVal = reveal.value
                        val ripplesActive = touchCausticRipplesEnabled &&
                            !isReducedMotion &&
                            !currentPitchBlackMonochrome &&
                            themeState.glassPerformanceMode != com.lastwave.app.ui.theme.fusion.GlassPerformanceMode.BATTERY_SAVER
                        androidx.compose.foundation.layout.Box(
                            modifier = androidx.compose.ui.Modifier
                                .fillMaxSize()
                                .pointerInput(prismTouchController, rootView, ripplesActive, backdropFreezeState) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            if (!ripplesActive || backdropFreezeState.isFrozen) continue
                                            val change = event.changes.firstOrNull() ?: continue
                                            val nowNanos = System.nanoTime()
                                            if (change.pressed && !change.previousPressed) {
                                                prismTouchController.recordTouch(
                                                    x = change.position.x,
                                                    y = change.position.y,
                                                    nowNanos = nowNanos,
                                                    intensity = 1.0f,
                                                    isDrag = false,
                                                )
                                                if (prismTouchController.shouldFireHaptic(nowNanos / 1_000_000L)) {
                                                    com.lastwave.app.ui.common.ExpressiveHaptics.prismPulse(rootView)
                                                }
                                            } else if (change.pressed && change.position != change.previousPosition) {
                                                prismTouchController.recordTouch(
                                                    x = change.position.x,
                                                    y = change.position.y,
                                                    nowNanos = nowNanos,
                                                    intensity = 0.50f,
                                                    isDrag = true,
                                                )
                                            }
                                        }
                                    }
                                }
                                .nestedScroll(freezeConnection)
                                .nestedScroll(miniHideScrollConnection)
                                .graphicsLayer {
                                    scaleX = 1.03f - 0.03f * revealVal
                                    scaleY = 1.03f - 0.03f * revealVal
                                    alpha = revealVal
                                },
                        ) {
                            PlayerHost(
                                hasBottomNavigation = hasBottomNavigation,
                                hideMiniPlayerByScroll = miniPlayerHiddenByScroll && hideMiniOnScrollEnabled,
                                onResetMiniPlayerScrollHide = { miniPlayerHiddenByScroll = false },
                            ) {
                                LastWaveNavHost(backStack = backStack)
                            }
                            com.lastwave.app.ui.common.LaunchBrandAnimationOverlay()
                            com.lastwave.app.debug.PressKitSeedBridge.OverlayHost(
                                isDarkTheme = isDarkTheme,
                                symbioteController = symbioteController,
                                settingsPreferences = settingsPreferences,
                                onSetThemeMode = { themeViewModel.setThemeMode(it) },
                            )

                            val canUseLock = remember(resumeTick) {
                                runCatching {
                                    com.lastwave.app.security.VaultBiometricLock.canUseDeviceLock(this@MainActivity)
                                }.getOrDefault(false)
                            }
                            val appLocked = remember(vaultLockAppEnabled, unlockedScopes, resumeTick, canUseLock) {
                                if (!vaultLockAppEnabled || !canUseLock) {
                                    false
                                } else {
                                    !com.lastwave.app.security.VaultBiometricLock.isScopeUnlocked(
                                        scope = com.lastwave.app.security.VaultLockScope.APP_LAUNCH,
                                        enabledScopes = setOf(com.lastwave.app.security.VaultLockScope.APP_LAUNCH),
                                    )
                                }
                            }
                            androidx.compose.runtime.LaunchedEffect(screenPrivacyLock, flagSecureAlwaysOn, appLocked, incognitoGhostMode) {
                                val enforceSecure = screenPrivacyLock || flagSecureAlwaysOn || appLocked || incognitoGhostMode
                                val _ = runCatching {
                                    if (enforceSecure) {
                                        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
                                    } else {
                                        window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
                                    }
                                }
                            }
                            androidx.compose.runtime.LaunchedEffect(appLocked, resumeTick) {
                                if (appLocked && canUseLock) {
                                    com.lastwave.app.security.VaultBiometricLock.authenticate(
                                        activity = this@MainActivity,
                                        scope = com.lastwave.app.security.VaultLockScope.APP_LAUNCH,
                                        title = "Unlock LastXWave Vault",
                                        subtitle = "Drop your print, face, or PIN to spin",
                                        onSuccess = { vaultErrorMsg = null },
                                        onError = { err -> vaultErrorMsg = err },
                                    )
                                }
                            }
                            if (appLocked) {
                                androidx.compose.foundation.layout.Box(
                                    modifier = androidx.compose.ui.Modifier
                                        .fillMaxSize()
                                        .background(androidx.compose.material3.MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
                                        .pointerInput(Unit) {
                                            awaitPointerEventScope {
                                                while (true) {
                                                    val ev = awaitPointerEvent()
                                                    ev.changes.forEach { it.consume() }
                                                }
                                            }
                                        },
                                    contentAlignment = androidx.compose.ui.Alignment.Center,
                                ) {
                                    androidx.compose.foundation.layout.Column(
                                        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
                                    ) {
                                        androidx.compose.material3.Text(
                                            text = "Vault Sealed",
                                            style = androidx.compose.material3.MaterialTheme.typography.headlineMedium,
                                            fontWeight = androidx.compose.ui.text.font.FontWeight.Black,
                                            color = androidx.compose.material3.MaterialTheme.colorScheme.onBackground,
                                        )
                                        androidx.compose.material3.Text(
                                            text = vaultErrorMsg ?: "Biometric or screen lock keeps this rig private.",
                                            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                                            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        androidx.compose.material3.Button(
                                            onClick = {
                                                com.lastwave.app.security.VaultBiometricLock.authenticate(
                                                    activity = this@MainActivity,
                                                    scope = com.lastwave.app.security.VaultLockScope.APP_LAUNCH,
                                                    title = "Unlock LastXWave Vault",
                                                    subtitle = "Verify to enter your library",
                                                    onSuccess = { vaultErrorMsg = null },
                                                    onError = { err -> vaultErrorMsg = err },
                                                )
                                            },
                                        ) {
                                            androidx.compose.material3.Text("Unlock Vault")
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

    override fun onKeyDown(keyCode: Int, event: android.view.KeyEvent): Boolean {
        if (com.lastwave.app.playback.UsbDacVolumeController.handleDacVolumeKey(this, keyCode, event)) {
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: android.view.KeyEvent): Boolean {
        if (com.lastwave.app.playback.UsbDacVolumeController.handleDacVolumeKey(this, keyCode, event)) {
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    override fun onResume() {
        super.onResume()
        vaultResumeTick.value = System.currentTimeMillis()
        displayOpticsState.value = com.lastwave.app.ui.theme.DisplayCapabilities.configureUltraDisplay(this, currentPitchBlackMonochrome)
        val _ = runCatching {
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
        com.lastwave.app.playback.UsbDacVolumeController.onDacGainChanged = null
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
        val parsedTarget = runCatching {
            com.lastwave.app.navigation.DeepLinkRouter.parseIncomingUri(uri?.toString())
        }.getOrNull()
        if (parsedTarget != null) {
            when (parsedTarget) {
                is com.lastwave.app.navigation.DeepLinkTarget.PlayVideo,
                is com.lastwave.app.navigation.DeepLinkTarget.OpenPlaylist,
                is com.lastwave.app.navigation.DeepLinkTarget.ImportExternalUrl,
                -> {
                    val _ = runCatching { linkPlaybackResolver.get().handleIntent(intent) }
                }
                is com.lastwave.app.navigation.DeepLinkTarget.OpenLocalAudio -> {
                    val label = uri?.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.')?.ifBlank { "Local Bop" } ?: "Local Bop"
                    val _ = runCatching {
                        val playIntent = Intent(this, com.lastwave.app.playback.MusicPlaybackService::class.java)
                        androidx.core.content.ContextCompat.startForegroundService(this, playIntent)
                        appRouteNavigator.get().navigateTo(Screen.Downloads.route)
                    }
                    android.widget.Toast.makeText(this, "Opened local audio: $label", android.widget.Toast.LENGTH_SHORT).show()
                }
                is com.lastwave.app.navigation.DeepLinkTarget.ImportPlaylistFile -> {
                    val _ = runCatching { appRouteNavigator.get().navigateTo(Screen.Downloads.route) }
                    android.widget.Toast.makeText(this, "Playlist file ready in Downloads", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
            return
        }
        if (intent?.action == Intent.ACTION_SEND) {
            val _ = runCatching { linkPlaybackResolver.get().handleIntent(intent) }
        }
    }

    private fun handleShortcutAction(intent: Intent?) {
        when (intent?.action) {
            com.lastwave.app.util.AppShortcutRoute.DEVICE_VAULT.action -> {
                val _ = runCatching { appRouteNavigator.get().navigateTo(Screen.Downloads.route) }
            }
            com.lastwave.app.util.AppShortcutRoute.HUNT_BOPS.action -> {
                val _ = runCatching { appRouteNavigator.get().navigateTo(Screen.Search.route) }
            }
            com.lastwave.app.util.AppShortcutRoute.GHOST_MODE.action -> {
                val next = !com.lastwave.app.security.GhostSessionPolicy.isGhostModeActive.value
                com.lastwave.app.security.GhostSessionPolicy.setActive(next)
                lifecycleScope.launch { settingsPreferences.setIncognitoMode(next) }
                android.widget.Toast.makeText(
                    this,
                    if (next) "Ghost Mode Locked — Zero Logs" else "Ghost Mode Off — Logging Resumed",
                    android.widget.Toast.LENGTH_SHORT,
                ).show()
            }
            com.lastwave.app.util.AppShortcutRoute.SPIN_LAST_BOP.action,
            "com.lastwave.app.ACTION_QUICK_SPIN",
            -> {
                val _ = runCatching {
                    val playIntent = Intent(this, com.lastwave.app.playback.MusicPlaybackService::class.java)
                    androidx.core.content.ContextCompat.startForegroundService(this, playIntent)
                }
            }
        }
    }

    private fun handleNavigationIntent(intent: Intent?) {
        if (intent == null) return
        val isDownloadsTarget = intent.action == com.lastwave.app.data.download.TrackDownloadManager.ACTION_VIEW_DOWNLOADS ||
            intent.getStringExtra(com.lastwave.app.data.download.TrackDownloadManager.EXTRA_NAVIGATE_TO) == Screen.Downloads.route
        if (isDownloadsTarget) {
            val _ = runCatching { appRouteNavigator.get().navigateTo(Screen.Downloads.route) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra("EXTRA_LAUNCH_RECOGNITION", false)) {
            com.lastwave.app.util.QuickLaunchTriggers.launchRecognition.value = true
        }
        val _ = runCatching { lastFmAuthCallback.capture(intent) }
        handleShortcutAction(intent)
        handlePlaybackIntent(intent)
        handleNavigationIntent(intent)
        com.lastwave.app.debug.PressKitSeedBridge.onLaunchIntent(this, intent)
    }

    private companion object {
        const val STARTUP_TAG = "LastWaveStartup"
    }
}
