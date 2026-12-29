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

import androidx.compose.foundation.lazy.LazyListScope

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
internal fun LazyListScope.settingsSystemPageItems(
    viewModel: SettingsViewModel,
    state: SettingsScreenState,
    misc: MiscSettings,
    scrobbler: com.lastwave.app.data.local.ScrobblerSettings,
    hasExternalApiKey: Boolean,
    externalApiTestStatus: String?,
    externalApiTestInProgress: Boolean,
    cacheSizeText: String,
    context: Context,
    scope: kotlinx.coroutines.CoroutineScope,
    exportM3u8Launcher: androidx.activity.compose.ManagedActivityResultLauncher<String, Uri?>,
    exportCsvLauncher: androidx.activity.compose.ManagedActivityResultLauncher<String, Uri?>,
    importCsvLauncher: androidx.activity.compose.ManagedActivityResultLauncher<String, Uri?>,
    csvPickerLauncher: androidx.activity.compose.ManagedActivityResultLauncher<Array<String>, Uri?>,
    backupLauncher: androidx.activity.compose.ManagedActivityResultLauncher<String, Uri?>,
    restoreLauncher: androidx.activity.compose.ManagedActivityResultLauncher<Array<String>, Uri?>,
    onOpenChooseApps: () -> Unit,
    onOpenExcludedSongs: () -> Unit,
    onOpenExternalImport: () -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    onShowAiShieldManagerSheet: () -> Unit,
    onOpenFeatureRequest: () -> Unit,
) {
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
                    vaultLockKeysEnabled = misc.vaultLockKeysEnabled,
                )
            }
            item {
                VaultBiometricLockCard(
                    vaultLockAppEnabled = misc.vaultLockAppEnabled,
                    vaultLockCratesEnabled = misc.vaultLockCratesEnabled,
                    vaultLockKeysEnabled = misc.vaultLockKeysEnabled,
                    onToggleAppLock = viewModel::setVaultLockAppEnabled,
                    onToggleCratesLock = viewModel::setVaultLockCratesEnabled,
                    onToggleKeysLock = viewModel::setVaultLockKeysEnabled,
                )
            }
            item {
                GhostSessionModeCard(
                    isGhostModeActive = misc.isIncognitoMode,
                    onToggleGhostMode = viewModel::setIncognitoMode,
                )
            }
            item {
                DohAndProxyRigCard(
                    dohProviderName = misc.dohProviderName,
                    customDohUrl = misc.customDohUrl,
                    proxyTypeId = misc.proxyType,
                    proxyHost = misc.proxyHost,
                    proxyPort = misc.proxyPort,
                    onSelectDohProvider = viewModel::setDohProvider,
                    onSaveCustomDohUrl = viewModel::setCustomDohUrl,
                    onSaveProxyConfig = viewModel::setProxyConfig,
                )
            }
            item {
                SponsorBlockCategoriesCard(
                    enabledCategories = misc.sponsorBlockEnabledCategories,
                    timeSavedMs = misc.sponsorBlockTimeSavedMs,
                    onToggleCategory = viewModel::toggleSponsorBlockCategory,
                    onResetTimeSaved = viewModel::resetSponsorBlockTimeSaved,
                )
            }
            item {
                SecurityPrivacyAdShieldCard(
                    onOpenAiShieldManager = { onShowAiShieldManagerSheet() },
                )
            }
            item {
                BlockedDomainsLogCard()
            }
            item {
                SlopQuarantineVaultCard(
                    onUnghostArtist = viewModel::unghostQuarantinedArtist,
                    onClearVault = viewModel::clearSlopQuarantine,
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
                val backupCtx = androidx.compose.ui.platform.LocalContext.current
                val lastBackupLabel = remember(misc.lastAutoBackupEpochMs) {
                    if (misc.lastAutoBackupEpochMs <= 0L) "Never backed up yet"
                    else java.text.SimpleDateFormat("MMM d, yyyy", java.util.Locale.US).format(java.util.Date(misc.lastAutoBackupEpochMs))
                }
                com.lastwave.app.ui.theme.fusion.ExpressiveTonalCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Weekly Auto-Backup & Smart Cache", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Weekly Local Auto-Backup", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text("Last run: $lastBackupLabel • Keeps newest ${misc.autoBackupRetentionCount} JSON snapshots", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = misc.autoBackupEnabled, onCheckedChange = viewModel::setAutoBackupEnabled)
                        }
                        OutlinedButton(
                            onClick = { viewModel.runAutoBackupNow(appVersionName(backupCtx)) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Run Auto-Backup Now")
                        }
                        Text("Audio Cache Quota (${misc.audioCacheQuotaMb} MB)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        val audioQuotas = listOf(256, 512, 1024, 2048, 4096)
                        com.lastwave.app.ui.theme.fusion.ExpressiveConnectedButtonGroup(
                            items = audioQuotas.map { (if (it >= 1024) "${it / 1024}GB" else "${it}MB") to (misc.audioCacheQuotaMb == it) },
                            onSelect = { idx -> viewModel.setAudioCacheQuotaMb(audioQuotas[idx]) },
                        )
                        Text("Artwork Cache Quota (${misc.artworkCacheQuotaMb} MB)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        val artQuotas = listOf(16, 32, 64, 128, 256)
                        com.lastwave.app.ui.theme.fusion.ExpressiveConnectedButtonGroup(
                            items = artQuotas.map { "${it}MB" to (misc.artworkCacheQuotaMb == it) },
                            onSelect = { idx -> viewModel.setArtworkCacheQuotaMb(artQuotas[idx]) },
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Clear Cache on App Exit", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text("Dumps idle stream cache when swiped out", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = misc.autoClearCacheOnExit, onCheckedChange = viewModel::setAutoClearCacheOnExit)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Wi-Fi-Only Next-Track Prefetch", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text("Saves cellular data while pre-loading next bops", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = misc.wifiOnlyPrefetch, onCheckedChange = viewModel::setWifiOnlyPrefetch)
                        }
                    }
                }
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
                                    if (enabled) onOpenNotificationAccessSettings()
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
    settingsAboutAndHealthItem(
        viewModel = viewModel,
        misc = misc,
        context = context,
        scope = scope,
        onOpenFeatureRequest = onOpenFeatureRequest,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun SettingsAutoEqSheet(
    eq: EqualizerSettings,
    viewModel: SettingsViewModel,
    onDismiss: () -> Unit,
) {
    var autoEqSearchQuery by remember { mutableStateOf("") }
    if (true) {
        ModalBottomSheet(
            onDismissRequest = { onDismiss() },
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
                                    onDismiss()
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
                                onDismiss()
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
}

@Composable
internal fun SettingsWebDavDialog(
    viewModel: SettingsViewModel,
    webDavMode: String,
    initialUrl: String,
    initialUser: String,
    initialPass: String,
    initialKey: String,
    onDismiss: () -> Unit,
) {
    var webDavUrl by remember { mutableStateOf(initialUrl) }
    var webDavUser by remember { mutableStateOf(initialUser) }
    var webDavPass by remember { mutableStateOf(initialPass) }
    var webDavKey by remember { mutableStateOf(initialKey) }
    if (true) {
        AlertDialog(
            onDismissRequest = { onDismiss() },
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
                    onDismiss()
                }) {
                    Text(if (webDavMode == "backup") "Start Backup" else "Start Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = { onDismiss() }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsPlayerStyleSheet(
    misc: MiscSettings,
    viewModel: SettingsViewModel,
    onDismiss: () -> Unit,
) {
    if (true) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
        ModalBottomSheet(
            onDismissRequest = { onDismiss() },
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
                            onDismiss()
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

}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsPlayerBgStyleSheet(
    misc: MiscSettings,
    viewModel: SettingsViewModel,
    onDismiss: () -> Unit,
) {
    if (true) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
        ModalBottomSheet(
            onDismissRequest = { onDismiss() },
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
                            onDismiss()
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsQualitySheet(
    misc: MiscSettings,
    viewModel: SettingsViewModel,
    onDismiss: () -> Unit,
) {
    if (true) {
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
            onDismissRequest = { onDismiss() },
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsDownloadQualitySheet(
    misc: MiscSettings,
    viewModel: SettingsViewModel,
    onDismiss: () -> Unit,
) {
    if (true) {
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
            onDismissRequest = { onDismiss() },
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
                                onDismiss()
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
}

