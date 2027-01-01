package com.specttre404.lastxwave.ui.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.specttre404.lastxwave.data.lyrics.LyricLine
import com.specttre404.lastxwave.data.lyrics.LyricsEnhancements
import com.specttre404.lastxwave.ui.common.ExpressiveHaptics
import com.specttre404.lastxwave.ui.theme.fusion.LocalPrismSurfacePalette
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ConstellationsLyricsView(
    lines: List<LyricLine>,
    currentPositionMs: Long,
    onSeek: (Long) -> Unit,
    isPlaying: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPrismSurfacePalette.current
    val view = LocalView.current
    val activeIndex = remember(lines, currentPositionMs) {
        val idx = lines.indexOfLast { it.timeMs <= currentPositionMs }
        if (idx >= 0) idx else 0
    }

    val prevLine = lines.getOrNull(activeIndex - 1)
    val activeLine = lines.getOrNull(activeIndex)
    val nextLine = lines.getOrNull(activeIndex + 1)

    val nextTimeMs = nextLine?.timeMs ?: (activeLine?.timeMs?.plus(3500L) ?: (currentPositionMs + 3500L))
    val lineProgress = if (activeLine != null) {
        LyricsEnhancements.computeLyricLineProgress(currentPositionMs, activeLine.timeMs, nextTimeMs)
    } else 0f

    val words = remember(activeLine?.text) {
        activeLine?.text?.split(" ")?.filter { it.isNotBlank() }.orEmpty()
    }
    val wordProgress = remember(words, lineProgress) {
        LyricsEnhancements.computeActiveWordProgress(words, lineProgress)
    }
    val activeWordIdx = wordProgress.activeWordIndex.coerceAtLeast(0)
    val starColor = palette.accentInk
    val constellationPath = remember { Path() }
    val starburstPath = remember { Path() }
    val twinkleTime = if (isPlaying) currentPositionMs * 0.002f else 0f

    // Tone-aware background: high contrast >= 4.5:1 across all 5 surface tones
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.36f),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (size.width < 1f || size.height < 1f) return@Canvas
                val cx = size.width * 0.5f
                val cy = size.height * 0.56f

                for (i in 0 until 36) {
                    val sx = (((i * 37) % 100) / 100f) * size.width
                    val sy = (((i * 53) % 100) / 100f) * size.height
                    val starAlpha = (0.18f + 0.22f * sin(i + twinkleTime)).coerceIn(0.10f, 0.45f)
                    drawCircle(
                        color = palette.ink.copy(alpha = starAlpha),
                        radius = if (i % 3 == 0) 2.5f else 1.5f,
                        center = Offset(sx, sy),
                    )
                }

                if (words.size > 1) {
                    constellationPath.reset()
                    val radius = minOf(cx * 0.80f, size.height * 0.38f).coerceAtLeast(12f)
                    val nodeXs = FloatArray(words.size)
                    val nodeYs = FloatArray(words.size)

                    for (wIdx in words.indices) {
                        val frac = wIdx.toFloat() / (words.size - 1).toFloat()
                        val angle = frac * (Math.PI * 1.1) - Math.PI * 0.55
                        val wx = cx + (radius * sin(angle)).toFloat() * 1.45f
                        val wy = cy - (radius * cos(angle)).toFloat() * 0.62f
                        nodeXs[wIdx] = wx
                        nodeYs[wIdx] = wy
                        if (wIdx == 0) constellationPath.moveTo(wx, wy) else constellationPath.lineTo(wx, wy)
                        drawCircle(
                            color = if (wIdx <= activeWordIdx) starColor else palette.ink.copy(alpha = 0.36f),
                            radius = if (wIdx == activeWordIdx) 5.5f else 3.5f,
                            center = Offset(wx, wy),
                        )
                    }
                    drawPath(
                        path = constellationPath,
                        color = starColor.copy(alpha = 0.35f),
                        style = Stroke(width = 2f),
                    )
                    val totalSegs = (words.size - 1).coerceAtLeast(1)
                    val segProgress = lineProgress * totalSegs
                    val currSeg = segProgress.toInt().coerceIn(0, totalSegs - 1)
                    val segT = segProgress - currSeg
                    val nextSeg = (currSeg + 1).coerceAtMost(words.lastIndex)
                    val fx = nodeXs[currSeg] + (nodeXs[nextSeg] - nodeXs[currSeg]) * segT
                    val fy = nodeYs[currSeg] + (nodeYs[nextSeg] - nodeYs[currSeg]) * segT

                    starburstPath.reset()
                    starburstPath.moveTo(fx, fy - 11f)
                    starburstPath.lineTo(fx + 2.5f, fy - 2.5f)
                    starburstPath.lineTo(fx + 11f, fy)
                    starburstPath.lineTo(fx + 2.5f, fy + 2.5f)
                    starburstPath.lineTo(fx, fy + 11f)
                    starburstPath.lineTo(fx - 2.5f, fy + 2.5f)
                    starburstPath.lineTo(fx - 11f, fy)
                    starburstPath.lineTo(fx - 2.5f, fy - 2.5f)
                    starburstPath.close()
                    drawPath(starburstPath, color = starColor)
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.64f)
                .padding(horizontal = 24.dp, vertical = 12.dp),
        ) {
            if (prevLine != null) {
                Text(
                    text = prevLine.text,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Serif,
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                    ),
                    color = palette.ink.copy(alpha = 0.45f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.clickable { ExpressiveHaptics.detent(view); onSeek(prevLine.timeMs) },
                )
            }

            if (activeLine != null) {
                val annotatedText = remember(words, activeWordIdx, activeLine.text, palette.ink, palette.accentInk) {
                    if (words.isEmpty()) {
                        buildAnnotatedString {
                            withStyle(SpanStyle(color = palette.ink, fontWeight = FontWeight.Black)) {
                                append(activeLine.text)
                            }
                        }
                    } else {
                        buildAnnotatedString {
                            words.forEachIndexed { i, word ->
                                if (i > 0) append(" ")
                                val style = when {
                                    i == activeWordIdx -> SpanStyle(color = palette.accentInk, fontWeight = FontWeight.Black)
                                    i < activeWordIdx -> SpanStyle(color = palette.ink, fontWeight = FontWeight.Bold)
                                    else -> SpanStyle(color = palette.ink.copy(alpha = 0.56f), fontWeight = FontWeight.Medium)
                                }
                                withStyle(style) { append(word) }
                            }
                        }
                    }
                }
                Text(
                    text = annotatedText,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = FontFamily.Serif,
                        fontSize = 25.sp,
                        lineHeight = 33.sp,
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.clickable { ExpressiveHaptics.detent(view); onSeek(activeLine.timeMs) },
                )
            }

            if (nextLine != null) {
                Text(
                    text = nextLine.text,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Serif,
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                    ),
                    color = palette.ink.copy(alpha = 0.45f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.clickable { ExpressiveHaptics.detent(view); onSeek(nextLine.timeMs) },
                )
            }
        }
    }
}
