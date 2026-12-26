package com.lastwave.app.ui.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.lastwave.app.data.local.PlayerBackgroundStyle
import com.lastwave.app.playback.PlayableTrack
import com.lastwave.app.ui.common.ArtworkImage
import kotlin.math.sin

@Composable
fun LastWaveXPlayerRoot(
    backgroundStyle: PlayerBackgroundStyle,
    dominantColor: Color = MaterialTheme.colorScheme.primary,
    accentColor: Color = MaterialTheme.colorScheme.tertiary,
    track: PlayableTrack? = null,
    isPlaying: Boolean = false,
    canvasUrl: String? = null,
    pitchBlackMonochrome: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = modifier.fillMaxSize()) {
        PlayerBackgroundBackdrop(
            backgroundStyle = backgroundStyle,
            track = track,
            isPlaying = isPlaying,
            canvasUrl = canvasUrl,
            dominantColor = dominantColor,
            accentColor = accentColor,
            pitchBlackMonochrome = pitchBlackMonochrome,
        )
        content()
    }
}

// Full Player Backdrop Canvas Renderer
@Composable
fun PlayerBackgroundBackdrop(
    backgroundStyle: PlayerBackgroundStyle,
    track: PlayableTrack? = null,
    isPlaying: Boolean = false,
    canvasUrl: String? = null,
    dominantColor: Color = MaterialTheme.colorScheme.primary,
    accentColor: Color = MaterialTheme.colorScheme.tertiary,
    pitchBlackMonochrome: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit = {},
) {
    if (pitchBlackMonochrome) {
        Box(modifier = modifier.fillMaxSize().background(Color.Black))
        return
    }

    val isReducedMotion = com.lastwave.app.ui.theme.LocalReducedMotion.current
    val isScreenOn = com.lastwave.app.ui.theme.fusion.rememberIsScreenOn()
    val shouldAnimate = isPlaying && isScreenOn && !isReducedMotion

    val infiniteTransition = rememberInfiniteTransition(label = "BackgroundAnimation")
    val phaseState = if (shouldAnimate) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (Math.PI * 2).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(10000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "phase",
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        if (!canvasUrl.isNullOrBlank()) {
            InternalCanvasBackdrop(
                canvasUrl = canvasUrl,
                isPlaying = isPlaying,
                isScreenOn = com.lastwave.app.ui.theme.fusion.rememberIsScreenOn(),
                modifier = Modifier.fillMaxSize(),
            )
        }
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val maxDim = maxOf(w, h, 1f)

        when (backgroundStyle) {
            PlayerBackgroundStyle.AMOLED_BLACK -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black),
                ) {
                    if (isPlaying && track != null) {
                        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                            val phase = phaseState.value
                            val auraAlpha = (0.22f + 0.10f * sin(phase)).coerceIn(0.15f, 0.40f)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        dominantColor.copy(alpha = auraAlpha),
                                        accentColor.copy(alpha = auraAlpha * 0.5f),
                                        dominantColor.copy(alpha = 0f),
                                    ),
                                    center = Offset(w * 0.5f, h * 0.40f),
                                    radius = maxOf(1f, maxDim * 0.55f),
                                ),
                            )
                        }
                    }
                }
            }

            PlayerBackgroundStyle.BLURRED_GLASS -> {
                val materialStyle = com.lastwave.app.ui.theme.fusion.LocalTranslucentMaterialStyle.current
                val tintBalance = com.lastwave.app.ui.theme.fusion.LocalGlassTintBalance.current
                val optics = materialStyle.opticsProfile(0.45f, tintBalance)
                Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                    if (track != null) {
                        ArtworkImage(
                            name = track.title,
                            artist = track.artist,
                            embeddedUrl = track.artworkUrl,
                            fallbackIcon = Icons.Filled.MusicNote,
                            modifier = Modifier
                                .fillMaxSize()
                                .blur(optics.blurRadiusDp)
                                .graphicsLayer {
                                    val p = phaseState.value
                                    scaleX = 1.34f + 0.04f * sin(p)
                                    scaleY = 1.34f + 0.04f * sin(p)
                                    translationX = kotlin.math.cos(p) * 18f
                                    translationY = sin(p) * 14f
                                },
                            decodeSizePx = null,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = (1.0f - optics.tintAlpha).coerceIn(0.20f, 0.80f))),
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerHigh))
                    }
                }
            }

            PlayerBackgroundStyle.FLUID_GRADIENT -> {
                val fluidShader = remember {
                    if (com.lastwave.app.ui.theme.fusion.AgslShaderEngine.isAgslSupported()) {
                        com.lastwave.app.ui.theme.fusion.AgslShaderEngine.createFluidMeshShader()
                    } else null
                }
                val fluidBrush = remember(fluidShader) {
                    if (fluidShader != null && com.lastwave.app.ui.theme.fusion.AgslShaderEngine.isAgslSupported()) {
                        com.lastwave.app.ui.theme.fusion.AgslShaderEngine.createBrushFromShader(fluidShader)
                    } else null
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF060709)),
                ) {
                    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                        val phase = phaseState.value
                        val cw = size.width
                        val ch = size.height
                        if (fluidShader != null && fluidBrush != null) {
                            val isOk = com.lastwave.app.ui.theme.fusion.AgslShaderEngine.updateFluidMeshUniforms(
                                fluidShader, cw, ch, phase, dominantColor, accentColor, Color(0xFF060709)
                            )
                            if (isOk) {
                                drawRect(brush = fluidBrush)
                                return@Canvas
                            }
                        }
                        val cMaxDim = maxOf(cw, ch, 1f)
                        val offsetX1 = sin(phase) * (cw * 0.25f)
                        val offsetY1 = kotlin.math.cos(phase) * (ch * 0.20f)
                        val offsetX2 = sin(phase * 2f) * (cw * 0.20f)
                        val offsetY2 = kotlin.math.cos(phase * 2f) * (ch * 0.25f)

                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(dominantColor.copy(alpha = 0.65f), dominantColor.copy(alpha = 0f)),
                                center = Offset(cw * 0.30f + offsetX1, ch * 0.30f + offsetY1),
                                radius = maxOf(1f, cMaxDim * 0.65f),
                            ),
                            center = Offset(cw * 0.30f + offsetX1, ch * 0.30f + offsetY1),
                            radius = maxOf(1f, cMaxDim * 0.65f),
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(accentColor.copy(alpha = 0.55f), accentColor.copy(alpha = 0f)),
                                center = Offset(cw * 0.70f + offsetX2, ch * 0.65f + offsetY2),
                                radius = maxOf(1f, cMaxDim * 0.60f),
                            ),
                            center = Offset(cw * 0.70f + offsetX2, ch * 0.65f + offsetY2),
                            radius = maxOf(1f, cMaxDim * 0.60f),
                        )
                    }
                }
            }

            PlayerBackgroundStyle.DYNAMIC_MONET -> {
                val primaryColor = MaterialTheme.colorScheme.primaryContainer
                val secondaryColor = MaterialTheme.colorScheme.surfaceContainerHighest
                val animatedPrimary by animateColorAsState(primaryColor, tween(1000, easing = FastOutSlowInEasing), label = "monetPrimary")
                val animatedSecondary by animateColorAsState(secondaryColor, tween(1000, easing = FastOutSlowInEasing), label = "monetSecondary")
                val isDark = com.lastwave.app.ui.theme.LocalIsDarkTheme.current

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(animatedPrimary, animatedSecondary, MaterialTheme.colorScheme.surface),
                            ),
                        ),
                ) {
                    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                        val phase = phaseState.value
                        val cw = size.width
                        val ch = size.height
                        val alpha = if (isDark) 0.38f else 0.32f
                        val ox = sin(phase) * (cw * 0.20f)
                        val oy = kotlin.math.cos(phase) * (ch * 0.18f)

                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(dominantColor.copy(alpha = alpha), dominantColor.copy(alpha = 0f)),
                                center = Offset(cw * 0.30f + ox, ch * 0.35f + oy),
                                radius = maxOf(1f, maxOf(cw, ch) * 0.60f),
                            ),
                        )
                    }
                }
            }
        }

        content()
    }
}

