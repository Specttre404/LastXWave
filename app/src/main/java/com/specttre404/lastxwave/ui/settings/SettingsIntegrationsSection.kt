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

import androidx.compose.foundation.lazy.LazyListScope

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
internal fun LazyListScope.settingsIntegrationsPageItems(
    viewModel: SettingsViewModel,
    session: com.specttre404.lastxwave.data.local.SessionData,
    misc: MiscSettings,
    downloadCount: Int,
    downloadTotalBytes: Long?,
    ytConnection: com.specttre404.lastxwave.data.ytmusic.YtConnection,
    ytSyncEnabled: Boolean,
    ytHistorySyncEnabled: Boolean,
    ytSyncState: com.specttre404.lastxwave.data.ytmusic.YtSyncState,
    ytLastSyncAt: Long,
    syncedPlaylistIds: Set<Long>?,
    allPlaylists: List<com.specttre404.lastxwave.data.playlist.SavedPlaylist>,
    ytAccountPlaylists: List<com.specttre404.lastxwave.data.music.YouTubePlaylistSummary>,
    hiddenYtLibraryPlaylistIds: Set<String>,
    onOpenDownloads: () -> Unit,
    onOpenYouTubeImport: () -> Unit,
    onOpenYouTubeLogin: () -> Unit,
    onShowYtDisconnectConfirm: () -> Unit,
    onShowSyncPlaylistsSheet: () -> Unit,
    onShowYtLibraryVisibilitySheet: () -> Unit,
) {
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
                com.specttre404.lastxwave.ui.theme.fusion.ExpressiveTonalCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CleanSectionHeader(
                            title = "Personalization & Display Name",
                            subtitle = "Customize your greeting name on the Home tab",
                            domain = com.specttre404.lastxwave.ui.theme.fusion.ExpressiveDomain.GENERAL,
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
                                        Text("Lock In", fontWeight = FontWeight.Bold)
                                    }
                                }
                            },
                        )
                    }
                }
            }

            item {
                com.specttre404.lastxwave.ui.theme.fusion.ExpressiveTonalCard {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        CleanSectionHeader(title = "Behavior & Privacy", subtitle = "App navigation and link privacy controls", domain = com.specttre404.lastxwave.ui.theme.fusion.ExpressiveDomain.POWER_TWEAKS)

                        Text("Start Page", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        val startPages = listOf(
                            com.specttre404.lastxwave.util.StartPageOption.FEED,
                            com.specttre404.lastxwave.util.StartPageOption.DISCOVER,
                            com.specttre404.lastxwave.util.StartPageOption.PLAYLISTS,
                            com.specttre404.lastxwave.util.StartPageOption.DOWNLOADS,
                        )
                        com.specttre404.lastxwave.ui.theme.fusion.ExpressiveConnectedButtonGroup(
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
                                Text("Always-On Screen Shield", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Hold FLAG_SECURE on every screen even outside Vault & Ghost", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = misc.flagSecureAlwaysOn,
                                onCheckedChange = viewModel::setFlagSecureAlwaysOn,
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
                    SectionLabel("Integrations / Free Scrobbling", domain = com.specttre404.lastxwave.ui.theme.fusion.ExpressiveDomain.GENERAL)
                    val integrationsCtx = LocalContext.current
                    val unlockedScopes by com.specttre404.lastxwave.security.VaultBiometricLock.unlockedScopes.collectAsStateWithLifecycle()
                    val lbKeysLocked = remember(misc.vaultLockKeysEnabled, unlockedScopes) {
                        val scopes = if (misc.vaultLockKeysEnabled) setOf(com.specttre404.lastxwave.security.VaultLockScope.API_KEYS) else emptySet()
                        !com.specttre404.lastxwave.security.VaultBiometricLock.isScopeUnlocked(
                            scope = com.specttre404.lastxwave.security.VaultLockScope.API_KEYS,
                            enabledScopes = scopes,
                        )
                    }
                    if (lbKeysLocked) {
                        Surface(
                            shape = CardOuterShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(18.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("ListenBrainz Token Sealed", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("Verify biometric/PIN to peek or swap token", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TextButton(
                                    onClick = {
                                        val act = integrationsCtx as? android.app.Activity ?: return@TextButton
                                        com.specttre404.lastxwave.security.VaultBiometricLock.authenticate(
                                            activity = act,
                                            scope = com.specttre404.lastxwave.security.VaultLockScope.API_KEYS,
                                            title = "Open ListenBrainz Token",
                                            subtitle = "Verify to access token settings",
                                            onSuccess = {},
                                            onError = { msg -> android.widget.Toast.makeText(integrationsCtx, msg, android.widget.Toast.LENGTH_SHORT).show() },
                                        )
                                    },
                                ) { Text("Open") }
                            }
                        }
                    } else {
                        ListenBrainzIntegrationCard(
                            currentToken = misc.listenBrainzToken,
                            onSaveToken = viewModel::validateAndSaveListenBrainzToken,
                        )
                    }
                }
            }



            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel(stringResource(R.string.settings_section_youtube), domain = com.specttre404.lastxwave.ui.theme.fusion.ExpressiveDomain.GENERAL)
                    val ytConnected = ytConnection.isConnected
                    val syncSubtitle = when (val sync = ytSyncState) {
                        is com.specttre404.lastxwave.data.ytmusic.YtSyncState.Running ->
                            "Syncing ${sync.current}/${sync.total} \u2022 ${sync.label}"
                        is com.specttre404.lastxwave.data.ytmusic.YtSyncState.Completed ->
                            "Playlists mirror to your account \u2022 synced ${relativeTime(sync.atMillis)}"
                        is com.specttre404.lastxwave.data.ytmusic.YtSyncState.Failed ->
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
                                    onDisconnect = { onShowYtDisconnectConfirm() },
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
                                    onClick = { onShowSyncPlaylistsSheet() },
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
                                    onClick = { onShowYtLibraryVisibilitySheet() },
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
                    if (misc.downloadStructure == com.specttre404.lastxwave.data.local.DownloadFolderStructure.FLAT) {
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

/** The percent-of-track threshold before a scrobble is submitted — same
 *  idea as Pano Scrobbler's "Percent" slider, minus its separate parallel
 *  "Minutes" slider: Last.fm's own scrobble rule already caps the wait at
 *  4 minutes regardless of percent, so that second slider would only ever
 *  matter for tracks over 8 minutes long, a genuine edge case not worth
 *  the extra UI here. */
@Composable
internal fun ScrobbleThresholdRow(percent: Int, onPercentChange: (Int) -> Unit, position: GroupPosition = GroupPosition.SINGLE) {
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
internal fun CrossfadeDurationRow(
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
internal fun YouTubeAccountRow(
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
internal fun LastFmIntegrationCard(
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
                    com.specttre404.lastxwave.ui.common.ExpressiveLoadingIndicator(
                        message = if (connecting) "Connecting to Last.fm…" else "Waiting for approval in the browser…",
                    )
                    Spacer(Modifier.height(4.dp))
                    TextButton(onClick = onCancel) { Text("Bail") }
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
            dismissButton = { TextButton(onClick = { showDisconnectConfirm = false }) { Text("Bail") } },
        )
    }
}


@Composable
internal fun ListenBrainzIntegrationCard(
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
                        val _ = runCatching {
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
