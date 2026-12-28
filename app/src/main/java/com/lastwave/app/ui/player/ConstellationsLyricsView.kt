package com.lastwave.app.ui.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lastwave.app.data.lyrics.LyricLine
import kotlin.math.cos
import kotlin.math.sin

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable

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

    val activeLine = lines.getOrNull(activeIndex)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable { activeLine?.let { onSeek(it.timeMs) } },
        contentAlignment = Alignment.Center,
    ) {
        // OLED Starfield & Constellation Network Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f

            // Static background stars
            for (i in 0 until 40) {
                val sx = ((i * 97) % size.width.toInt()).toFloat()
                val sy = ((i * 131) % size.height.toInt()).toFloat()
                val starAlpha = 0.15f + 0.20f * sin(i + currentPositionMs * 0.002f)
                drawCircle(
                    color = Color.White.copy(alpha = starAlpha),
                    radius = if (i % 3 == 0) 2.5f else 1.5f,
                    center = Offset(sx, sy),
                )
            }

            // Constellation line segments for active line words
            val words = activeLine?.text?.split(" ").orEmpty()
            if (words.size > 1) {
                val path = Path()
                val radius = minOf(cx, cy) * 0.55f
                for (wIdx in words.indices) {
                    val angle = (wIdx.toFloat() / words.size.toFloat()) * (Math.PI * 1.5) - Math.PI * 0.75
                    val wx = cx + (radius * cos(angle)).toFloat()
                    val wy = cy + (radius * sin(angle)).toFloat()

                    if (wIdx == 0) path.moveTo(wx, wy) else path.lineTo(wx, wy)
                    drawCircle(
                        color = Color.White.copy(alpha = 0.45f),
                        radius = 4f,
                        center = Offset(wx, wy),
                    )

                    // 4-point glowing starburst flare traveling along active word node
                    val starburst = Path().apply {
                        moveTo(wx, wy - 10f)
                        lineTo(wx + 2f, wy - 2f)
                        lineTo(wx + 10f, wy)
                        lineTo(wx + 2f, wy + 2f)
                        lineTo(wx, wy + 10f)
                        lineTo(wx - 2f, wy + 2f)
                        lineTo(wx - 10f, wy)
                        lineTo(wx - 2f, wy - 2f)
                        close()
                    }
                    drawPath(starburst, color = Color.White.copy(alpha = 0.85f))
                }

                drawPath(
                    path = path,
                    color = Color.White.copy(alpha = 0.35f),
                    style = Stroke(width = 2f),
                )
            }
        }

        // Active Serif Lyrics Line
        if (activeLine != null) {
            Text(
                text = activeLine.text,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                ),
                color = Color.White,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
        }
    }
}
