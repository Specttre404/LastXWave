package com.specttre404.lastxwave.ui.player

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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.specttre404.lastxwave.data.lyrics.LyricLine
import com.specttre404.lastxwave.data.lyrics.LyricsEnhancements
import com.specttre404.lastxwave.ui.common.ExpressiveHaptics
import com.specttre404.lastxwave.ui.theme.LocalReducedMotion
import com.specttre404.lastxwave.ui.theme.fusion.LocalPrismSurfacePalette

@Composable
fun InkPathLyricsView(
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

    val lineDurationMs = remember(activeLine, nextLine) {
        ((nextLine?.timeMs ?: (activeLine?.timeMs?.plus(3000L) ?: 3000L)) - (activeLine?.timeMs ?: 0L)).coerceAtLeast(600L)
    }

    val targetReveal = remember(currentPositionMs, activeLine?.timeMs, lineDurationMs) {
        if (activeLine != null) {
            LyricsEnhancements.computeLyricLineProgress(
                positionMs = currentPositionMs,
                lineStartMs = activeLine.timeMs,
                nextLineStartMs = activeLine.timeMs + lineDurationMs,
            )
        } else 0f
    }
    val reducedMotion = LocalReducedMotion.current
    val revealFraction by animateFloatAsState(
        targetValue = targetReveal,
        animationSpec = tween(durationMillis = if (isPlaying && !reducedMotion) 90 else 0),
        label = "inkReveal",
    )
    val flourishPath = remember { Path() }

    // Tone-aware Ink Path: high contrast across ALL 5 surface tones (zero hardcoded black/white bugs)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(horizontal = 24.dp),
    ) {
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
                color = palette.ink.copy(alpha = 0.28f),
                style = Stroke(width = 2.5f, cap = StrokeCap.Round),
            )
            val nibX = w * revealFraction
            val nibY = midY + 4f - 8f * revealFraction
            drawCircle(
                color = palette.accentInk.copy(alpha = if (isPlaying) 0.96f else 0.65f),
                radius = 5f,
                center = Offset(nibX, nibY),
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
                color = palette.ink.copy(alpha = 0.45f),
                textAlign = TextAlign.Center,
                modifier = Modifier.clickable { ExpressiveHaptics.detent(view); onSeek(prevLine.timeMs) },
            )
            Spacer(Modifier.height(18.dp))
        }

        if (activeLine != null) {
            val text = activeLine.text
            val inkAnnotated = remember(text, revealFraction, palette.ink, palette.accentInk) {
                buildAnnotatedString {
                    if (text.isEmpty()) return@buildAnnotatedString
                    val leadIdx = (revealFraction * text.length).toInt().coerceIn(0, text.lastIndex)
                    if (leadIdx > 0) {
                        withStyle(SpanStyle(color = palette.ink, fontWeight = FontWeight.Bold)) {
                            append(text.substring(0, leadIdx))
                        }
                    }
                    withStyle(SpanStyle(color = palette.accentInk, fontWeight = FontWeight.Black)) {
                        append(text[leadIdx])
                    }
                    if (leadIdx + 1 < text.length) {
                        withStyle(SpanStyle(color = palette.ink.copy(alpha = 0.48f), fontWeight = FontWeight.Medium)) {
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
                modifier = Modifier.clickable { ExpressiveHaptics.detent(view); onSeek(activeLine.timeMs) },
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
                color = palette.ink.copy(alpha = 0.45f),
                textAlign = TextAlign.Center,
                modifier = Modifier.clickable { ExpressiveHaptics.detent(view); onSeek(nextLine.timeMs) },
            )
        }
    }
}
