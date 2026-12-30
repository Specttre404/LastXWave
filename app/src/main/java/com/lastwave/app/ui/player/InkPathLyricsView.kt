package com.lastwave.app.ui.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lastwave.app.data.lyrics.LyricLine

@Composable
fun InkPathLyricsView(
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

    val lineDurationMs = remember(activeLine, nextLine) {
        ((nextLine?.timeMs ?: (activeLine?.timeMs?.plus(3000L) ?: 3000L)) - (activeLine?.timeMs ?: 0L)).coerceAtLeast(600L)
    }

    val targetReveal = remember(currentPositionMs, activeLine?.timeMs, nextLine?.timeMs, lineDurationMs) {
        if (activeLine != null) {
            com.lastwave.app.data.lyrics.LyricsEnhancements.computeLyricLineProgress(
                positionMs = currentPositionMs,
                lineStartMs = activeLine.timeMs,
                nextLineStartMs = activeLine.timeMs + lineDurationMs,
            )
        } else 0f
    }
    val reducedMotion = com.lastwave.app.ui.theme.LocalReducedMotion.current

    val revealFraction by animateFloatAsState(
        targetValue = targetReveal,
        animationSpec = tween(durationMillis = if (isPlaying && !reducedMotion) 90 else 0),
        label = "inkReveal",
    )

    val hdrInkLead = com.lastwave.app.ui.theme.fusion.HarmoniousPrismMath.extendedLuminanceColor(
        base = Color(0xFF7CEEFF),
        headroomBoost = 1.44f,
        supportsHdr = com.lastwave.app.ui.theme.LocalDisplayOptics.current.supportsHdr && !com.lastwave.app.ui.theme.LocalPitchBlackOled.current,
    )
    val flourishPath = remember { Path() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(horizontal = 24.dp),
    ) {
        // Calligraphic flourish divider placed cleanly ABOVE the text column (zero text overlap)
        Canvas(
            modifier = Modifier
                .fillMaxWidth(0.72f)
                .height(34.dp),
        ) {
            if (size.width < 1f || size.height < 1f) return@Canvas
            val w = size.width
            val midY = size.height * 0.5f
            flourishPath.reset()
            flourishPath.moveTo(0f, midY + 4f)
            flourishPath.cubicTo(w * 0.28f, midY - 14f, w * 0.72f, midY + 14f, w, midY - 4f)
            drawPath(
                path = flourishPath,
                color = Color.White.copy(alpha = 0.28f),
                style = Stroke(width = 2.5f, cap = StrokeCap.Round),
            )
            val nibX = w * revealFraction
            val nibY = midY + 4f - 8f * revealFraction
            val nibCenter = androidx.compose.ui.geometry.Offset(nibX, nibY)
            val nibGlow = com.lastwave.app.ui.theme.fusion.safeRadialGradient(
                colors = listOf(Color(0xFF7CEEFF), Color.White.copy(alpha = 0.45f), Color.Transparent),
                center = nibCenter,
                radius = 16f,
            )
            drawCircle(brush = nibGlow, radius = 16f, center = nibCenter)
            drawCircle(
                color = Color.White.copy(alpha = if (isPlaying) 0.95f else 0.55f),
                radius = 4.5f,
                center = nibCenter,
            )
        }

        Spacer(Modifier.height(14.dp))

        if (prevLine != null) {
            Text(
                text = prevLine.text,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    lineHeight = 22.sp,
                ),
                color = Color.White.copy(alpha = 0.30f),
                textAlign = TextAlign.Center,
                modifier = Modifier.clickable { onSeek(prevLine.timeMs) },
            )
            Spacer(Modifier.height(18.dp))
        }

        if (activeLine != null) {
            // Multi-line-safe character/word ink illumination using buildAnnotatedString
            val text = activeLine.text
            val inkAnnotated = remember(text, revealFraction) {
                buildAnnotatedString {
                    if (text.isEmpty()) return@buildAnnotatedString
                    val exactPos = revealFraction * text.length
                    val leadIdx = exactPos.toInt().coerceIn(0, text.lastIndex)

                    if (leadIdx > 0) {
                        withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) {
                            append(text.substring(0, leadIdx))
                        }
                    }

                    withStyle(
                        SpanStyle(
                            color = hdrInkLead,
                            fontWeight = FontWeight.Black,
                        ),
                    ) {
                        append(text[leadIdx])
                    }

                    if (leadIdx + 1 < text.length) {
                        withStyle(SpanStyle(color = Color.White.copy(alpha = 0.24f), fontWeight = FontWeight.Medium)) {
                            append(text.substring(leadIdx + 1))
                        }
                    }
                }
            }

            Text(
                text = inkAnnotated,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    fontSize = 25.sp,
                    lineHeight = 34.sp,
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.clickable { onSeek(activeLine.timeMs) },
            )
        }

        if (nextLine != null) {
            Spacer(Modifier.height(18.dp))
            Text(
                text = nextLine.text,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    lineHeight = 22.sp,
                ),
                color = Color.White.copy(alpha = 0.40f),
                textAlign = TextAlign.Center,
                modifier = Modifier.clickable { onSeek(nextLine.timeMs) },
            )
        }
    }
}
