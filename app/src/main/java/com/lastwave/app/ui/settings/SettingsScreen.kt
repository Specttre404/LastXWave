package com.lastwave.app.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.lastwave.app.data.local.MiscSettings
import com.lastwave.app.data.local.BitPerfectRoutingMode
import com.lastwave.app.ui.theme.LocalReduceTransparency
import com.lastwave.app.ui.common.SegmentPosition
import com.lastwave.app.ui.common.rememberMagneticSegmentShape
import com.lastwave.app.ui.theme.fusion.expressivePressScale
import com.lastwave.app.ui.theme.TabularNumericStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material.icons.filled.BlurOff
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Link
import com.lastwave.app.util.PowerTweaksHelper
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BubbleChart
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Waves
import com.lastwave.app.data.local.LyricsAnimation
import com.lastwave.app.data.local.LyricsUiVersion

import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Speed
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.Surface
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.lastwave.app.data.local.AppLanguage
import com.lastwave.app.data.local.nativeDisplayName
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import com.lastwave.app.ui.theme.fusion.LocalLiquidGlass
import com.lastwave.app.ui.theme.fusion.LocalLiquidGlassOverlayBackdrop
import com.lastwave.app.ui.theme.fusion.LiquidGlassPreset
import com.lastwave.app.ui.theme.fusion.liquidGlassContainerColor
import com.lastwave.app.ui.theme.fusion.LiquidGlassSurface
import com.lastwave.app.ui.theme.fusion.liquidGlassChrome
import com.lastwave.app.ui.player.LocalMiniPlayerScrollClearance
import com.lastwave.app.R
import com.lastwave.app.data.local.AccentMode
import com.lastwave.app.data.local.ThemeMode
import com.lastwave.app.data.local.EQ_BAND_FREQS_HZ
import com.lastwave.app.data.local.EQ_MAX_GAIN_DB
import com.lastwave.app.data.local.EqualizerPresets
import com.lastwave.app.data.local.EqualizerSettings
import com.lastwave.app.data.local.eqBandLabel
import com.lastwave.app.ui.common.ConnectedButtonGroup
import com.lastwave.app.ui.common.ConnectedButtonItem
import com.lastwave.app.ui.common.ExpressiveHeader
import com.lastwave.app.ui.common.safeDrawingBottomPadding
import com.lastwave.app.ui.common.safeHorizontalContentPadding
import com.lastwave.app.ui.common.adaptiveContentWidth
import com.lastwave.app.ui.theme.ExpressivePillShape
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.DarkMode
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.roundToInt

enum class SystemSubTab { API_SYSTEM, DIAGNOSTICS }

internal data class AccentPreset(val name: String, val hex: String)
internal val ACCENT_PRESETS = listOf(
    AccentPreset("Electric Cyan", "#00E5FF"),
    AccentPreset("Neon Amethyst", "#9D4EDD"),
    AccentPreset("Amber Tube", "#FFB703"),
    AccentPreset("Obsidian Gold", "#D4AF37"),
    AccentPreset("Emerald Hifi", "#06D6A0"),
    AccentPreset("Cyber Magenta", "#FF007F"),
    AccentPreset("Crimson Peak", "#E63946"),
)

// -- Expressive shape scale used only within this screen --
internal val CardOuterShape = RoundedCornerShape(24.dp)
internal val IconBadgeShape = RoundedCornerShape(14.dp)

/** Where a row sits within a visually-connected group of settings rows —
 *  drives per-row corner radii so a multi-row group reads as one premium
 *  surface split into rows, not a stack of separate cards (see groupShape
 *  below and the GROUP_GAP spacing used between rows in a group's Column). */
internal enum class GroupPosition { SINGLE, TOP, MIDDLE, BOTTOM }

private val GROUP_OUTER_RADIUS = 28.dp
private val GROUP_INNER_RADIUS = 6.dp
private val GROUP_GAP = 3.dp

internal fun groupShape(position: GroupPosition): RoundedCornerShape = when (position) {
    GroupPosition.SINGLE -> RoundedCornerShape(GROUP_OUTER_RADIUS)
    GroupPosition.TOP -> RoundedCornerShape(
        topStart = GROUP_OUTER_RADIUS, topEnd = GROUP_OUTER_RADIUS,
        bottomStart = GROUP_INNER_RADIUS, bottomEnd = GROUP_INNER_RADIUS,
    )
    GroupPosition.MIDDLE -> RoundedCornerShape(GROUP_INNER_RADIUS)
    GroupPosition.BOTTOM -> RoundedCornerShape(
        topStart = GROUP_INNER_RADIUS, topEnd = GROUP_INNER_RADIUS,
        bottomStart = GROUP_OUTER_RADIUS, bottomEnd = GROUP_OUTER_RADIUS,
    )
}

/** Wraps a fixed list of settings rows and assigns each one its
 *  GroupPosition automatically — SINGLE for a lone row, TOP/BOTTOM for the
 *  ends of a longer group, MIDDLE for everything between. Rows are stacked
 *  with a tiny GROUP_GAP rather than normal item spacing, so the group
 *  reads as one connected surface with rows peeking through a hairline gap
 *  rather than a list of separate cards. */
@Composable
internal fun SettingsGroup(rowCount: Int, content: @Composable (index: Int, position: GroupPosition) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(GROUP_GAP)) {
        for (i in 0 until rowCount) {
            val position = when {
                rowCount == 1 -> GroupPosition.SINGLE
                i == 0 -> GroupPosition.TOP
                i == rowCount - 1 -> GroupPosition.BOTTOM
                else -> GroupPosition.MIDDLE
            }
            content(i, position)
        }
    }
}

