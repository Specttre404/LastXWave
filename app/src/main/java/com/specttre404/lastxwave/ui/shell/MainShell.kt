package com.specttre404.lastxwave.ui.shell

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import com.specttre404.lastxwave.ui.theme.fusion.LiquidGlassEngine.liquidGlassSurface
import com.specttre404.lastxwave.ui.theme.fusion.expressiveSpringBounce
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import com.specttre404.lastxwave.ui.theme.fusion.ExpressiveMotion
import com.specttre404.lastxwave.ui.common.PredictiveBackScreen
import com.specttre404.lastxwave.ui.discover.DiscoverScreen
import com.specttre404.lastxwave.ui.feed.FeedScreen
import com.specttre404.lastxwave.ui.player.LocalMiniPlayerScrollClearance
import com.specttre404.lastxwave.ui.player.LocalMusicPlayer
import com.specttre404.lastxwave.ui.playlist.PlaylistScreen
import com.specttre404.lastxwave.ui.theme.fusion.LiquidGlassPreset
import com.specttre404.lastxwave.ui.theme.fusion.LocalLiquidGlass
import com.specttre404.lastxwave.ui.theme.fusion.liquidGlassChrome
import com.specttre404.lastxwave.ui.theme.fusion.liquidGlassSource
import com.specttre404.lastxwave.ui.theme.fusion.prismCornerShape
import com.specttre404.lastxwave.ui.theme.fusion.prismGlassContainer
import com.specttre404.lastxwave.ui.theme.fusion.LocalPrismCornerScale
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Thin bridge exposing AppUpdateManager's live update state to MainShell */
@HiltViewModel
class MainShellViewModel @Inject constructor(
    val appUpdateManager: com.specttre404.lastxwave.data.update.AppUpdateManager,
    private val settingsPreferences: com.specttre404.lastxwave.data.local.SettingsPreferences,
) : ViewModel() {
    val updateInfo = appUpdateManager.updateInfo
    val loadedMisc: StateFlow<com.specttre404.lastxwave.data.local.MiscSettings?> = settingsPreferences.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val misc: StateFlow<com.specttre404.lastxwave.data.local.MiscSettings> = settingsPreferences.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), com.specttre404.lastxwave.data.local.MiscSettings())

    fun dismissUpdate(version: String) {
        appUpdateManager.dismissUpdate(version)
    }

    fun openUpdate(context: android.content.Context) {
        appUpdateManager.openUpdate(context)
    }
}

private enum class MainTab(val labelRes: Int) {
    FEED(com.specttre404.lastxwave.R.string.nav_feed),
    DISCOVER(com.specttre404.lastxwave.R.string.nav_discover),
    PLAYLISTS(com.specttre404.lastxwave.R.string.nav_playlists),
    DOWNLOADS(com.specttre404.lastxwave.R.string.nav_downloads),
}

/** Shared with any screen hosted inside [MainShell] so their scrolling
 *  lists know how much bottom content padding to reserve. */
object FloatingNavDefaults {
    val ContentBottomPadding = 128.dp

    @Composable
    fun contentBottomPadding(): Dp =
        ContentBottomPadding +
            LocalMiniPlayerScrollClearance.current +
            WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding()
}

private val DockShape: Shape = RoundedCornerShape(32.dp)
private val PillShape: Shape = CircleShape

private fun <T> navSpring() = ExpressiveMotion.spatialSpring<T>()

