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
import androidx.compose.ui.graphics.Brush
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
        ((currentPositionMs - activeLine.timeMs).toFloat() / (nextTimeMs - activeLine.timeMs).coerceAtLeast(500L)).coerceIn(0f, 1f)
    } else 0f

    val words = remember(activeLine?.text) {
        activeLine?.text?.split(" ")?.filter { it.isNotBlank() }.orEmpty()
    }
    val activeWordIdx = remember(words, lineProgress) {
        if (words.isEmpty()) 0
        else (lineProgress * words.size).toInt().coerceIn(0, words.lastIndex)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        // OLED Starfield & Constellation Network Canvas in upper 35%
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (size.width < 1f || size.height < 1f) return@Canvas

            val cx = size.width / 2f
            val cy = size.height * 0.22f

            // Static background stars with normalized coordinates
            for (i in 0 until 40) {
                val sx = (((i * 37) % 100) / 100f) * size.width
                val sy = (((i * 53) % 100) / 100f) * size.height * 0.45f
                val starAlpha = 0.15f + 0.20f * sin(i + currentPositionMs * 0.002f)
                drawCircle(
                    color = Color.White.copy(alpha = starAlpha),
                    radius = if (i % 3 == 0) 2.5f else 1.5f,
                    center = Offset(sx, sy),
                )
            }

            // Constellation line segments for active line words
            if (words.size > 1) {
                val path = Path()
                val radius = minOf(cx, cy) * 0.70f
                val nodeOffsets = ArrayList<Offset>(words.size)

                for (wIdx in words.indices) {
                    val angle = (wIdx.toFloat() / words.size.toFloat()) * (Math.PI * 1.2) - Math.PI * 0.6
                    val wx = cx + (radius * cos(angle)).toFloat()
                    val wy = cy + (radius * sin(angle)).toFloat()
                    nodeOffsets.add(Offset(wx, wy))

                    if (wIdx == 0) path.moveTo(wx, wy) else path.lineTo(wx, wy)
                    drawCircle(
                        color = Color.White.copy(alpha = 0.45f),
                        radius = 4f,
                        center = Offset(wx, wy),
                    )
                }

                drawPath(
                    path = path,
                    color = Color.White.copy(alpha = 0.35f),
                    style = Stroke(width = 2f),
                )

                // ONE animated traveling starburst flare gliding smoothly along nodes
                val totalSegs = (words.size - 1).coerceAtLeast(1)
                val segProgress = lineProgress * totalSegs
                val currSeg = segProgress.toInt().coerceIn(0, totalSegs - 1)
                val segT = segProgress - currSeg
                val p1 = nodeOffsets[currSeg]
                val p2 = nodeOffsets[(currSeg + 1).coerceAtMost(nodeOffsets.lastIndex)]
                val fx = p1.x + (p2.x - p1.x) * segT
                val fy = p1.y + (p2.y - p1.y) * segT

                val starburst = Path().apply {
                    moveTo(fx, fy - 12f)
                    lineTo(fx + 2.5f, fy - 2.5f)
                    lineTo(fx + 12f, fy)
                    lineTo(fx + 2.5f, fy + 2.5f)
                    lineTo(fx, fy + 12f)
                    lineTo(fx - 2.5f, fy + 2.5f)
                    lineTo(fx - 12f, fy)
                    lineTo(fx - 2.5f, fy - 2.5f)
                    close()
                }
                val flareGradient = Brush.radialGradient(
                    colors = listOf(Color.White, Color.White.copy(alpha = 0.45f), Color.Transparent),
                    center = Offset(fx, fy),
                    radius = 20f,
                )
                drawCircle(brush = flareGradient, radius = 20f, center = Offset(fx, fy))
                drawPath(starburst, color = Color.White.copy(alpha = 0.95f))
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(top = 110.dp),
        ) {
            if (prevLine != null) {
                Text(
                    text = prevLine.text,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Serif,
                        fontSize = 16.sp,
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
                                if (i == activeWordIdx) {
                                    withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Black)) {
                                        append(word)
                                    }
                                } else {
                                    withStyle(SpanStyle(color = Color.White.copy(alpha = 0.58f), fontWeight = FontWeight.Medium)) {
                                        append(word)
                                    }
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
                    ),
                    color = Color.White.copy(alpha = 0.42f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.clickable { onSeek(nextLine.timeMs) },
                )
            }
        }
    }
}
