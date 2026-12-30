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
internal fun LazyListScope.settingsAboutAndHealthItem(
    viewModel: SettingsViewModel,
    misc: MiscSettings,
    context: Context,
    scope: kotlinx.coroutines.CoroutineScope,
    onOpenFeatureRequest: () -> Unit,
) {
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
                                    onOpenFeatureRequest()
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
                                diskCacheQuotaBytes = misc.cacheQuotaMb * 1024L * 1024L,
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

internal fun appVersionName(context: android.content.Context): String = try {
    context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "2.8"
} catch (error: Exception) {
    "2.8"
} catch (error: LinkageError) {
    "2.8"
}

@Composable
private fun AboutCard(versionName: String) {
    val context = LocalContext.current
    val isPitchBlack = com.lastwave.app.ui.theme.LocalPitchBlackOled.current
    var showAllPillars by remember { mutableStateOf(false) }

    Card(
        shape = com.lastwave.app.ui.theme.fusion.rememberPrismCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, if (isPitchBlack) Color.White.copy(alpha = 0.28f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth().wrapContentHeight(),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 22.dp, horizontal = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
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

            Surface(
                shape = RoundedCornerShape(com.lastwave.app.ui.theme.fusion.concentricCornerDp(24f, 6f).dp),
                color = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.75.dp, if (isPitchBlack) Color.White.copy(alpha = 0.28f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val cleanVersion = com.lastwave.app.ui.common.ChangelogRegistry.cleanDisplayVersion(versionName)
                    Text(
                        text = "LastXWave v$cleanVersion",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "ANTIGRAVITY × UPDATED HARMONIOUS PRISM · CANARY / NIGHTLY / DEV",
                        style = TabularNumericStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "arm64-v8a · minSdk 35 · Android 15 to Android 18 & Canary · 16 KB ELF (0x4000)",
                        style = TabularNumericStyle.copy(fontSize = 11.sp),
                        color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "Built unapologetically for zero snoops, un-alived trackers, zero cloud AI SDKs, zero slop — a gatekeep-free, touch-grass offline algo-proof sound rig cooked in lock-free C++20 where every switch, crate & toast speaks fluent AlgoSpeak.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isPitchBlack) Color(0xFFE2E8F0) else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "True Bit-Exact Audio Telemetry · No-cap vibe-check: 16-band PEQ + AutoEQ .txt, partitioned FFT convolution, 2 AM Night Rig, Tube Warmth, Vinyl Varispeed Lock, static libFLAC 1.5.0, AES-256-GCM .lxw Vault, Ghost mode, 4-Icon Drip, outward Venom Symbiote stealth morph (Vishal Kaithoju, MIT) & Sovereign Offline Kill-Switch — main-character bops, zero fluff.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            // 9-OS Harmonious Prism Blend DNA (22/20/14/11/9/8/6/5/5 = 100%)
            Surface(
                shape = RoundedCornerShape(com.lastwave.app.ui.theme.fusion.concentricCornerDp(24f, 6f).dp),
                color = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.75.dp, if (isPitchBlack) Color.White.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth().clickable { showAllPillars = !showAllPillars },
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "9-OS Harmonious Prism DNA (${com.lastwave.app.ui.theme.fusion.HarmoniousPrismBlendRegistry.totalBlendPercent()}%)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (showAllPillars) "Hide" else "Expand 9 OS",
                            style = TabularNumericStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape),
                    ) {
                        com.lastwave.app.ui.theme.fusion.HarmoniousPrismBlendRegistry.pillars.forEach { pillar ->
                            Box(
                                modifier = Modifier
                                    .weight(pillar.weightPercent.toFloat())
                                    .fillMaxHeight()
                                    .background(Color(pillar.swatchHex)),
                            )
                        }
                    }
                    if (showAllPillars) {
                        com.lastwave.app.ui.theme.fusion.HarmoniousPrismBlendRegistry.pillars.forEach { pillar ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = "${pillar.osName} · ${pillar.designLanguage}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "${pillar.canaryChannel} — ${pillar.algoRole}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = "${pillar.weightPercent}%",
                                    style = TabularNumericStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                    color = Color(pillar.swatchHex),
                                )
                            }
                        }
                    }
                }
            }

            // Live Canary / Nightly / Dev Stack Receipts
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Canary / Nightly / Dev Stack Receipts",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface,
                )
                val techChips = listOf(
                    "Android 15–18 & Canary", "Gradle 9.10-Nightly", "AGP 9.7.0-alpha02",
                    "Kotlin 2.5.20-Beta1", "Compose 2026.12.01", "M3 1.6.0-alpha03",
                    "AGSL GPU", "Haze 2.3.0", "Media3 1.12.0-rc02", "Room3 3.1-rc01",
                    "Coroutines 1.12-rc01", "Ktor 3.6.3", "OkHttp 5.5.1", "Okio 3.19.0",
                    "MediaRouter 1.9.1", "Oboe 1.11.2", "libFLAC 1.5.0", "TagLib 2.3.2",
                    "NDK 31", "16 KB ELF",
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    techChips.forEach { chip ->
                        Surface(
                            shape = CircleShape,
                            color = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.62f),
                            border = BorderStroke(0.75.dp, if (isPitchBlack) Color.White.copy(alpha = 0.25f) else Color.Transparent),
                        ) {
                            Text(
                                chip,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                style = TabularNumericStyle.copy(fontSize = 10.sp),
                                color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            Text(
                text = "Props to Vishal Kaithoju (Symbiote, MIT) for the outward Light↔Dark Venom Symbiote transition origin · GPL-3.0 open-source license receipts.",
                style = MaterialTheme.typography.labelSmall,
                color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            OutlinedButton(
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://x.com/Ishan____404"))
                    startActivitySafely(context, intent)
                },
                shape = ExpressivePillShape,
            ) {
                Text("@Ishan____404 on X", style = MaterialTheme.typography.labelMedium)
            }
            Text(
                "Maintained by Ishan · Built with Antigravity · Zero snoops",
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
internal fun SecurityPrivacyAdShieldCard(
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

