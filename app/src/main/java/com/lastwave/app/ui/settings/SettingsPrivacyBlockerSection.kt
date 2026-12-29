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
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var newHumanArtist by remember { mutableStateOf("") }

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
        }
    }
}

/** Bottom sheet allowing user to select which specific playlists to mirror to YouTube Music. */

@Composable
internal fun ExternalApiProvidersCard(
    currentProvider: com.lastwave.app.data.api.ExternalApiProvider,
    modelId: String,
    baseUrl: String,
    hasApiKey: Boolean,
    lyricsTranslationEnabled: Boolean,
    trackInsightsEnabled: Boolean,
    testStatus: String?,
    testInProgress: Boolean,
    onSelectProvider: (com.lastwave.app.data.api.ExternalApiProvider) -> Unit,
    onUpdateModelId: (String) -> Unit,
    onUpdateBaseUrl: (String) -> Unit,
    onSaveApiKey: (String) -> Unit,
    onClearApiKey: () -> Unit,
    onToggleLyricsTranslation: (Boolean) -> Unit,
    onToggleTrackInsights: (Boolean) -> Unit,
    onTestConnection: (String) -> Unit,
) {
    val isPitchBlack = com.lastwave.app.ui.theme.LocalPitchBlackOled.current
    val liquidGlass = LocalLiquidGlass.current
    val shape = CardOuterShape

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
                    com.lastwave.app.data.api.ExternalApiProvider.entries.forEachIndexed { index, provider ->
                        val isSelected = provider == currentProvider
                        val segPos = when (index) {
                            0 -> com.lastwave.app.ui.common.SegmentPosition.Start
                            com.lastwave.app.data.api.ExternalApiProvider.entries.lastIndex -> com.lastwave.app.ui.common.SegmentPosition.End
                            else -> com.lastwave.app.ui.common.SegmentPosition.Middle
                        }
                        val itemShape = com.lastwave.app.ui.common.rememberMagneticSegmentShape(selected = isSelected, position = segPos)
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

            if (currentProvider == com.lastwave.app.data.api.ExternalApiProvider.NONE) {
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
                            onClick = { onSelectProvider(com.lastwave.app.data.api.ExternalApiProvider.GEMINI) },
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
                if (currentProvider != com.lastwave.app.data.api.ExternalApiProvider.NONE) {
                    val isKeyRequired = currentProvider == com.lastwave.app.data.api.ExternalApiProvider.GEMINI || currentProvider == com.lastwave.app.data.api.ExternalApiProvider.OPENAI || currentProvider == com.lastwave.app.data.api.ExternalApiProvider.CLAUDE || currentProvider == com.lastwave.app.data.api.ExternalApiProvider.OPENROUTER || currentProvider == com.lastwave.app.data.api.ExternalApiProvider.GROQ || currentProvider == com.lastwave.app.data.api.ExternalApiProvider.DEEPSEEK
                    val keyFieldLabel = if (isKeyRequired) "API Key" else "API Key (Optional)"
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(keyFieldLabel, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            if (hasApiKey) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Text("Encrypted & Saved", style = com.lastwave.app.ui.theme.MicroBadgeStyle, color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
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
                            com.lastwave.app.ui.common.ExpressiveInlineLoadingIndicator(size = 18.dp, color = MaterialTheme.colorScheme.onPrimary)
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

