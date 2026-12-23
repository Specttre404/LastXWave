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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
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
            animationSpec = tween(600),
        )
        hasCompletedAnimation = true
    }

    val p = progress.value
    val alpha = (1f - ((p - 0.70f) / 0.30f).coerceIn(0f, 1f))
    val scale = 0.88f + p * 0.20f

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                this.alpha = alpha
                this.scaleX = scale
                this.scaleY = scale
            }
            .background(Color(0xFF060914))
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

            if (minDim <= 1f) return@Canvas

            // 1. Prism Cyan/Amethyst/Magenta Aura Blooming
            val auraAlpha = (p * 1.5f).coerceIn(0f, 0.45f)
            val r1 = maxOf(1f, minDim * 0.40f)
            val r2 = maxOf(1f, minDim * 0.38f)
            val r3 = maxOf(1f, minDim * 0.35f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF00D4FF).copy(alpha = auraAlpha), Color.Transparent),
                    center = Offset(cx - minDim * 0.12f, cy - minDim * 0.12f),
                    radius = r1,
                ),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF7F52FF).copy(alpha = auraAlpha * 0.85f), Color.Transparent),
                    center = Offset(cx + minDim * 0.14f, cy),
                    radius = r2,
                ),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFF2E93).copy(alpha = auraAlpha * 0.70f), Color.Transparent),
                    center = Offset(cx, cy + minDim * 0.14f),
                    radius = r3,
                ),
            )

            // 2. 5-Bar Symmetric Acoustic Wave Crest Animation
            val barWidth = 7.dp.toPx()
            val barGap = 10.dp.toPx()
            val barCount = 5
            val totalWaveWidth = barCount * barWidth + (barCount - 1) * barGap
            val startWaveX = cx - totalWaveWidth / 2f + barWidth / 2f
            val wavePulseProgress = ((p - 0.10f) / 0.75f).coerceIn(0f, 1f)

            val maxWaveH = minDim * 0.38f
            val barHeights = listOf(
                maxWaveH * 0.38f * wavePulseProgress,
                maxWaveH * 0.68f * wavePulseProgress,
                maxWaveH * 1.00f * wavePulseProgress,
                maxWaveH * 0.68f * wavePulseProgress,
                maxWaveH * 0.38f * wavePulseProgress,
            )

            val barGradients = listOf(
                listOf(Color(0xFF00D4FF), Color(0xFF7F52FF)),
                listOf(Color(0xFF00D4FF), Color(0xFF7F52FF)),
                listOf(Color(0xFF00D4FF), Color(0xFF7F52FF), Color(0xFFFF2E93)),
                listOf(Color(0xFF7F52FF), Color(0xFFFF2E93)),
                listOf(Color(0xFF7F52FF), Color(0xFFFF2E93)),
            )

            for (i in 0 until barCount) {
                val bx = startWaveX + i * (barWidth + barGap)
                val bh = barHeights[i]
                if (bh > 0.5f) {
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
