package com.specttre404.lastxwave.ui.theme.fusion

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.specttre404.lastxwave.ui.theme.LocalReducedMotion
import com.specttre404.lastxwave.ui.visualizer.VisualizerStateHolder
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

object ExpressiveMotionTokens {
    val BouncySpring = spring<Float>(
        dampingRatio = 0.72f,
        stiffness = 620f,
    )
    val SmoothSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )
}

/** Shared Material 3 Expressive motion language for the app. */
object ExpressiveMotion {
    const val Quick = 160
    const val Standard = 300
    const val Emphasized = 440

    fun <T> snappy() = spring<T>(dampingRatio = 0.78f, stiffness = 680f)
    fun <T> spatial() = spring<T>(dampingRatio = 0.82f, stiffness = 480f)
    fun <T> liquidGlide() = spring<T>(dampingRatio = 0.88f, stiffness = 320f)
    fun <T> playfulSettle() = spring<T>(dampingRatio = 0.72f, stiffness = 540f)

    fun <T> spatialFast() = spring<T>(
        dampingRatio = 0.5f,
        stiffness = Spring.StiffnessMediumLow,
    )

    fun <T> spatialDefault() = spring<T>(
        dampingRatio = 0.65f,
        stiffness = Spring.StiffnessLow,
    )

    fun <T> spatialSlow() = spring<T>(
        dampingRatio = 0.7f,
        stiffness = Spring.StiffnessVeryLow,
    )

    fun <T> spatialSpring() = spatialDefault<T>()

    fun <T> effectsFast() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium,
    )

    fun <T> effectsDefault() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessLow,
    )

    fun <T> effectsSlow() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessVeryLow,
    )

    fun <T> smoothSpring() = effectsDefault<T>()

    fun forwardEnter(): EnterTransition =
        fadeIn(effectsDefault()) +
            slideInHorizontally(spatialDefault()) { it / 10 } +
            scaleIn(spatialFast(), initialScale = 0.96f)

    fun forwardExit(): ExitTransition =
        fadeOut(effectsFast()) +
            scaleOut(effectsDefault(), targetScale = 0.985f)

    fun backEnter(): EnterTransition =
        fadeIn(effectsDefault()) +
            slideInHorizontally(spatialDefault()) { -it / 12 } +
            scaleIn(spatialFast(), initialScale = 0.96f)

    fun backExit(): ExitTransition =
        fadeOut(effectsFast()) +
            slideOutHorizontally(spatialDefault()) { it / 12 } +
            scaleOut(effectsDefault(), targetScale = 0.985f)

    fun fluidContentTransform(reducedMotion: Boolean = false): ContentTransform {
        return if (reducedMotion) {
            fadeIn(animationSpec = tween(120)) togetherWith fadeOut(animationSpec = tween(120))
        } else {
            (slideInHorizontally(animationSpec = snappy()) { it / 8 } + fadeIn(tween(180))) togetherWith
                (slideOutHorizontally(animationSpec = effectsFast()) { -it / 8 } + fadeOut(tween(140)))
        }
    }
}

/**
 * Returns whether screen is on (for pausing heavy UI visualizer animations when off).
 */
@Composable
fun rememberIsScreenOn(): Boolean {
    val context = androidx.compose.ui.platform.LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var isInteractive by remember(context) {
        mutableStateOf(
            runCatching {
                (context.getSystemService(android.content.Context.POWER_SERVICE) as? android.os.PowerManager)?.isInteractive == true
            }.getOrDefault(true)
        )
    }
    var isResumed by remember { mutableStateOf(true) }

    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> {
                    isResumed = true
                    isInteractive = runCatching {
                        (context.getSystemService(android.content.Context.POWER_SERVICE) as? android.os.PowerManager)?.isInteractive == true
                    }.getOrDefault(true)
                    VisualizerStateHolder.isScreenOn.value = true
                }
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE,
                androidx.lifecycle.Lifecycle.Event.ON_STOP -> isResumed = false
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val holderState by VisualizerStateHolder.isScreenOn.collectAsStateWithLifecycle()
    return isInteractive && isResumed && holderState
}

