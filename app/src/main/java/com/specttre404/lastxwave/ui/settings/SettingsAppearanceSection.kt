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
import androidx.compose.foundation.layout.navigationBarsPadding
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PrismOpticsCustomizationCard(
    misc: MiscSettings,
    viewModel: SettingsViewModel,
) {
    val context = LocalContext.current
    val view = LocalView.current
    var showAccentWheel by remember { mutableStateOf(false) }

    val glassPerf = com.specttre404.lastxwave.ui.theme.fusion.GlassPerformanceMode.fromId(misc.glassPerformanceMode)
    val cornerScale = com.specttre404.lastxwave.ui.theme.fusion.PrismCornerScale.fromId(misc.prismCornerScale)
    val densityMode = com.specttre404.lastxwave.ui.theme.fusion.UiDensityMode.fromId(misc.uiDensityMode)
    val codecStyle = com.specttre404.lastxwave.ui.theme.fusion.CodecPillStyle.fromId(misc.codecPillStyle)
    val activeIcon = com.specttre404.lastxwave.ui.theme.AppIconStyle.fromId(misc.appIconStyle)

    Card(
        shape = com.specttre404.lastxwave.ui.theme.fusion.rememberPrismCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Prism Optics & Icon Drip", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Optics, blur & 12-bit luminance controls", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Text("Glass Perf Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            val perfModes = com.specttre404.lastxwave.ui.theme.fusion.GlassPerformanceMode.entries
            com.specttre404.lastxwave.ui.theme.fusion.ExpressiveConnectedButtonGroup(
                items = perfModes.map { it.algoLabel to (glassPerf == it) },
                onSelect = { idx -> viewModel.setGlassPerformanceMode(perfModes[idx]) },
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Specular Reflections & Depth", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Calibrated top-rim catchlight & diagonal sheen on floating chrome",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = misc.prismReflectionsEnabled,
                    onCheckedChange = viewModel::setPrismReflectionsEnabled,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Venom Fluid Flip", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Smooth 380ms radial theme reveal with frame-0 bar sync",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = misc.venomFlipEnabled,
                    onCheckedChange = viewModel::setVenomFlipEnabled,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Animated Cover / Loop Canvas", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Opt-in local artwork motion; paused in Battery Saver, Lyrics & screen-off",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = misc.motionCoverEnabled,
                    onCheckedChange = viewModel::setMotionCoverEnabled,
                )
            }

            Text("Corner Curvature Scale", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            val cornerScales = com.specttre404.lastxwave.ui.theme.fusion.PrismCornerScale.entries
            com.specttre404.lastxwave.ui.theme.fusion.ExpressiveConnectedButtonGroup(
                items = cornerScales.map { it.algoLabel to (cornerScale == it) },
                onSelect = { idx -> viewModel.setPrismCornerScale(cornerScales[idx]) },
            )

            Text("Row Density Vibe", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            val densities = com.specttre404.lastxwave.ui.theme.fusion.UiDensityMode.entries
            com.specttre404.lastxwave.ui.theme.fusion.ExpressiveConnectedButtonGroup(
                items = densities.map { it.algoLabel to (densityMode == it) },
                onSelect = { idx -> viewModel.setUiDensityMode(densities[idx]) },
            )

            // Reworked 5-stop Calibrated UI Density Scale (single root LocalDensity + tempered fontScale)
            val densityPresets = com.specttre404.lastxwave.ui.theme.UiDensityPreset.entries
            val activePreset = com.specttre404.lastxwave.ui.theme.UiDensityPreset.nearestTo(misc.uiScaleFactor)
            val nestedCorner = com.specttre404.lastxwave.ui.theme.fusion.concentricCornerDp(24f, 8f).dp
            Surface(
                shape = RoundedCornerShape(nestedCorner),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "UI Density Scale · ${"%.2f".format(misc.uiScaleFactor)}× (${activePreset.algoLabel})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        androidx.compose.material3.TextButton(
                            onClick = { viewModel.setUiScaleFactor(com.specttre404.lastxwave.ui.theme.UiDensityPreset.NATIVE_1X.scale) },
                        ) {
                            Text("Reset 1.0×", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        densityPresets.forEach { preset ->
                            FilterChip(
                                selected = activePreset == preset,
                                onClick = {
                                    com.specttre404.lastxwave.ui.common.ExpressiveHaptics.tick(view)
                                    viewModel.setUiScaleFactor(preset.scale)
                                },
                                label = { Text("${preset.algoLabel} (${"%.2f".format(preset.scale)}×)", style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                    Slider(
                        value = misc.uiScaleFactor.coerceIn(
                            com.specttre404.lastxwave.ui.theme.UiDensityPreset.MIN_SCALE,
                            com.specttre404.lastxwave.ui.theme.UiDensityPreset.MAX_SCALE,
                        ),
                        onValueChange = { next ->
                            viewModel.setUiScaleFactor((kotlin.math.round(next * 100f) / 100f))
                        },
                        valueRange = com.specttre404.lastxwave.ui.theme.UiDensityPreset.MIN_SCALE..com.specttre404.lastxwave.ui.theme.UiDensityPreset.MAX_SCALE,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Preview: ${activePreset.description}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val (_, temperedFont) = com.specttre404.lastxwave.ui.theme.computeScaledDensity(1f, 1f, misc.uiScaleFactor)
                        Text(
                            "Text ${"%.2f".format(temperedFont)}×",
                            style = com.specttre404.lastxwave.ui.theme.TabularNumericStyle,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            // Harmonious Prism Trio & 9-OS Metadata DNA Card (45/30/25 · 21/13/11/17/9/4/14/7/4 = 100%)
            var showDnaBreakdown by remember { mutableStateOf(false) }
            Surface(
                shape = RoundedCornerShape(nestedCorner),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth().clickable { showDnaBreakdown = !showDnaBreakdown },
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Prism Trio 45/30/25 · 9-OS (${com.specttre404.lastxwave.ui.theme.fusion.HarmoniousPrismBlendRegistry.totalBlendPercent()}%)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            if (showDnaBreakdown) "Collapse" else "Inspect 9 OS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().height(9.dp).clip(CircleShape),
                    ) {
                        com.specttre404.lastxwave.ui.theme.fusion.HarmoniousPrismBlendRegistry.pillars.forEach { pillar ->
                            Box(
                                modifier = Modifier
                                    .weight(pillar.weightPercent.toFloat())
                                    .fillMaxHeight()
                                    .background(Color(pillar.swatchHex)),
                            )
                        }
                    }
                    if (showDnaBreakdown) {
                        com.specttre404.lastxwave.ui.theme.fusion.HarmoniousPrismBlendRegistry.pillars.forEach { pillar ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "${pillar.osName} · ${pillar.designLanguage}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        "${pillar.canaryChannel} — ${pillar.ownedSubsystem}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    "${pillar.weightPercent}%",
                                    style = com.specttre404.lastxwave.ui.theme.TabularNumericStyle,
                                    color = Color(pillar.swatchHex),
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            Text("Font Family Vibe", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            val activeFont = com.specttre404.lastxwave.ui.theme.AppFontFamily.fromId(misc.selectedFontFamily)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                com.specttre404.lastxwave.ui.theme.AppFontFamily.entries.forEach { fam ->
                    FilterChip(
                        selected = activeFont == fam,
                        onClick = {
                            com.specttre404.lastxwave.ui.common.ExpressiveHaptics.tick(view)
                            viewModel.setSelectedFontFamily(fam)
                        },
                        label = { Text(fam.algoLabel, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            Text("Codec & Link Telemetry Pill", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            val codecStyles = com.specttre404.lastxwave.ui.theme.fusion.CodecPillStyle.entries
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                codecStyles.forEach { st ->
                    FilterChip(
                        selected = codecStyle == st,
                        onClick = {
                            com.specttre404.lastxwave.ui.common.ExpressiveHaptics.tick(view)
                            viewModel.setCodecPillStyle(st)
                        },
                        label = { Text(st.algoLabel, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Custom Accent Wheel", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        if (misc.customAccentColorArgb != 0L) "Locked: ${AccentColorHexParser.formatHexRgb(misc.customAccentColorArgb)}" else "Pick any HSL shade or #RRGGBB hex",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(onClick = { showAccentWheel = true }) {
                    if (misc.customAccentColorArgb != 0L) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(Color(misc.customAccentColorArgb.toInt())),
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text("Tune Drip", style = MaterialTheme.typography.labelSmall)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Hide MiniPlayer on Scroll Down", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Drops dock cleanly during deep scrolls; pops right back up", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = misc.hideMiniPlayerOnScrollDown,
                    onCheckedChange = viewModel::setHideMiniPlayerOnScrollDown,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Lockscreen Cover Blur", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Softens cover art pushed to system lockscreen & media card", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = misc.lockscreenCoverBlurEnabled,
                    onCheckedChange = viewModel::setLockscreenCoverBlurEnabled,
                )
            }

            Text("App Icon Drip (4 Matched Acoustic Crests)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                com.specttre404.lastxwave.ui.theme.AppIconStyle.entries.forEach { iconStyle ->
                    val selected = activeIcon == iconStyle
                    val palette = com.specttre404.lastxwave.ui.theme.fusion.LocalPrismSurfacePalette.current
                    val ringBrush = if (selected) {
                        com.specttre404.lastxwave.ui.theme.fusion.safeLinearGradient(
                            listOf(palette.accentFill, palette.accentInk),
                        )
                    } else {
                        com.specttre404.lastxwave.ui.theme.fusion.safeLinearGradient(
                            listOf(palette.inkSubtle.copy(alpha = 0.24f), Color.Transparent),
                        )
                    }
                    Surface(
                        onClick = {
                            com.specttre404.lastxwave.ui.common.ExpressiveHaptics.tick(view)
                            viewModel.setAppIconStyle(context, iconStyle)
                            android.widget.Toast.makeText(context, "Crest equipped: ${iconStyle.algoLabel}", android.widget.Toast.LENGTH_SHORT).show()
                        },
                        shape = com.specttre404.lastxwave.ui.theme.fusion.rememberPrismCornerShape(18.dp),
                        border = BorderStroke(if (selected) 2.dp else 1.dp, ringBrush),
                        color = if (selected) palette.s2 else palette.s1,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            // 100% 1-to-1 preview: renders the EXACT adaptive bg + fg vectors used by <activity-alias>
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(com.specttre404.lastxwave.ui.theme.fusion.prismCornerShape(14.dp, com.specttre404.lastxwave.ui.theme.fusion.PrismCornerScale.PLUSH)),
                                contentAlignment = Alignment.Center,
                            ) {
                                androidx.compose.foundation.Image(
                                    painter = androidx.compose.ui.res.painterResource(iconStyle.backgroundRes),
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                )
                                androidx.compose.foundation.Image(
                                    painter = androidx.compose.ui.res.painterResource(iconStyle.foregroundRes),
                                    contentDescription = iconStyle.algoLabel,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                                )
                            }
                            Text(
                                text = iconStyle.algoLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = palette.ink,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                textAlign = TextAlign.Center,
                            )
                            if (selected) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                ) {
                                    Text(
                                        text = "Equipped",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAccentWheel) {
        AccentColorWheelSheet(
            initialArgb = misc.customAccentColorArgb,
            onApply = { argb -> viewModel.setCustomAccentColorArgb(argb) },
            onReset = { viewModel.setCustomAccentColorArgb(0L) },
            onDismiss = { showAccentWheel = false },
        )
    }
}

@Composable
internal fun MiniPlayerSwipeCard(
    currentStyle: com.specttre404.lastxwave.data.local.MiniPlayerSwipeStyle,
    onSelectStyle: (com.specttre404.lastxwave.data.local.MiniPlayerSwipeStyle) -> Unit,
) {
    Card(
        shape = CardOuterShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.TouchApp, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Mini Player Gesture Behavior", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Configure swipe gesture on dock bar", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                com.specttre404.lastxwave.data.local.MiniPlayerSwipeStyle.entries.forEach { style ->
                    val isSelected = style == currentStyle
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectStyle(style) },
                        label = { Text(style.title, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
internal fun LyricsTypographyCard(
    fontSize: Int,
    lineSpacing: Int,
    blurRadius: Int,
    onChange: (fontSize: Int, lineSpacing: Int, blurRadius: Int) -> Unit,
) {
    Card(
        shape = CardOuterShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Lyrics, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Lyrics Typography & Blur", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Customize font size, line spacing & inactive line blur", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text("Font Size: ${fontSize}sp", style = MaterialTheme.typography.labelSmall)
            Slider(
                value = fontSize.toFloat(),
                onValueChange = { onChange(it.toInt(), lineSpacing, blurRadius) },
                valueRange = 18f..36f,
            )
            Text("Line Spacing: ${lineSpacing}dp", style = MaterialTheme.typography.labelSmall)
            Slider(
                value = lineSpacing.toFloat(),
                onValueChange = { onChange(fontSize, it.toInt(), blurRadius) },
                valueRange = 8f..24f,
            )
            Text("Inactive Blur Radius: ${blurRadius}dp", style = MaterialTheme.typography.labelSmall)
            Slider(
                value = blurRadius.toFloat(),
                onValueChange = { onChange(fontSize, lineSpacing, it.toInt()) },
                valueRange = 0f..8f,
            )
        }
    }
}

@Composable
internal fun NavigationBarTabsCard(
    visibleTabs: Set<String>,
    onToggleTab: (String) -> Unit,
) {
    Card(
        shape = CardOuterShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Dashboard, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Navigation Bar Tabs", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Toggle visibility of bottom navigation bar items", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            val allTabs = listOf("feed" to "Feed", "discover" to "Discover", "playlists" to "Playlists", "stats" to "Stats")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                allTabs.forEach { (id, label) ->
                    val isVisible = id in visibleTabs
                    FilterChip(
                        selected = isVisible,
                        onClick = { onToggleTab(id) },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }
        }
    }
}


@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AudiophileThemePaletteCard(
    currentPalette: String = "",
    onSelectPreset: (String) -> Unit,
) {
    Card(
        shape = CardOuterShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth().wrapContentHeight(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Audiophile Theme Palettes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Curated design systems and color palettes", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val palettes = listOf("Dynamic Monet", "Catppuccin", "Nord", "Dracula", "Tokyo Night", "Pure #000")
                palettes.forEach { name ->
                    FilterChip(
                        selected = currentPalette.equals(name, ignoreCase = true),
                        onClick = { onSelectPreset(name) },
                        label = { Text(name, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }
        }
    }
}

/**
 * Four coordinated shades derived from one preset hex via HSV — Dark,
 * Medium, Light, and a punchier Accent tone — used to render a real
 * multi-tone palette preview inside each Accent tile instead of one flat
 * swatch. Order returned: [dark, medium, light, accent].
 *
 * Tuned for a muted, Material You / Monet feel rather than raw HSV
 * vibrance: saturation is capped well below 100% even for the "accent"
 * shade (Monet's HCT-derived tonal palettes rarely reach full chroma —
 * that's what read as oversaturated here), and the value range is narrower so
 * "dark" and "light" stay closer to the preset's own character instead of
 * swinging to near-black/near-white extremes.
 */
internal fun accentShades(hex: String): List<Color> {
    val argb = android.graphics.Color.parseColor(hex)
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(argb, hsv)
    val (h, s, v) = hsv
    val mutedBase = s * 0.72f // the single biggest lever for "less oversaturated"

    fun shade(saturation: Float, value: Float): Color {
        val arr = floatArrayOf(h, saturation.coerceIn(0f, 0.82f), value.coerceIn(0.2f, 0.92f))
        return Color(android.graphics.Color.HSVToColor(arr))
    }

    return listOf(
        shade(mutedBase.coerceAtLeast(0.42f), v * 0.62f), // dark
        shade(mutedBase, v * 0.80f), // medium — closest to the preset's own tone
        shade((mutedBase * 0.55f), (v + (1f - v) * 0.45f).coerceAtLeast(0.78f)), // light
        shade((mutedBase * 1.15f), (v * 0.95f)), // accent — a touch richer, never maxed out
    )
}

/** Renders a preset's four shades as a 2x2 block grid filling the tile,
 *  so selecting a preset previews its whole coordinated palette rather
 *  than one flat color. */
@Composable
internal fun PaletteTilePreview(hex: String) {
    val shades = remember(hex) { accentShades(hex) }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.weight(1f).fillMaxWidth()) {
            Box(Modifier.weight(1f).fillMaxHeight().background(shades[0]))
            Box(Modifier.weight(1f).fillMaxHeight().background(shades[1]))
        }
        Row(Modifier.weight(1f).fillMaxWidth()) {
            Box(Modifier.weight(1f).fillMaxHeight().background(shades[2]))
            Box(Modifier.weight(1f).fillMaxHeight().background(shades[3]))
        }
    }
}


/**
 * One expressive accent tile: a real elevated square swatch (Modifier.shadow
 * — a true drop shadow, not Card's tonal-elevation color blend, which would
 * otherwise wash out the exact color a swatch is supposed to preview),
 * a spring scale/elevation lift on selection, a genuine ripple on tap, and
 * an animated check badge. [content] draws the tile's fill — a flat color
 * for presets, an icon-on-surface treatment for Mono/Custom.
 */
@Composable
internal fun ColorTile(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable (Boolean) -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else if (selected) 1.04f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "tileScale",
    )
    val elevation by animateDpAsState(
        targetValue = if (selected) 8.dp else 2.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tileElevation",
    )
    val borderColor by androidx.compose.animation.animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "tileBorder",
    )
    val tileShape = RoundedCornerShape(20.dp)

    Column(
        modifier = modifier.scale(scale),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                // Real shadow, not tonal elevation — keeps every tile's
                // color a true, undistorted preview of the accent it
                // represents (see GenerateScreen's ModeCard fix for why
                // Card's own elevation param is the wrong tool for this).
                .shadow(elevation = elevation, shape = tileShape, clip = false)
                .clip(tileShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    onClick = onClick,
                )
                .border(2.5.dp, borderColor, tileShape),
            contentAlignment = Alignment.Center,
        ) {
            content(selected)
            androidx.compose.animation.AnimatedVisibility(
                visible = selected,
                enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.scaleIn(),
                exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.scaleOut(),
                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
            ) {
                Box(
                    Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ColorWheelSheet(onDismiss: () -> Unit, onApply: (Color) -> Unit) {
    val sheetState = rememberModalBottomSheetState()
    var hue by remember { mutableStateOf(4f) }
    var saturation by remember { mutableStateOf(0.75f) }
    var lightness by remember { mutableStateOf(0.5f) }
    val previewColor = Color.hsl(hue, saturation, lightness)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .adaptiveContentWidth(maxWidth = 560.dp)
                .align(Alignment.CenterHorizontally)
                .padding(20.dp),
        ) {
            Text("Custom Color", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(previewColor),
            )
            Spacer(Modifier.height(20.dp))
            Text("Hue", style = MaterialTheme.typography.labelLarge)
            Slider(value = hue, onValueChange = { hue = it }, valueRange = 0f..360f)
            Text("Saturation", style = MaterialTheme.typography.labelLarge)
            Slider(value = saturation, onValueChange = { saturation = it }, valueRange = 0f..1f)
            Text("Lightness", style = MaterialTheme.typography.labelLarge)
            Slider(value = lightness, onValueChange = { lightness = it }, valueRange = 0.15f..0.85f)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, shape = ExpressivePillShape, modifier = Modifier.weight(1f).height(48.dp)) { Text("Bail") }
                Button(onClick = { onApply(previewColor) }, shape = ExpressivePillShape, modifier = Modifier.weight(1f).height(48.dp)) { Text("Lock Tint") }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

// -- Experimental 31-band equalizer (Settings → Experimental → Equalizer) --

internal const val EQ_MAX_DB = EQ_MAX_GAIN_DB

/**
 * Bottom sheet to pick from 8 experimental lyrics animation physics profiles.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LyricsAnimationSheet(
    wordByWord: Boolean,
    onWordByWordChange: (Boolean) -> Unit,
    showTranslation: Boolean,
    onShowTranslationChange: (Boolean) -> Unit,
    showPhonetic: Boolean,
    onShowPhoneticChange: (Boolean) -> Unit,
    current: LyricsAnimation,
    onSelect: (LyricsAnimation) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val liquidGlass = LocalLiquidGlass.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        scrimColor = Color.Black.copy(alpha = 0.48f),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .adaptiveContentWidth(maxWidth = 640.dp)
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.size(42.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Lyrics,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Column {
                    Text(
                        text = "Lyrics Animation",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Real-time motion physics & optical tracking",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            SettingsToggleCard(
                icon = Icons.Filled.Lyrics,
                iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
                iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                title = "Word-by-word lyrics",
                subtitle = "Turn off to use LRCLIB line-by-line lyrics",
                checked = wordByWord,
                onCheckedChange = onWordByWordChange,
            )

            SettingsToggleCard(
                icon = Icons.Filled.Language,
                iconContainer = MaterialTheme.colorScheme.primaryContainer,
                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                title = stringResource(R.string.settings_show_translation),
                subtitle = stringResource(R.string.settings_show_translation_sub),
                checked = showTranslation,
                onCheckedChange = onShowTranslationChange,
            )

            SettingsToggleCard(
                icon = Icons.Filled.TextFields,
                iconContainer = MaterialTheme.colorScheme.secondaryContainer,
                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                title = stringResource(R.string.settings_show_phonetic),
                subtitle = stringResource(R.string.settings_show_phonetic_sub),
                checked = showPhonetic,
                onCheckedChange = onShowPhoneticChange,
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(LyricsAnimation.entries.toTypedArray(), key = { it.id }) { anim ->
                    val isSelected = anim == current
                    val cardShape = RoundedCornerShape(18.dp)

                    Surface(
                        shape = cardShape,
                        color = liquidGlassContainerColor(if (isSelected) {
                            if (liquidGlass) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)
                            else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.70f)
                        } else {
                            if (liquidGlass) MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.90f)
                            else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.50f)
                        }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .liquidGlassChrome(cardShape, liquidGlass)
                            .clickable {
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                onSelect(anim)
                            },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainerLowest,
                                modifier = Modifier.size(24.dp),
                            ) {
                                if (isSelected) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = anim.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isSelected && liquidGlass) MaterialTheme.colorScheme.onPrimaryContainer
                                    else if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = anim.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isSelected && liquidGlass) {
                                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// Security, Privacy & Ad Blocker Settings Card

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SeekbarStyleSheet(
    currentStyle: com.specttre404.lastxwave.data.local.SeekbarStyle,
    onSelectStyle: (com.specttre404.lastxwave.data.local.SeekbarStyle) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val palette = com.specttre404.lastxwave.ui.theme.fusion.LocalPrismSurfacePalette.current
    val view = LocalView.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = palette.s1,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .adaptiveContentWidth(maxWidth = 640.dp)
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .padding(bottom = 24.dp + safeDrawingBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "9-OS Official Seekbar Styles",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = palette.ink,
            )
            Text(
                "Live preview across Canary / Nightly / Dev OS engines",
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkMuted,
            )
            com.specttre404.lastxwave.ui.player.PrismSeekbarStyle.entries.forEach { style ->
                val isSelected = style == currentStyle
                Surface(
                    onClick = {
                        com.specttre404.lastxwave.ui.common.ExpressiveHaptics.select(view)
                        onSelectStyle(style)
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) palette.s2 else palette.bg,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    style.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isSelected) palette.accentInk else palette.ink,
                                )
                                Text(
                                    style.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted,
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    Icons.Filled.Check,
                                    contentDescription = "Selected",
                                    tint = palette.accentInk,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        com.specttre404.lastxwave.ui.player.PrismSeekbar(
                            positionMs = 96_000L,
                            durationMs = 200_000L,
                            isPlaying = isSelected,
                            onSeek = {},
                            style = style,
                            trackKey = "preview_${style.id}",
                            showTimeLabels = false,
                        )
                    }
                }
            }
        }
    }
}
