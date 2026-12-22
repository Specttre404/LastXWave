package com.lastwave.app.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.lastwave.app.ui.theme.LocalReducedMotion

@Composable
fun LaunchBrandAnimationOverlay(
    modifier: Modifier = Modifier,
) {
    val isReducedMotion = LocalReducedMotion.current
    var hasCompletedAnimation by rememberSaveable { mutableStateOf(false) }

    if (hasCompletedAnimation || isReducedMotion) {
        return
    }

    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(750),
        )
        hasCompletedAnimation = true
    }

    val p = progress.value
    val alpha = (1f - ((p - 0.70f) / 0.30f).coerceIn(0f, 1f))
    val scale = 0.85f + p * 0.25f

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                this.alpha = alpha
                this.scaleX = scale
                this.scaleY = scale
            }
            .background(Color(0xFF070A12))
            .pointerInput(Unit) {
                detectTapGestures {
                    hasCompletedAnimation = true
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val minDim = minOf(w, h)

            if (w <= 0f || h <= 0f) return@Canvas

            // 1. Prism Cyan/Amethyst/Magenta Aura Blooming
            val auraAlpha = (p * 1.5f).coerceIn(0f, 0.45f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF00E5FF).copy(alpha = auraAlpha), Color.Transparent),
                    center = Offset(cx - minDim * 0.15f, cy - minDim * 0.15f),
                    radius = minDim * 0.40f,
                ),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF7F52FF).copy(alpha = auraAlpha * 0.85f), Color.Transparent),
                    center = Offset(cx + minDim * 0.18f, cy),
                    radius = minDim * 0.38f,
                ),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFF2E93).copy(alpha = auraAlpha * 0.70f), Color.Transparent),
                    center = Offset(cx, cy + minDim * 0.18f),
                    radius = minDim * 0.35f,
                ),
            )

            // 2. Frosted Glass Squircle Frame
            val cardSize = minDim * 0.36f
            val halfCard = cardSize / 2f
            val cardCorner = cardSize * 0.22f
            drawRoundRect(
                color = Color.White.copy(alpha = 0.10f),
                topLeft = Offset(cx - halfCard, cy - halfCard),
                size = Size(cardSize, cardSize),
                cornerRadius = CornerRadius(cardCorner, cardCorner),
            )
            val strokeWidth = 2.dp.toPx()
            val bezelBrush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.85f),
                    Color(0xFF00E5FF).copy(alpha = 0.50f),
                    Color(0xFFFF2E93).copy(alpha = 0.30f),
                ),
                start = Offset(cx - halfCard, cy - halfCard),
                end = Offset(cx + halfCard, cy + halfCard),
            )
            drawRoundRect(
                brush = bezelBrush,
                topLeft = Offset(cx - halfCard, cy - halfCard),
                size = Size(cardSize, cardSize),
                cornerRadius = CornerRadius(cardCorner, cardCorner),
                style = Stroke(width = strokeWidth),
            )

            // 3. Dot-Matrix Outer Ring Nodes (sweeps in)
            val ringRadius = minDim * 0.28f
            val nodeCount = 8
            val ringSweepProgress = (p * 1.4f).coerceIn(0f, 1f)
            val activeNodes = (nodeCount * ringSweepProgress).toInt()
            val nodeColors = listOf(
                Color(0xFF00E5FF), Color(0xFF7F52FF), Color(0xFFFF2E93), Color(0xFF00E5FF),
                Color(0xFF7F52FF), Color(0xFFFF2E93), Color(0xFF00E5FF), Color(0xFF7F52FF),
            )
            for (i in 0 until activeNodes) {
                val angle = (i.toDouble() / nodeCount) * 2 * Math.PI - Math.PI / 2
                val nx = cx + (ringRadius * Math.cos(angle)).toFloat()
                val ny = cy + (ringRadius * Math.sin(angle)).toFloat()
                drawCircle(
                    color = nodeColors[i % nodeColors.size].copy(alpha = 0.75f),
                    radius = 3.dp.toPx(),
                    center = Offset(nx, ny),
                )
            }

            // 4. 4-Bar Harmonic Wave Pulse
            val barWidth = 6.dp.toPx()
            val barGap = 8.dp.toPx()
            val barCount = 4
            val totalWaveWidth = barCount * barWidth + (barCount - 1) * barGap
            val startWaveX = cx - totalWaveWidth / 2f + barWidth / 2f
            val wavePulseProgress = ((p - 0.15f) / 0.70f).coerceIn(0f, 1f)

            val barHeights = listOf(
                cardSize * 0.32f * wavePulseProgress,
                cardSize * 0.55f * wavePulseProgress,
                cardSize * 0.46f * wavePulseProgress,
                cardSize * 0.28f * wavePulseProgress,
            )

            val barGradients = listOf(
                listOf(Color(0xFF00E5FF), Color(0xFF7F52FF)),
                listOf(Color(0xFF00E5FF), Color(0xFFFF2E93)),
                listOf(Color(0xFF7F52FF), Color(0xFFFF2E93)),
                listOf(Color(0xFFFF2E93), Color(0xFF00E5FF)),
            )

            for (i in 0 until barCount) {
                val bx = startWaveX + i * (barWidth + barGap)
                val bh = barHeights[i]
                if (bh > 0f) {
                    val barBrush = Brush.verticalGradient(
                        colors = barGradients[i],
                        startY = cy + bh / 2f,
                        endY = cy - bh / 2f,
                    )
                    drawLine(
                        brush = barBrush,
                        start = Offset(bx, cy + bh / 2f),
                        end = Offset(bx, cy - bh / 2f),
                        strokeWidth = barWidth,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}
