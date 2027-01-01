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

@Composable
internal fun StreamBufferTuningCard(
    minBufferMs: Int,
    maxBufferMs: Int,
    playbackBufferMs: Int,
    onBufferChange: (min: Int, max: Int, start: Int, rebuffer: Int) -> Unit,
) {
    val liquidGlass = LocalLiquidGlass.current
    val shape = CardOuterShape
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)),
        modifier = Modifier.fillMaxWidth().liquidGlassChrome(shape, liquidGlass),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Waves, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Stream Buffer Tuning", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("ExoPlayer buffer duration limits", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text("Min Buffer: ${minBufferMs / 1000}s", style = MaterialTheme.typography.labelSmall)
            Slider(
                value = minBufferMs.toFloat(),
                onValueChange = { onBufferChange(it.toInt(), maxBufferMs, playbackBufferMs, 5000) },
                valueRange = 5000f..60000f,
            )
            Text("Max Buffer: ${maxBufferMs / 1000}s", style = MaterialTheme.typography.labelSmall)
            Slider(
                value = maxBufferMs.toFloat(),
                onValueChange = { onBufferChange(minBufferMs, it.toInt(), playbackBufferMs, 5000) },
                valueRange = 15000f..120000f,
            )
        }
    }
}

@Composable
internal fun StreamCodecCard(
    currentCodec: com.specttre404.lastxwave.data.local.PreferredAudioCodec,
    onSelectCodec: (com.specttre404.lastxwave.data.local.PreferredAudioCodec) -> Unit,
) {
    val liquidGlass = LocalLiquidGlass.current
    val shape = CardOuterShape
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)),
        modifier = Modifier.fillMaxWidth().liquidGlassChrome(shape, liquidGlass),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.HighQuality, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Stream Codec Forcing", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Select preferred audio container & codec", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                com.specttre404.lastxwave.data.local.PreferredAudioCodec.entries.forEach { codec ->
                    val isSelected = codec == currentCodec
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectCodec(codec) },
                        label = { Text(codec.label, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }
        }
    }
}