@Composable
fun MainShell(
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenDiscover: () -> Unit,
    onOpenFriends: () -> Unit,
    onOpenFriendProfile: (username: String, displayName: String?, avatarUrl: String?) -> Unit = { _, _, _ -> },
    onOpenFeedPlaylist: (String) -> Unit,
    onOpenPlaylist: (Long) -> Unit = {},
    onOpenGenerator: () -> Unit = {},
    onOpenNewReleases: () -> Unit = {},
    onOpenFullPlayer: () -> Unit = com.specttre404.lastxwave.ui.player.LocalExpandPlayer.current,
    mainShellViewModel: MainShellViewModel = hiltViewModel(),
) {
    val loadedMisc by mainShellViewModel.loadedMisc.collectAsStateWithLifecycle()
    val misc = loadedMisc ?: com.specttre404.lastxwave.data.local.MiscSettings()
    val tabs = remember(misc.showDownloadsNavTab) {
        if (misc.showDownloadsNavTab) MainTab.entries
        else listOf(MainTab.FEED, MainTab.DISCOVER, MainTab.PLAYLISTS)
    }
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val scope = rememberCoroutineScope()

    LaunchedEffect(tabs.size) {
        if (pagerState.currentPage >= tabs.size) {
            pagerState.scrollToPage(0)
        }
    }

    var appliedStartPage by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(loadedMisc, tabs.size) {
        val persisted = loadedMisc ?: return@LaunchedEffect
        if (!appliedStartPage) {
            val targetIndex = persisted.startPage.tabIndex.coerceIn(0, tabs.lastIndex)
            pagerState.scrollToPage(targetIndex)
            appliedStartPage = true
        }
    }

    val context = LocalContext.current
    var showChangelogSheet by remember { mutableStateOf(false) }
    var changelogCheckedThisSession by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val activeVersionName = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "1.8.0"
    }
    val cleanVersion = remember(activeVersionName) {
        com.specttre404.lastxwave.ui.common.ChangelogRegistry.cleanDisplayVersion(activeVersionName)
    }

    LaunchedEffect(Unit) {
        if (!changelogCheckedThisSession && com.specttre404.lastxwave.ui.common.ChangelogRegistry.shouldShowChangelogPopup(context, cleanVersion)) {
            changelogCheckedThisSession = true
            com.specttre404.lastxwave.ui.common.ChangelogRegistry.markChangelogSeen(context, cleanVersion)
            showChangelogSheet = true
        }
        val _ = runCatching {
            com.specttre404.lastxwave.data.update.AppUpdateChecker.checkForUpdate(com.specttre404.lastxwave.data.update.AppUpdateChecker.sharedHttpClient, cleanVersion)
        }
    }

    if (showChangelogSheet) {
        com.specttre404.lastxwave.ui.common.ChangelogSheet(
            versionName = cleanVersion,
            onDismiss = { showChangelogSheet = false },
        )
    }

    val musicPlayer = LocalMusicPlayer.current
    val chromeState by musicPlayer.chromeState.collectAsStateWithLifecycle()
    val currentTrack = chromeState.current

    val updateStatus by com.specttre404.lastxwave.data.update.AppUpdateChecker.updateStatus.collectAsStateWithLifecycle()
    var updateBannerDismissed by remember { mutableStateOf(false) }
    val view = LocalView.current
    val isDarkShell = com.specttre404.lastxwave.ui.theme.LocalIsDarkTheme.current
    val isPitchBlackShell = misc.pitchBlackMonochrome && isDarkShell
    // Dedicated sibling HazeState: attached ONLY to the tab content Box, NEVER to FloatingNavBar.
    val mainTabHazeState = remember { dev.chrisbanes.haze.HazeState() }

    Box(
        Modifier
            .fillMaxSize()
            .background(if (isPitchBlackShell) Color.Black else MaterialTheme.colorScheme.background),
    ) {
        val feedIndex = tabs.indexOf(MainTab.FEED)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .liquidGlassSource(mainTabHazeState),
        ) {
            // App-wide Harmonious Prism ambient bokeh & touch caustics behind tabs and nav glass
            com.specttre404.lastxwave.ui.theme.fusion.HarmoniousPrismAppAmbientLayer(
                modifier = Modifier.fillMaxSize(),
            )
            androidx.compose.runtime.CompositionLocalProvider(
                com.specttre404.lastxwave.ui.theme.fusion.LocalLiquidGlassBackdrop provides null,
            ) {
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 0,
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    val isCurrent = page == pagerState.currentPage
                    PredictiveBackScreen(
                        enabled = isCurrent && tabs[page] != MainTab.FEED,
                        onBack = { scope.launch { pagerState.animateScrollToPage(feedIndex) } },
                    ) {
                        when (tabs[page]) {
                            MainTab.FEED -> FeedScreen(
                                onOpenSettings = onOpenSettings,
                                onOpenSearch = onOpenSearch,
                                onOpenDiscover = onOpenDiscover,
                                onOpenPlaylist = onOpenPlaylist,
                                onOpenFeedPlaylist = onOpenFeedPlaylist,
                                onOpenGenerator = onOpenGenerator,
                                onOpenFriends = onOpenFriends,
                                onOpenFriendProfile = onOpenFriendProfile,
                                onOpenNewReleases = onOpenNewReleases,
                            )
                            MainTab.DISCOVER -> DiscoverScreen(
                                onBack = null,
                            )
                            MainTab.PLAYLISTS -> PlaylistScreen(
                                onOpenPlaylist = onOpenPlaylist,
                            )
                            MainTab.DOWNLOADS -> com.specttre404.lastxwave.ui.settings.DownloadsScreen(
                                onBack = null,
                            )
                        }
                    }
                }
            }
        }

        if (updateStatus is com.specttre404.lastxwave.data.update.UpdateStatus.Available && !updateBannerDismissed) {
            val status = updateStatus as com.specttre404.lastxwave.data.update.UpdateStatus.Available
            val isPitchBlack = misc.pitchBlackMonochrome && com.specttre404.lastxwave.ui.theme.LocalIsDarkTheme.current
            Surface(
                onClick = {
                    com.specttre404.lastxwave.ui.common.ExpressiveHaptics.confirm(view)
                    val _ = runCatching {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Specttre404/LastXWave/releases/latest")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                    }
                },
                shape = RoundedCornerShape(20.dp),
                color = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.primaryContainer,
                contentColor = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                border = BorderStroke(1.dp, if (isPitchBlack) Color.White.copy(alpha = 0.35f) else Color.Transparent),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .fillMaxWidth(0.95f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(20.dp))
                        Text(
                            "Update ${status.tag} Available · Open on GitHub",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = { updateBannerDismissed = true },
                        modifier = Modifier.size(24.dp),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Dismiss", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        val screenWidthDp = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
        val useRail = com.specttre404.lastxwave.ui.common.AdaptiveLayoutSpec.shouldUseNavigationRail(screenWidthDp)
        if (useRail) {
            androidx.compose.material3.NavigationRail(
                containerColor = if (isPitchBlackShell) Color.Black else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start)),
            ) {
                androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                tabs.forEachIndexed { index, tab ->
                    androidx.compose.material3.NavigationRailItem(
                        selected = pagerState.currentPage == index,
                        onClick = {
                            com.specttre404.lastxwave.ui.common.ExpressiveHaptics.tick(view)
                            scope.launch { pagerState.animateScrollToPage(index) }
                        },
                        icon = { Icon(if (pagerState.currentPage == index && chromeState.isPlaying) Icons.Rounded.GraphicEq else tab.icon(), contentDescription = androidx.compose.ui.res.stringResource(tab.labelRes)) },
                        label = if (!misc.hideNavLabels) ({ Text(androidx.compose.ui.res.stringResource(tab.labelRes), maxLines = 1) }) else null,
                    )
                }
                androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            }
        } else {
            FloatingNavBar(
                tabs = tabs,
                selectedIndex = pagerState.currentPage,
                isPlaying = chromeState.isPlaying,
                hideLabels = misc.hideNavLabels,
                pitchBlackMonochrome = misc.pitchBlackMonochrome,
                navBackdrop = mainTabHazeState,
                onSelect = { index ->
                    com.specttre404.lastxwave.ui.common.ExpressiveHaptics.tick(view)
                    scope.launch { pagerState.animateScrollToPage(index) }
                },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Composable
private fun FloatingNavBar(
    tabs: List<MainTab>,
    selectedIndex: Int,
    isPlaying: Boolean,
    hideLabels: Boolean = false,
    pitchBlackMonochrome: Boolean = false,
    navBackdrop: dev.chrisbanes.haze.HazeState? = null,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dockShape = prismCornerShape(32.dp, LocalPrismCornerScale.current)
    val dockHeight = if (hideLabels) 52.dp else 60.dp
    val isDark = com.specttre404.lastxwave.ui.theme.LocalIsDarkTheme.current
    val liquidGlass = LocalLiquidGlass.current
    val effectivePitchBlack = pitchBlackMonochrome && isDark

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
            )
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .then(
                if (effectivePitchBlack) {
                    Modifier
                        .clip(dockShape)
                        .background(Color.Black)
                        .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)), dockShape)
                } else if (liquidGlass && navBackdrop != null) {
                    Modifier
                        .liquidGlassChrome(
                            shape = dockShape,
                            enabled = true,
                            preset = LiquidGlassPreset.BottomNavigation,
                            backdrop = navBackdrop,
                        )
                } else {
                    Modifier.liquidGlassSurface(shape = dockShape)
                }
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(dockHeight)
                .prismGlassContainer(mergeDistance = 20.dp)
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, tab ->
                val onClick = remember(index) { { onSelect(index) } }
                FloatingNavItem(
                    label = androidx.compose.ui.res.stringResource(tab.labelRes),
                    icon = tab.icon(),
                    selected = selectedIndex == index,
                    isPlaying = selectedIndex == index && isPlaying,
                    hideLabels = hideLabels,
                    pitchBlackMonochrome = effectivePitchBlack,
                    onClick = onClick,
                )
            }
        }
    }
}

