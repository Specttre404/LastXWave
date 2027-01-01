package com.specttre404.lastxwave.ui.player

import android.app.Activity
import android.view.WindowManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.specttre404.lastxwave.playback.MusicPlayer
import com.specttre404.lastxwave.playback.NativeAudioEngine
import com.specttre404.lastxwave.ui.theme.LocalReducedMotion
import com.specttre404.lastxwave.ui.theme.fusion.safeVerticalGradient
import com.specttre404.lastxwave.ui.theme.fusion.toClampedSrgb
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

enum class StageVisualizerMode(val algoLabel: String) {
    SPECTRUM_31("31-Band Bars"),
    OSCILLOSCOPE("Scope Wave"),
    WAVEFORM("Pulse Ribbon"),
}

/**
 * Pure deterministic OLED burn-in pixel-shift calculator bounded strictly inside `[-maxShiftDp, +maxShiftDp]`.
 */
fun computeOledBurnInShiftDp(tickIndex: Int, maxShiftDp: Float = 6f): Pair<Float, Float> {
    val safeMax = maxShiftDp.coerceIn(0f, 12f)
    if (safeMax == 0f) return 0f to 0f
    val angle = tickIndex * 1.15
    val dx = (sin(angle) * safeMax).toFloat().coerceIn(-safeMax, safeMax)
    val dy = (cos(angle * 0.78) * safeMax).toFloat().coerceIn(-safeMax, safeMax)
    return dx to dy
}

/**
 * Edge-to-edge pure OLED black Stage / Desk Visualizer Mode (portrait & landscape).
 * Features live NativeAudioEngine meters, clock, tap Play/Pause, swipe Prev/Next,
 * keep-screen-on, and 45s OLED burn-in pixel shift (paused under LocalReducedMotion).
 */
