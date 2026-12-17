package com.lastwave.app.ui.theme.fusion

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lastwave.app.ui.theme.LocalReducedMotion

object FusionSprings {
    val SpatialFast = spring<Float>(dampingRatio = 0.62f, stiffness = 900f)
    val SpatialFastDp = spring<Dp>(dampingRatio = 0.62f, stiffness = 900f)
    val SpatialDefault = spring<Float>(dampingRatio = 0.72f, stiffness = 420f)
    val SpatialSlow = spring<Float>(dampingRatio = 0.78f, stiffness = 210f)

    val EffectsFast = spring<Float>(dampingRatio = 1.0f, stiffness = 1400f)
    val EffectsDefault = spring<Float>(dampingRatio = 1.0f, stiffness = 600f)
    val EffectsSlow = spring<Float>(dampingRatio = 1.0f, stiffness = 260f)
}

object ExpressiveGlassMotion {
    val SpatialSpring = spring<Float>(dampingRatio = 0.72f, stiffness = 420f)
    val SpatialSpringDp = spring<Dp>(dampingRatio = 0.72f, stiffness = 420f)
    val EffectsSpring = spring<Float>(dampingRatio = 0.85f, stiffness = 550f)
    val PillGlideSpring = spring<Dp>(dampingRatio = 0.74f, stiffness = 460f)
    val TactilePopSpring = spring<Float>(dampingRatio = 0.58f, stiffness = 620f)
    val ScrubThumbSpring = spring<Float>(dampingRatio = 0.68f, stiffness = 520f)
}

object FusionShapes {
    val Capsule = RoundedCornerShape(28.dp)
    val Squircle = RoundedCornerShape(18.dp)
    val SoftSquare = RoundedCornerShape(12.dp)
}

@Composable
fun Modifier.expressiveSpringBounce(triggered: Boolean): Modifier {
    val isReducedMotion = LocalReducedMotion.current
    val scale by animateFloatAsState(
        targetValue = if (triggered && !isReducedMotion) 1.12f else 1.0f,
        animationSpec = ExpressiveGlassMotion.TactilePopSpring,
        label = "bounceScale",
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun Modifier.expressiveGlassPress(
    interactionSource: MutableInteractionSource,
    burstColor: Color = Color.White,
): Modifier {
    val isPressed by interactionSource.collectIsPressedAsState()
    val isReducedMotion = LocalReducedMotion.current
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !isReducedMotion) 0.965f else 1.0f,
        animationSpec = ExpressiveGlassMotion.SpatialSpring,
        label = "pressScale",
    )
    val burstAlpha by animateFloatAsState(
        targetValue = if (isPressed && !isReducedMotion) 0.18f else 0.0f,
        animationSpec = ExpressiveGlassMotion.EffectsSpring,
        label = "burstAlpha",
    )

    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .drawWithContent {
            drawContent()
            if (burstAlpha > 0f) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(burstColor.copy(alpha = burstAlpha), Color.Transparent),
                        center = size.center,
                        radius = size.maxDimension * 0.75f,
                    ),
                )
            }
        }
}

@Composable
fun Modifier.expressiveGlassPress(
    onClick: (() -> Unit)? = null,
    burstColor: Color = Color.White,
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val baseModifier = this.expressiveGlassPress(interactionSource, burstColor)

    return if (onClick != null) {
        baseModifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick,
        )
    } else {
        baseModifier
    }
}

@Composable
fun rememberExpressiveMorphShape(isPressedOrSelected: Boolean): Shape {
    val isReducedMotion = LocalReducedMotion.current
    val cornerRadius: Dp by animateDpAsState(
        targetValue = if (isPressedOrSelected) 12.dp else 24.dp,
        animationSpec = if (isReducedMotion) snap() else ExpressiveGlassMotion.SpatialSpringDp,
        label = "cornerMorph",
    )
    return RoundedCornerShape(cornerRadius)
}

@Composable
fun ExpressiveConnectedButtonGroup(
    items: List<Pair<String, Boolean>>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isReducedMotion = LocalReducedMotion.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.40f))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        items.forEachIndexed { index, pair ->
            val label = pair.first
            val isSelected = pair.second
            val weight by animateFloatAsState(
                targetValue = if (isSelected) 1.25f else 1.0f,
                animationSpec = if (isReducedMotion) snap() else ExpressiveGlassMotion.SpatialSpring,
                label = "buttonWeight",
            )
            val segPos = when {
                items.size == 1 -> com.lastwave.app.ui.common.SegmentPosition.Single
                index == 0 -> com.lastwave.app.ui.common.SegmentPosition.Start
                index == items.lastIndex -> com.lastwave.app.ui.common.SegmentPosition.End
                else -> com.lastwave.app.ui.common.SegmentPosition.Middle
            }
            val shape = com.lastwave.app.ui.common.rememberMagneticSegmentShape(selected = isSelected, position = segPos)

            Box(
                modifier = Modifier
                    .weight(weight)
                    .heightIn(min = 40.dp)
                    .padding(vertical = 4.dp, horizontal = 6.dp)
                    .clip(shape)
                    .background(
                        if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            Color.Transparent
                        },
                    )
                    .clickable { onSelect(index) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontFeatureSettings = "tnum",
                    ),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}
