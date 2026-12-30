package com.lastwave.app.ui.player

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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lastwave.app.data.lyrics.LyricLine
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
    val activeIndex = remember(lines, currentPositionMs) {
        val idx = lines.indexOfLast { it.timeMs <= currentPositionMs }
        if (idx >= 0) idx else 0
    }

    val prevLine = lines.getOrNull(activeIndex - 1)
    val activeLine = lines.getOrNull(activeIndex)
    val nextLine = lines.getOrNull(activeIndex + 1)

    val nextTimeMs = nextLine?.timeMs ?: (activeLine?.timeMs?.plus(3500L) ?: (currentPositionMs + 3500L))
    val lineProgress = if (activeLine != null) {
        com.lastwave.app.data.lyrics.LyricsEnhancements.computeLyricLineProgress(
            positionMs = currentPositionMs,
            lineStartMs = activeLine.timeMs,
            nextLineStartMs = nextTimeMs,
        )
    } else 0f

    val words = remember(activeLine?.text) {
        activeLine?.text?.split(" ")?.filter { it.isNotBlank() }.orEmpty()
    }
    val wordProgress = remember(words, lineProgress) {
        com.lastwave.app.data.lyrics.LyricsEnhancements.computeActiveWordProgress(words, lineProgress)
    }
    val activeWordIdx = wordProgress.activeWordIndex.coerceAtLeast(0)
    val reducedMotion = com.lastwave.app.ui.theme.LocalReducedMotion.current

    val activeColorHdr = com.lastwave.app.ui.theme.fusion.HarmoniousPrismMath.extendedLuminanceColor(
        base = Color.White,
        headroomBoost = 1.44f,
        supportsHdr = com.lastwave.app.ui.theme.LocalDisplayOptics.current.supportsHdr && !com.lastwave.app.ui.theme.LocalPitchBlackOled.current,
    )
    val constellationPath = remember { Path() }
    val starburstPath = remember { Path() }
    val twinkleTime = if (isPlaying) currentPositionMs * 0.002f else 0f

    // Guaranteed zero-overlap vertical split: upper 36% starfield, lower 64% lyrics
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.36f),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (size.width < 1f || size.height < 1f) return@Canvas

                val cx = size.width / 2f
                val cy = size.height * 0.56f

                for (i in 0 until 40) {
                    val sx = (((i * 37) % 100) / 100f) * size.width
                    val sy = (((i * 53) % 100) / 100f) * size.height
                    val starAlpha = (0.15f + 0.22f * sin(i + twinkleTime)).coerceIn(0.05f, 0.45f)
                    drawCircle(
                        color = Color.White.copy(alpha = starAlpha),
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
                        val wx = cx + (radius * sin(angle)).toFloat() * 1.5f
                        val wy = cy - (radius * cos(angle)).toFloat() * 0.65f
                        nodeXs[wIdx] = wx
                        nodeYs[wIdx] = wy

                        if (wIdx == 0) constellationPath.moveTo(wx, wy) else constellationPath.lineTo(wx, wy)
                        drawCircle(
                            color = Color.White.copy(alpha = if (wIdx <= activeWordIdx) 0.90f else 0.32f),
                            radius = if (wIdx == activeWordIdx) 5f else 3.5f,
                            center = Offset(wx, wy),
                        )
                    }

                    drawPath(
                        path = constellationPath,
                        color = Color.White.copy(alpha = 0.32f),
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
                    starburstPath.moveTo(fx, fy - 12f)
                    starburstPath.lineTo(fx + 2.5f, fy - 2.5f)
                    starburstPath.lineTo(fx + 12f, fy)
                    starburstPath.lineTo(fx + 2.5f, fy + 2.5f)
                    starburstPath.lineTo(fx, fy + 12f)
                    starburstPath.lineTo(fx - 2.5f, fy + 2.5f)
                    starburstPath.lineTo(fx - 12f, fy)
                    starburstPath.lineTo(fx - 2.5f, fy - 2.5f)
                    starburstPath.close()

                    val flareGradient = com.lastwave.app.ui.theme.fusion.safeRadialGradient(
                        colors = listOf(Color.White, Color.White.copy(alpha = 0.45f), Color.Transparent),
                        center = Offset(fx, fy),
                        radius = 22f,
                    )
                    drawCircle(brush = flareGradient, radius = 22f, center = Offset(fx, fy))
                    drawPath(starburstPath, color = Color.White.copy(alpha = 0.95f))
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
                    color = Color.White.copy(alpha = 0.34f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.clickable { onSeek(prevLine.timeMs) },
                )
            }

            if (activeLine != null) {
                val annotatedText = remember(words, activeWordIdx, activeLine.text) {
                    if (words.isEmpty()) {
                        buildAnnotatedString { append(activeLine.text) }
                    } else {
                        buildAnnotatedString {
                            words.forEachIndexed { i, word ->
                                if (i > 0) append(" ")
                                val style = when {
                                    i == activeWordIdx -> SpanStyle(color = activeColorHdr, fontWeight = FontWeight.Black)
                                    i < activeWordIdx -> SpanStyle(color = Color.White.copy(alpha = 0.86f), fontWeight = FontWeight.Bold)
                                    else -> SpanStyle(color = Color.White.copy(alpha = 0.44f), fontWeight = FontWeight.Medium)
                                }
                                withStyle(style) {
                                    append(word)
                                }
                            }
                        }
                    }
                }

                Text(
                    text = annotatedText,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = FontFamily.Serif,
                        fontSize = 24.sp,
                        lineHeight = 32.sp,
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.clickable { onSeek(activeLine.timeMs) },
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
                    color = Color.White.copy(alpha = 0.42f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.clickable { onSeek(nextLine.timeMs) },
                )
            }
        }
    }
}
