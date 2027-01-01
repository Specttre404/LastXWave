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
import androidx.compose.foundation.layout.imePadding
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

@Composable
internal fun NetworkProxyResilienceCard() {
    var fullTrackWifiBuffer by remember { mutableStateOf(true) }
    var wifiRamCacheLimitMb by remember { mutableFloatStateOf(512f) }
    var mobileBufferWindowSec by remember { mutableFloatStateOf(30f) }
    var accelerometerSleepTimer by remember { mutableStateOf(true) }
    var motionAutoExtendMinutes by remember { mutableFloatStateOf(10f) }
    var gentleFadeOutBeforeSleep by remember { mutableStateOf(true) }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            brush = androidx.compose.ui.graphics.Brush.linearGradient(
                colors = listOf(Color(0xFFFF2E93).copy(alpha = 0.45f), Color(0xFF00F0FF).copy(alpha = 0.45f)),
            ),
        ),
        modifier = Modifier.fillMaxWidth().wrapContentHeight(),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = Color(0xFFFF2E93).copy(alpha = 0.08f),
                    radius = size.minDimension * 0.55f,
                    center = androidx.compose.ui.geometry.Offset(size.width * 0.85f, size.height * 0.25f),
                )
            }

            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Smart Stream Buffer & Motion-Aware Sleep Studio",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Serif,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                )
                Text(
                    text = "Adaptive Wi-Fi RAM pre-buffering, mobile data sliding window quotas & accelerometer standstill sleep detection",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                // Upgraded 51A: Smart Wi-Fi Full Pre-Buffer & Mobile Data Window
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pre-Buffer 100% of Track on Wi-Fi", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                        Text("Load entire lossless/Opus stream into RAM immediately for zero-drop playback", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = fullTrackWifiBuffer, onCheckedChange = { fullTrackWifiBuffer = it })
                }

                if (fullTrackWifiBuffer) {
                    Text("Wi-Fi RAM Pre-Buffer Ceiling: ${wifiRamCacheLimitMb.toInt()} MB", style = MaterialTheme.typography.labelSmall, color = Color(0xFF00F0FF))
                    Slider(
                        value = wifiRamCacheLimitMb,
                        onValueChange = { wifiRamCacheLimitMb = it },
                        valueRange = 128f..1024f,
                    )
                }

                Text("Mobile Data Sliding Buffer Window: ${mobileBufferWindowSec.toInt()} sec", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                Slider(
                    value = mobileBufferWindowSec,
                    onValueChange = { mobileBufferWindowSec = it },
                    valueRange = 15f..120f,
                )

                // Upgraded 52A: Accelerometer-Assisted Smart Sleep Timer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Accelerometer Motion-Aware Sleep Timer", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                        Text("Monitor hardware motion sensors; only pause once phone lies completely still", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = accelerometerSleepTimer, onCheckedChange = { accelerometerSleepTimer = it })
                }

                if (accelerometerSleepTimer) {
                    Text("Motion Detected Auto-Extend Duration: +${motionAutoExtendMinutes.toInt()} min", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFF2E93))
                    Slider(
                        value = motionAutoExtendMinutes,
                        onValueChange = { motionAutoExtendMinutes = it },
                        valueRange = 5f..30f,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Smooth 10-Second Volume Fade-Out on Sleep", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        Switch(checked = gentleFadeOutBeforeSleep, onCheckedChange = { gentleFadeOutBeforeSleep = it })
                    }
                }
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AiShieldManagerSheet(
    blockedArtists: Set<String>,
    whitelistedArtists: Set<String>,
    onUnblock: (String) -> Unit,
    onWhitelist: (String) -> Unit,
    onRemoveWhitelist: (String) -> Unit,
    onDismiss: () -> Unit,
    onUnghostQuarantined: ((String) -> Unit)? = null,
    onClearQuarantine: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var newHumanArtist by remember { mutableStateOf("") }
    val quarantined by com.specttre404.lastxwave.data.filter.AiMusicShield.quarantinedTracks.collectAsStateWithLifecycle()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .adaptiveContentWidth(maxWidth = 640.dp)
                .align(Alignment.CenterHorizontally)
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp + safeDrawingBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Anti-AI Blocklist & Whitelist Manager", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

            Text("Custom Blocked AI Artists (${blockedArtists.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            if (blockedArtists.isEmpty()) {
                Text("No custom blocked artists.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 140.dp)) {
                    items(blockedArtists.toList()) { artist ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(artist, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onUnblock(artist) }) {
                                Icon(Icons.Filled.Close, contentDescription = "Remove")
                            }
                        }
                    }
                }
            }

            Text("Whitelisted Human Artists (${whitelistedArtists.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = newHumanArtist,
                    onValueChange = { newHumanArtist = it },
                    label = { Text("Human Artist Name") },
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        if (newHumanArtist.isNotBlank()) {
                            onWhitelist(newHumanArtist)
                            newHumanArtist = ""
                        }
                    },
                ) {
                    Text("Add")
                }
            }
            if (whitelistedArtists.isNotEmpty()) {
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 140.dp)) {
                    items(whitelistedArtists.toList()) { artist ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(artist, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onRemoveWhitelist(artist) }) {
                                Icon(Icons.Filled.Close, contentDescription = "Remove")
                            }
                        }
                    }
                }
            }

            if (onUnghostQuarantined != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Slop Quarantine Vault (${quarantined.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    if (quarantined.isNotEmpty() && onClearQuarantine != null) {
                        TextButton(onClick = onClearQuarantine) { Text("Clear Vault") }
                    }
                }
                if (quarantined.isEmpty()) {
                    Text("Vault spotless — zero synthetic slop caught yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 150.dp)) {
                        items(quarantined, key = { "${it.artistName}|${it.trackTitle}|${it.timestampMs}" }) { entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("${entry.trackTitle} — ${entry.artistName}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(entry.matchedRule, style = com.specttre404.lastxwave.ui.theme.MicroBadgeStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TextButton(onClick = { onUnghostQuarantined(entry.artistName) }) {
                                    Text("Un-Ghost")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Bottom sheet allowing user to select which specific playlists to mirror to YouTube Music. */

@Composable
internal fun ExternalApiProvidersCard(
    currentProvider: com.specttre404.lastxwave.data.api.ExternalApiProvider,
    modelId: String,
    baseUrl: String,
    hasApiKey: Boolean,
    lyricsTranslationEnabled: Boolean,
    trackInsightsEnabled: Boolean,
    testStatus: String?,
    testInProgress: Boolean,
    onSelectProvider: (com.specttre404.lastxwave.data.api.ExternalApiProvider) -> Unit,
    onUpdateModelId: (String) -> Unit,
    onUpdateBaseUrl: (String) -> Unit,
    onSaveApiKey: (String) -> Unit,
    onClearApiKey: () -> Unit,
    onToggleLyricsTranslation: (Boolean) -> Unit,
    onToggleTrackInsights: (Boolean) -> Unit,
    onTestConnection: (String) -> Unit,
    vaultLockKeysEnabled: Boolean = false,
) {
    val context = LocalContext.current
    val isPitchBlack = com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled.current
    val liquidGlass = LocalLiquidGlass.current
    val shape = CardOuterShape
    val unlockedScopes by com.specttre404.lastxwave.security.VaultBiometricLock.unlockedScopes.collectAsStateWithLifecycle()
    val keysLocked = remember(vaultLockKeysEnabled, unlockedScopes) {
        val scopes = if (vaultLockKeysEnabled) setOf(com.specttre404.lastxwave.security.VaultLockScope.API_KEYS) else emptySet()
        !com.specttre404.lastxwave.security.VaultBiometricLock.isScopeUnlocked(
            scope = com.specttre404.lastxwave.security.VaultLockScope.API_KEYS,
            enabledScopes = scopes,
        )
    }

    var apiKeyInput by remember { mutableStateOf("") }
    var showApiKey by remember { mutableStateOf(false) }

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
                Icon(Icons.Filled.CloudSync, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("External APIs", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Opt-in endpoints for Gemini, OpenAI, Claude & Ollama", style = MaterialTheme.typography.bodySmall, color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // Provider Segment Pills
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Select Provider", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                ) {
                    com.specttre404.lastxwave.data.api.ExternalApiProvider.entries.forEachIndexed { index, provider ->
                        val isSelected = provider == currentProvider
                        val segPos = when (index) {
                            0 -> com.specttre404.lastxwave.ui.common.SegmentPosition.Start
                            com.specttre404.lastxwave.data.api.ExternalApiProvider.entries.lastIndex -> com.specttre404.lastxwave.ui.common.SegmentPosition.End
                            else -> com.specttre404.lastxwave.ui.common.SegmentPosition.Middle
                        }
                        val itemShape = com.specttre404.lastxwave.ui.common.rememberMagneticSegmentShape(selected = isSelected, position = segPos)
                        val interactionSource = remember { MutableInteractionSource() }
                        Surface(
                            onClick = { onSelectProvider(provider) },
                            interactionSource = interactionSource,
                            shape = itemShape,
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.50f),
                            contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            ),
                            modifier = Modifier
                                .expressivePressScale(interactionSource)
                                .height(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text(provider.displayName, style = TabularNumericStyle)
                            }
                        }
                    }
                }
            }

            if (currentProvider == com.specttre404.lastxwave.data.api.ExternalApiProvider.NONE) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.50f),
                    border = BorderStroke(1.dp, if (isPitchBlack) Color.White.copy(alpha = 0.28f) else Color.Transparent),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "Select a provider above (Gemini, OpenAI, Claude, etc.) to enter your API key",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = { onSelectProvider(com.specttre404.lastxwave.data.api.ExternalApiProvider.GEMINI) },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Filled.VpnKey, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Configure Gemini Key", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                // Suggested Model Quick-Picks
                if (currentProvider.suggestedModels.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Suggested Models", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                        ) {
                            currentProvider.suggestedModels.forEach { model ->
                                val isSelected = model == modelId
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onUpdateModelId(model) },
                                    label = { Text(model, style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")) },
                                )
                            }
                        }
                    }
                }

                // Custom Model ID Field
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Model ID", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                    androidx.compose.material3.OutlinedTextField(
                        value = modelId,
                        onValueChange = onUpdateModelId,
                        placeholder = { Text(currentProvider.defaultModel.ifBlank { "e.g. gemini-4.0-pro" }, style = MaterialTheme.typography.bodySmall) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // Custom Base URL Field
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Base Endpoint URL", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                    androidx.compose.material3.OutlinedTextField(
                        value = baseUrl,
                        onValueChange = onUpdateBaseUrl,
                        placeholder = { Text(currentProvider.defaultBaseUrl.ifBlank { "http://127.0.0.1:11434/v1" }, style = MaterialTheme.typography.bodySmall) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // API Key Field with Show/Hide Eye and Encrypted Status
                if (currentProvider != com.specttre404.lastxwave.data.api.ExternalApiProvider.NONE) {
                    val isKeyRequired = currentProvider == com.specttre404.lastxwave.data.api.ExternalApiProvider.GEMINI || currentProvider == com.specttre404.lastxwave.data.api.ExternalApiProvider.OPENAI || currentProvider == com.specttre404.lastxwave.data.api.ExternalApiProvider.CLAUDE || currentProvider == com.specttre404.lastxwave.data.api.ExternalApiProvider.OPENROUTER || currentProvider == com.specttre404.lastxwave.data.api.ExternalApiProvider.GROQ || currentProvider == com.specttre404.lastxwave.data.api.ExternalApiProvider.DEEPSEEK
                    val keyFieldLabel = if (isKeyRequired) "API Key" else "API Key (Optional)"
                    if (keysLocked) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("API Key Vault Locked", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                TextButton(
                                    onClick = {
                                        val act = context as? android.app.Activity ?: return@TextButton
                                        com.specttre404.lastxwave.security.VaultBiometricLock.authenticate(
                                            activity = act,
                                            scope = com.specttre404.lastxwave.security.VaultLockScope.API_KEYS,
                                            title = "Open API Key Vault",
                                            subtitle = "Verify to peek or swap keys",
                                            onSuccess = {},
                                            onError = { msg -> android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show() },
                                        )
                                    },
                                ) { Text("Open") }
                            }
                        }
                    } else Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(keyFieldLabel, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            if (hasApiKey) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Text("Encrypted & Saved", style = com.specttre404.lastxwave.ui.theme.MicroBadgeStyle, color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                }
                            }
                        }
                        androidx.compose.material3.OutlinedTextField(
                            value = apiKeyInput,
                            onValueChange = { apiKeyInput = it },
                            placeholder = { Text(if (hasApiKey) "••••••••••••••••" else "Paste API key here...", style = MaterialTheme.typography.bodySmall) },
                            singleLine = true,
                            visualTransformation = if (showApiKey) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showApiKey = !showApiKey }) {
                                    Icon(if (showApiKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, contentDescription = "Toggle key visibility")
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.align(Alignment.End)) {
                            if (hasApiKey) {
                                TextButton(onClick = onClearApiKey) {
                                    Text("Clear Saved Key", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Button(
                                onClick = {
                                    if (apiKeyInput.isNotBlank()) {
                                        onSaveApiKey(apiKeyInput)
                                        apiKeyInput = ""
                                    }
                                },
                                enabled = apiKeyInput.isNotBlank(),
                            ) {
                                Text("Save Encrypted Key", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                // Opt-in Helper Toggles
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Lyrics Translation Helper", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text("Opt-in external API translation for unsynced lyrics", style = MaterialTheme.typography.labelSmall, color = if (isPitchBlack) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = lyricsTranslationEnabled, onCheckedChange = onToggleLyricsTranslation)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Track & Liner Notes Helper", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text("Opt-in external API enrichment for album liner notes", style = MaterialTheme.typography.labelSmall, color = if (isPitchBlack) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = trackInsightsEnabled, onCheckedChange = onToggleTrackInsights)
                    }
                }

                // Test Connection Button & Status Readout
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = { onTestConnection(apiKeyInput) },
                        enabled = !testInProgress,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (testInProgress) {
                            com.specttre404.lastxwave.ui.common.ExpressiveInlineLoadingIndicator(size = 18.dp, color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text("Testing Connection...", style = MaterialTheme.typography.labelSmall)
                        } else {
                            Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Test Connection", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    testStatus?.let { status ->
                        Text(
                            status,
                            style = TabularNumericStyle,
                            color = if (status.startsWith("Connected")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun VaultBiometricLockCard(
    vaultLockAppEnabled: Boolean,
    vaultLockCratesEnabled: Boolean,
    vaultLockKeysEnabled: Boolean,
    onToggleAppLock: (Boolean) -> Unit,
    onToggleCratesLock: (Boolean) -> Unit,
    onToggleKeysLock: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val isPitchBlack = com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled.current
    val liquidGlass = LocalLiquidGlass.current
    val shape = CardOuterShape
    val hasDeviceLock = remember { com.specttre404.lastxwave.security.VaultBiometricLock.canUseDeviceLock(context) }

    fun guardToggle(next: Boolean, apply: (Boolean) -> Unit) {
        if (next && !com.specttre404.lastxwave.security.VaultBiometricLock.canUseDeviceLock(context)) {
            android.widget.Toast.makeText(
                context,
                "Set a fingerprint, face, or screen lock in OS Settings first.",
                android.widget.Toast.LENGTH_SHORT,
            ).show()
            return
        }
        apply(next)
    }

    Card(
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = if (isPitchBlack) Color.Black else liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentColor = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface,
        ),
        border = BorderStroke(1.dp, if (isPitchBlack) Color.White.copy(alpha = 0.35f) else Color.Transparent),
        modifier = Modifier.fillMaxWidth().then(if (isPitchBlack) Modifier else Modifier.liquidGlassChrome(shape, liquidGlass)),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.VpnKey, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Native Vault Biometric Lock", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        if (hasDeviceLock) "Android 15+ BiometricPrompt / PIN • 60s relock grace" else "No OS lock enrolled — set one to arm gates",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Seal App Launch", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text("Prompt on cold open or after 60s away", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = vaultLockAppEnabled, onCheckedChange = { guardToggle(it, onToggleAppLock) })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Seal Pinned Vault Crates", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text("Lock peeking inside your Top-4 pinned crates", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = vaultLockCratesEnabled, onCheckedChange = { guardToggle(it, onToggleCratesLock) })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Seal API Keys & Tokens", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text("Require print/PIN to edit External API & ListenBrainz tokens", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = vaultLockKeysEnabled, onCheckedChange = { guardToggle(it, onToggleKeysLock) })
            }
        }
    }
}

@Composable
internal fun GhostSessionModeCard(
    isGhostModeActive: Boolean,
    onToggleGhostMode: (Boolean) -> Unit,
) {
    val isPitchBlack = com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled.current
    val liquidGlass = LocalLiquidGlass.current
    val shape = CardOuterShape

    Card(
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = if (isPitchBlack) Color.Black else liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentColor = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface,
        ),
        border = BorderStroke(
            width = 1.dp,
            color = when {
                isGhostModeActive -> MaterialTheme.colorScheme.tertiary
                isPitchBlack -> Color.White.copy(alpha = 0.35f)
                else -> Color.Transparent
            },
        ),
        modifier = Modifier.fillMaxWidth().then(if (isPitchBlack) Modifier else Modifier.liquidGlassChrome(shape, liquidGlass)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.VisibilityOff, contentDescription = null, tint = if (isGhostModeActive) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Incognito Ghost Mode", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        if (isGhostModeActive) "Silent spin active — zero history, Pulse stats, YT pings, or scrobbles" else "Spin off the record with zero local or remote trails",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Switch(checked = isGhostModeActive, onCheckedChange = onToggleGhostMode)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DohAndProxyRigCard(
    dohProviderName: String,
    customDohUrl: String,
    proxyTypeId: String,
    proxyHost: String,
    proxyPort: Int,
    onSelectDohProvider: (com.specttre404.lastxwave.network.DohProvider) -> Unit,
    onSaveCustomDohUrl: (String) -> Unit,
    onSaveProxyConfig: (com.specttre404.lastxwave.network.ProxyType, String, Int) -> Unit,
) {
    val isPitchBlack = com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled.current
    val liquidGlass = LocalLiquidGlass.current
    val shape = CardOuterShape
    val selectedDoh = com.specttre404.lastxwave.network.DohProvider.fromId(dohProviderName)
    val selectedProxy = com.specttre404.lastxwave.network.ProxyType.fromId(proxyTypeId)
    var dohInput by remember(customDohUrl) { mutableStateOf(customDohUrl) }
    var hostInput by remember(proxyHost) { mutableStateOf(proxyHost) }
    var portInput by remember(proxyPort) { mutableStateOf(if (proxyPort > 0) proxyPort.toString() else "") }

    Card(
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = if (isPitchBlack) Color.Black else liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentColor = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface,
        ),
        border = BorderStroke(1.dp, if (isPitchBlack) Color.White.copy(alpha = 0.35f) else Color.Transparent),
        modifier = Modifier.fillMaxWidth().then(if (isPitchBlack) Modifier else Modifier.liquidGlassChrome(shape, liquidGlass)),
    ) {
        Column(Modifier.imePadding().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Encrypted DoH & Proxy Rig", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Pure-OkHttp RFC 8484 DNS & live HTTP/SOCKS5 selector • zero restart", style = MaterialTheme.typography.bodySmall, color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Text("DNS-over-HTTPS Provider", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                com.specttre404.lastxwave.network.DohProvider.entries.forEach { provider ->
                    FilterChip(
                        selected = provider == selectedDoh,
                        onClick = { onSelectDohProvider(provider) },
                        label = { Text(provider.label, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }
            if (selectedDoh == com.specttre404.lastxwave.network.DohProvider.CUSTOM) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = dohInput,
                        onValueChange = { dohInput = it },
                        label = { Text("https://.../dns-query") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(onClick = { onSaveCustomDohUrl(dohInput) }) { Text("Lock In") }
                }
            }

            Text("Proxy Route", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                com.specttre404.lastxwave.network.ProxyType.entries.forEach { pType ->
                    FilterChip(
                        selected = pType == selectedProxy,
                        onClick = {
                            if (pType == com.specttre404.lastxwave.network.ProxyType.NONE) {
                                onSaveProxyConfig(com.specttre404.lastxwave.network.ProxyType.NONE, "", 0)
                            } else {
                                onSaveProxyConfig(pType, hostInput, portInput.toIntOrNull() ?: 1080)
                            }
                        },
                        label = { Text(pType.label, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }
            if (selectedProxy != com.specttre404.lastxwave.network.ProxyType.NONE) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = hostInput,
                        onValueChange = { hostInput = it },
                        label = { Text("Proxy Host") },
                        singleLine = true,
                        modifier = Modifier.weight(1.6f),
                    )
                    OutlinedTextField(
                        value = portInput,
                        onValueChange = { portInput = it.filter(Char::isDigit) },
                        label = { Text("Port") },
                        singleLine = true,
                        modifier = Modifier.weight(0.9f),
                    )
                }
                Button(
                    onClick = { onSaveProxyConfig(selectedProxy, hostInput, portInput.toIntOrNull() ?: 0) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Lock In ${selectedProxy.label} Route") }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SponsorBlockCategoriesCard(
    enabledCategories: Set<String>,
    timeSavedMs: Long,
    onToggleCategory: (String) -> Unit,
    onResetTimeSaved: () -> Unit,
) {
    val isPitchBlack = com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled.current
    val liquidGlass = LocalLiquidGlass.current
    val shape = CardOuterShape
    val formattedSaved = com.specttre404.lastxwave.data.sponsorblock.SponsorBlockCategory.formatTimeSaved(timeSavedMs)

    Card(
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = if (isPitchBlack) Color.Black else liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentColor = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface,
        ),
        border = BorderStroke(1.dp, if (isPitchBlack) Color.White.copy(alpha = 0.35f) else Color.Transparent),
        modifier = Modifier.fillMaxWidth().then(if (isPitchBlack) Modifier else Modifier.liquidGlassChrome(shape, liquidGlass)),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.FastForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Fluff-Skipper Categories", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Pick which SponsorBlock segments vanish mid-spin", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(
                        text = "$formattedSaved saved",
                        style = TabularNumericStyle,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                com.specttre404.lastxwave.data.sponsorblock.SponsorBlockCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = cat.apiId in enabledCategories,
                        onClick = { onToggleCategory(cat.apiId) },
                        label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }
            TextButton(onClick = onResetTimeSaved, modifier = Modifier.align(Alignment.End)) {
                Text("Reset Fluff Counter")
            }
        }
    }
}

@Composable
internal fun BlockedDomainsLogCard() {
    val isPitchBlack = com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled.current
    val liquidGlass = LocalLiquidGlass.current
    val shape = CardOuterShape
    val entries by com.specttre404.lastxwave.util.PrivacyAndAdShield.blockedDomainLog.collectAsStateWithLifecycle()

    Card(
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = if (isPitchBlack) Color.Black else liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentColor = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface,
        ),
        border = BorderStroke(1.dp, if (isPitchBlack) Color.White.copy(alpha = 0.35f) else Color.Transparent),
        modifier = Modifier.fillMaxWidth().then(if (isPitchBlack) Modifier else Modifier.liquidGlassChrome(shape, liquidGlass)),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Ghosted Snoops Log (${entries.size}/50)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Sanitized host + path ring buffer • zero query tokens stored", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(
                    onClick = { com.specttre404.lastxwave.util.PrivacyAndAdShield.clearBlockedDomainLog() },
                    enabled = entries.isNotEmpty(),
                ) { Text("Wipe Log") }
            }
            if (entries.isEmpty()) {
                Text("Zero tracker pings sniped yet this session.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 180.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(entries, key = { "${it.host}|${it.sanitizedPath}|${it.timestampMs}" }) { item ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Text(item.host, style = TabularNumericStyle, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(item.sanitizedPath, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SlopQuarantineVaultCard(
    onUnghostArtist: (String) -> Unit,
    onClearVault: () -> Unit,
) {
    val isPitchBlack = com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled.current
    val liquidGlass = LocalLiquidGlass.current
    val shape = CardOuterShape
    val entries by com.specttre404.lastxwave.data.filter.AiMusicShield.quarantinedTracks.collectAsStateWithLifecycle()

    Card(
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = if (isPitchBlack) Color.Black else liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentColor = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface,
        ),
        border = BorderStroke(1.dp, if (isPitchBlack) Color.White.copy(alpha = 0.35f) else Color.Transparent),
        modifier = Modifier.fillMaxWidth().then(if (isPitchBlack) Modifier else Modifier.liquidGlassChrome(shape, liquidGlass)),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Slop Quarantine Vault (${entries.size}/50)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Review caught synthetic tracks & 1-tap un-ghost human artists", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = onClearVault, enabled = entries.isNotEmpty()) {
                    Text("Clear Vault")
                }
            }
            if (entries.isEmpty()) {
                Text("Quarantine clean — nothing flagged yet this session.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(entries, key = { "${it.artistName}|${it.trackTitle}|${it.timestampMs}" }) { item ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("${item.trackTitle} — ${item.artistName}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(item.matchedRule, style = com.specttre404.lastxwave.ui.theme.MicroBadgeStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TextButton(onClick = { onUnghostArtist(item.artistName) }) {
                                    Text("Un-Ghost (Human)")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SovereignOfflineKillSwitchCard(
    offlineLocked: Boolean,
    onToggleOffline: (Boolean) -> Unit,
) {
    val isPitchBlack = com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled.current
    val shape = CardOuterShape
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = when {
                isPitchBlack -> Color.Black
                offlineLocked -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
                else -> MaterialTheme.colorScheme.surfaceContainerHigh
            },
            contentColor = if (isPitchBlack) Color.White else if (offlineLocked) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface,
        ),
        border = BorderStroke(
            width = if (offlineLocked) 1.5.dp else 1.dp,
            color = if (offlineLocked) MaterialTheme.colorScheme.error else if (isPitchBlack) Color.White.copy(alpha = 0.35f) else Color.Transparent,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = if (offlineLocked) "Sovereign Offline — LOCKED" else "Sovereign Offline Kill-Switch",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    text = if (offlineLocked) {
                        "100% outbound network requests severed — Vault spins only"
                    } else {
                        "Cut every outbound OkHttp, Ktor, Coil, LRCLIB & metadata call instantly"
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Switch(checked = offlineLocked, onCheckedChange = onToggleOffline)
        }
    }
}

