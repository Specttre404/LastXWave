package com.specttre404.lastxwave.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.specttre404.lastxwave.data.local.MiscSettings
import com.specttre404.lastxwave.data.local.BitPerfectRoutingMode
import com.specttre404.lastxwave.ui.theme.LocalReduceTransparency
import com.specttre404.lastxwave.ui.common.SegmentPosition
import com.specttre404.lastxwave.ui.common.rememberMagneticSegmentShape
import com.specttre404.lastxwave.ui.theme.fusion.expressivePressScale
import com.specttre404.lastxwave.ui.theme.TabularNumericStyle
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
import com.specttre404.lastxwave.util.PowerTweaksHelper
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
import com.specttre404.lastxwave.data.local.LyricsAnimation
import com.specttre404.lastxwave.data.local.LyricsUiVersion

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
import com.specttre404.lastxwave.data.local.AppLanguage
import com.specttre404.lastxwave.data.local.nativeDisplayName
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
import com.specttre404.lastxwave.ui.theme.fusion.LocalLiquidGlass
import com.specttre404.lastxwave.ui.theme.fusion.LocalLiquidGlassOverlayBackdrop
import com.specttre404.lastxwave.ui.theme.fusion.LiquidGlassPreset
import com.specttre404.lastxwave.ui.theme.fusion.liquidGlassContainerColor
import com.specttre404.lastxwave.ui.theme.fusion.LiquidGlassSurface
import com.specttre404.lastxwave.ui.theme.fusion.liquidGlassChrome
import com.specttre404.lastxwave.ui.player.LocalMiniPlayerScrollClearance
import com.specttre404.lastxwave.R
import com.specttre404.lastxwave.data.local.AccentMode
import com.specttre404.lastxwave.data.local.ThemeMode
import com.specttre404.lastxwave.data.local.EQ_BAND_FREQS_HZ
import com.specttre404.lastxwave.data.local.EQ_MAX_GAIN_DB
import com.specttre404.lastxwave.data.local.EqualizerPresets
import com.specttre404.lastxwave.data.local.EqualizerSettings
import com.specttre404.lastxwave.data.local.eqBandLabel
import com.specttre404.lastxwave.ui.common.ConnectedButtonGroup
import com.specttre404.lastxwave.ui.common.ConnectedButtonItem
import com.specttre404.lastxwave.ui.common.ExpressiveHeader
import com.specttre404.lastxwave.ui.common.safeDrawingBottomPadding
import com.specttre404.lastxwave.ui.common.safeHorizontalContentPadding
import com.specttre404.lastxwave.ui.common.adaptiveContentWidth
import com.specttre404.lastxwave.ui.theme.ExpressivePillShape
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
    AccentPreset("Prism Amethyst", "#9D4EDD"),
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
    playerViewModel: com.specttre404.lastxwave.ui.player.PlayerViewModel = hiltViewModel(),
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
    var showThemeParkSheet by remember { mutableStateOf(false) }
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

    val isPitchBlackSettings = com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isPitchBlackSettings) Color.Black else MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (!isPitchBlackSettings) {
            com.specttre404.lastxwave.ui.theme.fusion.HarmoniousPrismAppAmbientLayer(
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
                        settingsIntegrationsPageItems(
                            viewModel = viewModel,
                            session = session,
                            misc = misc,
                            downloadCount = downloadCount,
                            downloadTotalBytes = downloadTotalBytes,
                            ytConnection = ytConnection,
                            ytSyncEnabled = ytSyncEnabled,
                            ytHistorySyncEnabled = ytHistorySyncEnabled,
                            ytSyncState = ytSyncState,
                            ytLastSyncAt = ytLastSyncAt,
                            syncedPlaylistIds = syncedPlaylistIds,
                            allPlaylists = allPlaylists,
                            ytAccountPlaylists = ytAccountPlaylists,
                            hiddenYtLibraryPlaylistIds = hiddenYtLibraryPlaylistIds,
                            onOpenDownloads = onOpenDownloads,
                            onOpenYouTubeImport = onOpenYouTubeImport,
                            onOpenYouTubeLogin = onOpenYouTubeLogin,
                            onShowYtDisconnectConfirm = { showYtDisconnectConfirm = true },
                            onShowSyncPlaylistsSheet = { showSyncPlaylistsSheet = true },
                            onShowYtLibraryVisibilitySheet = { showYtLibraryVisibilitySheet = true },
                        )
            }

            if (page == 2) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    com.specttre404.lastxwave.ui.theme.fusion.ExpressiveTonalCard(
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
                                com.specttre404.lastxwave.ui.theme.fusion.Depth25DIconBadge(
                                    icon = Icons.Filled.Palette,
                                    domain = com.specttre404.lastxwave.ui.theme.fusion.ExpressiveDomain.APPEARANCE,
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

                    com.specttre404.lastxwave.ui.theme.fusion.ExpressiveTonalCard(
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setPitchBlackMonochrome(!misc.pitchBlackMonochrome) },
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                com.specttre404.lastxwave.ui.theme.fusion.Depth25DIconBadge(
                                    icon = Icons.Filled.Nightlight,
                                    domain = com.specttre404.lastxwave.ui.theme.fusion.ExpressiveDomain.APPEARANCE,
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
                    SectionLabel(stringResource(R.string.settings_section_appearance), domain = com.specttre404.lastxwave.ui.theme.fusion.ExpressiveDomain.APPEARANCE)
                    SettingsGroup(rowCount = 3) { index, position ->
                        when (index) {
                            0 -> ThemeModeSelectorCard(
                                currentThemeMode = theme.themeMode,
                                onSelectThemeMode = viewModel::setThemeMode,
                                position = position,
                            )
                            1 -> SettingsActionCard(
                                icon = Icons.Filled.Palette,
                                iconContainer = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                title = "Harmonious Prism Theme Park",
                                subtitle = "${theme.surfaceTone.algoLabel} • ${theme.materialPreset.algoLabel} • Mono=${if (theme.prismMonochrome) "ON" else "OFF"} • Dots=${if (theme.dotMatrixEnabled) "ON" else "OFF"}",
                                onClick = { showThemeParkSheet = true },
                                position = position,
                            )
                            else -> SettingsActionCard(
                                icon = Icons.Filled.Dashboard,
                                iconContainer = MaterialTheme.colorScheme.secondaryContainer,
                                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                title = "UI Density Scale",
                                subtitle = "${com.specttre404.lastxwave.ui.theme.UiDensityPreset.nearestTo(misc.uiScaleFactor).algoLabel} • ${"%.2f".format(misc.uiScaleFactor)}× calibrated",
                                onClick = {
                                    val presets = com.specttre404.lastxwave.ui.theme.UiDensityPreset.entries
                                    val current = com.specttre404.lastxwave.ui.theme.UiDensityPreset.nearestTo(misc.uiScaleFactor)
                                    val next = presets[(current.ordinal + 1) % presets.size]
                                    viewModel.setUiScaleFactor(next.scale)
                                },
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
                )
            }

            item {
                PrismOpticsCustomizationCard(
                    misc = misc,
                    viewModel = viewModel,
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel("Optics", domain = com.specttre404.lastxwave.ui.theme.fusion.ExpressiveDomain.APPEARANCE)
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
                val globalBlockedSlopCount by com.specttre404.lastxwave.data.filter.AiMusicShield.blockedSlopCount.collectAsStateWithLifecycle()
                val displayBlocked = maxOf(sessionBlockedCount, globalBlockedSlopCount)

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SectionLabel("Anti-AI Music Shield", domain = com.specttre404.lastxwave.ui.theme.fusion.ExpressiveDomain.AUDIO)
                        com.specttre404.lastxwave.ui.common.RollingMetricBadge(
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
                com.specttre404.lastxwave.ui.theme.fusion.ExpressiveTonalCard {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        CleanSectionHeader(title = "Interface", subtitle = "Display and control layout options", domain = com.specttre404.lastxwave.ui.theme.fusion.ExpressiveDomain.POWER_TWEAKS)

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
                            com.specttre404.lastxwave.util.ListCoverSize.COMPACT,
                            com.specttre404.lastxwave.util.ListCoverSize.STANDARD,
                            com.specttre404.lastxwave.util.ListCoverSize.LARGE,
                        )
                        com.specttre404.lastxwave.ui.theme.fusion.ExpressiveConnectedButtonGroup(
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

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Keep Screen Awake in Player", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Hold display lit while Full Player or Lyrics are open", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = misc.keepScreenOnInPlayer,
                                onCheckedChange = viewModel::setKeepScreenOnInPlayer,
                            )
                        }

                        Text("Double-Tap Art Skip Step", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        val seekSteps = listOf(5, 10, 15, 30)
                        com.specttre404.lastxwave.ui.theme.fusion.ExpressiveConnectedButtonGroup(
                            items = seekSteps.map { "${it}s" to (misc.doubleTapSeekSeconds == it) },
                            onSelect = { idx -> viewModel.setDoubleTapSeekSeconds(seekSteps[idx]) },
                        )

                        Text("Swipe-Down Dismiss Vibe", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        val sensOptions = listOf("snappy" to "Snappy", "balanced" to "Balanced", "relaxed" to "Relaxed")
                        com.specttre404.lastxwave.ui.theme.fusion.ExpressiveConnectedButtonGroup(
                            items = sensOptions.map { (id, lbl) -> lbl to (misc.playerDismissSensitivity == id) },
                            onSelect = { idx -> viewModel.setPlayerDismissSensitivity(sensOptions[idx].first) },
                        )

                        Text("Track Row Left Swipe", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        val swipeActions = com.specttre404.lastxwave.ui.common.TrackSwipeAction.entries
                        com.specttre404.lastxwave.ui.theme.fusion.ExpressiveConnectedButtonGroup(
                            items = swipeActions.map { it.label to (misc.trackSwipeLeftAction == it.id) },
                            onSelect = { idx -> viewModel.setTrackSwipeLeftAction(swipeActions[idx]) },
                        )

                        Text("Track Row Right Swipe", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        com.specttre404.lastxwave.ui.theme.fusion.ExpressiveConnectedButtonGroup(
                            items = swipeActions.map { it.label to (misc.trackSwipeRightAction == it.id) },
                            onSelect = { idx -> viewModel.setTrackSwipeRightAction(swipeActions[idx]) },
                        )
                    }
                }
            }



            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel("Player & Lyrics Visuals", domain = com.specttre404.lastxwave.ui.theme.fusion.ExpressiveDomain.APPEARANCE)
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
                    SectionLabel("Sound Engine & Equalizer", domain = com.specttre404.lastxwave.ui.theme.fusion.ExpressiveDomain.AUDIO)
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
                    activePresetId = misc.convolutionPresetId,
                    preDelayMs = misc.convolutionPreDelayMs,
                    onSelectPreset = viewModel::applyConvolutionPreset,
                    onSelectFile = { irPickerLauncher.launch("audio/*") },
                    onWetChange = viewModel::setConvolutionWetLevel,
                    onPreDelayChange = viewModel::setConvolutionPreDelayMs,
                    player = com.specttre404.lastxwave.ui.player.LocalMusicPlayer.current,
                    onClearIr = viewModel::clearImpulseResponse,
                )
            }

            item {
                ProAudioRigStudioCard(
                    misc = misc,
                    viewModel = viewModel,
                )
            }

            item {
                StereoChannelRigCard(
                    balance = misc.stereoBalance,
                    monoDownmix = misc.monoDownmix,
                    channelSwap = misc.channelSwap,
                    phaseInvert = misc.phaseInvert,
                    onUpdate = { bal, mono, swap, inv ->
                        viewModel.setStereoChannelControls(bal, mono, swap, inv)
                    },
                )
            }

            item {
                AnalogDynamicsRigCard(
                    nightEnabled = misc.nightCompressorEnabled,
                    nightStrength = misc.nightCompressorStrength,
                    tubeWarmth = misc.tubeWarmthAmount,
                    subBassHarmonics = misc.subBassHarmonicsAmount,
                    onUpdate = { nightOn, nightStr, tube, sub ->
                        viewModel.setAnalogDynamics(nightOn, nightStr, tube, sub)
                    },
                )
            }

            item {
                val dspPlayer = com.specttre404.lastxwave.ui.player.LocalMusicPlayer.current
                val dspState by dspPlayer.state.collectAsStateWithLifecycle()
                VarispeedAndCrossfadeCard(
                    vinylVarispeedLock = misc.vinylVarispeedLock,
                    currentSpeed = dspState.speed,
                    crossfadeSec = misc.crossfadeDurationSec,
                    crossfadeCurve = com.specttre404.lastxwave.playback.CrossfadeCurve.fromId(misc.crossfadeCurve),
                    keepAlbumGapless = misc.keepAlbumTracksGapless,
                    microFadeMs = misc.microFadeMs,
                    onToggleVarispeed = viewModel::setVinylVarispeedLock,
                    onCrossfadeSecChange = viewModel::setCrossfadeDurationSec,
                    onCrossfadeCurveChange = viewModel::setCrossfadeCurve,
                    onToggleAlbumGapless = viewModel::setKeepAlbumTracksGapless,
                    onMicroFadeMsChange = viewModel::setMicroFadeMs,
                )
            }

            item {
                SystemAndRadioDeckCard(
                    doubleTapAction = com.specttre404.lastxwave.playback.MediaButtonAction.fromId(misc.mediaButtonDoubleTapAction),
                    tripleTapAction = com.specttre404.lastxwave.playback.MediaButtonAction.fromId(misc.mediaButtonTripleTapAction),
                    autoQueueInfiniteRadio = misc.autoQueueInfiniteRadio,
                    radioDiscoveryBias = com.specttre404.lastxwave.playback.RadioDiscoveryBias.fromId(misc.radioDiscoveryBias),
                    showDualLanguageLyrics = misc.showDualLanguageLyrics,
                    onSelectDoubleTap = viewModel::setMediaButtonDoubleTapAction,
                    onSelectTripleTap = viewModel::setMediaButtonTripleTapAction,
                    onToggleInfiniteRadio = viewModel::setAutoQueueInfiniteRadio,
                    onSelectRadioBias = viewModel::setRadioDiscoveryBias,
                    onToggleDualLanguageLyrics = viewModel::setShowDualLanguageLyrics,
                )
            }

            item {
                SovereignOfflineKillSwitchCard(
                    offlineLocked = misc.sovereignOfflineMode,
                    onToggleOffline = viewModel::setSovereignOfflineMode,
                )
            }

            item {
                val settingsCtx = androidx.compose.ui.platform.LocalContext.current
                EncryptedBackupVaultAndHygieneCard(
                    onDropEncryptedVault = { passChars ->
                        val payload = "{\"exportedAt\":${System.currentTimeMillis()},\"version\":\"2.8D\"}"
                        val result = runCatching {
                            val bytes = com.specttre404.lastxwave.security.EncryptedBackupVault.encryptPayload(payload, passChars)
                            val dir = java.io.File(settingsCtx.noBackupFilesDir, "backups").apply { mkdirs() }
                            val file = java.io.File(dir, "lastxwave-vault-${System.currentTimeMillis()}.lxw")
                            file.writeBytes(bytes)
                            file.name
                        }
                        android.widget.Toast.makeText(
                            settingsCtx,
                            result.fold(
                                onSuccess = { "Vault locked: $it" },
                                onFailure = { "Vault error: ${it.message ?: "failed"}" },
                            ),
                            android.widget.Toast.LENGTH_SHORT,
                        ).show()
                    },
                    onRestoreEncryptedVault = { _ -> },
                    onRunHygieneScan = {
                        val files = settingsCtx.cacheDir.listFiles().orEmpty().map { f ->
                            com.specttre404.lastxwave.data.local.HygieneDirFile(f.absolutePath, f.name, f.length())
                        }
                        com.specttre404.lastxwave.data.local.LibraryHygieneCleaner.scanLibraryHygiene(emptyList(), emptyList(), files)
                    },
                    onSweepClutter = { rep ->
                        var swept = 0
                        rep.orphanedTempFiles.forEach { o ->
                            if (runCatching { java.io.File(o.path).delete() }.getOrDefault(false)) swept++
                        }
                        android.widget.Toast.makeText(settingsCtx, "Swept $swept orphan files", android.widget.Toast.LENGTH_SHORT).show()
                    },
                )
            }

            item {
                val inspectorPlayer = com.specttre404.lastxwave.ui.player.LocalMusicPlayer.current
                var showSettingsSignalSheet by remember { mutableStateOf(false) }
                if (showSettingsSignalSheet) {
                    SignalPathInspectorSheet(
                        report = inspectorPlayer.inspectSignalPath(),
                        onDismiss = { showSettingsSignalSheet = false },
                    )
                }
                OutlinedButton(
                    onClick = { showSettingsSignalSheet = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Inspect Live Signal Path Rig")
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel(stringResource(R.string.settings_section_audio), domain = com.specttre404.lastxwave.ui.theme.fusion.ExpressiveDomain.AUDIO)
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
                            val parsed = com.specttre404.lastxwave.data.dsp.LiveprogScriptEngine.parse(text)
                            val gainDb = parsed.sliders.firstOrNull()?.defaultValue ?: 0f
                            viewModel.setLiveprogGainDb(gainDb)
                            viewModel.showToast("Loaded DSP Script: ${parsed.title} (${"%.1f".format(gainDb)} dB)")
                        }
                    },
                )
            }
            }

            if (page == 3) {
                        settingsSystemPageItems(
                            viewModel = viewModel,
                            state = state,
                            misc = misc,
                            scrobbler = scrobbler,
                            hasExternalApiKey = hasExternalApiKey,
                            externalApiTestStatus = externalApiTestStatus,
                            externalApiTestInProgress = externalApiTestInProgress,
                            cacheSizeText = cacheSizeText,
                            context = context,
                            scope = scope,
                            exportM3u8Launcher = exportM3u8Launcher,
                            exportCsvLauncher = exportCsvLauncher,
                            importCsvLauncher = importCsvLauncher,
                            csvPickerLauncher = csvPickerLauncher,
                            backupLauncher = backupLauncher,
                            restoreLauncher = restoreLauncher,
                            onOpenChooseApps = onOpenChooseApps,
                            onOpenExcludedSongs = onOpenExcludedSongs,
                            onOpenExternalImport = onOpenExternalImport,
                            onOpenNotificationAccessSettings = ::openNotificationAccessSettings,
                            onShowAiShieldManagerSheet = { showAiShieldManagerSheet = true },
                            onOpenFeatureRequest = { showFeatureRequestSheet = true },
                        )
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
        com.specttre404.lastxwave.ui.common.FeatureRequestSheet(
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
                        com.specttre404.lastxwave.ui.common.ExpressiveInlineLoadingIndicator(size = 18.dp)
                    } else {
                        Text("Enable")
                    }
                }
            },
            dismissButton = { TextButton(onClick = viewModel::dismissSessionKeyDialog) { Text("Bail") } },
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
            peqEnabled = misc.peqEnabled,
            peqProfile = remember(misc.peqProfileJson) { com.specttre404.lastxwave.data.audio.ParametricEqParser.decodeProfile(misc.peqProfileJson) },
            onTogglePeqEnabled = viewModel::setPeqEnabled,
            onUpdatePeqProfile = { viewModel.savePeqProfile(it, autoEnable = true) },
            onImportAutoEqTxt = viewModel::importAutoEqTxt,
            onResetPeq = viewModel::resetPeqProfile,
        )
    }

    if (showAutoEqSheet) SettingsAutoEqSheet(eq = eq, viewModel = viewModel, onDismiss = { showAutoEqSheet = false })

    if (showWebDavDialog) SettingsWebDavDialog(viewModel = viewModel, webDavMode = webDavMode, initialUrl = webDavUrl, initialUser = webDavUser, initialPass = webDavPass, initialKey = webDavKey, onDismiss = { showWebDavDialog = false })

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

    // -- Harmonious Prism 2027 Theme Park Sheet --
    if (showThemeParkSheet) {
        val themeVm: com.specttre404.lastxwave.ui.theme.ThemeViewModel = hiltViewModel()
        PrismThemeParkSheet(
            themeState = theme,
            themeViewModel = themeVm,
            onDismiss = { showThemeParkSheet = false },
        )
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
            onUnghostQuarantined = viewModel::unghostQuarantinedArtist,
            onClearQuarantine = viewModel::clearSlopQuarantine,
            onDismiss = { showAiShieldManagerSheet = false },
        )
    }

    if (showQualityDialog) SettingsQualitySheet(misc = misc, viewModel = viewModel, onDismiss = { showQualityDialog = false })

    if (showDownloadQualityDialog) SettingsDownloadQualitySheet(misc = misc, viewModel = viewModel, onDismiss = { showDownloadQualityDialog = false })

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

