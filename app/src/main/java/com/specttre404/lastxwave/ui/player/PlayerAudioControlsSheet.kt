@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.specttre404.lastxwave.ui.player

import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.platform.LocalConfiguration
import com.specttre404.lastxwave.playback.haptics.BassHapticDriver
import com.specttre404.lastxwave.ui.player.spatial.SpatialPanningPuckView
import com.specttre404.lastxwave.ui.visualizer.OrbitalParticleSphereView
import android.content.Intent
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.specttre404.lastxwave.ui.common.PredictiveBackScreen
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import com.specttre404.lastxwave.ui.common.adaptiveContentWidth
import com.specttre404.lastxwave.ui.common.isTabletOrWideScreen
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import com.specttre404.lastxwave.ui.common.SegmentPosition
import com.specttre404.lastxwave.ui.common.rememberMagneticSegmentShape
import com.specttre404.lastxwave.ui.common.ExpressiveIconSizes
import com.specttre404.lastxwave.ui.theme.MicroBadgeStyle
import com.specttre404.lastxwave.ui.theme.SectionKickerStyle
import com.specttre404.lastxwave.ui.theme.TabularNumericStyle
import com.specttre404.lastxwave.ui.theme.PlayerTitleStyle
import com.specttre404.lastxwave.ui.theme.PlayerArtistStyle
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.zIndex
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.Share
import kotlin.math.roundToInt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.palette.graphics.Palette
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.toBitmap
import androidx.media3.common.Player
import com.specttre404.lastxwave.data.generate.GeneratedTrack
import com.specttre404.lastxwave.data.lyrics.LyricsRepository
import com.specttre404.lastxwave.data.lyrics.LyricsResult
import com.specttre404.lastxwave.data.playlist.PlaylistRepository
import com.specttre404.lastxwave.data.playlist.SavedPlaylist
import com.specttre404.lastxwave.data.playlist.LIKED_SONGS_MODE
import com.specttre404.lastxwave.data.local.LyricsAnimation
import com.specttre404.lastxwave.data.local.LyricsUiVersion
import com.specttre404.lastxwave.playback.MusicPlayer
import com.specttre404.lastxwave.playback.MusicPlayerState
import com.specttre404.lastxwave.playback.PlaybackChromeState
import com.specttre404.lastxwave.playback.PlaybackProgressState
import com.specttre404.lastxwave.playback.PlayableTrack
import kotlinx.coroutines.isActive
import com.specttre404.lastxwave.ui.common.ArtworkImage
import com.specttre404.lastxwave.ui.common.ExpressiveInlineLoadingIndicator
import com.specttre404.lastxwave.ui.theme.fusion.ExpressiveMotion
import com.specttre404.lastxwave.ui.common.PlaylistCover
import com.specttre404.lastxwave.ui.common.TrackContextMenuSheet
import com.specttre404.lastxwave.ui.common.TrackMenuCapabilities
import com.specttre404.lastxwave.ui.common.TrackMenuTarget
import com.specttre404.lastxwave.ui.theme.fusion.expressivePressScale
import com.specttre404.lastxwave.ui.theme.fusion.rememberIsScreenOn
import com.specttre404.lastxwave.ui.theme.fusion.LocalLiquidGlass
import com.specttre404.lastxwave.ui.theme.fusion.LiquidGlassSurface
import com.specttre404.lastxwave.ui.theme.fusion.liquidGlassChrome
import com.specttre404.lastxwave.ui.theme.fusion.liquidGlassContainerColor
import com.specttre404.lastxwave.ui.theme.fusion.liquidGlassSource
import com.specttre404.lastxwave.ui.theme.fusion.LocalLiquidGlassBackdrop
import com.specttre404.lastxwave.ui.theme.fusion.LocalLiquidGlassOverlayBackdrop
import com.specttre404.lastxwave.ui.theme.fusion.LiquidGlassPreset
import com.specttre404.lastxwave.ui.theme.fusion.BackdropBlur
import com.specttre404.lastxwave.util.runCatchingCancellable
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SpatialAudioPuckSheet(
    player: MusicPlayer,
    onDismiss: () -> Unit,
) {
    val isPitchBlack = com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled.current
    val primaryAccent = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.primary
    var roomSize by remember { mutableFloatStateOf(0.6f) }
    var azimuthAngle by remember { mutableFloatStateOf(0.5f) }
    var elevationAngle by remember { mutableFloatStateOf(18.0f) }
    var headTrackingGain by remember { mutableFloatStateOf(1.3f) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "3D Soundstage & Spatial Radar Puck",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Bold,
                ),
                color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Interactive HRTF 3D spatial acoustic positioning, damping & room reverb radar",
                style = MaterialTheme.typography.bodySmall,
                color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.50f),
                border = BorderStroke(1.dp, if (isPitchBlack) Color.White.copy(alpha = 0.28f) else Color.Transparent),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                            .pointerInput(Unit) {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    val centerPtX = size.width * 0.5f
                                    val centerPtY = size.height * 0.5f
                                    val radarRadius = (size.width.coerceAtMost(size.height) * 0.5f) * 0.42f
                                    val dx = change.position.x - centerPtX
                                    val dy = change.position.y - centerPtY
                                    val dist = kotlin.math.sqrt(dx * dx + dy * dy)
                                    val newRoom = (dist / radarRadius.coerceAtLeast(1f)).coerceIn(0.1f, 1.5f)
                                    val angleRad = kotlin.math.atan2(dx.toDouble(), -dy.toDouble()).toFloat()
                                    val newAzimuth = ((angleRad / (Math.PI.toFloat() * 1.5f)) + 0.5f).coerceIn(0.0f, 1.0f)
                                    roomSize = newRoom
                                    azimuthAngle = newAzimuth
                                    player.setSpatialAudio(true, roomSize, azimuthAngle, elevationAngle, headTrackingGain)
                                }
                            },
                    ) {
                        val centerPt = androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.5f)
                        val radarRadius = size.minDimension * 0.42f

                        drawCircle(color = primaryAccent.copy(alpha = 0.12f), radius = radarRadius, center = centerPt)
                        drawCircle(color = primaryAccent.copy(alpha = 0.25f), radius = radarRadius * 0.66f, center = centerPt)
                        drawCircle(color = primaryAccent.copy(alpha = 0.40f), radius = radarRadius * 0.33f, center = centerPt)

                        drawLine(color = primaryAccent.copy(alpha = 0.3f), start = androidx.compose.ui.geometry.Offset(centerPt.x - radarRadius, centerPt.y), end = androidx.compose.ui.geometry.Offset(centerPt.x + radarRadius, centerPt.y), strokeWidth = 1.5f)
                        drawLine(color = primaryAccent.copy(alpha = 0.3f), start = androidx.compose.ui.geometry.Offset(centerPt.x, centerPt.y - radarRadius), end = androidx.compose.ui.geometry.Offset(centerPt.x, centerPt.y + radarRadius), strokeWidth = 1.5f)

                        val angleRad = (azimuthAngle - 0.5f) * Math.PI.toFloat() * 1.5f
                        val distance = radarRadius * roomSize.coerceIn(0.2f, 1.0f)
                        val puckX = centerPt.x + kotlin.math.sin(angleRad.toDouble()).toFloat() * distance
                        val puckY = centerPt.y - kotlin.math.cos(angleRad.toDouble()).toFloat() * distance
                        val puckOffset = androidx.compose.ui.geometry.Offset(puckX, puckY)

                        drawLine(color = primaryAccent, start = centerPt, end = puckOffset, strokeWidth = 3f)
                        drawCircle(color = Color.White, radius = 8f, center = centerPt)
                        drawCircle(color = primaryAccent, radius = 14f, center = puckOffset)
                    }
                }
            }

            Text("Room Size: ${"%.2f".format(roomSize)}", style = com.specttre404.lastxwave.ui.theme.TabularNumericStyle, color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface)
            Slider(
                value = roomSize,
                onValueChange = {
                    roomSize = it
                    player.setSpatialAudio(true, roomSize, azimuthAngle, elevationAngle, headTrackingGain)
                },
                valueRange = 0.1f..1.5f,
            )

            Text("Damping: ${(azimuthAngle * 100).toInt()}%", style = com.specttre404.lastxwave.ui.theme.TabularNumericStyle, color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface)
            Slider(
                value = azimuthAngle,
                onValueChange = {
                    azimuthAngle = it
                    player.setSpatialAudio(true, roomSize, azimuthAngle, elevationAngle, headTrackingGain)
                },
                valueRange = 0.0f..1.0f,
            )

            Text("Haas Delay: ${"%.1f".format(elevationAngle.coerceIn(1f, 35f))} ms", style = com.specttre404.lastxwave.ui.theme.TabularNumericStyle, color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface)
            Slider(
                value = elevationAngle.coerceIn(1f, 35f),
                onValueChange = {
                    elevationAngle = it
                    player.setSpatialAudio(true, roomSize, azimuthAngle, elevationAngle, headTrackingGain)
                },
                valueRange = 1f..35f,
            )

            Text("Stereo Width: ${"%.2f".format(headTrackingGain)}x", style = com.specttre404.lastxwave.ui.theme.TabularNumericStyle, color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface)
            Slider(
                value = headTrackingGain,
                onValueChange = {
                    headTrackingGain = it
                    player.setSpatialAudio(true, roomSize, azimuthAngle, elevationAngle, headTrackingGain)
                },
                valueRange = 0.5f..2.0f,
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlayerAudioControlsSheet(
    state: MusicPlayerState,
    player: MusicPlayer,
    onDismiss: () -> Unit,
    onSavePreset: (key: String, speed: Float, pitch: Float, vol: Float) -> Unit,
    onResetPreset: (key: String) -> Unit,
    bassHapticsEnabled: Boolean = false,
    bassHapticsIntensity: Float = 0.7f,
    doubleTapSeekSeconds: Int = 10,
    onToggleBassHaptics: (Boolean) -> Unit = {},
    onChangeBassIntensity: (Float) -> Unit = {},
    onChangeDoubleTapSeekSeconds: (Int) -> Unit = {},
) {
    var speed by remember(state.speed) { mutableFloatStateOf(state.speed) }
    var softwareVol by remember(state.softwareVolume) { mutableFloatStateOf(state.softwareVolume) }
    var pitchSemitones by remember { mutableFloatStateOf(0f) }
    var lofiPresetOn by remember { mutableStateOf(false) }
    var slowedPresetOn by remember { mutableStateOf(false) }
    val keyLockOn by player.keyLockEnabled.collectAsStateWithLifecycle()
    val signalPath by player.signalPath.collectAsStateWithLifecycle()
    val abLoopState by player.abLoopState.collectAsStateWithLifecycle()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            var showLiveMeters by remember { mutableStateOf(true) }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Sound Rig, DSP & Speed Deck", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onClick = { showLiveMeters = !showLiveMeters }) {
                    Text(if (showLiveMeters) "Hide Meters" else "Live Meters", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
            if (showLiveMeters) {
                RealtimeAudioMetersOverlay(
                    isPlaying = state.isPlaying,
                    pollMeters = player::getAudioMeters,
                    compact = true,
                )
            }

            // 1. A-B Loop Controls
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("A–B Loop Repeater", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Surface(
                        shape = CircleShape,
                        color = if (abLoopState.isActive || abLoopState.isSettingB) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                    ) {
                        Text(
                            text = com.specttre404.lastxwave.playback.AbLoopController.formatBadge(abLoopState),
                            style = com.specttre404.lastxwave.ui.theme.TabularNumericStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                            color = if (abLoopState.isActive || abLoopState.isSettingB) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            player.toggleAbLoopPoint()
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        val stepLabel = when {
                            abLoopState.pointAMs == null -> "Pin A"
                            abLoopState.pointBMs == null -> "Pin B"
                            else -> "Drop Loop"
                        }
                        Text(stepLabel, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { player.setLoopA(state.positionMs) },
                        modifier = Modifier.weight(1f),
                    ) {
                        val aText = state.loopA?.let { "A: %d:%02d".format(it / 60000, (it / 1000) % 60) } ?: "Set A"
                        Text(aText, style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"))
                    }
                    Button(
                        onClick = {
                            player.clearABLoop()
                            player.clearAbLoopState()
                        },
                        enabled = state.loopA != null || state.loopB != null || abLoopState.pointAMs != null,
                    ) {
                        Text("Clear", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // 1b. Double-Tap Art Seek Step
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Double-Tap Art Skip Step", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                val stepOptions = listOf(5, 10, 15, 30)
                com.specttre404.lastxwave.ui.theme.fusion.ExpressiveConnectedButtonGroup(
                    items = stepOptions.map { "${it}s" to (doubleTapSeekSeconds == it) },
                    onSelect = { idx -> onChangeDoubleTapSeekSeconds(stepOptions[idx]) },
                )
            }

            // 2. Repeat N Times
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Spin N Times", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    if (state.repeatNRemaining > 0) {
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                            Text("x${state.repeatNRemaining}", modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }
                val repeatCounts = listOf(0 to "Off", 2 to "2x", 3 to "3x", 5 to "5x", 10 to "10x")
                com.specttre404.lastxwave.ui.theme.fusion.ExpressiveConnectedButtonGroup(
                    items = repeatCounts.map { (cnt, lbl) -> lbl to (state.repeatNRemaining == cnt) },
                    onSelect = { idx -> player.setRepeatN(repeatCounts[idx].first) },
                )
            }

            // 3. Software Volume Slider
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("In-App Gain Trim", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    if (signalPath.bitPerfect) {
                        Text("Bypassed (No-Cap Passthrough)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    } else {
                        Text("${(softwareVol * 100).toInt()}%", style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"))
                    }
                }
                Slider(
                    value = softwareVol,
                    onValueChange = {
                        softwareVol = it
                        player.setSoftwareVolume(it)
                    },
                    enabled = !signalPath.bitPerfect,
                    valueRange = 0f..1f,
                )
            }

            // 4. Auto Speed, OST / Pitch Tuning & 1-Tap Vibes
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Auto Speed (${"%.2f".format(speed)}x)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                val autoSpeeds = listOf(0.85f, 0.95f, 1.00f, 1.05f, 1.15f, 1.25f)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    autoSpeeds.forEach { preset ->
                        FilterChip(
                            selected = kotlin.math.abs(speed - preset) < 0.01f,
                            onClick = {
                                speed = preset
                                player.setPlaybackSpeed(preset)
                            },
                            label = { Text("${"%.2f".format(preset)}x", style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
                Slider(
                    value = speed,
                    onValueChange = {
                        speed = it
                        player.setPlaybackSpeed(it)
                    },
                    valueRange = 0.5f..2.0f,
                )
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (pitchSemitones == 0f) "Pitch / OST Tuning (0 st)" else "Pitch / OST Tuning (${if (pitchSemitones > 0) "+" else ""}${"%.1f".format(pitchSemitones)} st)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    FilterChip(
                        selected = keyLockOn,
                        onClick = { player.toggleKeyLock() },
                        label = { Text("Key Lock", style = MaterialTheme.typography.labelSmall) },
                    )
                }
                Slider(
                    value = pitchSemitones,
                    onValueChange = {
                        pitchSemitones = it
                        player.setDecoupledSpeedAndPitch(speed, it)
                    },
                    valueRange = -6f..6f,
                )
                val pitchSteps = remember { (-12..12).map { it * 0.5f } }
                val nearestPitchIdx = pitchSteps.indices.minByOrNull { kotlin.math.abs(pitchSteps[it] - pitchSemitones) } ?: 12
                com.specttre404.lastxwave.ui.common.PrismWheelPicker(
                    items = pitchSteps,
                    selectedIndex = nearestPitchIdx,
                    labelOf = { st -> if (st > 0f) "+${"%.1f".format(st)} st" else "${"%.1f".format(st)} st" },
                    onSelectedIndexChange = { idx ->
                        val next = pitchSteps[idx]
                        pitchSemitones = next
                        player.setDecoupledSpeedAndPitch(speed, next)
                    },
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = speed == 1.0f && pitchSemitones == 0f && !lofiPresetOn && !slowedPresetOn,
                        onClick = {
                            speed = 1.0f
                            pitchSemitones = 0f
                            lofiPresetOn = false
                            slowedPresetOn = false
                            player.setBitcrusher(false, 10, 4)
                            player.setSlowedReverb(false)
                            player.setDecoupledSpeedAndPitch(1.0f, 0f)
                        },
                        label = { Text("OST Original (0 st)") },
                    )
                    FilterChip(
                        selected = kotlin.math.abs(pitchSemitones + 0.3176f) < 0.02f,
                        onClick = {
                            pitchSemitones = -0.3176f
                            player.setPlaybackPitch(-0.3176f)
                        },
                        label = { Text("432 Hz") },
                    )
                    FilterChip(
                        selected = lofiPresetOn,
                        onClick = {
                            lofiPresetOn = !lofiPresetOn
                            player.setBitcrusher(lofiPresetOn, 10, 4)
                        },
                        label = { Text("Lo-Fi") },
                    )
                    FilterChip(
                        selected = slowedPresetOn,
                        onClick = {
                            slowedPresetOn = !slowedPresetOn
                            speed = if (slowedPresetOn) 0.85f else 1.0f
                            pitchSemitones = 0f
                            player.setSlowedReverb(slowedPresetOn)
                        },
                        label = { Text("Slowed + Reverb") },
                    )
                }
            }

            // 5. Persistent Bass Haptics
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Bass Haptics", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text("Live low-end meter pulses throttled cleanly", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = bassHapticsEnabled,
                        onCheckedChange = onToggleBassHaptics,
                    )
                }
                if (bassHapticsEnabled) {
                    Slider(
                        value = bassHapticsIntensity,
                        onValueChange = onChangeBassIntensity,
                        valueRange = 0.2f..1.0f,
                    )
                }
            }

            // 6. Sing / Vocal Attenuation Slider
            var vocalStrength by remember { mutableFloatStateOf(0.85f) }
            var vocalEnabled by remember { mutableStateOf(false) }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Sing / Vocal Attenuation", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Switch(
                        checked = vocalEnabled,
                        onCheckedChange = {
                            vocalEnabled = it
                            player.setVocalRemover(vocalEnabled, vocalStrength)
                        },
                    )
                }
                if (vocalEnabled) {
                    Slider(
                        value = vocalStrength,
                        onValueChange = {
                            vocalStrength = it
                            player.setVocalRemover(true, it)
                        },
                        valueRange = 0f..1f,
                    )
                }
            }

            // 7. Track Audio Presets
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        val track = state.current ?: return@OutlinedButton
                        val key = track.videoId ?: "${track.artist}|${track.title}"
                        onSavePreset(key, speed, pitchSemitones, softwareVol)
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Save Track Preset", style = MaterialTheme.typography.labelSmall)
                }
                Button(
                    onClick = {
                        val track = state.current ?: return@Button
                        val key = track.videoId ?: "${track.artist}|${track.title}"
                        onResetPreset(key)
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Reset Preset", style = MaterialTheme.typography.labelSmall)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun QuickPlayerEqualizerSheet(
    player: MusicPlayer,
    onDismiss: () -> Unit,
) {
    val isPitchBlack = com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled.current
    val view = LocalView.current
    var eqEnabled by remember { mutableStateOf(true) }
    var preampDb by remember { mutableFloatStateOf(0f) }
    val gains15 = remember { floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f) }
    var band60Hz by remember { mutableFloatStateOf(0f) }
    var band230Hz by remember { mutableFloatStateOf(0f) }
    var band910Hz by remember { mutableFloatStateOf(0f) }
    var band3k6Hz by remember { mutableFloatStateOf(0f) }
    var band14kHz by remember { mutableFloatStateOf(0f) }

    fun updateEq() {
        gains15[0] = band60Hz; gains15[1] = band60Hz; gains15[2] = band60Hz
        gains15[3] = band230Hz; gains15[4] = band230Hz; gains15[5] = band230Hz
        gains15[6] = band910Hz; gains15[7] = band910Hz; gains15[8] = band910Hz
        gains15[9] = band3k6Hz; gains15[10] = band3k6Hz; gains15[11] = band3k6Hz
        gains15[12] = band14kHz; gains15[13] = band14kHz; gains15[14] = band14kHz
        player.setCorrectionEqBands(if (eqEnabled) gains15 else FloatArray(15))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Quick EQ · 31-Band Engine", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface)
                    Text("Real-time C++20 Oboe DSP shaping", style = MaterialTheme.typography.bodySmall, color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = eqEnabled, onCheckedChange = { eqEnabled = it; updateEq() })
            }

            val presets = listOf("Flat", "Bass Boost", "Vocal Presence", "Warm Acoustic", "Electronic", "Studio Reference")
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                presets.forEach { preset ->
                    FilterChip(
                        selected = false,
                        onClick = {
                            com.specttre404.lastxwave.ui.common.ExpressiveHaptics.tick(view)
                            when (preset) {
                                "Bass Boost" -> { band60Hz = 5f; band230Hz = 3f; band910Hz = 0f; band3k6Hz = 1f; band14kHz = 2f }
                                "Vocal Presence" -> { band60Hz = -1f; band230Hz = 0f; band910Hz = 4f; band3k6Hz = 3f; band14kHz = 1f }
                                "Warm Acoustic" -> { band60Hz = 3f; band230Hz = 2f; band910Hz = 1f; band3k6Hz = 0f; band14kHz = -1f }
                                "Electronic" -> { band60Hz = 6f; band230Hz = 4f; band910Hz = -1f; band3k6Hz = 3f; band14kHz = 5f }
                                "Studio Reference" -> { band60Hz = 0f; band230Hz = 0f; band910Hz = 0f; band3k6Hz = 0f; band14kHz = 0f }
                                else -> { band60Hz = 0f; band230Hz = 0f; band910Hz = 0f; band3k6Hz = 0f; band14kHz = 0f }
                            }
                            updateEq()
                        },
                        label = { Text(preset, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            val bands = listOf(
                "60 Hz (Sub-Bass)" to (band60Hz to { v: Float -> band60Hz = v; updateEq() }),
                "230 Hz (Punch)" to (band230Hz to { v: Float -> band230Hz = v; updateEq() }),
                "910 Hz (Mids)" to (band910Hz to { v: Float -> band910Hz = v; updateEq() }),
                "3.6 kHz (Presence)" to (band3k6Hz to { v: Float -> band3k6Hz = v; updateEq() }),
                "14 kHz (Air)" to (band14kHz to { v: Float -> band14kHz = v; updateEq() }),
            )

            bands.forEach { (label, pair) ->
                val (value, onValChange) = pair
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(label, style = MaterialTheme.typography.labelMedium, color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface)
                        Text("${if (value > 0) "+" else ""}${"%.1f".format(value)} dB", style = com.specttre404.lastxwave.ui.theme.TabularNumericStyle, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = value,
                        onValueChange = onValChange,
                        enabled = eqEnabled,
                        valueRange = -12f..12f,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            var showSignalPath by remember { mutableStateOf(false) }
            if (showSignalPath) {
                com.specttre404.lastxwave.ui.settings.SignalPathInspectorSheet(
                    report = player.inspectSignalPath(),
                    onDismiss = { showSignalPath = false },
                )
            }
            OutlinedButton(
                onClick = { showSignalPath = true },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Inspect Signal Path Rig") }
        }
    }
}

