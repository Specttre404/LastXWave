package com.lastwave.app.ui.common

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lastwave.app.ui.visualizer.VisualizerStateHolder
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

object ExpressiveMotionTokens {
    // Bouncy spring physics for interactive surfaces
    val BouncySpring = spring<Float>(
        dampingRatio = 0.68f,
        stiffness = 380f,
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

    // Spatial springs: overshoot and bounce for layout and scale transitions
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

    // Effects springs: no overshoot (for alpha, color)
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
 * Subtly squishes the component when held and springs back dynamically on release.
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
    return this.scale(scale)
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
 * Subtle Wiggle motion feedback modifier (OriginOS 7 / Living Flow - safe under LocalReducedMotion).
 */
@Composable
fun Modifier.expressiveWiggle(enabled: Boolean = true): Modifier {
    val isReducedMotion = com.lastwave.app.ui.theme.LocalReducedMotion.current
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
 * GPU-composited 240Hz staggered entrance modifier (zero-cost snap under LocalReducedMotion).
 */
@Composable
fun Modifier.expressiveStaggeredEntrance(
    index: Int,
    enabled: Boolean = true,
): Modifier {
    val isReducedMotion = com.lastwave.app.ui.theme.LocalReducedMotion.current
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
 * Soft festive glow breathe animation (gated on screen state, reduced motion, and pitch-black monochrome).
 */
@Composable
fun Modifier.vividFestiveGlow(
    color: Color,
    enabled: Boolean = true,
    pitchBlackMonochrome: Boolean = false,
): Modifier {
    val isReducedMotion = com.lastwave.app.ui.theme.LocalReducedMotion.current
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