@Composable
fun StageVisualizerScreen(
    player: MusicPlayer,
    onDismiss: () -> Unit,
) {
    val state by player.state.collectAsStateWithLifecycle()
    val view = LocalView.current
    val context = LocalContext.current
    val reducedMotion = LocalReducedMotion.current
    var mode by remember { mutableStateOf(StageVisualizerMode.SPECTRUM_31) }
    var meterTick by remember { mutableIntStateOf(0) }
    var shiftTick by remember { mutableIntStateOf(0) }
    var clockText by remember { mutableStateOf(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))) }

    val meters = remember { FloatArray(31) }
    val rawMeters = remember { FloatArray(4) }
    val primaryColor = MaterialTheme.colorScheme.primary.toClampedSrgb()
    val tertiaryColor = MaterialTheme.colorScheme.tertiary.toClampedSrgb()

    // Keep screen alive while Stage Visualizer is visible
    DisposableEffect(view) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(state.isPlaying) {
        while (true) {
            meterTick++
            delay(if (state.isPlaying) 33L else 120L)
        }
    }

    LaunchedEffect(reducedMotion) {
        while (true) {
            clockText = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
            if (!reducedMotion) {
                shiftTick++
            }
            delay(45_000L)
        }
    }

    val (shiftX, shiftY) = if (reducedMotion) 0f to 0f else computeOledBurnInShiftDp(shiftTick, 6f)
    var dragAccum = remember { 0f }

    // Opaque pure-black OLED screen floor prevents Navigation 3 ghosting
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        if (state.isPlaying) player.pause() else player.resume()
                    },
                )
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onHorizontalDrag = { _, dragAmount -> dragAccum += dragAmount },
                    onDragEnd = {
                        if (dragAccum < -90f) player.next()
                        else if (dragAccum > 90f) player.previous()
                        dragAccum = 0f
                    },
                )
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .offset(x = shiftX.dp, y = shiftY.dp)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar: clock + close
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = primaryColor, modifier = Modifier.size(18.dp))
                    Text(
                        text = clockText,
                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Drop Stage", tint = Color.White.copy(alpha = 0.85f))
                }
            }

            // Live 31-band visualizer stage
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 18.dp),
            ) {
                val _tick = meterTick
                rawMeters.fill(-96f)
                com.specttre404.lastxwave.playback.NativePcmAudioProcessor.copyFreshMeters(rawMeters)
                val rmsL = ((rawMeters[0] + 60f) / 60f).coerceIn(0f, 1f)
                val rmsR = ((rawMeters[1] + 60f) / 60f).coerceIn(0f, 1f)
                val peakL = ((rawMeters[2] + 60f) / 60f).coerceIn(0f, 1f)
                val peakR = ((rawMeters[3] + 60f) / 60f).coerceIn(0f, 1f)
                val peak = maxOf(peakL, peakR)
                val energy = if (state.isPlaying) maxOf((rmsL + rmsR) * 0.5f, peak * 0.72f, 0.08f) else 0.03f
                for (i in 0 until 31) {
                    val harmonic = abs(sin((_tick * 0.14) + i * 0.41)).toFloat()
                    val target = (energy * (0.45f + harmonic * 0.85f)).coerceIn(0.04f, 1.0f)
                    meters[i] = meters[i] * 0.65f + target * 0.35f
                }

                when (mode) {
                    StageVisualizerMode.SPECTRUM_31 -> {
                        val barW = (size.width / (31 * 1.45f)).coerceAtLeast(4f)
                        val gap = (size.width - barW * 31) / 30f
                        val brush = safeVerticalGradient(colors = listOf(Color.White, primaryColor, tertiaryColor.copy(alpha = 0.5f)))
                        for (i in 0 until 31) {
                            val bh = (size.height * meters[i]).coerceAtLeast(8f)
                            val x = i * (barW + gap)
                            val y = size.height - bh
                            drawRoundRect(
                                brush = brush,
                                topLeft = Offset(x, y),
                                size = Size(barW, bh),
                                cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                            )
                        }
                    }
                    StageVisualizerMode.OSCILLOSCOPE -> {
                        val path = Path()
                        val midY = size.height * 0.5f
                        val steps = 96
                        for (s in 0..steps) {
                            val frac = s.toFloat() / steps
                            val x = frac * size.width
                            val env = sin(frac * Math.PI).toFloat()
                            val wave = sin(frac * 18f + _tick * 0.22f) * 0.65f + cos(frac * 9f - _tick * 0.15f) * 0.35f
                            val y = midY + wave * env * size.height * 0.42f * (0.25f + energy)
                            if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(path, color = primaryColor, style = Stroke(width = 6f, cap = StrokeCap.Round))
                        drawPath(path, color = Color.White.copy(alpha = 0.55f), style = Stroke(width = 2.2f, cap = StrokeCap.Round))
                    }
                    StageVisualizerMode.WAVEFORM -> {
                        val barW = (size.width / (31 * 1.45f)).coerceAtLeast(4f)
                        val gap = (size.width - barW * 31) / 30f
                        val midY = size.height * 0.5f
                        for (i in 0 until 31) {
                            val bh = (size.height * meters[i] * 0.85f).coerceAtLeast(10f)
                            val x = i * (barW + gap)
                            drawRoundRect(
                                color = if (i % 2 == 0) primaryColor else tertiaryColor,
                                topLeft = Offset(x, midY - bh / 2f),
                                size = Size(barW, bh),
                                cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                            )
                        }
                    }
                }
            }

            // Footer: active track + transport hint + mode switcher
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = state.current?.title ?: "No Spin Active",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = state.current?.artist ?: "Tap to spin · Swipe to skip",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.70f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    StageVisualizerMode.entries.forEach { m ->
                        FilterChip(
                            selected = mode == m,
                            onClick = { mode = m },
                            label = { Text(m.algoLabel, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                    Surface(
                        onClick = { if (state.isPlaying) player.pause() else player.resume() },
                        shape = CircleShape,
                        color = primaryColor.copy(alpha = 0.25f),
                        modifier = Modifier.size(38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (state.isPlaying) "Hold Spin" else "Spin",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
                Text(
                    text = "OLED Burn-In Shift Active · Tap Pause · Swipe Prev / Next",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = Color.White.copy(alpha = 0.45f),
                )
            }
        }
    }
}