@Composable
internal fun CacheQuotaCard(
    currentQuotaMb: Long,
    cacheSizeText: String,
    pitchBlackMonochrome: Boolean = false,
    onSelectQuotaMb: (Long) -> Unit,
    onClearCache: () -> Unit,
) {
    val liquidGlass = LocalLiquidGlass.current
    val shape = CardOuterShape
    val isDark = com.specttre404.lastxwave.ui.theme.LocalIsDarkTheme.current
    val effectivePitchBlack = pitchBlackMonochrome && isDark
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = if (effectivePitchBlack) Color.Black else liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentColor = if (effectivePitchBlack) Color.White else MaterialTheme.colorScheme.onSurface,
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (effectivePitchBlack) Color.White.copy(alpha = 0.35f) else Color.Transparent,
        ),
        modifier = Modifier.fillMaxWidth().then(if (effectivePitchBlack) Modifier else Modifier.liquidGlassChrome(shape, liquidGlass)),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Download, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Disk Cache Quota", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    com.specttre404.lastxwave.ui.common.RollingMetricBadge(
                        value = "Used: $cacheSizeText",
                        style = TabularNumericStyle,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                OutlinedButton(onClick = onClearCache) {
                    Text("Clear Cache", style = MaterialTheme.typography.labelSmall)
                }
            }
            val quotas = listOf(256L to "256 MB", 512L to "512 MB", 1024L to "1 GB", 2048L to "2 GB", 4096L to "4 GB", -1L to "Unlimited")
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            ) {
                quotas.forEachIndexed { index, (mb, label) ->
                    val isSelected = mb == currentQuotaMb
                    val segPos = when (index) {
                        0 -> SegmentPosition.Start
                        quotas.lastIndex -> SegmentPosition.End
                        else -> SegmentPosition.Middle
                    }
                    val itemShape = rememberMagneticSegmentShape(selected = isSelected, position = segPos)
                    val interactionSource = remember { MutableInteractionSource() }
                    Surface(
                        onClick = { onSelectQuotaMb(mb) },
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
                            Text(label, style = TabularNumericStyle)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CrossfeedPresetsCard(
    enabled: Boolean,
    levelDb: Float,
    cutoffHz: Float,
    onToggle: (Boolean) -> Unit,
    onChange: (levelDb: Float, cutoffHz: Float) -> Unit,
) {
    Card(
        shape = CardOuterShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Headset, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Binaural Headphone Crossfeed (BS2B)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Reduces fatigue by simulating acoustic room decay", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = enabled, onCheckedChange = onToggle)
            }
            if (enabled) {
                val presets = listOf(
                    "Bauer" to (4.5f to 700f),
                    "Chu Moy" to (6.0f to 700f),
                    "Jan Meier" to (9.5f to 650f),
                    "Studio" to (3.5f to 800f),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    presets.forEach { (name, pair) ->
                        val isSelected = kotlin.math.abs(levelDb - pair.first) < 0.1f && kotlin.math.abs(cutoffHz - pair.second) < 10f
                        FilterChip(
                            selected = isSelected,
                            onClick = { onChange(pair.first, pair.second) },
                            label = { Text(name, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
                Text("Crossfeed Level: ${"%.1f".format(levelDb)} dB", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = levelDb,
                    onValueChange = { onChange(it, cutoffHz) },
                    valueRange = 3.0f..9.5f,
                )
            }
        }
    }
}

@Composable
internal fun SilenceTrimmingCard(
    thresholdDb: Float,
    minDurationMs: Long,
    onChange: (thresholdDb: Float, minDurationMs: Long) -> Unit,
) {
    val liquidGlass = LocalLiquidGlass.current
    val shape = CardOuterShape
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)),
        modifier = Modifier.fillMaxWidth().liquidGlassChrome(shape, liquidGlass),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Filled.VolumeOff, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Silence Trimming Parameters", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Skip leading/trailing dead air in audio streams", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text("Threshold: ${"%.1f".format(thresholdDb)} dB", style = MaterialTheme.typography.labelSmall)
            Slider(
                value = thresholdDb,
                onValueChange = { onChange(it, minDurationMs) },
                valueRange = -60.0f..-25.0f,
            )
            Text("Min Silence Duration: $minDurationMs ms", style = MaterialTheme.typography.labelSmall)
            Slider(
                value = minDurationMs.toFloat(),
                onValueChange = { onChange(thresholdDb, it.toLong()) },
                valueRange = 50f..1500f,
            )
        }
    }
}

@Composable
internal fun AudiophileDspLabCard(
    currentRoutingMode: BitPerfectRoutingMode,
    onSelectRoutingMode: (BitPerfectRoutingMode) -> Unit,
    persistedMbcPreset: Int = 0,
    onSelectMbcPreset: (Int) -> Unit,
    persistedStereoBalance: Float = 0f,
    onChangeBalance: (Float) -> Unit,
    persistedMonoDownmix: Boolean = false,
    onToggleMono: (Boolean) -> Unit,
    persistedHearingGuardLimitDb: Float = 0f,
    onChangeHearingGuard: (Float) -> Unit,
    pitchBlackMonochrome: Boolean = false,
    onApplyLiveprogText: (String) -> Unit,
) {
    val liquidGlass = LocalLiquidGlass.current
    val shape = CardOuterShape
    var liveprogText by remember { mutableStateOf("") }
    var selectedMbcPreset by remember(persistedMbcPreset) { mutableIntStateOf(persistedMbcPreset) }
    var balance by remember(persistedStereoBalance) { mutableFloatStateOf(persistedStereoBalance) }
    var monoEnabled by remember(persistedMonoDownmix) { mutableStateOf(persistedMonoDownmix) }
    var hearingGuardLimitDb by remember(persistedHearingGuardLimitDb) { mutableFloatStateOf(persistedHearingGuardLimitDb) }

    val isDark = com.specttre404.lastxwave.ui.theme.LocalIsDarkTheme.current
    val effectivePitchBlack = pitchBlackMonochrome && isDark

    Card(
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = if (effectivePitchBlack) Color.Black else liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentColor = if (effectivePitchBlack) Color.White else MaterialTheme.colorScheme.onSurface,
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (effectivePitchBlack) Color.White.copy(alpha = 0.35f) else Color.Transparent,
        ),
        modifier = Modifier.fillMaxWidth().then(if (effectivePitchBlack) Modifier else Modifier.liquidGlassChrome(shape, liquidGlass)),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Audiophile Hardware & DSP Lab", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Bit-Perfect routing, MBC Night Mode & EEL2 scripting", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // Bit-Perfect Routing Mode
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Bit-Perfect Routing Architecture", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BitPerfectRoutingMode.entries.forEach { mode ->
                        val isSelected = mode == currentRoutingMode
                        val cardColor = when {
                            effectivePitchBlack -> Color.Black
                            isSelected -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.50f)
                        }
                        val cardContentColor = when {
                            effectivePitchBlack -> Color.White
                            isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        val cardBorder = BorderStroke(
                            1.dp,
                            when {
                                isSelected -> if (effectivePitchBlack) Color.White else MaterialTheme.colorScheme.primary
                                effectivePitchBlack -> Color.White.copy(alpha = 0.25f)
                                else -> Color.Transparent
                            },
                        )
                        Surface(
                            onClick = { onSelectRoutingMode(mode) },
                            shape = RoundedCornerShape(12.dp),
                            color = cardColor,
                            contentColor = cardContentColor,
                            border = cardBorder,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(mode.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    Text(mode.description, style = MaterialTheme.typography.bodySmall, color = if (effectivePitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (isSelected) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = if (effectivePitchBlack) Color.White else MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // MBC Dynamics Presets
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Multi-Band Dynamics (MBC)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                val mbcPresets = listOf("Off", "Light", "Medium", "Strong", "Night Mode")
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    mbcPresets.forEachIndexed { idx, name ->
                        FilterChip(
                            selected = selectedMbcPreset == idx,
                            onClick = {
                                selectedMbcPreset = idx
                                onSelectMbcPreset(idx)
                            },
                            label = { Text(name, style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"), maxLines = 1, softWrap = false) },
                        )
                    }
                }
            }

            // Stereo Balance & Mono Downmix
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "L/R Stereo Balance (${"%.2f".format(balance)})",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.SemiBold,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    if (kotlin.math.abs(balance) > 0.01f) {
                        TextButton(
                            onClick = {
                                balance = 0f
                                onChangeBalance(0f)
                            },
                        ) {
                            Text("Center (0.0)", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Mono", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(end = 4.dp))
                        Switch(
                            checked = monoEnabled,
                            onCheckedChange = {
                                monoEnabled = it
                                onToggleMono(it)
                            },
                        )
                    }
                }
                Slider(
                    value = balance,
                    onValueChange = {
                        balance = it
                        onChangeBalance(it)
                    },
                    valueRange = -1f..1f,
                )
            }

            // Hearing Guard
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Hearing Guard Output Ceiling (${if (hearingGuardLimitDb == 0f) "Off" else "${"%.1f".format(hearingGuardLimitDb)} dBFS"})",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
                Slider(
                    value = hearingGuardLimitDb,
                    onValueChange = {
                        hearingGuardLimitDb = it
                        onChangeHearingGuard(it)
                    },
                    valueRange = -24f..0f,
                )
            }

            // Liveprog EEL2 Script Loader
            var showEelScriptEditor by remember { mutableStateOf(false) }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showEelScriptEditor = !showEelScriptEditor }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Advanced DSP Script (EEL2)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Icon(
                        if (showEelScriptEditor) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = "Toggle EEL2 script editor",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (showEelScriptEditor) {
                    androidx.compose.material3.OutlinedTextField(
                        value = liveprogText,
                        onValueChange = { liveprogText = it },
                        placeholder = { Text("Paste desc: ... slider1: ... @sample script", style = MaterialTheme.typography.bodySmall) },
                        modifier = Modifier.fillMaxWidth().height(90.dp),
                    )
                    Button(
                        onClick = {
                            if (liveprogText.isNotBlank()) {
                                onApplyLiveprogText(liveprogText)
                            }
                        },
                        modifier = Modifier.align(Alignment.End),
                    ) {
                        Text("Load DSP Script", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}


@Composable
internal fun AudioOffloadCard(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    val liquidGlass = LocalLiquidGlass.current
    val shape = CardOuterShape
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)),
        modifier = Modifier.fillMaxWidth().liquidGlassChrome(shape, liquidGlass),
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Hardware Audio Offload", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Direct SoC DSP tunneling for ultra-low screen-off power", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = enabled, onCheckedChange = onToggle)
        }
    }
}

@Composable
internal fun ConvolutionIrCard(
    wetLevel: Float,
    activePresetId: String = "off",
    preDelayMs: Float = 15f,
    onSelectPreset: ((com.specttre404.lastxwave.data.audio.ConvolutionRoomPreset) -> Unit)? = null,
    onSelectFile: () -> Unit,
    onWetChange: (Float) -> Unit,
    onPreDelayChange: ((Float) -> Unit)? = null,
    player: com.specttre404.lastxwave.playback.MusicPlayer,
    onClearIr: (() -> Unit)? = null,
) {
    var localPreDelayMs by remember(preDelayMs) { mutableFloatStateOf(preDelayMs) }
    var tailTrim by remember { mutableFloatStateOf(0.85f) }
    var stereoWidth by remember { mutableFloatStateOf(1.4f) }
    var lowCutHz by remember { mutableFloatStateOf(80f) }
    var highCutHz by remember { mutableFloatStateOf(14000f) }

    val activePreset = com.specttre404.lastxwave.data.audio.ConvolutionRoomPreset.fromId(activePresetId)
    val badgeText = when {
        activePreset != null -> "${activePreset.label} • 48 kHz • ${activePreset.frameCount} taps (${activePreset.frameCount * 1000 / 48_000} ms)"
        activePresetId == com.specttre404.lastxwave.data.audio.ConvolutionRoomPreset.CUSTOM_WAV_ID -> "Custom WAV IR active • max 16,384 taps"
        else -> "Bypassed — dry signal untouched"
    }

    Card(
        shape = CardOuterShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth().wrapContentHeight(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("FIR Convolution Studio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Room acoustics & partitioned C++20 overlap-add reverb", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (onClearIr != null && activePresetId != "off") {
                    TextButton(onClick = onClearIr) {
                        Text("Zero Out", fontWeight = FontWeight.Bold)
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            ) {
                Text(
                    badgeText,
                    style = TabularNumericStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }

            // Procedural Room IR Presets
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                com.specttre404.lastxwave.data.audio.ConvolutionRoomPreset.entries.forEach { preset ->
                    val selected = activePresetId == preset.id
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectPreset?.invoke(preset) },
                        label = { Text(preset.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) },
                    )
                }
                FilterChip(
                    selected = activePresetId == com.specttre404.lastxwave.data.audio.ConvolutionRoomPreset.CUSTOM_WAV_ID,
                    onClick = onSelectFile,
                    label = { Text("Custom WAV", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) },
                )
            }

            Canvas(modifier = Modifier.fillMaxWidth().height(60.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainerLowest)) {
                val step = size.width / 48f
                val activeFrac = if (activePresetId == "off") 0.12f else 0.78f * tailTrim
                for (i in 0 until 48) {
                    val decay = kotlin.math.exp(-i / (16f + (activePreset?.decaySeconds ?: 0.08f) * 180f))
                    val curveHeight = (decay * size.height * activeFrac).coerceAtLeast(3f)
                    drawRect(
                        color = Color(0xFF00E5FF).copy(alpha = if (activePresetId == "off") 0.28f else 0.75f),
                        topLeft = androidx.compose.ui.geometry.Offset(i * step, size.height - curveHeight),
                        size = androidx.compose.ui.geometry.Size(step * 0.75f, curveHeight),
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = onSelectFile, modifier = Modifier.weight(1f)) {
                    Text("Load Custom WAV")
                }
                if (onClearIr != null) {
                    OutlinedButton(onClick = onClearIr) {
                        Text("Bypass IR")
                    }
                }
            }

            Text("Wet / Dry Blend: ${(wetLevel * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
            Slider(value = wetLevel, onValueChange = onWetChange, valueRange = 0f..1f)

            Text("Pre-Delay: ${localPreDelayMs.toInt()} ms", style = MaterialTheme.typography.labelSmall)
            Slider(
                value = localPreDelayMs,
                onValueChange = {
                    localPreDelayMs = it
                    onPreDelayChange?.invoke(it)
                    player.setConvolutionParams(localPreDelayMs, tailTrim, stereoWidth, lowCutHz, highCutHz)
                },
                valueRange = 0f..100f,
            )
            val preDelaySteps = remember { (0..100 step 5).toList() }
            val nearestPreDelayIdx = preDelaySteps.indices.minByOrNull { kotlin.math.abs(preDelaySteps[it] - localPreDelayMs.toInt()) } ?: 3
            com.specttre404.lastxwave.ui.common.PrismWheelPicker(
                items = preDelaySteps,
                selectedIndex = nearestPreDelayIdx,
                labelOf = { "$it ms" },
                onSelectedIndexChange = { idx ->
                    val nextMs = preDelaySteps[idx].toFloat()
                    localPreDelayMs = nextMs
                    onPreDelayChange?.invoke(nextMs)
                    player.setConvolutionParams(nextMs, tailTrim, stereoWidth, lowCutHz, highCutHz)
                },
            )

            Text("Stereo Widening: ${"%.1f".format(stereoWidth)}x", style = MaterialTheme.typography.labelSmall)
            Slider(
                value = stereoWidth,
                onValueChange = {
                    stereoWidth = it
                    player.setConvolutionParams(localPreDelayMs, tailTrim, stereoWidth, lowCutHz, highCutHz)
                },
                valueRange = 0.5f..2.5f,
            )

            Text("Low-Cut Filter: ${lowCutHz.toInt()} Hz", style = MaterialTheme.typography.labelSmall)
            Slider(
                value = lowCutHz,
                onValueChange = {
                    lowCutHz = it
                    player.setConvolutionParams(localPreDelayMs, tailTrim, stereoWidth, lowCutHz, highCutHz)
                },
                valueRange = 20f..500f,
            )

            Text("High-Cut Filter: ${highCutHz.toInt()} Hz", style = MaterialTheme.typography.labelSmall)
            Slider(
                value = highCutHz,
                onValueChange = {
                    highCutHz = it
                    player.setConvolutionParams(localPreDelayMs, tailTrim, stereoWidth, lowCutHz, highCutHz)
                },
                valueRange = 2000f..20000f,
            )
        }
    }
}

@Composable
internal fun ProAudioRigStudioCard(
    misc: MiscSettings,
    viewModel: SettingsViewModel,
) {
    val context = LocalContext.current
    val activeRig = remember(misc.outputProfilesJson) {
        com.specttre404.lastxwave.playback.AudioOutputProfileManager.detectActiveOutputType(context)
    }
    val savedProfiles = remember(misc.outputProfilesJson) {
        com.specttre404.lastxwave.playback.AudioOutputProfileManager.decodeProfiles(misc.outputProfilesJson)
    }
    val liquidGlass = LocalLiquidGlass.current
    val shape = CardOuterShape

    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)),
        modifier = Modifier.fillMaxWidth().wrapContentHeight().liquidGlassChrome(shape, liquidGlass),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Pro Rig Studio & Output Profiles", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Active rig: ${activeRig.label} • ${savedProfiles.size}/5 stashed • zero-clip soft-knee boost",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = viewModel::stashOutputAudioProfileForActiveRig, modifier = Modifier.weight(1f)) {
                    Text("Stash Profile (${activeRig.label})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Auto-Switch Rig Profile", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text("Flips EQ & DSP live when you swap DAC, cans, or car", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = misc.autoSwitchOutputProfile, onCheckedChange = viewModel::setAutoSwitchOutputProfile)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Pause on Unplug", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text("Auto-hush instantly when cans or BT disconnect", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = misc.pauseOnOutputUnplug, onCheckedChange = viewModel::setPauseOnOutputUnplug)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Auto-Resume on Reconnect", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text("Picks up the bop if your rig snaps back within 15 min", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = misc.autoResumeOnReconnect, onCheckedChange = viewModel::setAutoResumeOnReconnect)
            }

            Text("Audio Focus Mode", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                com.specttre404.lastxwave.playback.AudioFocusMode.entries.forEach { mode ->
                    FilterChip(
                        selected = misc.audioFocusMode == mode.id,
                        onClick = { viewModel.setAudioFocusMode(mode) },
                        label = { Text(mode.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) },
                    )
                }
            }

            Text("Volume Boost (Soft-Knee Limiter): +${"%.1f".format(misc.volumeBoostDb)} dB", style = MaterialTheme.typography.labelSmall)
            Slider(
                value = misc.volumeBoostDb,
                onValueChange = viewModel::setVolumeBoostDb,
                valueRange = 0f..12f,
            )

            Text("Hardware Volume Steps: ${misc.hardwareVolumeSteps}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 30, 50).forEach { steps ->
                    FilterChip(
                        selected = misc.hardwareVolumeSteps == steps,
                        onClick = { viewModel.setHardwareVolumeSteps(steps) },
                        label = { Text("$steps steps", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) },
                    )
                }
            }

            Text("ReplayGain & LUFS Leveler", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                com.specttre404.lastxwave.playback.ReplayGainMode.entries.forEach { rgMode ->
                    FilterChip(
                        selected = misc.replayGainMode == rgMode.id,
                        onClick = { viewModel.setReplayGainMode(rgMode) },
                        label = { Text(rgMode.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) },
                    )
                }
            }
            Text("Target LUFS: ${"%.1f".format(misc.replayGainTargetLufs)} LUFS", style = MaterialTheme.typography.labelSmall)
            Slider(
                value = misc.replayGainTargetLufs,
                onValueChange = viewModel::setReplayGainTargetLufs,
                valueRange = -18f..-11f,
            )
            Text("Untagged Fallback Preamp: ${if (misc.replayGainFallbackPreampDb > 0f) "+" else ""}${"%.1f".format(misc.replayGainFallbackPreampDb)} dB", style = MaterialTheme.typography.labelSmall)
            Slider(
                value = misc.replayGainFallbackPreampDb,
                onValueChange = viewModel::setReplayGainFallbackPreampDb,
                valueRange = -6f..6f,
            )

            Text("Gapless Pre-Buffer: ${misc.gaplessPrebufferMs} ms", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0, 500, 1500, 3000).forEach { ms ->
                    FilterChip(
                        selected = misc.gaplessPrebufferMs == ms,
                        onClick = { viewModel.setGaplessPrebufferMs(ms) },
                        label = { Text("${ms}ms", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) },
                    )
                }
            }

            Text("Skip-Silence Threshold: ${"%.0f".format(misc.silenceThresholdDb)} dB", style = MaterialTheme.typography.labelSmall)
            Slider(
                value = misc.silenceThresholdDb,
                onValueChange = viewModel::setSilenceThresholdDb,
                valueRange = -50f..-30f,
            )
            Text("Skip-Silence Min Gap: ${misc.minSilenceDurationMs} ms", style = MaterialTheme.typography.labelSmall)
            Slider(
                value = misc.minSilenceDurationMs.toFloat(),
                onValueChange = { viewModel.setMinSilenceDurationMs(it.toLong()) },
                valueRange = 150f..1000f,
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Live DSP Telemetry Meters", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text("Peak L/R, LUFS & phase correlation inside EQ + Player", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = misc.showRealtimeAudioMeters, onCheckedChange = viewModel::setShowRealtimeAudioMeters)
            }
        }
    }
}

