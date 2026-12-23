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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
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
            animationSpec = tween(850),
        )
        hasCompletedAnimation = true
    }

    val p = progress.value
    val alpha = (1f - ((p - 0.76f) / 0.24f).coerceIn(0f, 1f))
    val scale = 1.00f + p * 0.14f

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                this.alpha = alpha
                this.scaleX = scale
                this.scaleY = scale
            }
            .background(Color(0xFF050814))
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

            // Scale factor to map 108dp viewport to Canvas dimensions
            val s = minDim / 108f

            // Stage 1: Prism Cyan/Violet/Magenta Aurora Blooms
            val auraAlpha = (p * 1.5f).coerceIn(0f, 0.45f)
            val r1 = maxOf(1f, minDim * 0.42f)
            val r2 = maxOf(1f, minDim * 0.38f)
            val r3 = maxOf(1f, minDim * 0.35f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF00F0FF).copy(alpha = auraAlpha), Color.Transparent),
                    center = Offset(cx - minDim * 0.14f, cy - minDim * 0.14f),
                    radius = r1,
                ),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF7B42FF).copy(alpha = auraAlpha * 0.85f), Color.Transparent),
                    center = Offset(cx + minDim * 0.16f, cy),
                    radius = r2,
                ),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFF2A85).copy(alpha = auraAlpha * 0.70f), Color.Transparent),
                    center = Offset(cx, cy + minDim * 0.16f),
                    radius = r3,
                ),
            )

            // Stage 1 & 2: Sculpted Dark-Glass Medallion & Bezel Sheen
            val medallionRadius = 28f * s
            val medallionProgress = (p * 3.0f).coerceIn(0f, 1f)
            val activeMedallionR = maxOf(1f, medallionRadius * medallionProgress)

            drawCircle(
                color = Color.Black.copy(alpha = 0.25f * medallionProgress),
                center = Offset(cx, cy + 2f * s),
                radius = activeMedallionR + 2f * s,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF131B36), Color(0xFF070A16)),
                    center = Offset(cx, cy),
                    radius = activeMedallionR,
                ),
                center = Offset(cx, cy),
                radius = activeMedallionR,
            )
            val bezelBrush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.80f * medallionProgress),
                    Color(0xFF00F0FF).copy(alpha = 0.45f * medallionProgress),
                    Color(0xFFFF2A85).copy(alpha = 0.30f * medallionProgress),
                ),
                start = Offset(cx - medallionRadius, cy - medallionRadius),
                end = Offset(cx + medallionRadius, cy + medallionRadius),
            )
            drawCircle(
                brush = bezelBrush,
                center = Offset(cx, cy),
                radius = activeMedallionR,
                style = Stroke(width = 1.6f * s),
            )

            // Stage 2: Sweeping Cubic Bézier LastXWave Fluid Wave Ribbon (Progressive PathMeasure)
            val wavePath = Path().apply {
                moveTo(cx + (30f - 54f) * s, cy + (55f - 54f) * s)
                cubicTo(
                    cx + (35f - 54f) * s, cy + (55f - 54f) * s,
                    cx + (37f - 54f) * s, cy + (38f - 54f) * s,
                    cx + (43f - 54f) * s, cy + (38f - 54f) * s,
                )
                cubicTo(
                    cx + (49f - 54f) * s, cy + (38f - 54f) * s,
                    cx + (49f - 54f) * s, cy + (72f - 54f) * s,
                    cx + (55f - 54f) * s, cy + (72f - 54f) * s,
                )
                cubicTo(
                    cx + (61f - 54f) * s, cy + (72f - 54f) * s,
                    cx + (62f - 54f) * s, cy + (40f - 54f) * s,
                    cx + (68f - 54f) * s, cy + (40f - 54f) * s,
                )
                cubicTo(
                    cx + (73f - 54f) * s, cy + (40f - 54f) * s,
                    cx + (74f - 54f) * s, cy + (54f - 54f) * s,
                    cx + (78f - 54f) * s, cy + (54f - 54f) * s,
                )
            }

            val pathMeasure = PathMeasure()
            pathMeasure.setPath(wavePath, false)
            val totalLength = pathMeasure.length

            val waveProgress = ((p - 0.15f) / 0.50f).coerceIn(0f, 1f)
            if (waveProgress > 0f && totalLength > 1f) {
                val animatedPath = Path()
                pathMeasure.getSegment(0f, totalLength * waveProgress, animatedPath, true)

                val ribbonGradient = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF00F5FF),
                        Color(0xFF4D7CFF),
                        Color(0xFF9B51FF),
                        Color(0xFFFF2A85),
                    ),
                    start = Offset(cx - 24f * s, cy - 16f * s),
                    end = Offset(cx + 24f * s, cy + 18f * s),
                )

                // Wide Ambient Glow Pass
                drawPath(
                    path = animatedPath,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF00F5FF).copy(alpha = 0.35f), Color(0xFFFF2A85).copy(alpha = 0.35f)),
                        start = Offset(cx - 24f * s, cy),
                        end = Offset(cx + 24f * s, cy),
                    ),
                    style = Stroke(width = 10f * s, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )

                // Main Fluid Wave Ribbon
                drawPath(
                    path = animatedPath,
                    brush = ribbonGradient,
                    style = Stroke(width = 5.8f * s, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )

                // Specular Liquid-Chrome Crest Highlight
                drawPath(
                    path = animatedPath,
                    brush = Brush.linearGradient(
                        colors = listOf(Color.White.copy(alpha = 0.85f), Color(0xFF00F5FF).copy(alpha = 0.40f), Color.White.copy(alpha = 0.85f)),
                        start = Offset(cx - 24f * s, cy - 16f * s),
                        end = Offset(cx + 24f * s, cy + 18f * s),
                    ),
                    style = Stroke(width = 1.6f * s, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }

            // Stage 3: Harmonic Echo Arcs & Focal Resonance Spark
            val stage3Progress = ((p - 0.45f) / 0.35f).coerceIn(0f, 1f)
            if (stage3Progress > 0f) {
                val upperArcPath = Path().apply {
                    moveTo(cx + (38f - 54f) * s, cy + (34f - 54f) * s)
                    cubicTo(
                        cx + (42f - 54f) * s, cy + (32f - 54f) * s,
                        cx + (46f - 54f) * s, cy + (32f - 54f) * s,
                        cx + (50f - 54f) * s, cy + (34f - 54f) * s,
                    )
                }
                val lowerArcPath = Path().apply {
                    moveTo(cx + (58f - 54f) * s, cy + (74f - 54f) * s)
                    cubicTo(
                        cx + (62f - 54f) * s, cy + (76f - 54f) * s,
                        cx + (66f - 54f) * s, cy + (76f - 54f) * s,
                        cx + (70f - 54f) * s, cy + (74f - 54f) * s,
                    )
                }

                drawPath(
                    path = upperArcPath,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0x0000F5FF), Color(0x9900F5FF).copy(alpha = stage3Progress * 0.60f), Color(0x009B51FF)),
                        start = Offset(cx - 16f * s, cy - 20f * s),
                        end = Offset(cx - 4f * s, cy - 20f * s),
                    ),
                    style = Stroke(width = 2.4f * s, cap = StrokeCap.Round),
                )

                drawPath(
                    path = lowerArcPath,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0x009B51FF), Color(0x99FF2A85).copy(alpha = stage3Progress * 0.60f), Color(0x00FF2A85)),
                        start = Offset(cx + 4f * s, cy + 20f * s),
                        end = Offset(cx + 16f * s, cy + 20f * s),
                    ),
                    style = Stroke(width = 2.4f * s, cap = StrokeCap.Round),
                )

                // Focal Resonance Spark
                drawCircle(
                    color = Color.White.copy(alpha = stage3Progress),
                    radius = 1.8f * s,
                    center = Offset(cx + (43f - 54f) * s, cy + (38f - 54f) * s),
                )
            }
        }
    }
}
