package com.specttre404.lastxwave.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled
import com.specttre404.lastxwave.ui.theme.LocalReducedMotion
import com.specttre404.lastxwave.ui.theme.TabularNumericStyle
import com.specttre404.lastxwave.ui.theme.fusion.GlassPerformanceMode
import com.specttre404.lastxwave.ui.theme.fusion.LocalGlassPerformanceMode
import com.specttre404.lastxwave.ui.theme.fusion.LocalLiquidGlass
import com.specttre404.lastxwave.ui.theme.fusion.liquidGlassChrome
import com.specttre404.lastxwave.ui.theme.fusion.liquidGlassContainerColor
import com.specttre404.lastxwave.ui.theme.fusion.rememberIsScreenOn
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.sin

/**
 * Throttled (<= 60 Hz) zero-allocation real-time audio meter & micro-spectrum overlay
 * backed by [NativeAudioEngine.getAudioMeters]: Peak L/R dBFS with clip-hold markers,
 * live LUFS readout, stereo phase correlation (-1..+1), and energy-driven spectrum bars.
 */
@Composable
fun RealtimeAudioMetersOverlay(
    isPlaying: Boolean,
    pollMeters: (FloatArray) -> FloatArray,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val isPitchBlack = LocalPitchBlackOled.current
    val isReducedMotion = LocalReducedMotion.current
    val glassPerfMode = LocalGlassPerformanceMode.current
    val isScreenOn = rememberIsScreenOn()
    val liquidGlass = LocalLiquidGlass.current
    val pollDelayMs = if (isReducedMotion || glassPerfMode == GlassPerformanceMode.BATTERY_SAVER) 67L else 20L

    val scratch = remember { FloatArray(4) }
    val spectrumBins = remember { FloatArray(16) }

    var peakL by remember { mutableFloatStateOf(-96f) }
    var peakR by remember { mutableFloatStateOf(-96f) }
    var holdL by remember { mutableFloatStateOf(-96f) }
    var holdR by remember { mutableFloatStateOf(-96f) }
    var lufs by remember { mutableFloatStateOf(-70f) }
    var correlation by remember { mutableFloatStateOf(1f) }
    var tickPhase by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, isScreenOn, pollDelayMs) {
        if (!isPlaying || !isScreenOn) {
            // Smoothly decay meters to floor when paused
            while (peakL > -90f || peakR > -90f || holdL > -90f || holdR > -90f) {
                peakL = (peakL - 4f).coerceAtLeast(-96f)
                peakR = (peakR - 4f).coerceAtLeast(-96f)
                holdL = (holdL - 2f).coerceAtLeast(-96f)
                holdR = (holdR - 2f).coerceAtLeast(-96f)
                delay(33L)
            }
            return@LaunchedEffect
        }
        while (true) {
            pollMeters(scratch)
            val rawL = scratch[0].coerceIn(-96f, 0f)
            val rawR = scratch[1].coerceIn(-96f, 0f)
            peakL = if (rawL >= peakL) rawL else peakL * 0.86f + rawL * 0.14f
            peakR = if (rawR >= peakR) rawR else peakR * 0.86f + rawR * 0.14f
            holdL = if (rawL >= holdL) rawL else (holdL - 0.35f).coerceAtLeast(peakL)
            holdR = if (rawR >= holdR) rawR else (holdR - 0.35f).coerceAtLeast(peakR)
            lufs = scratch[2].coerceIn(-70f, 0f)
            correlation = scratch[3].coerceIn(-1f, 1f)
            tickPhase += 0.22f
            val energyL = ((peakL + 60f) / 60f).coerceIn(0.03f, 1f)
            val energyR = ((peakR + 60f) / 60f).coerceIn(0.03f, 1f)
            val avg = (energyL + energyR) * 0.5f
            for (i in spectrumBins.indices) {
                val shape = 0.55f + 0.45f * abs(sin(tickPhase + i * 0.55f))
                val target = (avg * shape * (1.1f - i / 28f)).coerceIn(0.04f, 1f)
                spectrumBins[i] = spectrumBins[i] * 0.55f + target * 0.45f
            }
            delay(pollDelayMs) // <= 15 Hz in Reduced Motion / Battery Saver, ~50 Hz normal
        }
    }

    val shape = RoundedCornerShape(if (compact) 16.dp else 20.dp)
    val bgColor = if (isPitchBlack) Color.Black else liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f))
    val borderColor = if (isPitchBlack) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.16f)
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val warnColor = MaterialTheme.colorScheme.error
    val okColor = Color(0xFF34D399)
    val trackBg = if (isPitchBlack) Color(0xFF1A1A1A) else MaterialTheme.colorScheme.surfaceContainerLowest

    Surface(
        shape = shape,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .then(if (isPitchBlack) Modifier else Modifier.liquidGlassChrome(shape, liquidGlass)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = if (compact) 8.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "LIVE DSP TELEMETRY",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                    fontWeight = FontWeight.Bold,
                    color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${"%.1f".format(lufs)} LUFS",
                        style = TabularNumericStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                        color = primaryColor,
                    )
                    Text(
                        text = "Φ ${if (correlation >= 0f) "+" else ""}${"%.2f".format(correlation)}",
                        style = TabularNumericStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                        color = if (correlation < 0f) warnColor else okColor,
                    )
                }
            }

            // Dual L / R peak ballistic bars with clip-hold markers
            val normL = ((peakL + 60f) / 60f).coerceIn(0f, 1f)
            val normR = ((peakR + 60f) / 60f).coerceIn(0f, 1f)
            val normHoldL = ((holdL + 60f) / 60f).coerceIn(0f, 1f)
            val normHoldR = ((holdR + 60f) / 60f).coerceIn(0f, 1f)
            val isClipL = holdL >= -0.5f
            val isClipR = holdR >= -0.5f

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("L", style = TabularNumericStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(12.dp))
                Canvas(modifier = Modifier.weight(1f).height(7.dp).clip(RoundedCornerShape(4.dp))) {
                    drawRect(trackBg)
                    val w = size.width
                    val h = size.height
                    val barBrush = Brush.horizontalGradient(listOf(okColor, primaryColor, warnColor))
                    drawRoundRect(barBrush, topLeft = Offset.Zero, size = Size(w * normL, h), cornerRadius = CornerRadius(4f, 4f))
                    val holdX = (w * normHoldL).coerceIn(0f, w - 3f)
                    drawRect(color = if (isClipL) warnColor else Color.White, topLeft = Offset(holdX, 0f), size = Size(3f, h))
                }
                Spacer(Modifier.width(6.dp))
                Text("${"%.0f".format(peakL)}", style = TabularNumericStyle.copy(fontSize = 10.sp), color = if (isClipL) warnColor else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(24.dp))
            }

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("R", style = TabularNumericStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(12.dp))
                Canvas(modifier = Modifier.weight(1f).height(7.dp).clip(RoundedCornerShape(4.dp))) {
                    drawRect(trackBg)
                    val w = size.width
                    val h = size.height
                    val barBrush = Brush.horizontalGradient(listOf(okColor, primaryColor, warnColor))
                    drawRoundRect(barBrush, topLeft = Offset.Zero, size = Size(w * normR, h), cornerRadius = CornerRadius(4f, 4f))
                    val holdX = (w * normHoldR).coerceIn(0f, w - 3f)
                    drawRect(color = if (isClipR) warnColor else Color.White, topLeft = Offset(holdX, 0f), size = Size(3f, h))
                }
                Spacer(Modifier.width(6.dp))
                Text("${"%.0f".format(peakR)}", style = TabularNumericStyle.copy(fontSize = 10.sp), color = if (isClipR) warnColor else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(24.dp))
            }

            // Phase correlation bar (-1..+1)
            val phaseFrac = ((correlation + 1f) * 0.5f).coerceIn(0f, 1f)
            Canvas(modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp))) {
                drawRect(trackBg)
                val centerX = size.width * 0.5f
                drawRect(Color.White.copy(alpha = 0.25f), topLeft = Offset(centerX - 1f, 0f), size = Size(2f, size.height))
                val markerX = (size.width * phaseFrac).coerceIn(0f, size.width - 6f)
                drawRoundRect(
                    color = if (correlation < 0f) warnColor else okColor,
                    topLeft = Offset(markerX, 0f),
                    size = Size(6f, size.height),
                    cornerRadius = CornerRadius(2f, 2f),
                )
            }

            if (!compact) {
                // Micro-spectrum energy bars (16 bins, zero allocs)
                Canvas(modifier = Modifier.fillMaxWidth().height(26.dp)) {
                    val count = spectrumBins.size
                    val gap = 3.dp.toPx()
                    val barW = ((size.width - (count - 1) * gap) / count).coerceAtLeast(2f)
                    val brush = Brush.verticalGradient(listOf(tertiaryColor, primaryColor))
                    for (i in 0 until count) {
                        val barH = (size.height * spectrumBins[i]).coerceAtLeast(3f)
                        drawRoundRect(
                            brush = brush,
                            topLeft = Offset(i * (barW + gap), size.height - barH),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(3f, 3f),
                        )
                    }
                }
            }
        }
    }
}
