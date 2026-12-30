@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.lastwave.app.ui.player

import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.platform.LocalConfiguration
import com.lastwave.app.playback.haptics.BassHapticDriver
import com.lastwave.app.ui.player.spatial.SpatialPanningPuckView
import com.lastwave.app.ui.visualizer.OrbitalParticleSphereView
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
import com.lastwave.app.ui.common.PredictiveBackScreen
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
import com.lastwave.app.ui.common.adaptiveContentWidth
import com.lastwave.app.ui.common.isTabletOrWideScreen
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
import com.lastwave.app.ui.common.SegmentPosition
import com.lastwave.app.ui.common.rememberMagneticSegmentShape
import com.lastwave.app.ui.common.ExpressiveIconSizes
import com.lastwave.app.ui.theme.MicroBadgeStyle
import com.lastwave.app.ui.theme.SectionKickerStyle
import com.lastwave.app.ui.theme.TabularNumericStyle
import com.lastwave.app.ui.theme.PlayerTitleStyle
import com.lastwave.app.ui.theme.PlayerArtistStyle
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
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
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.Share
import kotlin.math.roundToInt
import androidx.compose.material.icons.rounded.Speed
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
import com.lastwave.app.data.generate.GeneratedTrack
import com.lastwave.app.data.lyrics.LyricsRepository
import com.lastwave.app.data.lyrics.LyricsResult
import com.lastwave.app.data.playlist.PlaylistRepository
import com.lastwave.app.data.playlist.SavedPlaylist
import com.lastwave.app.data.playlist.LIKED_SONGS_MODE
import com.lastwave.app.data.local.LyricsAnimation
import com.lastwave.app.data.local.LyricsUiVersion
import com.lastwave.app.playback.MusicPlayer
import com.lastwave.app.playback.MusicPlayerState
import com.lastwave.app.playback.PlaybackChromeState
import com.lastwave.app.playback.PlaybackProgressState
import com.lastwave.app.playback.PlayableTrack
import kotlinx.coroutines.isActive
import com.lastwave.app.ui.common.ArtworkImage
import com.lastwave.app.ui.common.ExpressiveInlineLoadingIndicator
import com.lastwave.app.ui.theme.fusion.ExpressiveMotion
import com.lastwave.app.ui.common.PlaylistCover
import com.lastwave.app.ui.common.TrackContextMenuSheet
import com.lastwave.app.ui.common.TrackMenuCapabilities
import com.lastwave.app.ui.common.TrackMenuTarget
import com.lastwave.app.ui.theme.fusion.expressivePressScale
import com.lastwave.app.ui.theme.fusion.rememberIsScreenOn
import com.lastwave.app.ui.theme.fusion.LocalLiquidGlass
import com.lastwave.app.ui.theme.fusion.LiquidGlassSurface
import com.lastwave.app.ui.theme.fusion.liquidGlassChrome
import com.lastwave.app.ui.theme.fusion.liquidGlassContainerColor
import com.lastwave.app.ui.theme.fusion.liquidGlassSource
import com.lastwave.app.ui.theme.fusion.prismGlassContainer
import com.lastwave.app.ui.theme.fusion.LocalLiquidGlassBackdrop
import com.lastwave.app.ui.theme.fusion.LocalLiquidGlassOverlayBackdrop
import com.lastwave.app.ui.theme.fusion.LiquidGlassPreset
import com.lastwave.app.ui.theme.fusion.BackdropBlur
import com.lastwave.app.util.runCatchingCancellable
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.math.abs


@Composable
internal fun PlayerArtwork(
    track: PlayableTrack,
    modifier: Modifier,
    corner: androidx.compose.ui.unit.Dp,
    decodeSizePx: Int? = null,
    coverStyle: com.lastwave.app.data.local.PlayerCoverStyle = com.lastwave.app.data.local.PlayerCoverStyle.SQUARE_COVER,
    isPlaying: Boolean = false,
) {
    Box(modifier.clip(RoundedCornerShape(corner)).background(MaterialTheme.colorScheme.surfaceContainerHighest), contentAlignment = Alignment.Center) {
        ArtworkImage(
            name = track.title,
            artist = track.artist,
            embeddedUrl = track.artworkUrl,
            fallbackIcon = Icons.Filled.MusicNote,
            modifier = Modifier.fillMaxSize(),
            decodeSizePx = decodeSizePx,
        )
    }
}

