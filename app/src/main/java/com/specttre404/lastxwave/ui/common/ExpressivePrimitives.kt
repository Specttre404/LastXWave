package com.specttre404.lastxwave.ui.common

import androidx.compose.animation.AnimatedContent
import com.specttre404.lastxwave.ui.theme.fusion.ExpressiveMotion
import com.specttre404.lastxwave.ui.theme.fusion.rememberIsScreenOn
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.specttre404.lastxwave.ui.theme.LocalReducedMotion

enum class SegmentPosition {
    Start,
    Middle,
    End,
    Single,
}

@Composable
fun RollingMetricBadge(
    value: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.labelSmall,
    color: Color = Color.Unspecified,
    maxLines: Int = 1,
) {
    val reducedMotion = LocalReducedMotion.current
    AnimatedContent(
        targetState = value,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(animationSpec = tween(120)) togetherWith fadeOut(animationSpec = tween(120))
            } else {
                (slideInVertically(animationSpec = ExpressiveMotion.snappy()) { it / 2 } + fadeIn()) togetherWith
                    (slideOutVertically(animationSpec = ExpressiveMotion.snappy()) { -it / 2 } + fadeOut())
            }
        },
        label = "RollingMetricBadge",
        modifier = modifier,
    ) { targetText ->
        Text(
            text = targetText,
            style = style.copy(fontFeatureSettings = "tnum"),
            color = color,
            maxLines = maxLines,
        )
    }
}

@Composable
fun rememberMagneticSegmentShape(
    selected: Boolean,
    position: SegmentPosition,
): RoundedCornerShape {
    val reducedMotion = LocalReducedMotion.current
    val innerCorner by animateDpAsState(
        targetValue = if (selected) 20.dp else 6.dp,
        animationSpec = if (reducedMotion) snap() else ExpressiveMotion.snappy(),
        label = "MagneticSegmentCorner",
    )
    val outerCorner = 20.dp

    return when (position) {
        SegmentPosition.Start -> RoundedCornerShape(
            topStart = outerCorner,
            bottomStart = outerCorner,
            topEnd = innerCorner,
            bottomEnd = innerCorner,
        )
        SegmentPosition.End -> RoundedCornerShape(
            topStart = innerCorner,
            bottomStart = innerCorner,
            topEnd = outerCorner,
            bottomEnd = outerCorner,
        )
        SegmentPosition.Middle -> RoundedCornerShape(innerCorner)
        SegmentPosition.Single -> RoundedCornerShape(outerCorner)
    }
}

/**
 * GPU-composited pulsating glow halo for active playback targets (artwork, Play/Pause FAB).
 * Zero per-frame relayout, auto-gated on isPlaying, screen state, and reduced motion.
 */
@Composable
fun Modifier.nowPlayingPulseRing(
    isPlaying: Boolean,
    color: Color,
    pitchBlackMonochrome: Boolean = false,
): Modifier {
    val isReducedMotion = LocalReducedMotion.current
    val isScreenOn = rememberIsScreenOn()
    if (!isPlaying || isReducedMotion || pitchBlackMonochrome || !isScreenOn) return this

    val transition = rememberInfiniteTransition(label = "nowPlayingPulseRing")
    val scale by transition.animateFloat(
        initialValue = 0.98f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseRingScale",
    )
    val alpha by transition.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseRingAlpha",
    )

    return this
        .drawBehind {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = alpha), Color.Transparent),
                    center = center,
                    radius = size.maxDimension * 0.75f,
                ),
            )
        }
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
}