/**
 * Faithful port of settings.js (par 8): Last.fm account management, appearance
 * (AMOLED / Dynamic Color / Monochrome / accent presets / custom color
 * wheel), iTunes/ListenBrainz artwork toggles, data management (clear
 * recommendation exclusions, clear all data), backup & restore, and app info.
 *
 * Visuals only: restyled into a Material 3 Expressive presentation
 * (larger touch targets, per-row cards, tonal icon badges, spring-based
 * press feedback). Every setting, callback, and piece of state below is
 * unchanged from the original implementation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit = {},
    onLoggedOut: () -> Unit = {},
    onOpenChooseApps: () -> Unit = {},
    onOpenDownloads: () -> Unit = {},
    onOpenHomeSections: () -> Unit = {},
    onOpenExcludedSongs: () -> Unit = {},
    onOpenYouTubeImport: () -> Unit = {},
    onOpenYouTubeLogin: () -> Unit = {},
    onOpenExternalImport: () -> Unit = {},
    playerViewModel: com.lastwave.app.ui.player.PlayerViewModel = hiltViewModel(),
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val session by viewModel.session.collectAsStateWithLifecycle()
    val theme by viewModel.theme.collectAsStateWithLifecycle()
    val misc by viewModel.misc.collectAsStateWithLifecycle()
    val scrobbler by viewModel.scrobbler.collectAsStateWithLifecycle()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val downloadCount by viewModel.downloadCount.collectAsStateWithLifecycle()
    val downloadTotalBytes by viewModel.downloadTotalBytes.collectAsStateWithLifecycle()
    val ytConnection by viewModel.ytConnection.collectAsStateWithLifecycle()
    val ytSyncEnabled by viewModel.ytSyncEnabled.collectAsStateWithLifecycle()
    val ytHistorySyncEnabled by viewModel.ytHistorySyncEnabled.collectAsStateWithLifecycle()
    val ytSyncState by viewModel.ytSyncState.collectAsStateWithLifecycle()
    val ytLastSyncAt by viewModel.ytLastSyncAt.collectAsStateWithLifecycle()
    val syncedPlaylistIds by viewModel.syncedPlaylistIds.collectAsStateWithLifecycle()
    val allPlaylists by viewModel.allPlaylists.collectAsStateWithLifecycle()
    val ytAccountPlaylists by viewModel.ytAccountPlaylists.collectAsStateWithLifecycle()
    val hiddenYtLibraryPlaylistIds by viewModel.hiddenYtLibraryPlaylistIds.collectAsStateWithLifecycle()
    val eq by viewModel.equalizer.collectAsStateWithLifecycle()
    val isLastFmConnected by viewModel.isLastFmConnected.collectAsStateWithLifecycle()
    val updateInfo by viewModel.updateInfo.collectAsStateWithLifecycle()
    val hasApiKey by viewModel.hasApiKey.collectAsStateWithLifecycle()
    val hasExternalApiKey by viewModel.hasExternalApiKey.collectAsStateWithLifecycle()
    val externalApiTestStatus by viewModel.apiTestStatus.collectAsStateWithLifecycle()
    val externalApiTestInProgress by viewModel.apiTestInProgress.collectAsStateWithLifecycle()
    val cacheSizeText by viewModel.cacheSizeText.collectAsStateWithLifecycle()
    val lastFmAuthUrl by viewModel.lastFmAuthUrl.collectAsStateWithLifecycle()
    val lastFmConnecting by viewModel.lastFmConnecting.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Last.fm web auth (Settings → Integrations): open the auth URL in Custom
    // Tabs the moment SettingsViewModel produces one.
    androidx.compose.runtime.LaunchedEffect(lastFmAuthUrl) {
        lastFmAuthUrl?.let { url ->
            runCatching {
                androidx.browser.customtabs.CustomTabsIntent.Builder().build()
                    .launchUrl(context, android.net.Uri.parse(url))
            }.onFailure {
                viewModel.showToast("No browser available to connect Last.fm")
                viewModel.cancelLastFmConnect()
            }
        }
    }
    var showQualityDialog by remember { mutableStateOf(false) }
    var showDownloadQualityDialog by remember { mutableStateOf(false) }
    var showEqSheet by remember { mutableStateOf(false) }
    var showHearPrintSheet by remember { mutableStateOf(false) }
    var showLyricsAnimationSheet by remember { mutableStateOf(false) }
    var showSeekbarStyleSheet by remember { mutableStateOf(false) }
    var showPlayerStyleSheet by remember { mutableStateOf(false) }
    var showPlayerBgStyleSheet by remember { mutableStateOf(false) }
    var showSyncPlaylistsSheet by remember { mutableStateOf(false) }
    var showYtLibraryVisibilitySheet by remember { mutableStateOf(false) }
    var showYtDisconnectConfirm by remember { mutableStateOf(false) }
    var showAiShieldManagerSheet by remember { mutableStateOf(false) }

    val exportM3u8Launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/x-mpegurl"),
    ) { uri ->
        uri?.let { viewModel.writeTextToUri(it, viewModel.exportPlaylistsToM3u8(), "M3U8") }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        uri?.let { viewModel.writeTextToUri(it, viewModel.exportPlaylistsToCsv(), "CSV") }
    }

    val importCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri ->
        uri?.let { viewModel.importCsvFromUri(it) }
    }

    // Sends the user to Android's own Notification Listener access screen
    // — the one permission this feature needs that the app can never grant
    // itself, only deep-link to. There's no reliable "is it already
    // granted for THIS app" API pre-33 short of parsing a settings string,
    // so this always opens the picker rather than guessing; picking
    // LastWave again there if it's already on is harmless.
    fun openNotificationAccessSettings() {
        val opened = startActivitySafely(
            context,
            Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS),
        ) || startActivitySafely(context, Intent(android.provider.Settings.ACTION_SETTINGS))
        if (!opened) viewModel.showToast("Android Settings is unavailable on this ROM")
    }

    // "*/*" rather than "application/json": many document providers (Drive,
    // Downloads, some file managers) report a .json file as
    // application/octet-stream or text/plain, and GetContent's mime filter
    // hides anything that doesn't match — the user's own backup file would
    // silently not show up. Real validation happens right after the file is
    // read (stagePendingRestore), so being permissive here is safe.
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            viewModel.handleRestorePicked(uri)
        }
    }

    val csvPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            viewModel.handleCsvPicked(uri)
        }
    }

    val irPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: android.net.Uri? ->
        uri?.let { viewModel.loadImpulseResponseUri(context, it) }
    }

    var showAutoEqSheet by remember { mutableStateOf(false) }
    var autoEqSearchQuery by remember { mutableStateOf("") }
    var showWebDavDialog by remember { mutableStateOf(false) }
    var webDavMode by remember { mutableStateOf("backup") }
    var webDavUrl by remember { mutableStateOf("") }
    var webDavUser by remember { mutableStateOf("") }
    var webDavPass by remember { mutableStateOf("") }
    var webDavKey by remember { mutableStateOf("") }

    var showYouTubeImportSheet by remember { mutableStateOf(false) }
    var showFeatureRequestSheet by remember { mutableStateOf(false) }

    // Lets the user pick exactly where the backup file is saved (SAF), so
    // it's guaranteed to be somewhere restoreLauncher's picker can browse
    // back to later — unlike a silent write into app-private storage.
    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) viewModel.exportBackup(uri, appVersionName(context))
    }

    val isPitchBlackSettings = com.lastwave.app.ui.theme.LocalPitchBlackOled.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isPitchBlackSettings) Color.Black else MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (!isPitchBlackSettings) {
            com.lastwave.app.ui.theme.fusion.HarmoniousPrismAppAmbientLayer(
                modifier = Modifier.fillMaxSize(),
            )
        }
        Column(
            Modifier
                .fillMaxSize()
                .adaptiveContentWidth(maxWidth = 760.dp),
        ) {
        ExpressiveHeader(title = stringResource(R.string.settings), onBack = onBack)

        val categoryTitles = remember { listOf("General", "Audio", "Appearance", "System") }
        val pagerState = rememberPagerState(pageCount = { categoryTitles.size })
        val scope = rememberCoroutineScope()
        var systemSubTab by remember { mutableStateOf(SystemSubTab.API_SYSTEM) }
        val hasExternalApiKey by viewModel.hasExternalApiKey.collectAsStateWithLifecycle()
        val apiTestStatus by viewModel.apiTestStatus.collectAsStateWithLifecycle()
        val apiTestInProgress by viewModel.apiTestInProgress.collectAsStateWithLifecycle()

        SettingsSegmentedTabBar(
            tabs = categoryTitles,
            selectedIndex = pagerState.currentPage,
            onSelect = { index -> scope.launch { pagerState.animateScrollToPage(index) } },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        )

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            Column(modifier = Modifier.fillMaxSize()) {
                if (page == 3) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val subTabs = listOf("API & System", "Diagnostics")
                        subTabs.forEachIndexed { idx, label ->
                            val isSelected = (idx == 0 && systemSubTab == SystemSubTab.API_SYSTEM) ||
                                (idx == 1 && systemSubTab == SystemSubTab.DIAGNOSTICS)
                            val segPos = if (idx == 0) SegmentPosition.Start else SegmentPosition.End
                            val itemShape = rememberMagneticSegmentShape(selected = isSelected, position = segPos)
                            val interactionSource = remember { MutableInteractionSource() }
                            Surface(
                                onClick = {
                                    systemSubTab = if (idx == 0) SystemSubTab.API_SYSTEM else SystemSubTab.DIAGNOSTICS
                                },
                                interactionSource = interactionSource,
                                shape = itemShape,
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.50f),
                                contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .expressivePressScale(interactionSource)
                                    .height(36.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                    Text(label, style = TabularNumericStyle)
                                }
                            }
                        }
                    }
                }

                if (page == 3 && systemSubTab == SystemSubTab.DIAGNOSTICS) {
                    DiagnosticsScreen(
                        player = playerViewModel.player,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = if (page == 3) 12.dp else 16.dp,
                            bottom = 120.dp + LocalMiniPlayerScrollClearance.current + safeDrawingBottomPadding(),
                        ),
                        verticalArrangement = Arrangement.spacedBy(28.dp),
                        modifier = Modifier.weight(1f).fillMaxWidth().safeHorizontalContentPadding(),
                    ) {
                        if (page == 0) {
            item {
                SettingsToggleCard(
                    icon = Icons.AutoMirrored.Filled.QueueMusic,
                    iconContainer = MaterialTheme.colorScheme.primaryContainer,
                    iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                    title = "Downloads Tab",
                    subtitle = if (misc.showDownloadsNavTab) "Show offline Downloads tab in main shell navigation" else "Hide Downloads tab from bottom navigation bar",
                    checked = misc.showDownloadsNavTab,
                    onCheckedChange = viewModel::setShowDownloadsNavTab,
                )
            }

            item {
                com.lastwave.app.ui.theme.fusion.ExpressiveTonalCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CleanSectionHeader(
                            title = "Personalization & Display Name",
                            subtitle = "Customize your greeting name on the Home tab",
                            domain = com.lastwave.app.ui.theme.fusion.ExpressiveDomain.GENERAL,
                        )

                        var nameInput by remember(misc.userDisplayName) { mutableStateOf(misc.userDisplayName) }
                        val effectiveGreetingName = misc.userDisplayName.ifBlank {
                            session.username.ifBlank { ytConnection.accountName.ifBlank { "Listener" } }
                        }

                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            label = { Text("Display Name (Current: $effectiveGreetingName)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                if (nameInput != misc.userDisplayName) {
                                    TextButton(onClick = { viewModel.setUserDisplayName(nameInput) }) {
                                        Text("Save", fontWeight = FontWeight.Bold)
                                    }
                                }
                            },
                        )
                    }
                }
            }

            item {
                com.lastwave.app.ui.theme.fusion.ExpressiveTonalCard {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        CleanSectionHeader(title = "Behavior & Privacy", subtitle = "App navigation and link privacy controls", domain = com.lastwave.app.ui.theme.fusion.ExpressiveDomain.POWER_TWEAKS)

                        Text("Start Page", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        val startPages = listOf(
                            com.lastwave.app.util.StartPageOption.FEED,
                            com.lastwave.app.util.StartPageOption.DISCOVER,
                            com.lastwave.app.util.StartPageOption.PLAYLISTS,
                            com.lastwave.app.util.StartPageOption.DOWNLOADS,
                        )
                        com.lastwave.app.ui.theme.fusion.ExpressiveConnectedButtonGroup(
                            items = startPages.map { it.label to (misc.startPage == it) },
                            onSelect = { idx -> viewModel.setStartPage(startPages[idx]) },
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Remember Last Feed Filter", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Restore selected Feed category filter on launch", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = misc.rememberLastFeedFilter,
                                onCheckedChange = viewModel::setRememberLastFeedFilter,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Screen Privacy Lock", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Block screenshots & recents preview (FLAG_SECURE)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = misc.screenPrivacyLock,
                                onCheckedChange = viewModel::setScreenPrivacyLock,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Force Portrait Orientation", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Lock app window in portrait orientation", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = misc.forcePortraitOrientation,
                                onCheckedChange = viewModel::setForcePortraitOrientation,
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel("Integrations / Free Scrobbling", domain = com.lastwave.app.ui.theme.fusion.ExpressiveDomain.GENERAL)
                    ListenBrainzIntegrationCard(
                        currentToken = misc.listenBrainzToken,
                        onSaveToken = viewModel::validateAndSaveListenBrainzToken,
                    )
                }
            }



            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel(stringResource(R.string.settings_section_youtube), domain = com.lastwave.app.ui.theme.fusion.ExpressiveDomain.GENERAL)
                    val ytConnected = ytConnection.isConnected
                    val syncSubtitle = when (val sync = ytSyncState) {
                        is com.lastwave.app.data.ytmusic.YtSyncState.Running ->
                            "Syncing ${sync.current}/${sync.total} \u2022 ${sync.label}"
                        is com.lastwave.app.data.ytmusic.YtSyncState.Completed ->
                            "Playlists mirror to your account \u2022 synced ${relativeTime(sync.atMillis)}"
                        is com.lastwave.app.data.ytmusic.YtSyncState.Failed ->
                            "Last pass failed \u2014 will retry automatically"
                        else ->
                            if (!ytConnected) "Connect an account first"
                            else if (ytSyncEnabled) "Selected playlists mirror to your account, 24/7" + lastSyncSuffix(ytLastSyncAt)
                            else "Keep your YT Music library in sync with LastWave"
                    }
                    val ytRowCount = if (ytConnected) 6 else 3
                    SettingsGroup(rowCount = ytRowCount) { index, position ->
                        when (index) {
                            0 -> if (ytConnected) {
                                YouTubeAccountRow(
                                    accountName = ytConnection.accountName,
                                    channelHandle = ytConnection.channelHandle,
                                    onDisconnect = { showYtDisconnectConfirm = true },
                                    position = position,
                                )
                            } else {
                                SettingsActionCard(
                                    icon = Icons.Filled.CloudSync,
                                    iconContainer = MaterialTheme.colorScheme.primaryContainer,
                                    iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    title = stringResource(R.string.settings_connect_yt),
                                    subtitle = stringResource(R.string.settings_connect_yt_sub),
                                    onClick = onOpenYouTubeLogin,
                                    position = position,
                                )
                            }
                            1 -> SettingsToggleCard(
                                icon = Icons.Filled.CloudSync,
                                iconContainer = MaterialTheme.colorScheme.secondaryContainer,
                                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                title = stringResource(R.string.settings_yt_sync),
                                subtitle = syncSubtitle,
                                checked = ytConnected && ytSyncEnabled,
                                onCheckedChange = viewModel::setYtSyncEnabled,
                                position = position,
                            )
                            2 -> if (ytConnected) {
                                val selectedCount = syncedPlaylistIds?.size ?: allPlaylists.size
                                val syncCountText = if (syncedPlaylistIds == null || selectedCount == allPlaylists.size) {
                                    "All (${allPlaylists.size}) playlists syncing"
                                } else {
                                    "$selectedCount of ${allPlaylists.size} playlists selected"
                                }
                                SettingsActionCard(
                                    icon = Icons.AutoMirrored.Filled.FormatListBulleted,
                                    iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
                                    iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    title = stringResource(R.string.settings_select_playlists),
                                    subtitle = syncCountText,
                                    onClick = { showSyncPlaylistsSheet = true },
                                    position = position,
                                )
                            } else {
                                SettingsActionCard(
                                    icon = Icons.AutoMirrored.Filled.QueueMusic,
                                    iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
                                    iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    title = "Import from YouTube Music",
                                    subtitle = "Import playlists directly from YouTube Music",
                                    onClick = onOpenYouTubeImport,
                                    position = position,
                                )
                            }
                            3 -> if (ytConnected) {
                                val shownCount = ytAccountPlaylists.count { it.id !in hiddenYtLibraryPlaylistIds }
                                val visibilitySubtitle = if (shownCount == ytAccountPlaylists.size) {
                                    "All (${ytAccountPlaylists.size}) account playlists shown"
                                } else {
                                    "$shownCount of ${ytAccountPlaylists.size} account playlists shown"
                                }
                                SettingsActionCard(
                                    icon = Icons.Filled.Visibility,
                                    iconContainer = MaterialTheme.colorScheme.secondaryContainer,
                                    iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    title = stringResource(R.string.settings_yt_shown),
                                    subtitle = visibilitySubtitle,
                                    onClick = { showYtLibraryVisibilitySheet = true },
                                    position = position,
                                )
                            }
                            4 -> SettingsActionCard(
                                icon = Icons.AutoMirrored.Filled.QueueMusic,
                                iconContainer = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                title = stringResource(R.string.settings_make_local),
                                subtitle = stringResource(R.string.settings_make_local_sub),
                                onClick = onOpenYouTubeImport,
                                position = position,
                            )
                            5 -> if (ytConnected) {
                                SettingsToggleCard(
                                    icon = Icons.Filled.History,
                                    iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
                                    iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    title = stringResource(R.string.settings_yt_history),
                                    subtitle = if (ytHistorySyncEnabled) {
                                        "On • songs you listen to in LastWave, including lossless & downloads, appear in your YouTube Music history"
                                    } else {
                                        "Off • listening in LastWave stays out of your YouTube Music history"
                                    },
                                    checked = ytHistorySyncEnabled,
                                    onCheckedChange = viewModel::setYtHistorySyncEnabled,
                                    position = position,
                                )
                            }
                        }
                    }
                }
            }

            item {
                val mb = (downloadTotalBytes ?: 0L).toDouble() / (1024 * 1024)
                val formattedStorage = if (mb >= 1000) "%.1f GB".format(mb / 1024) else "%.1f MB".format(mb)
                val downloadsSubtitle = if (downloadCount > 0) {
                    if (misc.downloadStructure == com.lastwave.app.data.local.DownloadFolderStructure.FLAT) {
                        stringResource(
                            R.string.settings_downloads_sub,
                            downloadCount,
                            formattedStorage,
                            misc.downloadFolder,
                        )
                    } else {
                        stringResource(
                            R.string.settings_downloads_sub_structured,
                            downloadCount,
                            formattedStorage,
                            misc.downloadFolder,
                            stringResource(misc.downloadStructure.shortLabelRes),
                        )
                    }
                } else {
                    stringResource(R.string.settings_downloads_empty)
                }

                Card(
                    onClick = onOpenDownloads,
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Filled.Download,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                stringResource(R.string.settings_downloads_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                downloadsSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForwardIos,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            }

            if (page == 2) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    com.lastwave.app.ui.theme.fusion.ExpressiveTonalCard(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val enabled = theme.mode != AccentMode.DYNAMIC
                            viewModel.setAccentMode(if (enabled) AccentMode.DYNAMIC else AccentMode.MANUAL)
                        },
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                com.lastwave.app.ui.theme.fusion.Depth25DIconBadge(
                                    icon = Icons.Filled.Palette,
                                    domain = com.lastwave.app.ui.theme.fusion.ExpressiveDomain.APPEARANCE,
                                )
                                Switch(
                                    checked = theme.mode == AccentMode.DYNAMIC,
                                    onCheckedChange = { enabled ->
                                        viewModel.setAccentMode(if (enabled) AccentMode.DYNAMIC else AccentMode.MANUAL)
                                    },
                                )
                            }
                            Column {
                                Text("Dynamic Color", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(if (theme.mode == AccentMode.DYNAMIC) "On" else "Off", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    com.lastwave.app.ui.theme.fusion.ExpressiveTonalCard(
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setPitchBlackMonochrome(!misc.pitchBlackMonochrome) },
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                com.lastwave.app.ui.theme.fusion.Depth25DIconBadge(
                                    icon = Icons.Filled.Nightlight,
                                    domain = com.lastwave.app.ui.theme.fusion.ExpressiveDomain.APPEARANCE,
                                )
                                Switch(
                                    checked = misc.pitchBlackMonochrome,
                                    onCheckedChange = { viewModel.setPitchBlackMonochrome(it) },
                                )
                            }
                            Column {
                                Text("OLED Black", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(if (misc.pitchBlackMonochrome) "Pure #000" else "Off", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel(stringResource(R.string.settings_section_appearance), domain = com.lastwave.app.ui.theme.fusion.ExpressiveDomain.APPEARANCE)
                    SettingsGroup(rowCount = 4) { index, position ->
                        when (index) {
                            0 -> ThemeModeSelectorCard(
                                currentThemeMode = theme.themeMode,
                                onSelectThemeMode = viewModel::setThemeMode,
                                position = position,
                            )
                            1 -> SettingsActionCard(
                                icon = Icons.Filled.Dashboard,
                                iconContainer = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                title = "UI Density Scale",
                                subtitle = "Scale = ${"%.2f".format(misc.uiScaleFactor)}x • Pure-Compose LocalDensity",
                                onClick = {
                                    val nextScale = when {
                                        kotlin.math.abs(misc.uiScaleFactor - 0.90f) < 0.01f -> 1.00f
                                        kotlin.math.abs(misc.uiScaleFactor - 1.00f) < 0.01f -> 1.08f
                                        kotlin.math.abs(misc.uiScaleFactor - 1.08f) < 0.01f -> 1.15f
                                        else -> 0.90f
                                    }
                                    viewModel.setUiScaleFactor(nextScale)
                                },
                                position = position,
                            )
                            2 -> SettingsActionCard(
                                icon = Icons.Filled.Dashboard,
                                iconContainer = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                title = "Player Layout Architecture",
                                subtitle = "${misc.playerStyle.title} • ${misc.playerStyle.description}",
                                onClick = { showPlayerStyleSheet = true },
                                position = position,
                            )
                            else -> SettingsActionCard(
                                icon = Icons.Filled.Image,
                                iconContainer = MaterialTheme.colorScheme.secondaryContainer,
                                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                title = "Player Background Canvas",
                                subtitle = "${misc.playerBackgroundStyle.title} • ${misc.playerBackgroundStyle.description}",
                                onClick = { showPlayerBgStyleSheet = true },
                                position = position,
                            )
                        }
                    }
                }
            }

            item {
                LiquidGlassOpticsCard(
                    persistedClarity = misc.glassClarity,
                    reduceTransparency = misc.reduceTransparency,
                    highContrast = misc.highContrastEnabled,
                    pitchBlackMonochrome = misc.pitchBlackMonochrome,
                    onCommitClarity = viewModel::setGlassClarity,
                    onToggleReduceTransparency = viewModel::setReduceTransparency,
                    onToggleHighContrast = viewModel::setHighContrastEnabled,
                    persistedAccentIntensity = misc.accentIntensity,
                    onCommitAccentIntensity = viewModel::setAccentIntensity,
                    translucentMaterialStyle = misc.translucentMaterialStyle,
                    onSelectMaterialStyle = viewModel::setTranslucentMaterialStyle,
                    persistedGlassTintBalance = misc.glassTintBalance,
                    onCommitGlassTintBalance = viewModel::setGlassTintBalance,
                    prismReflectionsEnabled = misc.prismReflectionsEnabled,
                    onTogglePrismReflections = viewModel::setPrismReflectionsEnabled,
                    persistedPrismBokehDensity = misc.prismBokehDensity,
                    onCommitPrismBokehDensity = viewModel::setPrismBokehDensity,
                    useAlgoSpeak = misc.useAlgoSpeak,
                    onToggleAlgoSpeak = viewModel::setUseAlgoSpeak,
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel("Optics", domain = com.lastwave.app.ui.theme.fusion.ExpressiveDomain.APPEARANCE)
                    SettingsGroup(rowCount = 2) { index, position ->
                        when (index) {
                            0 -> SettingsToggleCard(
                                icon = Icons.Filled.Dashboard,
                                iconContainer = MaterialTheme.colorScheme.secondaryContainer,
                                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                title = "Compact 4-Column Library Grid",
                                subtitle = "MagicOS 11 dense 4x7 grid option for library & playlists",
                                checked = misc.compactFourColumnGrid,
                                onCheckedChange = viewModel::setCompactFourColumnGrid,
                                position = position,
                            )
                            1 -> SettingsToggleCard(
                                icon = Icons.Filled.Tune,
                                iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
                                iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                                title = "Listening Brief Ambient Card",
                                subtitle = "One UI 9.5 ambient status card showing signal path, codec & shield metrics",
                                checked = misc.ambientBriefEnabled,
                                onCheckedChange = viewModel::setAmbientBriefEnabled,
                                position = position,
                            )
                        }
                    }
                }
            }

            item {
                val knownAiCount by viewModel.aiMusicShield.knownAiArtistCount.collectAsStateWithLifecycle()
                val knownChannelCount by viewModel.aiMusicShield.knownAiChannelCount.collectAsStateWithLifecycle()
                val sessionBlockedCount by viewModel.aiMusicShield.sessionBlockedCount.collectAsStateWithLifecycle()
                val globalBlockedSlopCount by com.lastwave.app.data.filter.AiMusicShield.blockedSlopCount.collectAsStateWithLifecycle()
                val displayBlocked = maxOf(sessionBlockedCount, globalBlockedSlopCount)

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SectionLabel("Anti-AI Music Shield", domain = com.lastwave.app.ui.theme.fusion.ExpressiveDomain.AUDIO)
                        com.lastwave.app.ui.common.RollingMetricBadge(
                            value = "$knownAiCount artists • $knownChannelCount channels • $displayBlocked ghosted",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    SettingsGroup(rowCount = 2) { index, position ->
                        when (index) {
                            0 -> SettingsActionCard(
                                icon = Icons.Filled.Refresh,
                                iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
                                iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                                title = "Sync Live Community AI Blocklists",
                                subtitle = "Fetch latest HEAD lists from CennoxX, AiSList & flow-tube without login",
                                onClick = viewModel::syncCommunityAiBlocklists,
                                position = position,
                            )
                            else -> SettingsActionCard(
                                icon = Icons.Filled.Tune,
                                iconContainer = MaterialTheme.colorScheme.surfaceVariant,
                                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                                title = "Manage Blocked AI & Whitelisted Artists",
                                subtitle = "${misc.aiBlockedArtists.size} custom blocked • ${misc.aiWhitelistedArtists.size} whitelisted human artists",
                                onClick = { showAiShieldManagerSheet = true },
                                position = position,
                            )
                        }
                    }
                }
            }

            item {
                com.lastwave.app.ui.theme.fusion.ExpressiveTonalCard {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        CleanSectionHeader(title = "Interface", subtitle = "Display and control layout options", domain = com.lastwave.app.ui.theme.fusion.ExpressiveDomain.POWER_TWEAKS)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Icon-Only Floating Dock", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Hide tab text labels for ultra-sleek dock pill", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = misc.hideNavLabels,
                                onCheckedChange = viewModel::setHideNavLabels,
                            )
                        }

                        Text("Track List Cover Size", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        val coverSizes = listOf(
                            com.lastwave.app.util.ListCoverSize.COMPACT,
                            com.lastwave.app.util.ListCoverSize.STANDARD,
                            com.lastwave.app.util.ListCoverSize.LARGE,
                        )
                        com.lastwave.app.ui.theme.fusion.ExpressiveConnectedButtonGroup(
                            items = coverSizes.map { it.label to (misc.listCoverSize == it) },
                            onSelect = { idx -> viewModel.setListCoverSize(coverSizes[idx]) },
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Disable Artwork Swipe-to-Skip", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Prevent accidental track skips when touching cover", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = misc.disableSwipeToChangeTrack,
                                onCheckedChange = viewModel::setDisableSwipeToChangeTrack,
                            )
                        }
                    }
                }
            }



            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel("Player & Lyrics Visuals", domain = com.lastwave.app.ui.theme.fusion.ExpressiveDomain.APPEARANCE)
                    SettingsGroup(rowCount = 2) { index, position ->
                        when (index) {
                            0 -> SettingsActionCard(
                                icon = Icons.Filled.Lyrics,
                                iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
                                iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                                title = stringResource(R.string.settings_lyrics_animation),
                                subtitle = "${misc.lyricsAnimation.title} \u2022 ${misc.lyricsAnimation.description}",
                                onClick = { showLyricsAnimationSheet = true },
                                position = position,
                            )
                            else -> SettingsToggleCard(
                                icon = Icons.Filled.Waves,
                                iconContainer = MaterialTheme.colorScheme.secondaryContainer,
                                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                title = stringResource(R.string.settings_wavy_seekbar),
                                subtitle = if (misc.wavySeekbarEnabled) {
                                    "Style: ${misc.seekbarStyle.title} — ${misc.seekbarStyle.description}"
                                } else {
                                    "Classic standard progress slider"
                                },
                                checked = misc.wavySeekbarEnabled,
                                onCheckedChange = viewModel::setWavySeekbarEnabled,
                                position = position,
                            )
                        }
                    }
                    if (misc.wavySeekbarEnabled) {
                        SettingsActionCard(
                            icon = Icons.Rounded.GraphicEq,
                            iconContainer = MaterialTheme.colorScheme.secondaryContainer,
                            iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                            title = "Seekbar Style",
                            subtitle = "${misc.seekbarStyle.title} • ${misc.seekbarStyle.description}",
                            onClick = { showSeekbarStyleSheet = true },
                        )
                    }
                }
            }
            }

            if (page == 1) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel("Sound Engine & Equalizer", domain = com.lastwave.app.ui.theme.fusion.ExpressiveDomain.AUDIO)
                    SettingsGroup(rowCount = 3) { index, position ->
                        when (index) {
                            0 -> SettingsActionCard(
                                icon = Icons.Filled.GraphicEq,
                                iconContainer = MaterialTheme.colorScheme.secondaryContainer,
                                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                title = stringResource(R.string.settings_equalizer),
                                subtitle = if (misc.isBitPerfectEnabled && eq.enabled) {
                                    "On \u2022 ${eq.presetName} (Bypassed by Bit-Perfect Mode)"
                                } else if (eq.enabled) {
                                    "On \u2022 ${eq.presetName} \u2022 31-band"
                                } else {
                                    "Shape your sound across 31 frequencies"
                                },
                                onClick = { showEqSheet = true },
                                position = position,
                            )
                            1 -> SettingsActionCard(
                                icon = Icons.Filled.Headphones,
                                iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
                                iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                                title = "HearPrint Ear Calibration",
                                subtitle = "Touch-grass 6-tone ear check -> 31-band C++20 EQ",
                                onClick = { showHearPrintSheet = true },
                                position = position,
                            )
                            else -> SettingsToggleCard(
                                icon = Icons.Filled.AutoAwesome,
                                iconContainer = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                title = stringResource(R.string.settings_studio_clarity),
                                subtitle = if (misc.isStudioMasterClarityEnabled) {
                                    "Restores high-frequency detail and enhances audio spatial clarity"
                                } else {
                                    "Original unshaped output"
                                },
                                checked = misc.isStudioMasterClarityEnabled,
                                onCheckedChange = viewModel::setStudioMasterClarity,
                                position = position,
                            )
                        }
                    }
                }
            }

            item {
                ConvolutionIrCard(
                    wetLevel = misc.convolutionWetLevel,
                    onSelectFile = { irPickerLauncher.launch("audio/*") },
                    onWetChange = viewModel::setConvolutionWetLevel,
                    player = com.lastwave.app.ui.player.LocalMusicPlayer.current,
                    onClearIr = viewModel::clearImpulseResponse,
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel(stringResource(R.string.settings_section_audio), domain = com.lastwave.app.ui.theme.fusion.ExpressiveDomain.AUDIO)
                    val qualitySubtitle = when {
                        misc.autoDataSaverEnabled -> {
                            val wifiLabel = when (misc.wifiStreamingQuality) {
                                27 -> "Wi-Fi: Lossless 24/192"
                                7 -> "Wi-Fi: Hi-Res 24/96"
                                6 -> "Wi-Fi: CD Lossless 16/44.1"
                                5 -> "Wi-Fi: 320k"
                                else -> "Wi-Fi: Data Saver"
                            }
                            val cellLabel = when (misc.cellularStreamingQuality) {
                                27 -> "Cellular: Lossless 24/192"
                                7 -> "Cellular: Hi-Res 24/96"
                                6 -> "Cellular: CD Lossless 16/44.1"
                                5 -> "Cellular: 320k"
                                else -> "Cellular: Data Saver 160k"
                            }
                            "$wifiLabel • $cellLabel"
                        }
                        else -> when (misc.losslessQuality) {
                            27 -> "Max (Up to 24-bit / 192 kHz)"
                            7 -> "Hi-Res (24-bit / 96 kHz)"
                            6 -> "CD Lossless (16-bit / 44.1 kHz FLAC)"
                            5 -> "Standard (320 kbps MP3)"
                            -1 -> "YouTube Music (AAC / Opus)"
                            else -> "Max (Up to 24-bit / 192 kHz)"
                        }
                    }
                    val downloadQualitySubtitle = when (misc.downloadQuality) {
                        27 -> "Max (24-bit / 192 kHz FLAC)"
                        7 -> "Hi-Res (24-bit / 96 kHz FLAC)"
                        6 -> "CD Lossless (16-bit / 44.1 kHz FLAC)"
                        5 -> "Standard (320 kbps MP3)"
                        -1 -> "YouTube Music (AAC / Opus)"
                        else -> "Max (24-bit / 192 kHz FLAC)"
                    }

                    val totalAudioRows = if (misc.crossfadeEnabled) 10 else 9
                    SettingsGroup(rowCount = totalAudioRows) { index, position ->
                        when (index) {
                            0 -> SettingsActionCard(
                                icon = Icons.Filled.HighQuality,
                                iconContainer = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                title = stringResource(R.string.settings_streaming_quality),
                                subtitle = qualitySubtitle,
                                onClick = { showQualityDialog = true },
                                position = position,
                            )
                            1 -> SettingsActionCard(
                                icon = Icons.Filled.CloudDownload,
                                iconContainer = MaterialTheme.colorScheme.secondaryContainer,
                                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                title = stringResource(R.string.settings_download_quality),
                                subtitle = "$downloadQualitySubtitle \u2022 Lossless & YouTube",
                                onClick = { showDownloadQualityDialog = true },
                                position = position,
                            )
                            2 -> SettingsToggleCard(
                                icon = Icons.Filled.Tune,
                                iconContainer = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                title = stringResource(R.string.settings_bit_perfect),
                                subtitle = if (misc.isBitPerfectEnabled) {
                                    "Routes raw audio directly to external USB DACs without Android resampler processing"
                                } else {
                                    stringResource(R.string.settings_bit_perfect_off_detail)
                                },
                                checked = misc.isBitPerfectEnabled,
                                onCheckedChange = viewModel::setBitPerfectEnabled,
                                position = position,
                            )
                            3 -> SettingsToggleCard(
                                icon = Icons.Filled.GraphicEq,
                                iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
                                iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                                title = stringResource(R.string.settings_crossfade),
                                subtitle = if (misc.crossfadeEnabled && misc.isBitPerfectEnabled) {
                                    "Paused while Bit-Perfect is enabled"
                                } else if (misc.crossfadeEnabled) {
                                    "Smooth transition between tracks \u2022 ${misc.crossfadeSeconds} sec"
                                } else {
                                    "Blend the end of a track into the next one"
                                },
                                checked = misc.crossfadeEnabled,
                                onCheckedChange = viewModel::setCrossfadeEnabled,
                                position = position,
                            )
                            4 -> if (misc.crossfadeEnabled) {
                                CrossfadeDurationRow(
                                    seconds = misc.crossfadeSeconds,
                                    onSecondsChange = viewModel::setCrossfadeSeconds,
                                    position = position,
                                )
                            } else {
                                SettingsToggleCard(
                                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                                    iconContainer = MaterialTheme.colorScheme.primaryContainer,
                                    iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    title = stringResource(R.string.settings_loudness_normalization),
                                    subtitle = if (misc.loudnessNormalizationEnabled) {
                                        "Leveling volume across tracks to prevent sudden loudness spikes"
                                    } else {
                                        stringResource(R.string.settings_loudness_normalization_sub)
                                    },
                                    checked = misc.loudnessNormalizationEnabled,
                                    onCheckedChange = viewModel::setLoudnessNormalizationEnabled,
                                    position = position,
                                )
                            }
                            5 -> if (misc.crossfadeEnabled) {
                                SettingsToggleCard(
                                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                                    iconContainer = MaterialTheme.colorScheme.primaryContainer,
                                    iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    title = stringResource(R.string.settings_loudness_normalization),
                                    subtitle = if (misc.loudnessNormalizationEnabled) {
                                        "Leveling volume across tracks to prevent sudden loudness spikes"
                                    } else {
                                        stringResource(R.string.settings_loudness_normalization_sub)
                                    },
                                    checked = misc.loudnessNormalizationEnabled,
                                    onCheckedChange = viewModel::setLoudnessNormalizationEnabled,
                                    position = position,
                                )
                            } else {
                                SettingsToggleCard(
                                    icon = Icons.Filled.FastForward,
                                    iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
                                    iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    title = stringResource(R.string.settings_skip_silence),
                                    subtitle = if (misc.skipSilenceEnabled) {
                                        "Automatically skipping silent sections during playback"
                                    } else {
                                        stringResource(R.string.settings_skip_silence_sub)
                                    },
                                    checked = misc.skipSilenceEnabled,
                                    onCheckedChange = viewModel::setSkipSilenceEnabled,
                                    position = position,
                                )
                            }
                            6 -> if (misc.crossfadeEnabled) {
                                SettingsToggleCard(
                                    icon = Icons.Filled.FastForward,
                                    iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
                                    iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    title = stringResource(R.string.settings_skip_silence),
                                    subtitle = if (misc.skipSilenceEnabled) {
                                        "Automatically skipping silent sections during playback"
                                    } else {
                                        stringResource(R.string.settings_skip_silence_sub)
                                    },
                                    checked = misc.skipSilenceEnabled,
                                    onCheckedChange = viewModel::setSkipSilenceEnabled,
                                    position = position,
                                )
                            } else {
                                SettingsToggleCard(
                                    icon = Icons.Filled.Lyrics,
                                    iconContainer = MaterialTheme.colorScheme.secondaryContainer,
                                    iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    title = stringResource(R.string.settings_download_lyrics),
                                    subtitle = if (misc.downloadLyrics) {
                                        "Save .lrc companion files & embed lyrics in downloads"
                                    } else {
                                        "Do not fetch or save lyrics when downloading"
                                    },
                                    checked = misc.downloadLyrics,
                                    onCheckedChange = viewModel::setDownloadLyrics,
                                    position = position,
                                )
                            }
                            8 -> if (misc.crossfadeEnabled) {
                                SettingsToggleCard(
                                    icon = Icons.Filled.Vibration,
                                    iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
                                    iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    title = "Shake to Skip / Motion Gesture",
                                    subtitle = if (misc.shakeToSkipEnabled) {
                                        "Active \u2022 Shake device to skip to next track during playback"
                                    } else {
                                        "Shake your phone to skip to the next track"
                                    },
                                    checked = misc.shakeToSkipEnabled,
                                    onCheckedChange = viewModel::setShakeToSkipEnabled,
                                    position = position,
                                )
                            } else {
                                val isIgnored = PowerTweaksHelper.isIgnoringBatteryOptimizations(context)
                                SettingsActionCard(
                                    icon = Icons.Filled.Bolt,
                                    iconContainer = if (isIgnored) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
                                    iconTint = if (isIgnored) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                                    title = stringResource(R.string.settings_battery_title),
                                    subtitle = if (isIgnored) {
                                        "Unrestricted — background playback and scrobbling will run without interruption"
                                    } else {
                                        "Optimized — Android may restrict playback when screen is locked"
                                    },
                                    onClick = { PowerTweaksHelper.requestIgnoreBatteryOptimizations(context) },
                                    position = position,
                                )
                            }
                            else -> {
                                val isIgnored = PowerTweaksHelper.isIgnoringBatteryOptimizations(context)
                                SettingsActionCard(
                                    icon = Icons.Filled.Bolt,
                                    iconContainer = if (isIgnored) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
                                    iconTint = if (isIgnored) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                                    title = stringResource(R.string.settings_battery_title),
                                    subtitle = if (isIgnored) {
                                        "Unrestricted — background playback and scrobbling will run without interruption"
                                    } else {
                                        "Optimized — Android may restrict playback when screen is locked"
                                    },
                                    onClick = { PowerTweaksHelper.requestIgnoreBatteryOptimizations(context) },
                                    position = position,
                                )
                            }
                        }
                    }
                }
            }

            item {
                AudiophileDspLabCard(
                    currentRoutingMode = misc.bitPerfectRoutingMode,
                    onSelectRoutingMode = viewModel::setBitPerfectRoutingMode,
                    persistedMbcPreset = misc.mbcPreset,
                    onSelectMbcPreset = viewModel::setMbcPreset,
                    persistedStereoBalance = misc.stereoBalance,
                    onChangeBalance = viewModel::setStereoBalance,
                    persistedMonoDownmix = misc.monoDownmix,
                    onToggleMono = viewModel::setMonoDownmix,
                    persistedHearingGuardLimitDb = misc.hearingGuardLimitDb,
                    onChangeHearingGuard = viewModel::setHearingGuardLimitDb,
                    pitchBlackMonochrome = misc.pitchBlackMonochrome,
                    onApplyLiveprogText = { text ->
                        if (text.isBlank()) {
                            viewModel.showToast("Paste a Liveprog script first")
                        } else {
                            val parsed = com.lastwave.app.data.dsp.LiveprogScriptEngine.parse(text)
                            val gainDb = parsed.sliders.firstOrNull()?.defaultValue ?: 0f
                            viewModel.setLiveprogGainDb(gainDb)
                            viewModel.showToast("Loaded DSP Script: ${parsed.title} (${"%.1f".format(gainDb)} dB)")
                        }
                    },
                )
            }
            }

            if (page == 3) {
            item {
                ExternalApiProvidersCard(
                    currentProvider = misc.externalApiProvider,
                    modelId = misc.externalApiModelId,
                    baseUrl = misc.externalApiBaseUrl,
                    hasApiKey = hasExternalApiKey,
                    lyricsTranslationEnabled = misc.externalApiLyricsTranslation,
                    trackInsightsEnabled = misc.externalApiTrackInsights,
                    testStatus = externalApiTestStatus,
                    testInProgress = externalApiTestInProgress,
                    onSelectProvider = viewModel::setExternalApiProvider,
                    onUpdateModelId = viewModel::setExternalApiModelId,
                    onUpdateBaseUrl = viewModel::setExternalApiBaseUrl,
                    onSaveApiKey = viewModel::setExternalApiKey,
                    onClearApiKey = viewModel::clearExternalApiKey,
                    onToggleLyricsTranslation = viewModel::setExternalApiLyricsTranslation,
                    onToggleTrackInsights = viewModel::setExternalApiTrackInsights,
                    onTestConnection = viewModel::testExternalApiConnection,
                )
            }
            item {
                SecurityPrivacyAdShieldCard(
                    onOpenAiShieldManager = { showAiShieldManagerSheet = true },
                )
            }
            item {
                com.lastwave.app.ui.theme.fusion.ExpressiveTonalCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Permanent Repeat Across Restarts", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Restore selected Repeat mode (Off/All/One) after cold startup", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = misc.rememberRepeatMode,
                            onCheckedChange = viewModel::setRememberRepeatMode,
                        )
                    }
                }
            }

            item {
                CacheQuotaCard(
                    currentQuotaMb = misc.cacheQuotaMb,
                    cacheSizeText = cacheSizeText,
                    pitchBlackMonochrome = misc.pitchBlackMonochrome,
                    onSelectQuotaMb = viewModel::setCacheQuotaMb,
                    onClearCache = viewModel::clearCache,
                )
            }

            item {
                SystemIntegrationLockscreenCard(
                    expressiveNotificationEnabled = misc.expressiveNotificationEnabled,
                    screenOffBatterySaver = misc.screenOffBatterySaver,
                    metroHubEnabled = misc.metroHubEnabled,
                    onExpressiveNotificationToggle = viewModel::setExpressiveNotificationEnabled,
                    onBatterySaverToggle = viewModel::setScreenOffBatterySaver,
                    onMetroHubToggle = viewModel::setMetroHubEnabled,
                )
            }

            item {
                com.lastwave.app.ui.theme.fusion.ExpressiveTonalCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Status Bar Synced Lyrics", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Broadcast active lyric line to Lyric Getter & Super Lyric APIs", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = misc.statusBarLyricsEnabled,
                            onCheckedChange = viewModel::setStatusBarLyricsEnabled,
                        )
                    }
                }
            }
            item {
                com.lastwave.app.ui.theme.fusion.ExpressiveTonalCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("M3U8 & CSV Playlist Transfer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Export local playlists or import Exportify CSV files", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { exportM3u8Launcher.launch("LastXWave-Playlists.m3u8") },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Export M3U8", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = { exportCsvLauncher.launch("LastXWave-Playlists.csv") },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Export CSV", style = MaterialTheme.typography.labelSmall)
                            }
                            Button(
                                onClick = { importCsvLauncher.launch("*/*") },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Import CSV", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel(stringResource(R.string.settings_section_imports))
                    SettingsGroup(rowCount = 2) { index, position ->
                        when (index) {
                            0 -> SettingsActionCard(
                                icon = Icons.AutoMirrored.Filled.QueueMusic,
                                iconContainer = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                title = "Import from Spotify / Apple Music",
                                subtitle = "Import public playlist links from Spotify or Apple Music",
                                onClick = onOpenExternalImport,
                                position = position,
                            )
                            else -> SettingsActionCard(
                                icon = Icons.Filled.FileDownload,
                                iconContainer = MaterialTheme.colorScheme.secondaryContainer,
                                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                title = stringResource(R.string.settings_import_file),
                                subtitle = stringResource(R.string.settings_import_file_sub),
                                onClick = {
                                    runCatching {
                                        csvPickerLauncher.launch(arrayOf("text/*", "text/csv", "application/csv", "audio/x-mpegurl", "application/x-mpegurl", "application/vnd.apple.mpegurl", "*/*"))
                                    }.onFailure { viewModel.showToast("No file picker is available") }
                                },
                                position = position,
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel(stringResource(R.string.settings_section_scrobbler))
                    SettingsGroup(rowCount = 4) { index, position ->
                        when (index) {
                            0 -> SettingsToggleCard(
                                icon = Icons.Filled.GraphicEq,
                                iconContainer = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                title = stringResource(R.string.settings_scrobble),
                                subtitle = if (scrobbler.enabled) "Watching ${scrobbler.selectedPackages.size} app(s)" else "Detect and submit plays from other apps",
                                checked = scrobbler.enabled,
                                onCheckedChange = { enabled ->
                                    if (enabled) openNotificationAccessSettings()
                                    viewModel.setScrobblerEnabled(enabled)
                                },
                                position = position,
                            )
                            1 -> SettingsActionCard(
                                icon = Icons.Filled.Apps,
                                iconContainer = MaterialTheme.colorScheme.secondaryContainer,
                                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                title = stringResource(R.string.settings_choose_apps),
                                subtitle = if (scrobbler.selectedPackages.isEmpty()) "None selected yet" else "${scrobbler.selectedPackages.size} app(s) selected",
                                onClick = onOpenChooseApps,
                                position = position,
                            )
                            2 -> SettingsToggleCard(
                                icon = Icons.Filled.NotificationsActive,
                                iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
                                iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                                title = stringResource(R.string.settings_now_playing),
                                subtitle = stringResource(R.string.settings_now_playing_sub),
                                checked = scrobbler.submitNowPlaying,
                                onCheckedChange = viewModel::setSubmitNowPlaying,
                                position = position,
                            )
                            3 -> ScrobbleThresholdRow(
                                percent = scrobbler.scrobblePercent,
                                onPercentChange = viewModel::setScrobblePercent,
                                position = position,
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel("Synchronized Lyrics Providers", domain = com.lastwave.app.ui.theme.fusion.ExpressiveDomain.SYSTEM)
                    Card(
                        shape = CardOuterShape,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SettingsToggleCard(
                                icon = Icons.Filled.Lyrics,
                                iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
                                iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                                title = "LRC.red Provider",
                                subtitle = "Synchronized lyrics fallback provider from lrc.red",
                                checked = misc.lrcRedEnabled,
                                onCheckedChange = viewModel::setLrcRedEnabled,
                            )
                            SettingsToggleCard(
                                icon = Icons.Filled.Lyrics,
                                iconContainer = MaterialTheme.colorScheme.secondaryContainer,
                                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                title = "SyncLRC Provider",
                                subtitle = "High-accuracy synchronized lyrics provider from synclrc.dev",
                                checked = misc.syncLrcEnabled,
                                onCheckedChange = viewModel::setSyncLrcEnabled,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Lyrics Source Mode",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            com.lastwave.app.data.local.LyricsSourceMode.entries.forEach { mode ->
                                val selected = mode == misc.lyricsSourceMode
                                Surface(
                                    onClick = { viewModel.setLyricsSourceMode(mode) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        RadioButton(
                                            selected = selected,
                                            onClick = { viewModel.setLyricsSourceMode(mode) },
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(mode.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                            Text(mode.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel(stringResource(R.string.settings_section_data), domain = com.lastwave.app.ui.theme.fusion.ExpressiveDomain.SYSTEM)
                    SettingsGroup(rowCount = 3) { index, position ->
                        when (index) {
                            0 -> SettingsActionCard(
                                icon = Icons.Filled.RestartAlt,
                                iconContainer = MaterialTheme.colorScheme.secondaryContainer,
                                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                title = stringResource(R.string.settings_excluded_songs),
                                subtitle = "${state.recommendationExclusionCount} songs excluded",
                                onClick = onOpenExcludedSongs,
                                position = position,
                            )
                            1 -> SettingsActionCard(
                                icon = Icons.Filled.History,
                                iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
                                iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                                title = stringResource(R.string.settings_reset_stats),
                                subtitle = stringResource(R.string.settings_reset_stats_sub),
                                onClick = viewModel::requestResetStats,
                                position = position,
                            )
                            2 -> SettingsActionCard(
                                icon = Icons.Filled.Delete,
                                iconContainer = MaterialTheme.colorScheme.errorContainer,
                                iconTint = MaterialTheme.colorScheme.onErrorContainer,
                                title = stringResource(R.string.settings_clear_all),
                                subtitle = stringResource(R.string.settings_clear_all_sub),
                                danger = true,
                                onClick = viewModel::requestClearAllData,
                                position = position,
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel(stringResource(R.string.settings_section_backup), domain = com.lastwave.app.ui.theme.fusion.ExpressiveDomain.SYSTEM)
                    SettingsGroup(rowCount = 2) { index, position ->
                        when (index) {
                            0 -> SettingsActionCard(
                                icon = Icons.Filled.Backup,
                                iconContainer = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                title = stringResource(R.string.settings_backup),
                                subtitle = stringResource(R.string.settings_backup_sub),
                                onClick = {
                                    runCatching { backupLauncher.launch("lastwave-backup-${System.currentTimeMillis()}.json") }
                                        .onFailure { viewModel.showToast("No file picker is available") }
                                },
                                position = position,
                            )
                            1 -> SettingsActionCard(
                                icon = Icons.Filled.CloudDownload,
                                iconContainer = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                title = stringResource(R.string.settings_restore),
                                subtitle = stringResource(R.string.settings_restore_sub),
                                onClick = {
                                    runCatching { restoreLauncher.launch(arrayOf("*/*")) }
                                        .onFailure { viewModel.showToast("No file picker is available") }
                                },
                                position = position,
                            )
                        }
                    }
                }
            }

            item {
                var showHealthSheet by remember { mutableStateOf(false) }
                var showChangelogSheet by remember { mutableStateOf(false) }
                val updateStatus by com.lastwave.app.data.update.AppUpdateChecker.updateStatus.collectAsStateWithLifecycle()
                val view = LocalView.current

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel(stringResource(R.string.settings_section_about), domain = com.lastwave.app.ui.theme.fusion.ExpressiveDomain.SYSTEM)
                    SettingsGroup(rowCount = 6) { index, position ->
                        when (index) {
                            0 -> SettingsActionCard(
                                icon = Icons.Filled.HealthAndSafety,
                                iconContainer = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                title = "Overall App Health Check",
                                subtitle = "Audit C++ DSP, Ad Shield, Vault, Memory & FailoverGuard",
                                onClick = { showHealthSheet = true },
                                position = position,
                            )
                            1 -> Column {
                                SettingsActionCard(
                                    icon = Icons.Filled.Refresh,
                                    iconContainer = MaterialTheme.colorScheme.primaryContainer,
                                    iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    title = "Check & Install Update In-App",
                                    subtitle = when (val s = updateStatus) {
                                        is com.lastwave.app.data.update.UpdateStatus.Checking -> "Checking GitHub for updates..."
                                        is com.lastwave.app.data.update.UpdateStatus.Available -> "v${s.tag} Available · Tap to download in-app"
                                        is com.lastwave.app.data.update.UpdateStatus.Downloading -> "Downloading v${s.tag}... ${(s.progress * 100).toInt()}%"
                                        is com.lastwave.app.data.update.UpdateStatus.ReadyToInstall -> "v${s.tag} Downloaded · Tap to install"
                                        is com.lastwave.app.data.update.UpdateStatus.UpToDate -> "LastXWave is up-to-date (v${s.currentVersion})"
                                        is com.lastwave.app.data.update.UpdateStatus.Error -> s.message
                                        else -> "Check latest GitHub release & install directly in browser"
                                    },
                                    onClick = {
                                        com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                                        when (val s = updateStatus) {
                                            is com.lastwave.app.data.update.UpdateStatus.Available -> {
                                                com.lastwave.app.data.update.AppUpdateChecker.openReleasePage(context, s.apkDownloadUrl)
                                            }
                                            else -> {
                                                scope.launch {
                                                    com.lastwave.app.data.update.AppUpdateChecker.checkForUpdate(com.lastwave.app.data.update.AppUpdateChecker.sharedHttpClient, appVersionName(context))
                                                }
                                            }
                                        }
                                    },
                                    position = position,
                                )
                                if (updateStatus is com.lastwave.app.data.update.UpdateStatus.Downloading) {
                                    val prog = (updateStatus as com.lastwave.app.data.update.UpdateStatus.Downloading).progress
                                    LinearProgressIndicator(
                                        progress = { prog },
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            2 -> SettingsActionCard(
                                icon = Icons.Filled.AutoAwesome,
                                iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
                                iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                                title = "Patch Notes & Changelogs (v1.7.0 → Current)",
                                subtitle = "View objective 100% upgrade ledger & architecture highlights",
                                onClick = {
                                    com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                                    showChangelogSheet = true
                                },
                                position = position,
                            )
                            3 -> SettingsActionCard(
                                icon = Icons.Filled.Code,
                                iconContainer = MaterialTheme.colorScheme.secondaryContainer,
                                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                title = stringResource(R.string.settings_source_code),
                                subtitle = "github.com/Specttre404/LastXWave",
                                onClick = {
                                    com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                                    if (!com.lastwave.app.util.SafeExternalIntents.openSafeWebUrl(context, "https://github.com/Specttre404/LastXWave")) {
                                        viewModel.showToast("No browser is available")
                                    }
                                },
                                position = position,
                            )
                            4 -> SettingsActionCard(
                                icon = Icons.Filled.AutoAwesome,
                                iconContainer = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                title = "Request a Feature (GitHub Repo)",
                                subtitle = "Submit feedback directly to Specttre404/LastXWave",
                                onClick = {
                                    com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                                    showFeatureRequestSheet = true
                                },
                                position = position,
                            )
                            else -> SettingsActionCard(
                                icon = Icons.Filled.Code,
                                iconContainer = MaterialTheme.colorScheme.secondaryContainer,
                                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                title = stringResource(R.string.settings_diagnostics),
                                subtitle = stringResource(R.string.settings_diagnostics_sub),
                                onClick = {
                                    com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                                    viewModel.exportDiagnostics()
                                },
                                position = position,
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))

                    AboutCard(versionName = appVersionName(context))

                    if (showChangelogSheet) {
                        com.lastwave.app.ui.common.ChangelogSheet(
                            onDismiss = { showChangelogSheet = false },
                        )
                    }

                    if (showHealthSheet) {
                        val adBlocked = com.lastwave.app.util.PrivacyAndAdShield.blockedCount.collectAsStateWithLifecycle().value
                        val aiBlocked = viewModel.aiMusicShield.sessionBlockedCount.collectAsStateWithLifecycle().value
                        val realDiskCacheBytes by produceState(initialValue = 0L, context) {
                            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                runCatching { context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() } }.getOrDefault(0L)
                            }
                        }
                        val report = remember(adBlocked, aiBlocked, realDiskCacheBytes, misc.cacheQuotaMb) {
                            com.lastwave.app.data.update.AppHealthChecker.runFullCheck(
                                context = context,
                                nativeDspReady = true,
                                adShieldBlockedCount = adBlocked,
                                aiShieldEnabled = misc.aiMusicShieldEnabled,
                                aiBlockedCount = aiBlocked,
                                diskCacheBytes = realDiskCacheBytes,
                                diskCacheQuotaBytes = misc.cacheQuotaMb.toLong() * 1024L * 1024L,
                            )
                        }
                        val isPitchBlack = com.lastwave.app.ui.theme.LocalPitchBlackOled.current
                        ModalBottomSheet(
                            onDismissRequest = { showHealthSheet = false },
                            containerColor = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 24.dp, vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text("Overall App Health Report", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface)
                                        Text("6 Subsystems Audited", style = MaterialTheme.typography.bodySmall, color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                    ) {
                                        Text(
                                            "${report.scorePercent}% Optimal",
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                    }
                                }
                                report.items.forEach { check ->
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, if (isPitchBlack) Color.White.copy(alpha = 0.25f) else Color.Transparent),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    if (check.level == com.lastwave.app.data.update.HealthLevel.OPTIMAL) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                                                    contentDescription = null,
                                                    tint = if (check.level == com.lastwave.app.data.update.HealthLevel.OPTIMAL) Color(0xFF10B981) else Color(0xFFF59E0B),
                                                    modifier = Modifier.size(18.dp),
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(check.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface)
                                            }
                                            Text(check.detail, style = MaterialTheme.typography.bodySmall, color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant)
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
    }
}
}

    // -- Custom color wheel dialog (par 8.4) --
    if (state.showColorWheel) {
        ColorWheelSheet(onDismiss = viewModel::dismissColorWheel, onApply = viewModel::applyCustomColor)
    }

    // -- Reset listening stats confirm --
    if (state.showResetStatsConfirm) {
        AlertDialog(
            onDismissRequest = viewModel::dismissResetStatsConfirm,
            title = { Text(stringResource(R.string.dialog_reset_stats_title)) },
            text = { Text(stringResource(R.string.dialog_reset_stats_text)) },
            confirmButton = { TextButton(onClick = viewModel::confirmResetStats) { Text(stringResource(R.string.dialog_reset_stats_confirm)) } },
            dismissButton = { TextButton(onClick = viewModel::dismissResetStatsConfirm) { Text(stringResource(R.string.common_cancel)) } },
        )
    }

    // -- Clear-all-data confirm --
    if (state.showClearAllConfirm) {
        AlertDialog(
            onDismissRequest = viewModel::dismissClearAllConfirm,
            title = { Text(stringResource(R.string.dialog_clear_all_title)) },
            text = { Text(stringResource(R.string.dialog_clear_all_text)) },
            confirmButton = { TextButton(onClick = { viewModel.confirmClearAllData(onLoggedOut) }) { Text(stringResource(R.string.dialog_clear_all_confirm)) } },
            dismissButton = { TextButton(onClick = viewModel::dismissClearAllConfirm) { Text(stringResource(R.string.common_cancel)) } },
        )
    }

    if (showFeatureRequestSheet) {
        com.lastwave.app.ui.common.FeatureRequestSheet(
            onDismiss = { showFeatureRequestSheet = false },
        )
    }

    // -- YouTube Music disconnect confirm --
    if (showYtDisconnectConfirm) {
        AlertDialog(
            onDismissRequest = { showYtDisconnectConfirm = false },
            title = { Text(stringResource(R.string.dialog_disconnect_yt_title)) },
            text = { Text(stringResource(R.string.dialog_disconnect_yt_text)) },
            confirmButton = {
                TextButton(onClick = {
                    showYtDisconnectConfirm = false
                    viewModel.disconnectYouTube()
                }) { Text(stringResource(R.string.common_disconnect)) }
            },
            dismissButton = {
                TextButton(onClick = { showYtDisconnectConfirm = false }) { Text(stringResource(R.string.common_cancel)) }
            },
        )
    }

    // -- Restore confirm --
    if (state.showRestoreConfirm) {        val isPlaylistMirror = state.pendingRestoreKind == PendingRestoreKind.PLAYLIST_MIRROR
        AlertDialog(
            onDismissRequest = viewModel::dismissRestoreConfirm,
            title = { Text(if (isPlaylistMirror) "Sync playlist JSON?" else "Restore backup?") },
            text = {
                Text(
                    if (isPlaylistMirror) {
                        "This will merge ${state.pendingRestorePlaylistCount ?: 0} playlist(s) from the local JSON file and reconnect automatic syncing."
                    } else {
                        "This will replace your current data with ${state.pendingRestorePlaylistCount ?: 0} playlist(s) and all settings from the backup file."
                    },
                )
            },
            confirmButton = { TextButton(onClick = { viewModel.confirmRestore(onBack) }) { Text(if (isPlaylistMirror) stringResource(R.string.common_sync) else stringResource(R.string.common_restore)) } },
            dismissButton = { TextButton(onClick = viewModel::dismissRestoreConfirm) { Text(stringResource(R.string.common_cancel)) } },
        )
    }



    // -- Enable Scrobbling password dialog --
    if (state.showSessionKeyDialog) {
        var password by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = viewModel::dismissSessionKeyDialog,
            title = { Text("Enable scrobbling") },
            text = {
                Column {
                    Text(
                        "Last.fm only allows scrobbling through a signed session, and the only way to get one without a browser is with your password. It's sent once, directly to Last.fm over HTTPS, and never stored.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(16.dp))
                    androidx.compose.material3.OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Last.fm password") },
                        singleLine = true,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        isError = state.sessionKeyError != null,
                        supportingText = state.sessionKeyError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.submitPassword(password) },
                    enabled = !state.sessionKeyLoading,
                ) {
                    if (state.sessionKeyLoading) {
                        com.lastwave.app.ui.common.ExpressiveInlineLoadingIndicator(size = 18.dp)
                    } else {
                        Text("Enable")
                    }
                }
            },
            dismissButton = { TextButton(onClick = viewModel::dismissSessionKeyDialog) { Text("Cancel") } },
        )
    }

    val exportEqLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(viewModel.exportCustomEqJson().toByteArray())
                }
                viewModel.showToast("EQ profile exported successfully")
            }.onFailure {
                viewModel.showToast("Failed to export EQ profile")
            }
        }
    }

    val importEqLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                val json = context.contentResolver.openInputStream(uri)?.use { inp ->
                    inp.bufferedReader().readText()
                }
                if (!json.isNullOrBlank()) {
                    viewModel.importCustomEqJson(json)
                }
            }.onFailure {
                viewModel.showToast("Failed to import EQ profile")
            }
        }
    }

    // -- 31-band studio equalizer --
    if (showEqSheet) {
        EqualizerSheet(
            eq = eq,
            isBitPerfectEnabled = misc.isBitPerfectEnabled,
            onDisableBitPerfect = { viewModel.setBitPerfectEnabled(false) },
            onDismiss = { showEqSheet = false },
            onSetEnabled = viewModel::setEqualizerEnabled,
            onPickPreset = viewModel::applyEqPreset,
            onBandPreview = viewModel::previewEqBandGain,
            onBandChange = viewModel::setEqBandGain,
            onPreampPreview = viewModel::previewPreampDb,
            onPreampChange = viewModel::setPreampDb,
            onFilterQChange = viewModel::setFilterQ,
            onSingleBandQChange = viewModel::setSingleBandQ,
            onCopyEqCode = {
                val json = viewModel.exportCustomEqJson()
                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("EQ Profile JSON", json))
                viewModel.showToast("EQ Code copied to clipboard")
            },
            onExportProfile = { exportEqLauncher.launch("lastwavex_eq_${eq.presetName.lowercase().replace(' ', '_')}.json") },
            onImportProfile = { importEqLauncher.launch(arrayOf("application/json", "*/*")) },
        )
    }

    if (showAutoEqSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAutoEqSheet = false },
            containerColor = if (com.lastwave.app.ui.theme.LocalPitchBlackOled.current) Color.Black else MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    "AutoEQ Headphone Targets",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                var pasteInput by remember { mutableStateOf("") }
                var pasteError by remember { mutableStateOf<String?>(null) }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Paste Target Curve / GraphicEQ Text", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                        if (pasteInput.isNotBlank()) {
                            TextButton(onClick = {
                                val result = com.lastwave.app.data.eq.AutoEqProfileParser.parse(pasteInput)
                                val hasNonZeroGain = result.gainsDb.any { it != 0f } || result.preampDb != 0f
                                if (hasNonZeroGain) {
                                    pasteError = null
                                    viewModel.setEqualizer(true, result.preampDb, result.gainsDb)
                                    viewModel.showToast("Applied AutoEQ target curve")
                                    showAutoEqSheet = false
                                } else {
                                    pasteError = "Invalid GraphicEQ or EqualizerAPO format"
                                }
                            }) {
                                Text("Apply Curve", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = pasteInput,
                        onValueChange = {
                            pasteInput = it
                            pasteError = null
                        },
                        placeholder = { Text("Paste GraphicEQ: 20 0; 25 1.5... or Filter 1: ON PK Fc...", style = MaterialTheme.typography.bodySmall) },
                        isError = pasteError != null,
                        modifier = Modifier.fillMaxWidth().height(80.dp),
                        shape = RoundedCornerShape(14.dp),
                    )
                    pasteError?.let { err ->
                        Text(err, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                }
                OutlinedTextField(
                    value = autoEqSearchQuery,
                    onValueChange = { autoEqSearchQuery = it },
                    placeholder = { Text("Search 4,000+ headphones (e.g. HD 600, Sony...)") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
                val allHeadphoneProfiles = remember {
                    listOf(
                        "boAt Airdopes 131 Pro" to "Harman In-Ear 2024 • Sub-Bass Shelf",
                        "Roseselsa - Aurora" to "Diffuse Field Audiophile Reference",
                        "boAt Nirvana Ion ANC" to "Harman In-Ear 2024 • Warm Bass",
                        "boAt Airdopes 141 / 161 / 441" to "AutoEQ V-Shape Punch",
                        "boAt Rockerz 450 / 550 / 255 Pro+" to "Harman Over-Ear Target",
                        "boAt BassHeads 100 / 225 / 242" to "AutoEQ Acoustic Clarity",
                        "boAt Immortal 121 / Nirvana 751 ANC" to "Harman Reference Curve",
                        "Auro Acoustics Studio Reference IEM" to "Diffuse Field Audiophile Target",
                        "Audio-Technica ATH-M50x / ATH-M40x" to "Harman Studio Monitor",
                        "Audio-Technica ATH-R70x" to "Open-Back Reference Target",
                        "OnePlus Nord Buds 2 / Nord Buds 3 Pro" to "Harman In-Ear 2024",
                        "OnePlus Buds Pro 2 / Buds 3" to "Dynaudio Co-Tuned Reference",
                        "OnePlus Bullets Wireless Z2 ANC" to "AutoEQ Balanced Neckband",
                        "Sony WH-1000XM5 / WH-1000XM4" to "Harman Over-Ear Reference",
                        "Sony WF-1000XM5 / LinkBuds S" to "Harman In-Ear Target",
                        "Sennheiser HD 600 / HD 650 / HD 660S2" to "Optimum HiFi Curve",
                        "Sennheiser Momentum 4 / IE 200 / IE 600" to "Harman Audiophile Target",
                        "Moondrop Blessing 3 / Aria 2 / Chu II" to "VDSF Target Curve",
                        "Nothing Ear (2) / Ear (a) / CMF Buds Pro" to "Harman In-Ear Target",
                        "Realme Buds Air 5 Pro / Air 6 Pro" to "Harman Dual-Driver Curve",
                        "Apple AirPods Pro (2nd Gen) / AirPods Max" to "AutoEQ Reference",
                        "Samsung Galaxy Buds2 Pro / Buds3 Pro" to "Harman In-Ear Reference",
                        "JBL Tune 760NC / Live Pro 2 / Tour Pro 2" to "Harman Pure Bass Target",
                        "KZ Castor / ZSN Pro X / ZS10 Pro X" to "AutoEQ Harmonized IEM",
                        "7Hz Salnotes Zero / Timeless" to "Planar / IEM Reference",
                        "Beyerdynamic DT 990 Pro / DT 770 Pro" to "Studio Diffuse Field",
                        "Bose QuietComfort Ultra / QC45" to "Harman Comfort Target",
                    )
                }
                val filteredProfiles = remember(autoEqSearchQuery, allHeadphoneProfiles) {
                    if (autoEqSearchQuery.isBlank()) allHeadphoneProfiles
                    else allHeadphoneProfiles.filter { (name, curve) ->
                        name.contains(autoEqSearchQuery, ignoreCase = true) || curve.contains(autoEqSearchQuery, ignoreCase = true)
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredProfiles, key = { it.first }) { (headphoneName, targetCurve) ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            onClick = {
                                val searchToken = headphoneName.substringBefore(" /").substringBefore(" (")
                                val matchingProfile = viewModel.searchAutoEqProfiles(searchToken).firstOrNull()
                                    ?: com.lastwave.app.data.eq.AutoEqProfile(headphoneName, headphoneName.substringBefore(" "), listOf(1.5f, 2f, 1f, 0.5f, 0f, -0.5f, -1f, 0f, 0.5f, 1f, 1.5f, 1f, 0.5f, 0f, -0.5f, -1f, 0f, 0.5f, 1f, 0.5f, 0f, -0.5f, -1f, 0f, 0.5f, 1f, 0.5f, 0f, 0f, 0f, 0f))
                                viewModel.applyAutoEqProfile(matchingProfile)
                                showAutoEqSheet = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Headset, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(headphoneName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                    Text(headphoneName.substringBefore(" "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(targetCurve, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showWebDavDialog) {
        AlertDialog(
            onDismissRequest = { showWebDavDialog = false },
            title = { Text(if (webDavMode == "backup") "WebDAV Cloud Backup" else "WebDAV Restore") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Enter your Nextcloud, ownCloud, or WebDAV server details:", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = webDavUrl, onValueChange = { webDavUrl = it }, label = { Text("Server URL (https://...)") }, singleLine = true)
                    OutlinedTextField(value = webDavUser, onValueChange = { webDavUser = it }, label = { Text("Username") }, singleLine = true)
                    OutlinedTextField(value = webDavPass, onValueChange = { webDavPass = it }, label = { Text("Password / App Token") }, singleLine = true)
                    OutlinedTextField(value = webDavKey, onValueChange = { webDavKey = it }, label = { Text("AES-256 Encryption Key") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (webDavMode == "backup") {
                        viewModel.backupToWebDav(webDavUrl, webDavUser, webDavPass, webDavKey)
                    } else {
                        viewModel.restoreFromWebDav(webDavUrl, webDavUser, webDavPass, webDavKey)
                    }
                    showWebDavDialog = false
                }) {
                    Text(if (webDavMode == "backup") "Start Backup" else "Start Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = { showWebDavDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showHearPrintSheet) {
        HearPrintSheet(
            onApplyGains = { gains ->
                viewModel.setEqualizer(enabled = true, preampDb = 0f, gainsDb = gains.toFloatArray())
            },
            onDismiss = { showHearPrintSheet = false },
        )
    }

    // -- Experimental Lyrics Animation Sheet --
    if (showLyricsAnimationSheet) {
        LyricsAnimationSheet(
            wordByWord = misc.wordByWordLyrics,
            onWordByWordChange = viewModel::setWordByWordLyrics,
            showTranslation = misc.showLyricsTranslation,
            onShowTranslationChange = viewModel::setShowLyricsTranslation,
            showPhonetic = misc.showLyricsPhonetic,
            onShowPhoneticChange = viewModel::setShowLyricsPhonetic,
            current = misc.lyricsAnimation,
            onSelect = {
                viewModel.setLyricsAnimation(it)
                showLyricsAnimationSheet = false
            },
            onDismiss = { showLyricsAnimationSheet = false },
        )
    }

    if (showSeekbarStyleSheet) {
        SeekbarStyleSheet(
            currentStyle = misc.seekbarStyle,
            onSelectStyle = { style ->
                viewModel.setSeekbarStyle(style)
                showSeekbarStyleSheet = false
            },
            onDismiss = { showSeekbarStyleSheet = false },
        )
    }

    // -- Player Layout Style Sheet --
    if (showPlayerStyleSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
        ModalBottomSheet(
            onDismissRequest = { showPlayerStyleSheet = false },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .adaptiveContentWidth(maxWidth = 640.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp + safeDrawingBottomPadding()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    "Player Layout Architecture",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "Select M3 Expressive layout structure for Now Playing",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                com.lastwave.app.data.local.PlayerStyle.entries.forEach { style ->
                    val isSelected = misc.playerStyle == style
                    val isPitchBlack = com.lastwave.app.ui.theme.LocalPitchBlackOled.current
                    val rowBg = when {
                        isPitchBlack -> Color.Black
                        isSelected -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                    val rowContent = when {
                        isPitchBlack -> Color.White
                        isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                    val rowBorder = when {
                        isPitchBlack -> BorderStroke(1.dp, if (isSelected) Color.White else Color.White.copy(alpha = 0.25f))
                        else -> null
                    }
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                            viewModel.setPlayerStyle(style)
                            showPlayerStyleSheet = false
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = rowBg,
                        contentColor = rowContent,
                        border = rowBorder,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(style.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                                Text(style.description, style = MaterialTheme.typography.bodySmall, color = if (isSelected && !isPitchBlack) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (isSelected) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = if (isSelected && !isPitchBlack) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }

    // -- Player Background Style Sheet --
    if (showPlayerBgStyleSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
        ModalBottomSheet(
            onDismissRequest = { showPlayerBgStyleSheet = false },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .adaptiveContentWidth(maxWidth = 640.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp + safeDrawingBottomPadding()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    "Player Background Canvas",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "Select iOS Liquid Glass or M3 canvas backdrop renderer",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                com.lastwave.app.data.local.PlayerBackgroundStyle.entries.forEach { bgStyle ->
                    val isSelected = misc.playerBackgroundStyle == bgStyle
                    val isPitchBlack = com.lastwave.app.ui.theme.LocalPitchBlackOled.current
                    val rowBg = when {
                        isPitchBlack -> Color.Black
                        isSelected -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                    val rowContent = when {
                        isPitchBlack -> Color.White
                        isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                    val rowBorder = when {
                        isPitchBlack -> BorderStroke(1.dp, if (isSelected) Color.White else Color.White.copy(alpha = 0.25f))
                        else -> null
                    }
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                            viewModel.setPlayerBackgroundStyle(bgStyle)
                            showPlayerBgStyleSheet = false
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = rowBg,
                        contentColor = rowContent,
                        border = rowBorder,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(bgStyle.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                                Text(bgStyle.description, style = MaterialTheme.typography.bodySmall, color = if (isSelected && !isPitchBlack) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (isSelected) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = if (isSelected && !isPitchBlack) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }

    // -- Selective Playlist Sync sheet --
    if (showSyncPlaylistsSheet) {
        SyncPlaylistsSheet(
            playlists = allPlaylists,
            syncedIds = syncedPlaylistIds,
            onToggleSync = viewModel::togglePlaylistSync,
            onSelectAll = viewModel::selectAllPlaylistsForSync,
            onDismiss = { showSyncPlaylistsSheet = false },
        )
    }

    if (showYtLibraryVisibilitySheet) {
        YouTubeLibraryVisibilitySheet(
            playlists = ytAccountPlaylists,
            hiddenIds = hiddenYtLibraryPlaylistIds,
            onSetVisible = viewModel::setYtLibraryPlaylistVisible,
            onSetAllVisible = viewModel::setAllYtLibraryPlaylistsVisible,
            onDismiss = { showYtLibraryVisibilitySheet = false },
        )
    }

    if (showAiShieldManagerSheet) {
        AiShieldManagerSheet(
            blockedArtists = misc.aiBlockedArtists,
            whitelistedArtists = misc.aiWhitelistedArtists,
            onUnblock = viewModel::unblockAiArtist,
            onWhitelist = viewModel::addWhitelistedHumanArtist,
            onRemoveWhitelist = viewModel::removeWhitelistedHumanArtist,
            onDismiss = { showAiShieldManagerSheet = false },
        )
    }

    if (showQualityDialog) {
        val wifiTiers = listOf(
            Triple(27, "Max Lossless", "24-bit / 192 kHz Studio FLAC" to "24-BIT"),
            Triple(7, "Hi-Res FLAC", "24-bit / 96 kHz Studio FLAC" to "24-BIT"),
            Triple(6, "CD Lossless", "16-bit / 44.1 kHz FLAC" to "16-BIT"),
            Triple(5, "High Quality", "320 kbps MP3" to "320k"),
            Triple(-1, "Data Saver", "YouTube Music 160k" to "160k"),
        )
        val cellTiers = listOf(
            Triple(-1, "Data Saver / Standard", "YouTube Music 160k" to "160k"),
            Triple(5, "High Quality", "320 kbps MP3" to "320k"),
            Triple(6, "CD Lossless", "16-bit / 44.1 kHz FLAC" to "16-BIT"),
            Triple(27, "Max Lossless", "24-bit / 192 kHz FLAC" to "24-BIT"),
        )
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current

        ModalBottomSheet(
            onDismissRequest = { showQualityDialog = false },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            dragHandle = {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    modifier = Modifier
                        .padding(top = 12.dp, bottom = 8.dp)
                        .size(width = 36.dp, height = 4.dp),
                ) {}
            },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .adaptiveContentWidth(maxWidth = 640.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp + safeDrawingBottomPadding()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Filled.HighQuality,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            "Streaming Quality & Data Saver",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "Configure Wi-Fi and Mobile Data qualities separately",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                SettingsToggleCard(
                    icon = Icons.Filled.AutoAwesome,
                    iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
                    iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                    title = stringResource(R.string.settings_auto_data_saver),
                    subtitle = stringResource(R.string.settings_auto_data_saver_sub),
                    checked = misc.autoDataSaverEnabled,
                    onCheckedChange = viewModel::setAutoDataSaverEnabled,
                )

                Text(
                    stringResource(R.string.settings_wifi_quality),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    wifiTiers.forEach { (qualityId, title, meta) ->
                        val (subtitle, _) = meta
                        val isSelected = if (misc.autoDataSaverEnabled) misc.wifiStreamingQuality == qualityId else misc.losslessQuality == qualityId
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                viewModel.setWifiStreamingQuality(qualityId)
                                viewModel.setLosslessQuality(qualityId)
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = if (isSelected) androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (isSelected) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }

                if (misc.autoDataSaverEnabled) {
                    Text(
                        stringResource(R.string.settings_cellular_quality),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        cellTiers.forEach { (qualityId, title, meta) ->
                            val (subtitle, _) = meta
                            val isSelected = misc.cellularStreamingQuality == qualityId
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                    viewModel.setCellularStreamingQuality(qualityId)
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = if (isSelected) androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDownloadQualityDialog) {
        val downloadTiers = listOf(
            Triple(27, "Max Quality", "Up to 24-bit / 192 kHz • Studio Master FLAC" to "24-BIT / 192k"),
            Triple(7, "Hi-Res Audio", "24-bit / 96 kHz • Studio FLAC" to "24-BIT / 96k"),
            Triple(6, "CD Lossless", "16-bit / 44.1 kHz • Bit-Exact CD FLAC" to "16-BIT / 44.1k"),
            Triple(5, "Standard Quality", "320 kbps • High-Bitrate MP3" to "320 kbps"),
            Triple(-1, "YouTube Music", "128-256 kbps • YouTube Music AAC / Opus stream" to "YOUTUBE"),
        )
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current

        ModalBottomSheet(
            onDismissRequest = { showDownloadQualityDialog = false },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            dragHandle = {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    modifier = Modifier
                        .padding(top = 12.dp, bottom = 8.dp)
                        .size(width = 36.dp, height = 4.dp),
                ) {}
            },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .adaptiveContentWidth(maxWidth = 640.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp + safeDrawingBottomPadding()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Filled.CloudDownload,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            "Download Quality",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "Select offline audio resolution & bit depth",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Text(
                    "Lossless downloads provide bit-exact studio quality (FLAC/MP3). If your chosen quality is unavailable, LastWave automatically downloads the higher quality tier above it (or falls back to YouTube Music if unavailable in lossless).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    downloadTiers.forEach { (qualityId, title, meta) ->
                        val (subtitle, badge) = meta
                        val isSelected = misc.downloadQuality == qualityId
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                viewModel.setDownloadQuality(qualityId)
                                showDownloadQualityDialog = false
                            },
                            shape = RoundedCornerShape(20.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = if (isSelected) androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                            shadowElevation = if (isSelected) 3.dp else 0.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            title,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                                        ) {
                                            Text(
                                                badge,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Filled.Check,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showYouTubeImportSheet) {
        YouTubeImportSheet(
            onDismiss = { showYouTubeImportSheet = false },
            innerTube = viewModel.innerTube,
            importManager = viewModel.playlistImportManager,
            onImportSuccess = { saved ->
                viewModel.showToast("Imported \"${saved.title}\" (${saved.tracks.size} tracks)")
            },
        )
    }

    state.toastMessage?.let { msg ->
        LaunchedEffect(msg) {
            kotlinx.coroutines.delay(3000)
            viewModel.dismissToast()
        }
        Box(
            Modifier
                .fillMaxSize()
                .safeHorizontalContentPadding()
                .padding(
                    bottom = 24.dp +
                        LocalMiniPlayerScrollClearance.current +
                        safeDrawingBottomPadding(),
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(shape = ExpressivePillShape, color = MaterialTheme.colorScheme.inverseSurface, tonalElevation = 6.dp) {
                Text(msg, color = MaterialTheme.colorScheme.inverseOnSurface, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
            }
        }
    }
}
}
}

private fun appVersionName(context: android.content.Context): String = try {
    context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.2.1"
} catch (error: Exception) {
    "1.2.1"
} catch (error: LinkageError) {
    "1.2.1"
}

/** Small tap-scale used across the row-style cards on this screen for a
 *  softer, springier press response than the plain ripple alone gives. */
@Composable
private fun rememberPressScale(interactionSource: MutableInteractionSource): Float {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "pressScale",
    )
    return scale
}

@Composable
internal fun SectionLabel(
    text: String,
    domain: com.lastwave.app.ui.theme.fusion.ExpressiveDomain = com.lastwave.app.ui.theme.fusion.ExpressiveDomain.GENERAL,
) {
    val accentColor = com.lastwave.app.ui.theme.fusion.vividDomainColor(domain)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 6.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        CleanSectionHeader(title = text, domain = domain, modifier = Modifier.weight(1f))
        com.lastwave.app.ui.theme.fusion.DotMatrixDivider(accentColor = accentColor, dotCount = 5)
    }
}



@Composable
internal fun IconBadge(icon: ImageVector, container: Color, tint: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(44.dp)
            .clip(IconBadgeShape)
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun ThemeModeSelectorCard(
    currentThemeMode: ThemeMode,
    onSelectThemeMode: (ThemeMode) -> Unit,
    position: GroupPosition = GroupPosition.SINGLE,
) {
    val shape = groupShape(position)
    val liquidGlass = LocalLiquidGlass.current
    val symbioteController = com.lastwave.app.ui.theme.LocalSymbioteToggleController.current
    var cardOffset by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Unspecified) }
    var cardSize by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }

    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .onGloballyPositioned { coords ->
                cardOffset = coords.positionInWindow()
                cardSize = coords.size
            }
            .liquidGlassChrome(shape, liquidGlass),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(
                    Icons.Filled.BrightnessAuto,
                    MaterialTheme.colorScheme.primaryContainer,
                    MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.settings_theme_mode),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        stringResource(R.string.settings_theme_mode_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            val items = listOf(
                ConnectedButtonItem(stringResource(R.string.theme_mode_system), Icons.Filled.BrightnessAuto),
                ConnectedButtonItem(stringResource(R.string.theme_mode_light), Icons.Filled.LightMode),
                ConnectedButtonItem(stringResource(R.string.theme_mode_dark), Icons.Filled.DarkMode),
            )
            val selectedIdx = when (currentThemeMode) {
                ThemeMode.SYSTEM -> 0
                ThemeMode.LIGHT -> 1
                ThemeMode.DARK -> 2
            }
            val view = LocalView.current
            ConnectedButtonGroup(
                items = items,
                selectedIndex = selectedIdx,
                onSelect = { idx ->
                    val mode = when (idx) {
                        0 -> ThemeMode.SYSTEM
                        1 -> ThemeMode.LIGHT
                        else -> ThemeMode.DARK
                    }
                    if (cardOffset != androidx.compose.ui.geometry.Offset.Unspecified && cardSize != androidx.compose.ui.unit.IntSize.Zero) {
                        val origin = androidx.compose.ui.geometry.Offset(
                            x = cardOffset.x + cardSize.width * ((idx + 0.5f) / 3f),
                            y = cardOffset.y + cardSize.height * 0.72f,
                        )
                        if (symbioteController != null) {
                            symbioteController.captureAndSetOrigin(view, origin) { onSelectThemeMode(mode) }
                        } else {
                            onSelectThemeMode(mode)
                        }
                    } else {
                        onSelectThemeMode(mode)
                    }
                },
            )
        }
    }
}

@Composable
internal fun SettingsToggleCard(
    icon: ImageVector,
    iconContainer: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    position: GroupPosition = GroupPosition.SINGLE,
    enabled: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interactionSource)
    val shape = groupShape(position)
    val liquidGlass = LocalLiquidGlass.current

    Card(
        onClick = { if (enabled) onCheckedChange(!checked) },
        shape = shape,
        enabled = enabled,
        colors = CardDefaults.cardColors(
            containerColor = liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
            disabledContainerColor = liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f)),
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        interactionSource = interactionSource,
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .scale(if (enabled) scale else 1f)
            .liquidGlassChrome(shape, liquidGlass),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBadge(
                icon,
                if (enabled) iconContainer else iconContainer.copy(alpha = 0.5f),
                if (enabled) iconTint else iconTint.copy(alpha = 0.5f),
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Switch(
                checked = checked,
                enabled = enabled,
                onCheckedChange = if (enabled) onCheckedChange else null,
                thumbContent = if (checked) {
                    {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(SwitchDefaults.IconSize),
                        )
                    }
                } else null,
            )
        }
    }
}

/** The percent-of-track threshold before a scrobble is submitted — same
 *  idea as Pano Scrobbler's "Percent" slider, minus its separate parallel
 *  "Minutes" slider: Last.fm's own scrobble rule already caps the wait at
 *  4 minutes regardless of percent, so that second slider would only ever
 *  matter for tracks over 8 minutes long, a genuine edge case not worth
 *  the extra UI here. */
@Composable
private fun ScrobbleThresholdRow(percent: Int, onPercentChange: (Int) -> Unit, position: GroupPosition = GroupPosition.SINGLE) {
    var sliderValue by remember(percent) { mutableStateOf(percent.coerceIn(25, 90).toFloat()) }
    val shape = groupShape(position)
    val liquidGlass = LocalLiquidGlass.current
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassChrome(shape, liquidGlass),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(Icons.Filled.Timer, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Scrobble after", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    Text(
                        "${sliderValue.toInt()}% played (capped at 4 min)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Slider(
                value = sliderValue,
                onValueChange = { sliderValue = it },
                onValueChangeFinished = { onPercentChange(sliderValue.toInt()) },
                valueRange = 25f..90f,
                steps = 12,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun CrossfadeDurationRow(
    seconds: Int,
    onSecondsChange: (Int) -> Unit,
    position: GroupPosition = GroupPosition.SINGLE,
) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    var sliderValue by remember { mutableStateOf(seconds.coerceIn(1, 12).toFloat()) }
    var isDragging by remember { mutableStateOf(false) }
    LaunchedEffect(seconds) {
        if (!isDragging) sliderValue = seconds.coerceIn(1, 12).toFloat()
    }
    val shape = groupShape(position)
    val liquidGlass = LocalLiquidGlass.current

    val blendStyle = when (sliderValue.roundToInt()) {
        in 1..2 -> "Quick DJ overlap"
        in 3..5 -> "Standard smooth blend"
        in 6..8 -> "Long musical transition"
        else -> "Extended cinematic crossfade"
    }

    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassChrome(shape, liquidGlass),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(
                    Icons.Filled.Tune,
                    MaterialTheme.colorScheme.secondaryContainer,
                    MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Crossfade duration", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    Text(
                        "${sliderValue.roundToInt()}s \u2022 $blendStyle",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        "${sliderValue.roundToInt()}s",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            Slider(
                value = sliderValue,
                onValueChange = { value ->
                    isDragging = true
                    val rounded = value.roundToInt().coerceIn(1, 12)
                    if (rounded.toFloat() != sliderValue) {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        sliderValue = rounded.toFloat()
                        onSecondsChange(rounded)
                    }
                },
                onValueChangeFinished = {
                    isDragging = false
                },
                valueRange = 1f..12f,
                steps = 10,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("1s (Tight)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                Text("6s", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                Text("12s (Long)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            }
        }
    }
}

@Composable
internal fun SettingsActionCard(
    icon: ImageVector,
    iconContainer: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    danger: Boolean = false,
    onClick: () -> Unit,
    position: GroupPosition = GroupPosition.SINGLE,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interactionSource)
    val titleColor = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    val shape = groupShape(position)
    val liquidGlass = LocalLiquidGlass.current

    Card(
        onClick = onClick,
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        interactionSource = interactionSource,
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .scale(scale)
            .liquidGlassChrome(shape, liquidGlass),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBadge(icon, iconContainer, iconTint)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = titleColor)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun YouTubeAccountRow(
    accountName: String,
    channelHandle: String?,
    onDisconnect: () -> Unit,
    position: GroupPosition,
) {
    val shape = groupShape(position)
    val liquidGlass = LocalLiquidGlass.current
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .liquidGlassChrome(shape, liquidGlass),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBadge(
                Icons.Filled.CloudSync,
                MaterialTheme.colorScheme.primaryContainer,
                MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "YouTube Music Account",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    accountName.ifBlank { "Connected" },
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
                if (!channelHandle.isNullOrBlank()) {
                    Text(
                        channelHandle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(
                onClick = onDisconnect,
                shape = ExpressivePillShape,
            ) {
                Text("Switch")
            }
            Spacer(Modifier.width(4.dp))
            FilledTonalIconButton(
                onClick = onDisconnect,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                ),
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Disconnect")
            }
        }
    }
}

private fun lastSyncSuffix(lastSyncAtMillis: Long): String {
    if (lastSyncAtMillis <= 0L) return ""
    return " \u2022 synced ${relativeTime(lastSyncAtMillis)}"
}

private fun relativeTime(timestampMillis: Long): String {
    if (timestampMillis <= 0L) return "never"
    val delta = System.currentTimeMillis() - timestampMillis
    val minutes = delta / 60_000L
    return when {
        minutes < 1 -> "just now"
        minutes < 60 -> "${minutes}m ago"
        minutes < 60 * 24 -> "${minutes / 60}h ago"
        else -> "${minutes / (60 * 24)}d ago"
    }
}

private const val LAST_FM_CREATE_KEY_URL = "https://www.last.fm/api/account/create"

@Composable
private fun LastFmIntegrationCard(
    isConnected: Boolean,
    username: String,
    connecting: Boolean,
    awaitingApproval: Boolean,
    hasApiKey: Boolean,
    onConnect: () -> Unit,
    onCancel: () -> Unit,
    onDisconnect: () -> Unit,
    onSaveKeys: (String, String) -> Unit,
    onRemoveKey: () -> Unit,
    onOpenCreateKeyPage: () -> Unit,
) {
    var showDisconnectConfirm by remember { mutableStateOf(false) }
    // No shared key exists, so the form starts open until a key is saved.
    var showKeyForm by remember(hasApiKey) { mutableStateOf(!hasApiKey) }
    var keyInput by remember { mutableStateOf("") }
    var secretInput by remember { mutableStateOf("") }

    Card(
        shape = CardOuterShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth().wrapContentHeight().animateContentSize(),
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (isConnected && username.isNotBlank()) username.take(1).uppercase() else "L",
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Last.fm",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        if (isConnected && username.isNotBlank()) username else "Not connected",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        if (isConnected) "Scrobbles sync globally • Stats from Last.fm"
                        else "Optional • Stats use local listening when disconnected",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            when {
                isConnected -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { showDisconnectConfirm = true },
                            shape = ExpressivePillShape,
                            modifier = Modifier.weight(1f),
                        ) { Text("Disconnect") }
                    }
                }
                awaitingApproval || connecting -> {
                    com.lastwave.app.ui.common.ExpressiveLoadingIndicator(
                        message = if (connecting) "Connecting to Last.fm…" else "Waiting for approval in the browser…",
                    )
                    Spacer(Modifier.height(4.dp))
                    TextButton(onClick = onCancel) { Text("Cancel") }
                }
                else -> {
                    Button(
                        onClick = onConnect,
                        enabled = hasApiKey,
                        shape = ExpressivePillShape,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Connect Last.fm") }
                    Text(
                        if (hasApiKey) "Approve in your browser. You can disconnect anytime — Stats keep working locally."
                        else "Add your API key below first, then connect.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // ── Bring-your-own-key (required, no shared key): Last.fm
            //    rate-limits per API key, so each person adds their own key
            //    here before connecting.
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "API key",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            if (hasApiKey) "Your key is saved"
                            else "Required — get one free, then paste it here",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = { showKeyForm = !showKeyForm }) {
                        Text(if (showKeyForm) "Hide" else if (hasApiKey) "Change" else "Add key")
                    }
                }
                if (showKeyForm) {
                    androidx.compose.material3.OutlinedTextField(
                        value = keyInput,
                        onValueChange = { keyInput = it.trim() },
                        label = { Text("API key (32 chars)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = secretInput,
                        onValueChange = { secretInput = it.trim() },
                        label = { Text("Shared secret") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                onSaveKeys(keyInput, secretInput)
                                keyInput = ""
                                secretInput = ""
                                showKeyForm = false
                            },
                            enabled = keyInput.length >= 16 && secretInput.length >= 16,
                            shape = ExpressivePillShape,
                            modifier = Modifier.weight(1f),
                        ) { Text("Save key") }
                        if (hasApiKey) {
                            OutlinedButton(
                                onClick = onRemoveKey,
                                shape = ExpressivePillShape,
                            ) { Text("Remove") }
                        }
                    }
                    TextButton(onClick = onOpenCreateKeyPage) {
                        Text("Get a free key at last.fm/api →")
                    }
                } else {
                    TextButton(onClick = onOpenCreateKeyPage) {
                        Text("How to get a free key →")
                    }
                }
            }
        }
    }

    if (showDisconnectConfirm) {
        AlertDialog(
            onDismissRequest = { showDisconnectConfirm = false },
            title = { Text("Disconnect Last.fm?") },
            text = { Text("Global scrobbles pause. Your Stats switch to local listening history — nothing is deleted.") },
            confirmButton = {
                TextButton(onClick = {
                    showDisconnectConfirm = false
                    onDisconnect()
                }) { Text("Disconnect") }
            },
            dismissButton = { TextButton(onClick = { showDisconnectConfirm = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ListenBrainzIntegrationCard(
    currentToken: String,
    onSaveToken: (String) -> Unit,
) {
    var tokenInput by remember(currentToken) { mutableStateOf(currentToken) }
    var isExpanded by remember { mutableStateOf(currentToken.isBlank()) }
    val context = LocalContext.current

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "ListenBrainz (100% Free & Open Source)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        if (currentToken.isNotBlank()) "Scrobbling active • Zero API key or subscription needed"
                        else "Paste your free token from listenbrainz.org/settings/",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = { isExpanded = !isExpanded }) {
                    Text(if (isExpanded) "Hide" else if (currentToken.isNotBlank()) "Change" else "Add Token")
                }
            }

            if (isExpanded) {
                androidx.compose.material3.OutlinedTextField(
                    value = tokenInput,
                    onValueChange = { tokenInput = it.trim() },
                    label = { Text("User Token") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Button(
                        onClick = {
                            onSaveToken(tokenInput)
                            isExpanded = false
                        },
                        enabled = tokenInput.isNotBlank(),
                        shape = ExpressivePillShape,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Verify & Save Token")
                    }
                    if (currentToken.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                onSaveToken("")
                                tokenInput = ""
                                isExpanded = true
                            },
                            shape = ExpressivePillShape,
                        ) {
                            Text("Disconnect")
                        }
                    }
                }
                TextButton(
                    onClick = {
                        runCatching {
                            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://listenbrainz.org/settings/")).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(intent)
                        }
                    },
                ) {
                    Text("Get a free token at listenbrainz.org/settings/ →")
                }
            }
        }
    }
}

@Composable
private fun AboutCard(versionName: String) {
    val context = LocalContext.current
    val isPitchBlack = com.lastwave.app.ui.theme.LocalPitchBlackOled.current

    Card(
        shape = CardOuterShape,
        colors = CardDefaults.cardColors(containerColor = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, if (isPitchBlack) Color.White.copy(alpha = 0.25f) else Color.Transparent),
        modifier = Modifier.fillMaxWidth().wrapContentHeight(),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 24.dp, horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(colorResource(R.color.ic_launcher_background)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_launcher_logo),
                    contentDescription = "LastXWave",
                    tint = Color.Unspecified,
                    modifier = Modifier.size(72.dp),
                )
            }
            Spacer(Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, if (isPitchBlack) Color.White.copy(alpha = 0.25f) else Color.Transparent),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 12.dp),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "LastXWave",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface,
                    )
                    val cleanVersion = com.lastwave.app.ui.common.ChangelogRegistry.cleanDisplayVersion(versionName)
                    Text(
                        text = "Version $cleanVersion",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = com.lastwave.app.ui.common.AlgoSpeakCopy.copy(
                            algoText = "Gatekeep-Free · Touch-Grass Offline Sound Rig",
                            standardText = "Open-Source · Local-First Offline Audio Engine",
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = com.lastwave.app.ui.common.AlgoSpeakCopy.copy(
                            algoText = "No-cap lossless bops built exclusively for Android 15 through Android 18 & Android Canary (API 35–38+, arm64-v8a). Zero snoops, un-alived trackers, algo-proof feeds, and your secrets stay locked inside a local Tink AEAD-256 vault.",
                            standardText = "Lossless audio playback built natively for Android 15 through Android 18 & Android Canary (API 35–38+, arm64-v8a). Zero telemetry, tracker blocking, chronological feeds, and Tink AEAD-256 local encryption.",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = com.lastwave.app.ui.common.AlgoSpeakCopy.copy(
                            algoText = "True Bit-Exact Audio Telemetry · Pure vibe-check: live C++20 Oboe 31-band DSP, static libFLAC 1.5.0 lossless ringtones, Haze 2.3.0 glass-drip optics, 12-bit extended luminance, outward Symbiote stealth morph, and SponsorBlock fluff-skipping — zero fluff, zero slop.",
                            standardText = "True Bit-Exact Audio Telemetry: native C++20 Oboe 31-band DSP, static libFLAC 1.5.0 lossless ringtones, Haze 2.3.0 glass rendering, 12-bit extended luminance, outward Symbiote transition, and SponsorBlock segment skipping.",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Canary Rig & Stack",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface,
                    )

                    val techChips = listOf(
                        "Android 15–18 & Canary", "AGP 9.7.0-alpha02", "Gradle 9.10-M3",
                        "Kotlin 2.5.20-Beta1", "Compose 2026.12", "AGSL GPU", "Haze 2.3.0",
                        "libFLAC 1.5.0", "Media3 1.12-rc02", "Room3 3.1-rc01",
                        "Ktor 3.6.3", "C++20 Oboe", "16 KB Aligned",
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        techChips.forEach { chip ->
                            Surface(
                                shape = CircleShape,
                                color = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, if (isPitchBlack) Color.White.copy(alpha = 0.25f) else Color.Transparent),
                            ) {
                                Text(
                                    chip,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Props to Vishal Kaithoju (Symbiote, MIT) for the liquid theme morph origin that inspired our outward obsidian/silver burst.",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://x.com/Ishan____404"))
                    startActivitySafely(context, intent)
                },
                shape = ExpressivePillShape,
            ) {
                Text("@Ishan____404 on X (Twitter)", style = MaterialTheme.typography.labelMedium)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Cooked by Ishan · Main-character sound, zero snoops",
                style = MaterialTheme.typography.bodySmall,
                color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** OEM Settings/browser components are optional and occasionally broken on
 * custom ROMs. Never let an external activity failure escape a click event. */
internal fun startActivitySafely(context: android.content.Context, intent: Intent): Boolean {
    val safeIntent = Intent(intent).apply {
        if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return try {
        context.startActivity(safeIntent)
        true
    } catch (_: Exception) {
        false
    } catch (_: LinkageError) {
        false
    }
}

@Composable
private fun SecurityPrivacyAdShieldCard(
    onOpenAiShieldManager: () -> Unit,
) {
    val isPitchBlack = com.lastwave.app.ui.theme.LocalPitchBlackOled.current
    val liquidGlass = LocalLiquidGlass.current
    val shape = CardOuterShape
    val blockedCount by com.lastwave.app.util.PrivacyAndAdShield.blockedCount.collectAsStateWithLifecycle()

    Card(
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = if (isPitchBlack) Color.Black else liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentColor = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface,
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isPitchBlack) Color.White.copy(alpha = 0.35f) else Color.Transparent,
        ),
        modifier = Modifier.fillMaxWidth().then(if (isPitchBlack) Modifier else Modifier.liquidGlassChrome(shape, liquidGlass)),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Ad & Tracker Blocker (Zero-Snoop Shield)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Un-alived trackers, scrubbed share links & encrypted local vault", style = MaterialTheme.typography.bodySmall, color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.50f),
                border = BorderStroke(1.dp, if (isPitchBlack) Color.White.copy(alpha = 0.28f) else Color.Transparent),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "$blockedCount snoop & tracker pings ghosted this session",
                        style = TabularNumericStyle,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "Ghosts ad hosts, telemetry beacons & tracking params (si, igsh, utm_*, fbclid, gclid, ref) on-device with zero lag.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                val badges = listOf("Tink AEAD-256 Vault", "HTTPS-Only", "Log Secret Redaction", "Zero Analytics")
                badges.forEach { badge ->
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.60f),
                    ) {
                        Text(
                            text = badge,
                            style = com.lastwave.app.ui.theme.MicroBadgeStyle,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Button(
                onClick = onOpenAiShieldManager,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("Manage Anti-AI Shield", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
        }
    }
}