@Composable
private fun FloatingNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    isPlaying: Boolean,
    hideLabels: Boolean = false,
    pitchBlackMonochrome: Boolean = false,
    onClick: () -> Unit,
) {
    val liquidGlass = LocalLiquidGlass.current
    val isDark = com.specttre404.lastxwave.ui.theme.LocalIsDarkTheme.current
    val itemShape = com.specttre404.lastxwave.ui.theme.fusion.rememberExpressiveMorphShape(selected)
    val backgroundColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(
            alpha = if (isDark) 0.90f else 0.95f,
        ) else Color.Transparent,
        animationSpec = navSpring(),
        label = "navItemBackground",
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            selected -> MaterialTheme.colorScheme.onPrimaryContainer
            pitchBlackMonochrome -> Color.White.copy(alpha = 0.76f)
            else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.76f)
        },
        animationSpec = navSpring(),
        label = "navItemContent",
    )

    val isReducedMotion = com.specttre404.lastxwave.ui.theme.LocalReducedMotion.current
    val pillPadding by animateDpAsState(
        targetValue = if (selected && !hideLabels) 18.dp else 12.dp,
        animationSpec = if (isReducedMotion) snap() else com.specttre404.lastxwave.ui.theme.fusion.ExpressiveGlassMotion.PillGlideSpring,
        label = "pillGlide",
    )
    val activeIcon = if (isPlaying) Icons.Rounded.GraphicEq else icon

    if (!liquidGlass) {
        Surface(
            onClick = onClick,
            shape = PillShape,
            color = backgroundColor,
            modifier = Modifier
                .width(76.dp)
                .height(48.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize(),
            ) {
                Icon(
                    imageVector = activeIcon,
                    contentDescription = label,
                    tint = contentColor,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = contentColor,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    } else {
        Surface(
            onClick = onClick,
            shape = itemShape,
            color = backgroundColor,
            modifier = Modifier
                .height(48.dp)
                .animateContentSize(animationSpec = navSpring()),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .padding(horizontal = pillPadding)
                    .height(48.dp),
            ) {
                Icon(
                    imageVector = activeIcon,
                    contentDescription = label,
                    tint = contentColor,
                    modifier = Modifier
                        .size(22.dp)
                        .expressiveSpringBounce(selected),
                )
                AnimatedVisibility(
                    visible = selected && !hideLabels,
                    enter = fadeIn(animationSpec = navSpring()) + expandHorizontally(
                        animationSpec = navSpring(),
                        expandFrom = Alignment.Start,
                    ),
                    exit = fadeOut(animationSpec = tween(90)) + shrinkHorizontally(
                        animationSpec = navSpring(),
                        shrinkTowards = Alignment.Start,
                    ),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 6.dp),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = contentColor,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

private fun MainTab.icon(): ImageVector = when (this) {
    MainTab.FEED -> Icons.Rounded.Home
    MainTab.DISCOVER -> Icons.Rounded.Explore
    MainTab.PLAYLISTS -> Icons.AutoMirrored.Rounded.QueueMusic
    MainTab.DOWNLOADS -> Icons.Rounded.FileDownload
}