/** Small tap-scale used across the row-style cards on this screen for a
 *  softer, springier press response than the plain ripple alone gives. */
@Composable
internal fun rememberPressScale(interactionSource: MutableInteractionSource): Float {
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
    domain: com.specttre404.lastxwave.ui.theme.fusion.ExpressiveDomain = com.specttre404.lastxwave.ui.theme.fusion.ExpressiveDomain.GENERAL,
) {
    val accentColor = com.specttre404.lastxwave.ui.theme.fusion.vividDomainColor(domain)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 6.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        CleanSectionHeader(title = text, domain = domain, modifier = Modifier.weight(1f))
        com.specttre404.lastxwave.ui.theme.fusion.DotMatrixDivider(accentColor = accentColor, dotCount = 5)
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
    val symbioteController = com.specttre404.lastxwave.ui.theme.LocalSymbioteToggleController.current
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
                ConnectedButtonItem("System", Icons.Filled.BrightnessAuto),
                ConnectedButtonItem("Solar", Icons.Filled.BrightnessAuto),
                ConnectedButtonItem("Light", Icons.Filled.LightMode),
                ConnectedButtonItem("Charcoal", Icons.Filled.DarkMode),
                ConnectedButtonItem("OLED", Icons.Filled.Contrast),
            )
            val selectedIdx = when (currentThemeMode) {
                ThemeMode.SYSTEM -> 0
                ThemeMode.SOLAR_SCHEDULE -> 1
                ThemeMode.LIGHT -> 2
                ThemeMode.DARK -> 3
                ThemeMode.OBSIDIAN_OLED -> 4
            }
            val view = LocalView.current
            ConnectedButtonGroup(
                items = items,
                selectedIndex = selectedIdx,
                onSelect = { idx ->
                    val mode = when (idx) {
                        0 -> ThemeMode.SYSTEM
                        1 -> ThemeMode.SOLAR_SCHEDULE
                        2 -> ThemeMode.LIGHT
                        3 -> ThemeMode.DARK
                        else -> ThemeMode.OBSIDIAN_OLED
                    }
                    if (cardOffset != androidx.compose.ui.geometry.Offset.Unspecified && cardSize != androidx.compose.ui.unit.IntSize.Zero) {
                        val origin = androidx.compose.ui.geometry.Offset(
                            x = cardOffset.x + cardSize.width * ((idx + 0.5f) / 5f),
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