@Composable
internal fun MainControls(
    state: MusicPlayerState,
    player: MusicPlayer,
    isTranslucent: Boolean = false,
    ambientPrimary: Color? = null,
) {
    val view = androidx.compose.ui.platform.LocalView.current
    val isDark = com.lastwave.app.ui.theme.LocalIsDarkTheme.current
    val isPitchBlack = com.lastwave.app.ui.theme.LocalPitchBlackOled.current
    val fabBackground = when {
        isPitchBlack || isTranslucent || isDark -> Color.White
        else -> (ambientPrimary ?: MaterialTheme.colorScheme.primary)
    }
    val fabForeground = if (fabBackground.luminance() > 0.5f) Color(0xFF0B0F1A) else Color.White

    val prevInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val isPrevPressed by prevInteraction.collectIsPressedAsState()
    val prevScale by animateFloatAsState(if (isPrevPressed) 0.85f else 1.0f, ExpressiveMotion.spatialSpring(), label = "prevScale")

    val playInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val isPlayPressed by playInteraction.collectIsPressedAsState()
    val playScale by animateFloatAsState(
        targetValue = if (isPlayPressed) 0.88f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "playScale",
    )

    val nextInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val isNextPressed by nextInteraction.collectIsPressedAsState()
    val nextScale by animateFloatAsState(if (isNextPressed) 0.85f else 1.0f, ExpressiveMotion.spatialSpring(), label = "nextScale")

    Row(
        Modifier.fillMaxWidth().prismGlassContainer(mergeDistance = 18.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = {
                com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                player.toggleShuffle()
            },
            modifier = Modifier.size(44.dp),
        ) {
            com.lastwave.app.ui.common.PrismTransportIcon(
                resId = com.lastwave.app.ui.common.PrismTransportIcons.shuffleRes,
                contentDescription = "Shuffle",
                tint = if (state.shuffleEnabled) (if (isPitchBlack) Color.White else MaterialTheme.colorScheme.primary) else Color.White.copy(alpha = 0.65f),
                activeDot = state.shuffleEnabled,
                activeOutline = state.shuffleEnabled,
                dotColor = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp),
            )
        }
        LiquidGlassSurface(
            glassModifier = Modifier.liquidGlassChrome(CircleShape, LocalLiquidGlass.current, LiquidGlassPreset.PlayerControls),
            onClick = { com.lastwave.app.ui.common.ExpressiveHaptics.thud(view); player.previous() },
            interactionSource = prevInteraction,
            shape = CircleShape,
            color = liquidGlassContainerColor(if (isTranslucent) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.40f)),
            contentColor = Color.White,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier
                .size(if (isTranslucent) 54.dp else 58.dp)
                .graphicsLayer {
                    scaleX = prevScale
                    scaleY = prevScale
                },
        ) {
            Box(contentAlignment = Alignment.Center) {
                com.lastwave.app.ui.common.PrismTransportIcon(
                    resId = com.lastwave.app.ui.common.PrismTransportIcons.skipPreviousRes,
                    contentDescription = "Previous",
                    tint = Color.White,
                    modifier = Modifier.size(if (isTranslucent) 28.dp else 31.dp),
                )
            }
        }
        LiquidGlassSurface(
            glassModifier = Modifier.liquidGlassChrome(CircleShape, LocalLiquidGlass.current, LiquidGlassPreset.FloatingControls),
            onClick = { com.lastwave.app.ui.common.ExpressiveHaptics.confirm(view); player.togglePlayPause() },
            interactionSource = playInteraction,
            shape = CircleShape,
            color = fabBackground,
            contentColor = fabForeground,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier
                .size(if (isTranslucent) 72.dp else 76.dp)
                .graphicsLayer {
                    scaleX = playScale
                    scaleY = playScale
                },
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (state.isBuffering) {
                    ExpressiveInlineLoadingIndicator(
                        size = if (isTranslucent) 28.dp else 30.dp,
                        color = fabForeground,
                        strokeWidth = 3.dp,
                    )
                } else {
                    com.lastwave.app.ui.common.PrismAnimatedPlayPauseIcon(
                        isPlaying = state.isPlaying,
                        modifier = Modifier.size(if (isTranslucent) 36.dp else 39.dp),
                        tint = fabForeground,
                    )
                }
            }
        }
        LiquidGlassSurface(
            glassModifier = Modifier.liquidGlassChrome(CircleShape, LocalLiquidGlass.current, LiquidGlassPreset.PlayerControls),
            onClick = { com.lastwave.app.ui.common.ExpressiveHaptics.thud(view); player.next() },
            interactionSource = nextInteraction,
            shape = CircleShape,
            color = liquidGlassContainerColor(if (isTranslucent) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.40f)),
            contentColor = Color.White,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier
                .size(if (isTranslucent) 54.dp else 58.dp)
                .graphicsLayer {
                    scaleX = nextScale
                    scaleY = nextScale
                },
        ) {
            Box(contentAlignment = Alignment.Center) {
                com.lastwave.app.ui.common.PrismTransportIcon(
                    resId = com.lastwave.app.ui.common.PrismTransportIcons.skipNextRes,
                    contentDescription = "Next",
                    tint = Color.White,
                    modifier = Modifier.size(if (isTranslucent) 28.dp else 31.dp),
                )
            }
        }
        IconButton(
            onClick = {
                com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                player.cycleRepeatMode()
            },
            modifier = Modifier.size(44.dp),
        ) {
            val isRepeatOne = state.repeatMode == androidx.media3.common.Player.REPEAT_MODE_ONE
            val isRepeatActive = state.repeatMode != androidx.media3.common.Player.REPEAT_MODE_OFF
            com.lastwave.app.ui.common.PrismTransportIcon(
                resId = if (isRepeatOne) com.lastwave.app.ui.common.PrismTransportIcons.repeatOneRes else com.lastwave.app.ui.common.PrismTransportIcons.repeatAllRes,
                contentDescription = "Repeat",
                tint = if (isRepeatActive) (if (isPitchBlack) Color.White else MaterialTheme.colorScheme.primary) else Color.White.copy(alpha = 0.65f),
                activeDot = isRepeatActive,
                activeOutline = isRepeatActive,
                dotColor = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlayerUtilityControls(
    state: MusicPlayerState,
    player: MusicPlayer,
    isTranslucent: Boolean = false,
    iconOnly: Boolean = false,
    onSavePreset: (key: String, speed: Float, pitch: Float, vol: Float) -> Unit = { _, _, _, _ -> },
    onResetPreset: (key: String) -> Unit = {},
    onOpenLyrics: () -> Unit = {},
    bassHapticsEnabled: Boolean = false,
    bassHapticsIntensity: Float = 0.7f,
    sleepTimerFadeOutEnabled: Boolean = true,
    doubleTapSeekSeconds: Int = 10,
    onToggleBassHaptics: (Boolean) -> Unit = {},
    onChangeBassIntensity: (Float) -> Unit = {},
    onToggleSleepFadeOut: (Boolean) -> Unit = {},
    onChangeDoubleTapSeekSeconds: (Int) -> Unit = {},
) {
    var showSignalPath by remember { mutableStateOf(false) }
    var showAudioControlsSheet by remember { mutableStateOf(false) }
    val signalPath by player.signalPath.collectAsStateWithLifecycle()
    val usbDac by player.usbDacState.collectAsStateWithLifecycle()
    val abLoopState by player.abLoopState.collectAsStateWithLifecycle()
    val edgeButtonBackground = if (isTranslucent) {
        Color.White.copy(alpha = 0.12f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.40f)
    }
    val isPitchBlack = com.lastwave.app.ui.theme.LocalPitchBlackOled.current
    val pillView = LocalView.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = CircleShape,
            color = if (isPitchBlack) Color.Black else Color.White.copy(alpha = 0.11f),
            border = BorderStroke(0.75.dp, Color.White.copy(alpha = if (isPitchBlack) 0.35f else 0.22f)),
            onClick = { showSignalPath = true },
            modifier = Modifier
                .wrapContentWidth()
                .height(34.dp),
        ) {
            Row(
                Modifier.padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Filled.HighQuality,
                    null,
                    tint = Color.White,
                    modifier = Modifier.size(15.dp),
                )
                val isAi = remember(state.current?.videoId, state.current?.title) {
                    player.isAiTrack(state.current)
                }
                val qualityText = (if (isAi) "AI AUDIO • " else "") + qualityLabel(state) + if (signalPath.bitPerfect) " • " + stringResource(com.lastwave.app.R.string.signal_bit_perfect) else ""
                com.lastwave.app.ui.common.RollingMetricBadge(
                    value = qualityText,
                    style = com.lastwave.app.ui.theme.TabularNumericStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.3.sp),
                    color = Color.White,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
        }
        val abActive = abLoopState.isActive || abLoopState.isSettingB
        val abAccent = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.primary
        Surface(
            shape = CircleShape,
            color = when {
                isPitchBlack -> Color.Black
                abActive -> abAccent.copy(alpha = 0.28f)
                else -> Color.White.copy(alpha = 0.11f)
            },
            border = BorderStroke(
                width = if (abActive) 1.dp else 0.75.dp,
                color = if (abActive) abAccent else Color.White.copy(alpha = if (isPitchBlack) 0.35f else 0.22f),
            ),
            onClick = {
                com.lastwave.app.ui.common.ExpressiveHaptics.tick(pillView)
                player.toggleAbLoopPoint()
            },
            modifier = Modifier
                .wrapContentWidth()
                .height(34.dp),
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = com.lastwave.app.playback.AbLoopController.formatBadge(abLoopState),
                    style = com.lastwave.app.ui.theme.TabularNumericStyle.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Bold),
                    color = if (abActive && !isPitchBlack) abAccent else Color.White,
                    maxLines = 1,
                )
            }
        }
    }
    val view = LocalView.current
    var showSleepTimerSheet by remember { mutableStateOf(false) }
    var showQuickEqSheet by remember { mutableStateOf(false) }

    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val chipAccent = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.primary
        val chipColors = FilterChipDefaults.filterChipColors(
            containerColor = if (isPitchBlack) Color.Black else Color.White.copy(alpha = 0.08f),
            labelColor = Color.White,
            selectedContainerColor = if (isPitchBlack) Color.Black else chipAccent.copy(alpha = 0.28f),
            selectedLabelColor = if (isPitchBlack) Color.White else chipAccent,
        )
        val chipBorder = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = false,
            borderColor = Color.White.copy(alpha = if (isPitchBlack) 0.30f else 0.16f),
            selectedBorderColor = chipAccent,
        )

        // 1. Lyrics
        FilterChip(
            selected = false,
            onClick = {
                com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                onOpenLyrics()
            },
            colors = chipColors,
            border = chipBorder,
            label = {
                if (iconOnly) {
                    Icon(Icons.Rounded.Lyrics, contentDescription = "Lyrics", tint = Color.White, modifier = Modifier.size(16.dp))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Lyrics, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("Lyrics", style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
        )

        // 2. Equalizer
        FilterChip(
            selected = showQuickEqSheet,
            onClick = {
                com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                showQuickEqSheet = true
            },
            colors = chipColors,
            border = chipBorder,
            label = {
                if (iconOnly) {
                    Icon(Icons.Rounded.Equalizer, contentDescription = "Equalizer", tint = Color.White, modifier = Modifier.size(16.dp))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Equalizer, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("Equalizer", style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
        )

        if (showQuickEqSheet) {
            QuickPlayerEqualizerSheet(
                player = player,
                onDismiss = { showQuickEqSheet = false },
            )
        }

        // 3. Audio & Speed
        FilterChip(
            selected = showAudioControlsSheet,
            onClick = {
                com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                showAudioControlsSheet = true
            },
            colors = chipColors,
            border = chipBorder,
            label = {
                if (iconOnly) {
                    Icon(Icons.Rounded.Speed, contentDescription = "Audio & Speed", tint = Color.White, modifier = Modifier.size(16.dp))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Speed, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("Audio & Speed", style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
        )

        if (showAudioControlsSheet) {
            PlayerAudioControlsSheet(
                state = state,
                player = player,
                onDismiss = { showAudioControlsSheet = false },
                onSavePreset = onSavePreset,
                onResetPreset = onResetPreset,
                bassHapticsEnabled = bassHapticsEnabled,
                bassHapticsIntensity = bassHapticsIntensity,
                doubleTapSeekSeconds = doubleTapSeekSeconds,
                onToggleBassHaptics = onToggleBassHaptics,
                onChangeBassIntensity = onChangeBassIntensity,
                onChangeDoubleTapSeekSeconds = onChangeDoubleTapSeekSeconds,
            )
        }

        // 4. Bass Haptics (persistent via SettingsPreferences)
        val context = LocalContext.current
        FilterChip(
            selected = bassHapticsEnabled,
            onClick = {
                com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                val next = !bassHapticsEnabled
                onToggleBassHaptics(next)
                val driver = BassHapticDriver.getInstance(context)
                driver.enabled = next
                driver.intensity = bassHapticsIntensity
            },
            colors = chipColors,
            border = chipBorder,
            label = {
                if (iconOnly) {
                    Icon(Icons.Rounded.Vibration, contentDescription = "Bass Haptics", tint = Color.White, modifier = Modifier.size(16.dp))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Vibration, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("Bass Haptics", style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
        )

        // 5. Pitch & Key Lock
        val keyLockOn by player.keyLockEnabled.collectAsStateWithLifecycle()
        var pitchSemitones by remember { mutableFloatStateOf(0f) }
        var showPitchDialog by remember { mutableStateOf(false) }

        FilterChip(
            selected = pitchSemitones != 0f || keyLockOn,
            onClick = {
                com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                showPitchDialog = true
            },
            colors = chipColors,
            border = chipBorder,
            label = {
                if (iconOnly) {
                    Icon(Icons.Rounded.Tune, contentDescription = "Pitch", tint = Color.White, modifier = Modifier.size(16.dp))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text(
                            if (pitchSemitones == 0f) "Pitch: 0st" else "Pitch: ${if (pitchSemitones > 0) "+" else ""}${"%.1f".format(pitchSemitones)}st",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            },
        )

        // 6. 3D Spatial
        var spatialActive by remember { mutableStateOf(false) }
        var showSpatialPuckDialog by remember { mutableStateOf(false) }
        FilterChip(
            selected = spatialActive,
            onClick = {
                com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                spatialActive = !spatialActive
                player.setSpatialAudio(spatialActive, 0.6f, 0.5f, 18.0f, 1.3f)
                if (spatialActive) showSpatialPuckDialog = true
            },
            colors = chipColors,
            border = chipBorder,
            label = {
                if (iconOnly) {
                    Icon(Icons.Rounded.SurroundSound, contentDescription = "Surround Virtualizer", tint = Color.White, modifier = Modifier.size(16.dp))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.SurroundSound, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("3D Spatial", style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
        )

        if (showSpatialPuckDialog) {
            SpatialAudioPuckSheet(
                player = player,
                onDismiss = { showSpatialPuckDialog = false },
            )
        }

        // 7. Lo-Fi
        var lofiActive by remember { mutableStateOf(false) }
        FilterChip(
            selected = lofiActive,
            onClick = {
                com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                lofiActive = !lofiActive
                player.setBitcrusher(lofiActive, 10, 4)
            },
            colors = chipColors,
            border = chipBorder,
            label = {
                if (iconOnly) {
                    Icon(Icons.Rounded.Album, contentDescription = "Lo-Fi", tint = Color.White, modifier = Modifier.size(16.dp))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Album, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("Lo-Fi", style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
        )

        // 8. Slowed + Reverb
        var slowedActive by remember { mutableStateOf(false) }
        FilterChip(
            selected = slowedActive,
            onClick = {
                com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                slowedActive = !slowedActive
                player.setSlowedReverb(slowedActive)
            },
            colors = chipColors,
            border = chipBorder,
            label = {
                if (iconOnly) {
                    Icon(Icons.Rounded.BlurOn, contentDescription = "Slowed + Reverb", tint = Color.White, modifier = Modifier.size(16.dp))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.BlurOn, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("Slowed + Reverb", style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
        )

        // 9. Sleep Timer
        val sleepTimerRemainingMs = state.sleepTimerRemainingMs
        FilterChip(
            selected = sleepTimerRemainingMs != null && sleepTimerRemainingMs > 0L,
            onClick = {
                com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                showSleepTimerSheet = true
            },
            colors = chipColors,
            border = chipBorder,
            label = {
                if (iconOnly) {
                    Icon(Icons.Rounded.Bedtime, contentDescription = "Sleep Timer", tint = Color.White, modifier = Modifier.size(16.dp))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        val timerLabel = sleepTimerRemainingMs?.let { ms ->
                            val mins = (ms / 60000L).coerceAtLeast(1)
                            "Sleep: ${mins}m"
                        } ?: "Sleep Timer"
                        Text(timerLabel, style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
        )

        // 10. Add to Playlist
        val requestAddToPlaylist = LocalAddToPlaylist.current
        FilterChip(
            selected = false,
            onClick = {
                com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                state.current?.let { requestAddToPlaylist(it) }
            },
            colors = chipColors,
            border = chipBorder,
            label = {
                if (iconOnly) {
                    Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = "Add to Playlist", tint = Color.White, modifier = Modifier.size(16.dp))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("Add to Playlist", style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
        )

        // 11. Drop Custom Track Card (Exclusive LastXWave Share Card Studio)
        var showShareCardSheet by remember { mutableStateOf(false) }
        var showMixBookmarksSheet by remember { mutableStateOf(false) }
        var showStageVisualizer by remember { mutableStateOf(false) }

        FilterChip(
            selected = false,
            onClick = {
                com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                if (state.current != null) showShareCardSheet = true
            },
            colors = chipColors,
            border = chipBorder,
            label = {
                if (iconOnly) {
                    Icon(Icons.Rounded.Share, contentDescription = "Drop Card", tint = Color.White, modifier = Modifier.size(16.dp))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("Drop Card", style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
        )

        // 12. 1-Tap System Media Output Switcher
        val activeOutputLabel = remember(state.current) {
            com.lastwave.app.playback.SystemMediaOutputSwitcher.getCurrentOutputLabel(context)
        }
        FilterChip(
            selected = false,
            onClick = {
                com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                com.lastwave.app.playback.SystemMediaOutputSwitcher.launchOutputDialog(context)
            },
            colors = chipColors,
            border = chipBorder,
            label = {
                if (iconOnly) {
                    Icon(Icons.Rounded.SurroundSound, contentDescription = activeOutputLabel, tint = Color.White, modifier = Modifier.size(16.dp))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.SurroundSound, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text(activeOutputLabel, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
            },
        )

        // 13. Mix Pins & Drop Marks
        FilterChip(
            selected = false,
            onClick = {
                com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                if (state.current != null) showMixBookmarksSheet = true
            },
            colors = chipColors,
            border = chipBorder,
            label = {
                if (iconOnly) {
                    Icon(Icons.Filled.Add, contentDescription = "Mix Pins", tint = Color.White, modifier = Modifier.size(16.dp))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("Mix Pins", style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
        )

        // 14. OLED Stage / Desk Visualizer Mode
        FilterChip(
            selected = false,
            onClick = {
                com.lastwave.app.ui.common.ExpressiveHaptics.tick(view)
                showStageVisualizer = true
            },
            colors = chipColors,
            border = chipBorder,
            label = {
                if (iconOnly) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = "OLED Stage", tint = Color.White, modifier = Modifier.size(16.dp))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("OLED Stage", style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
        )

        if (showShareCardSheet) {
            state.current?.let { activeTrack ->
                com.lastwave.app.ui.common.TrackShareCardSheet(
                    track = com.lastwave.app.ui.common.ShareCardTarget(
                        title = activeTrack.title,
                        artist = activeTrack.artist,
                        album = activeTrack.album,
                        artworkUrl = activeTrack.artworkUrl,
                        videoId = activeTrack.videoId,
                        codecBadge = state.audioCodec?.takeIf { it.isNotBlank() },
                    ),
                    onDismiss = { showShareCardSheet = false },
                )
            }
        }

        if (showMixBookmarksSheet) {
            state.current?.let { activeTrack ->
                MixBookmarksSheet(
                    trackTitle = activeTrack.title,
                    currentPositionMs = state.positionMs,
                    bookmarks = player.getBookmarksFor(activeTrack),
                    onAddBookmark = { posMs, label -> player.addBookmark(activeTrack, posMs, label) },
                    onJumpToBookmark = { posMs -> player.seekTo(posMs) },
                    onRemoveBookmark = { id -> player.removeBookmark(activeTrack, id) },
                    onDismiss = { showMixBookmarksSheet = false },
                )
            }
        }

        if (showStageVisualizer) {
            androidx.compose.ui.window.Dialog(
                onDismissRequest = { showStageVisualizer = false },
                properties = androidx.compose.ui.window.DialogProperties(
                    usePlatformDefaultWidth = false,
                    decorFitsSystemWindows = false,
                ),
            ) {
                StageVisualizerScreen(
                    player = player,
                    onDismiss = { showStageVisualizer = false },
                )
            }
        }

        state.sponsorSkipNotice?.let { notice ->
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
            ) {
                Text(
                    text = notice,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }

        if (showSleepTimerSheet) {
            SleepTimerModalSheet(
                sleepTimerRemainingMs = sleepTimerRemainingMs,
                sleepTimerFadeOutEnabled = sleepTimerFadeOutEnabled,
                player = player,
                onToggleSleepFadeOut = onToggleSleepFadeOut,
                onDismiss = { showSleepTimerSheet = false },
            )
        }

        if (showPitchDialog) {
            AlertDialog(
                onDismissRequest = { showPitchDialog = false },
                containerColor = Color(0xFF0B0F1A),
                title = {
                    Text(
                        text = "Key Lock & Pitch Tuning",
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("WSOLA Key Lock", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                                Text("Preserve musical key when changing speed", style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                            }
                            Switch(
                                checked = keyLockOn,
                                onCheckedChange = { player.toggleKeyLock() },
                            )
                        }
                        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF26304A)))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Semitone Shift", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = Color.White)
                            Text("${if (pitchSemitones > 0) "+" else ""}${"%.1f".format(pitchSemitones)} st", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = pitchSemitones,
                            onValueChange = {
                                pitchSemitones = (it * 2f).roundToInt() / 2f
                                player.setPlaybackPitch(pitchSemitones)
                            },
                            valueRange = -12f..12f,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = { pitchSemitones = 0f; player.setPlaybackPitch(0f) }, modifier = Modifier.weight(1f)) {
                                Text("Zero Out")
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showPitchDialog = false }) { Text("Locked In") }
                },
            )
        }
    }
    if (showSignalPath) {
        val dac = usbDac.dac
        val btTelemetry by player.bluetoothTelemetry.collectAsStateWithLifecycle()
        SignalPathDialog(
            report = signalPath,
            needsUsbPermission = dac != null && dac.hasUsbPeripheral && !dac.usbPermissionGranted,
            onRequestUsbAccess = player::requestUsbPermission,
            onDismiss = { showSignalPath = false },
            bluetoothInfo = btTelemetry.formattedInfo,
            getAudioMeters = player::getAudioMeters,
        )
    }
}

@Composable
internal fun PlayerProgressSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val inactive = Color.White.copy(alpha = 0.22f)
    val range = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / range).coerceIn(0f, 1f)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            enabled = enabled,
            modifier = modifier.drawBehind {
                val inset = 10.dp.toPx()
                val startX = inset
                val endX = (size.width - inset).coerceAtLeast(startX)
                val activeEndX = startX + ((endX - startX) * fraction)
                val centerY = size.height / 2f
                drawLine(
                    color = inactive,
                    start = androidx.compose.ui.geometry.Offset(startX, centerY),
                    end = androidx.compose.ui.geometry.Offset(endX, centerY),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                if (activeEndX > startX) {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                primary.copy(alpha = if (enabled) 1f else 0.42f),
                                secondary.copy(alpha = if (enabled) 0.92f else 0.36f),
                            ),
                            startX = startX,
                            endX = activeEndX,
                        ),
                        start = androidx.compose.ui.geometry.Offset(startX, centerY),
                        end = androidx.compose.ui.geometry.Offset(activeEndX, centerY),
                        strokeWidth = 4.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            },
            colors = SliderDefaults.colors(
                thumbColor = primary,
                activeTrackColor = Color.Transparent,
                inactiveTrackColor = Color.Transparent,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent,
                disabledThumbColor = primary.copy(alpha = 0.34f),
                disabledActiveTrackColor = Color.Transparent,
                disabledInactiveTrackColor = Color.Transparent,
                disabledActiveTickColor = Color.Transparent,
                disabledInactiveTickColor = Color.Transparent,
            ),
        )
    }
}

@Composable
internal fun SeekBar(
    progressState: StateFlow<PlaybackProgressState>,
    isPlaying: Boolean,
    trackKey: String?,
    wavyEnabled: Boolean = true,
    seekbarStyle: com.lastwave.app.data.local.SeekbarStyle = com.lastwave.app.data.local.SeekbarStyle.WAVY_FLUID,
    activeColor: Color? = null,
    secondaryAccentColor: Color? = null,
    onSeek: (Long) -> Unit,
    isTranslucent: Boolean = false,
    loopA: Long? = null,
    loopB: Long? = null,
    automixProgress: Float? = null,
) {
    val progress by progressState.collectAsStateWithLifecycle()

    val effectiveStyle = seekbarStyle

    WavySeekBar(
        positionMs = progress.positionMs,
        durationMs = progress.durationMs,
        isPlaying = isPlaying,
        onSeek = onSeek,
        isTranslucent = isTranslucent,
        trackKey = trackKey,
        seekbarStyle = effectiveStyle,
        ambientColor = activeColor ?: MaterialTheme.colorScheme.primary,
        activeColor = activeColor,
        secondaryAccentColor = secondaryAccentColor,
        loopA = loopA,
        loopB = loopB,
        automixProgress = automixProgress,
    )
}

@Composable
internal fun PlayerModeButton(
    active: Boolean,
    description: String,
    icon: ImageVector,
    onClick: () -> Unit,
    background: Color,
    foreground: Color,
    iconSize: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.92f else 1f, ExpressiveMotion.spatialSpring(), label = "modePress",
    )
    val container by animateColorAsState(
        if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.86f)
        else liquidGlassContainerColor(background), label = "modeContainer",
    )
    val content by animateColorAsState(
        if (active) MaterialTheme.colorScheme.onPrimaryContainer else foreground, label = "modeContent",
    )
    LiquidGlassSurface(
        glassModifier = Modifier.liquidGlassChrome(CircleShape, LocalLiquidGlass.current, LiquidGlassPreset.PlayerControls),
        onClick = onClick,
        interactionSource = interaction,
        shape = CircleShape,
        color = container,
        contentColor = content,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics {
                selected = active
                stateDescription = description
            },
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(icon, description, Modifier.size(iconSize))
            if (active) {
                Box(
                    Modifier.align(Alignment.BottomCenter).padding(bottom = 5.dp)
                        .size(4.dp).background(content, CircleShape),
                )
            }
        }
    }
}

internal fun formatTime(ms: Long): String {
    val total = (ms.coerceAtLeast(0) / 1000)
    return "%d:%02d".format(total / 60, total % 60)
}