@Composable
internal fun DecoupledSpeedPitchCard(
    player: com.specttre404.lastxwave.playback.MusicPlayer,
) {
    var speed by remember { mutableFloatStateOf(1.0f) }
    var pitchSemitones by remember { mutableFloatStateOf(0.0f) }

    val liquidGlass = LocalLiquidGlass.current
    val shape = CardOuterShape
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)),
        modifier = Modifier.fillMaxWidth().wrapContentHeight().liquidGlassChrome(shape, liquidGlass),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Decoupled Speed & Pitch", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Scale playback tempo without altering musical key, or shift semitones independently", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Text("Playback Speed: ${"%.2f".format(speed)}x", style = MaterialTheme.typography.labelSmall)
            Slider(
                value = speed,
                onValueChange = {
                    speed = it
                    player.setDecoupledSpeedAndPitch(speed, pitchSemitones)
                },
                valueRange = 0.5f..2.0f,
            )

            Text("Key Pitch Shift: ${if (pitchSemitones > 0) "+" else ""}${"%.1f".format(pitchSemitones)} st", style = MaterialTheme.typography.labelSmall)
            Slider(
                value = pitchSemitones,
                onValueChange = {
                    pitchSemitones = it
                    player.setDecoupledSpeedAndPitch(speed, pitchSemitones)
                },
                valueRange = -12.0f..12.0f,
            )
        }
    }
}

@Composable
internal fun UsbDirectOutputCard(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    val liquidGlass = LocalLiquidGlass.current
    val shape = CardOuterShape
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)),
        modifier = Modifier.fillMaxWidth().wrapContentHeight().liquidGlassChrome(shape, liquidGlass),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("USB Audio Class 2 Direct Output", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text("Bypass Android system audio mixer pipeline for external USB DAC bit-perfect delivery", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = enabled, onCheckedChange = onToggle)
        }
    }
}






@Composable
internal fun AutoEqCard(
    onOpenSearch: () -> Unit,
) {
    Card(
        shape = CardOuterShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("AutoEQ Headphone Targets (4,000+)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Apply calibrated Harman target curves", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            OutlinedButton(onClick = onOpenSearch, modifier = Modifier.fillMaxWidth()) {
                Text("Browse Headphone Profiles")
            }
        }
    }
}
