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
            animationSpec = tween(700),
        )
        hasCompletedAnimation = true
    }

    val playPath = remember { Path() }
    val arc1Path = remember { Path() }
    val arc2Path = remember { Path() }
    val arc3Path = remember { Path() }
    val animArc = remember { Path() }
    val pm = remember { PathMeasure() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                val currentProgress = progress.value
                this.alpha = (1f - ((currentProgress - 0.75f) / 0.25f).coerceIn(0f, 1f))
                val s = 1.00f + currentProgress * 0.12f
                this.scaleX = s
                this.scaleY = s
            }
            .background(Color(0xFF0D1126))
            .pointerInput(Unit) {
                detectTapGestures {
                    hasCompletedAnimation = true
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val currentProgress = progress.value
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val minDim = minOf(w, h)

            if (minDim <= 1f) return@Canvas

            // Scale factor to map 108dp viewport to Canvas dimensions
            val s = minDim / 108f

            // Stage 1: Cosmic Violet/Cyan/Magenta Ambient Glow Blooms
            val auraAlpha = (currentProgress * 1.5f).coerceIn(0f, 0.45f)
            val r1 = maxOf(1f, minDim * 0.45f)
            val r2 = maxOf(1f, minDim * 0.42f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF00D4FF).copy(alpha = auraAlpha), Color(0xFF00D4FF).copy(alpha = 0f)),
                    center = Offset(cx - minDim * 0.18f, cy - minDim * 0.18f),
                    radius = r1,
                ),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFEC4899).copy(alpha = auraAlpha * 0.85f), Color(0xFFEC4899).copy(alpha = 0f)),
                    center = Offset(cx + minDim * 0.18f, cy + minDim * 0.18f),
                    radius = r2,
                ),
            )

            // Stage 2: Pure-White Rounded Play Prism Scales In
            val playScaleProgress = (currentProgress * 2.8f).coerceIn(0f, 1f)
            playPath.reset()
            playPath.moveTo(cx + (30f - 54f) * s, cy + (44.3f - 54f) * s)
            playPath.cubicTo(
                cx + (30f - 54f) * s, cy + (40.8f - 54f) * s,
                cx + (33.8f - 54f) * s, cy + (38.7f - 54f) * s,
                cx + (36.8f - 54f) * s, cy + (40.5f - 54f) * s,
            )
            playPath.lineTo(cx + (52.6f - 54f) * s, cy + (50.1f - 54f) * s)
            playPath.cubicTo(
                cx + (55.5f - 54f) * s, cy + (51.9f - 54f) * s,
                cx + (55.5f - 54f) * s, cy + (56.1f - 54f) * s,
                cx + (52.6f - 54f) * s, cy + (57.9f - 54f) * s,
            )
            playPath.lineTo(cx + (36.8f - 54f) * s, cy + (67.5f - 54f) * s)
            playPath.cubicTo(
                cx + (33.8f - 54f) * s, cy + (69.3f - 54f) * s,
                cx + (30f - 54f) * s, cy + (67.2f - 54f) * s,
                cx + (30f - 54f) * s, cy + (63.7f - 54f) * s,
            )
            playPath.close()

            if (playScaleProgress > 0f) {
                // Drop shadow
                drawPath(
                    path = playPath,
                    color = Color.Black.copy(alpha = 0.25f * playScaleProgress),
                )
                drawPath(
                    path = playPath,
                    color = Color.White.copy(alpha = playScaleProgress),
                )
            }

            // Stage 3: Concentric Sonic Wave Arcs Ripple Outward
            val arc1Progress = ((currentProgress - 0.18f) / 0.28f).coerceIn(0f, 1f)
            val arc2Progress = ((currentProgress - 0.30f) / 0.28f).coerceIn(0f, 1f)
            val arc3Progress = ((currentProgress - 0.42f) / 0.28f).coerceIn(0f, 1f)

            if (arc1Progress > 0f) {
                arc1Path.reset()
                arc1Path.moveTo(cx + (59f - 54f) * s, cy + (46.5f - 54f) * s)
                arc1Path.quadraticTo(
                    cx + (64f - 54f) * s, cy + (54f - 54f) * s,
                    cx + (59f - 54f) * s, cy + (61.5f - 54f) * s,
                )
                pm.setPath(arc1Path, false)
                animArc.reset()
                pm.getSegment(0f, pm.length * arc1Progress, animArc, true)
                drawPath(
                    path = animArc,
                    color = Color.White,
                    style = Stroke(width = 5.2f * s, cap = StrokeCap.Round),
                )
            }

            if (arc2Progress > 0f) {
                arc2Path.reset()
                arc2Path.moveTo(cx + (65.5f - 54f) * s, cy + (41f - 54f) * s)
                arc2Path.quadraticTo(
                    cx + (73f - 54f) * s, cy + (54f - 54f) * s,
                    cx + (65.5f - 54f) * s, cy + (67f - 54f) * s,
                )
                pm.setPath(arc2Path, false)
                animArc.reset()
                pm.getSegment(0f, pm.length * arc2Progress, animArc, true)
                drawPath(
                    path = animArc,
                    color = Color(0xF2FFFFFF),
                    style = Stroke(width = 5.2f * s, cap = StrokeCap.Round),
                )
            }

            if (arc3Progress > 0f) {
                arc3Path.reset()
                arc3Path.moveTo(cx + (72f - 54f) * s, cy + (36f - 54f) * s)
                arc3Path.quadraticTo(
                    cx + (81.5f - 54f) * s, cy + (54f - 54f) * s,
                    cx + (72f - 54f) * s, cy + (72f - 54f) * s,
                )
                pm.setPath(arc3Path, false)
                animArc.reset()
                pm.getSegment(0f, pm.length * arc3Progress, animArc, true)
                drawPath(
                    path = animArc,
                    color = Color(0xD9FFFFFF),
                    style = Stroke(width = 5.2f * s, cap = StrokeCap.Round),
                )
            }
        }
    }
}
