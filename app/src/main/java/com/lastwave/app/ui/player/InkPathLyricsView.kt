package com.lastwave.app.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lastwave.app.data.lyrics.LyricLine

@Composable
fun InkPathLyricsView(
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

    val lineDurationMs = ((nextLine?.timeMs ?: (activeLine?.timeMs?.plus(3000L) ?: 3000L)) - (activeLine?.timeMs ?: 0L)).coerceAtLeast(600L)
    val strokeProgress = remember { Animatable(0f) }

    LaunchedEffect(activeIndex) {
        strokeProgress.snapTo(0f)
        val animDuration = lineDurationMs.coerceIn(400L, 3000L).toInt()
        strokeProgress.animateTo(1f, animationSpec = tween(animDuration))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        // Live Calligraphic Ink Sweep & Nib Glow Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f

            // Curved flourish connector loop between previous and active line
            if (prevLine != null) {
                val flourish = Path().apply {
                    moveTo(cx - 140f, cy - 70f)
                    cubicTo(cx - 60f, cy - 110f, cx + 60f, cy - 20f, cx + 140f, cy - 50f)
                }
                drawPath(
                    path = flourish,
                    color = Color.White.copy(alpha = 0.25f),
                    style = Stroke(width = 2f),
                )
            }

            // Luminous radialGradient glowing nib tip at stroke edge
            val p = strokeProgress.value
            val nibX = cx - 140f + (280f * p)
            val nibY = cy + 40f

            val nibGradient = Brush.radialGradient(
                colors = listOf(Color.White, Color.White.copy(alpha = 0.4f), Color.Transparent),
                center = Offset(nibX, nibY),
                radius = 14f,
            )
            drawCircle(
                brush = nibGradient,
                radius = 14f,
                center = Offset(nibX, nibY),
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
        ) {
            if (prevLine != null) {
                Text(
                    text = prevLine.text,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic,
                    ),
                    color = Color.White.copy(alpha = 0.30f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.clickable { onSeek(prevLine.timeMs) },
                )
            }

            if (activeLine != null) {
                Box(
                    modifier = Modifier.clickable { onSeek(activeLine.timeMs) },
                    contentAlignment = Alignment.Center,
                ) {
                    // Base guide text
                    Text(
                        text = activeLine.text,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = FontFamily.Serif,
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.Bold,
                            fontSize = 25.sp,
                        ),
                        color = Color.White.copy(alpha = 0.22f),
                        textAlign = TextAlign.Center,
                    )

                    // Foreground illuminated text revealed left-to-right via clipRect
                    val p = strokeProgress.value
                    Text(
                        text = activeLine.text,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = FontFamily.Serif,
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.Bold,
                            fontSize = 25.sp,
                        ),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.drawWithContent {
                            clipRect(right = size.width * p.coerceIn(0.01f, 1.0f)) {
                                this@drawWithContent.drawContent()
                            }
                        },
                    )
                }
            }

            if (nextLine != null) {
                Text(
                    text = nextLine.text,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic,
                    ),
                    color = Color.White.copy(alpha = 0.40f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.clickable { onSeek(nextLine.timeMs) },
                )
            }
        }
    }
}