fun resolveLocalCanvasUrl(track: PlayableTrack?): String? {
    if (track == null) return null

    val path = track.playbackUrl ?: return null
    val cleanAlbum = track.album?.trim()?.replace(Regex("""[^\w\s-]"""), "").orEmpty()

    val candidates = mutableListOf<java.io.File>()
    if (path.startsWith("file://") || path.startsWith("/")) {
        val file = if (path.startsWith("file://")) java.io.File(java.net.URI.create(path)) else java.io.File(path)
        val dir = file.parentFile
        if (dir != null && cleanAlbum.isNotBlank()) {
            candidates.add(java.io.File(dir, "anim/$cleanAlbum.tall.mp4"))
            candidates.add(java.io.File(dir, "anim/$cleanAlbum.mp4"))
            candidates.add(java.io.File(dir, "$cleanAlbum.mp4"))
        }
    }

    if (cleanAlbum.isNotBlank()) {
        runCatching {
            val musicDir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_MUSIC)
            candidates.add(java.io.File(musicDir, "LastWave/anim/$cleanAlbum.tall.mp4"))
            candidates.add(java.io.File(musicDir, "LastWave/anim/$cleanAlbum.mp4"))
        }
    }

    return candidates.firstOrNull { it.exists() && it.length() > 0L }?.toURI()?.toString()
}

@Composable
private fun InternalCanvasBackdrop(
    canvasUrl: String?,
    isPlaying: Boolean,
    isScreenOn: Boolean,
    modifier: Modifier = Modifier,
) {
    if (canvasUrl.isNullOrBlank()) return

    val context = androidx.compose.ui.platform.LocalContext.current
    val exoPlayer = remember(canvasUrl) {
        androidx.media3.exoplayer.ExoPlayer.Builder(context).build().apply {
            volume = 0f
            repeatMode = androidx.media3.common.Player.REPEAT_MODE_ALL
            setMediaItem(androidx.media3.common.MediaItem.fromUri(android.net.Uri.parse(canvasUrl)))
            prepare()
        }
    }

    androidx.compose.runtime.LaunchedEffect(isPlaying, isScreenOn) {
        if (isPlaying && isScreenOn) {
            exoPlayer.play()
        } else {
            exoPlayer.pause()
        }
    }

    androidx.compose.runtime.DisposableEffect(canvasUrl) {
        onDispose {
            exoPlayer.release()
        }
    }

    Box(modifier = modifier) {
        androidx.compose.ui.viewinterop.AndroidView(
            factory = { ctx ->
                android.view.TextureView(ctx).apply {
                    exoPlayer.setVideoTextureView(this)
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}