/**
 * Tactile spring press feedback modifier conforming to Material 3 Expressive.
 */
@Composable
fun Modifier.expressivePressScale(
    interactionSource: MutableInteractionSource,
    targetScale: Float = 0.96f,
): Modifier {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) targetScale else 1f,
        animationSpec = ExpressiveMotionTokens.BouncySpring,
        label = "expressivePressScale",
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Clickable surface with expressive spring-based bounce feedback.
 */
@Composable
fun Modifier.expressiveBounceClickable(
    enabled: Boolean = true,
    targetScale: Float = 0.96f,
    onClick: () -> Unit,
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    return this
        .expressivePressScale(interactionSource, targetScale)
        .clickable(
            interactionSource = interactionSource,
            indication = ripple(),
            enabled = enabled,
            onClick = onClick,
        )
}

/**
 * Subtle Wiggle motion feedback modifier.
 */
@Composable
fun Modifier.expressiveWiggle(enabled: Boolean = true): Modifier {
    val isReducedMotion = LocalReducedMotion.current
    if (!enabled || isReducedMotion) return this

    val transition = rememberInfiniteTransition(label = "expressiveWiggle")
    val rotation by transition.animateFloat(
        initialValue = -1.2f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(180, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "wiggleRotation",
    )
    return this.graphicsLayer { rotationZ = rotation }
}

/**
 * GPU-composited 240Hz staggered entrance modifier.
 */
@Composable
fun Modifier.expressiveStaggeredEntrance(
    index: Int,
    enabled: Boolean = true,
): Modifier {
    val isReducedMotion = LocalReducedMotion.current
    if (!enabled || isReducedMotion) return this

    val cappedIndex = index.coerceIn(0, 7)
    val delayMs = cappedIndex * 28

    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(delayMs.milliseconds)
        visible = true
    }

    val alpha by animateFloatAsState(
        targetValue = if (visible) 1.0f else 0.0f,
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "staggerAlpha",
    )
    val offsetY by animateFloatAsState(
        targetValue = if (visible) 0.0f else 18.0f,
        animationSpec = ExpressiveMotion.snappy(),
        label = "staggerOffset",
    )

    return this.graphicsLayer {
        this.alpha = alpha
        this.translationY = offsetY
    }
}

/**
 * Soft festive glow breathe animation.
 */
@Composable
fun Modifier.vividFestiveGlow(
    color: Color,
    enabled: Boolean = true,
    pitchBlackMonochrome: Boolean = false,
): Modifier {
    val isReducedMotion = LocalReducedMotion.current
    val isScreenOn = rememberIsScreenOn()
    if (!enabled || isReducedMotion || pitchBlackMonochrome || !isScreenOn) return this

    val transition = rememberInfiniteTransition(label = "vividFestiveGlow")
    val alphaState = transition.animateFloat(
        initialValue = 0.06f,
        targetValue = 0.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "festiveGlowAlpha",
    )

    return this.drawBehind {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(color.copy(alpha = alphaState.value), color.copy(alpha = 0f)),
                center = center,
                radius = maxOf(1f, size.maxDimension * 0.85f),
            ),
        )
    }
}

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
                items.size == 1 -> com.specttre404.lastxwave.ui.common.SegmentPosition.Single
                index == 0 -> com.specttre404.lastxwave.ui.common.SegmentPosition.Start
                index == items.lastIndex -> com.specttre404.lastxwave.ui.common.SegmentPosition.End
                else -> com.specttre404.lastxwave.ui.common.SegmentPosition.Middle
            }
            val shape = com.specttre404.lastxwave.ui.common.rememberMagneticSegmentShape(selected = isSelected, position = segPos)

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
