package com.specttre404.lastxwave.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.View
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.core.view.WindowCompat
import kotlin.math.hypot

/**
 * Pure Venom radial flip timing/math helpers (deterministic & JVM-testable).
 */
object VenomFlipMath {
    const val FLIP_DURATION_MS = 380

    fun computeMaxRadius(width: Float, height: Float, originX: Float, originY: Float): Float {
        if (!width.isFinite() || !height.isFinite() || width <= 0f || height <= 0f) return 1f
        val ox = originX.coerceIn(0f, width)
        val oy = originY.coerceIn(0f, height)
        return maxOf(
            hypot(ox, oy),
            hypot(width - ox, oy),
            hypot(ox, height - oy),
            hypot(width - ox, height - oy),
        ).coerceAtLeast(1f)
    }

    fun shouldInstantCut(enabled: Boolean, reducedMotion: Boolean): Boolean =
        !enabled || reducedMotion

    fun resolveNextGeneration(currentGeneration: Int): Int = currentGeneration + 1
}

/**
 * Non-blocking controller for the repaired fluid radial Venom theme flip:
 * - Zero jagged black comic strokes or ragged cutouts.
 * - Frame-0 `WindowInsetsControllerCompat` polarity sync (no black-on-dark status bar flash).
 * - Rapid double-tap safely cancels the previous transition via [flipGeneration].
 * - Zero `pointerInput` / screen-tap interception; overlay mounts ONLY while animating.
 */
@Stable
class VenomToggleController {
    var origin by mutableStateOf<Offset?>(null)
        private set
    var capturedSnapshot by mutableStateOf<ImageBitmap?>(null)
        private set
    var flipGeneration by mutableIntStateOf(0)
        private set
    var isAnimating by mutableStateOf(false)

    private val mainHandler = Handler(Looper.getMainLooper())

    fun clearStaleSnapshot() {
        capturedSnapshot = null
        isAnimating = false
    }

    fun captureAndFlip(
        view: View,
        tapOrigin: Offset,
        targetIsDark: Boolean,
        enabled: Boolean,
        reducedMotion: Boolean,
        onSwitchTheme: () -> Unit,
    ) {
        // Frame-0 system bar polarity sync so clock/battery icons never flash wrong contrast
        val activity = view.context.findActivityOrNull()
        activity?.window?.let { window ->
            try {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !targetIsDark
                    isAppearanceLightNavigationBars = !targetIsDark
                }
            } catch (_: Throwable) {
                // Non-fatal in preview/test hosts.
            }
        }

        val nextGen = VenomFlipMath.resolveNextGeneration(flipGeneration)
        flipGeneration = nextGen
        origin = tapOrigin

        if (VenomFlipMath.shouldInstantCut(enabled, reducedMotion) ||
            view.width <= 0 || view.height <= 0 || activity?.window == null
        ) {
            clearStaleSnapshot()
            onSwitchTheme()
            return
        }

        val bmp = runCatching {
            Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        }.getOrNull()
        if (bmp == null) {
            clearStaleSnapshot()
            onSwitchTheme()
            return
        }

        val loc = IntArray(2)
        view.getLocationInWindow(loc)
        val srcRect = android.graphics.Rect(loc[0], loc[1], loc[0] + view.width, loc[1] + view.height)

        try {
            PixelCopy.request(
                activity.window,
                srcRect,
                bmp,
                { result ->
                    if (flipGeneration != nextGen) {
                        bmp.recycle()
                        return@request
                    }
                    if (result == PixelCopy.SUCCESS) {
                        capturedSnapshot = bmp.asImageBitmap()
                        isAnimating = true
                    } else {
                        bmp.recycle()
                        clearStaleSnapshot()
                    }
                    onSwitchTheme()
                },
                mainHandler,
            )
        } catch (_: Throwable) {
            bmp.recycle()
            clearStaleSnapshot()
            onSwitchTheme()
        }
    }
}

private fun Context.findActivityOrNull(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

val LocalVenomToggleController = compositionLocalOf<VenomToggleController?> { null }
val LocalVenomFlipEnabled = compositionLocalOf { true }

/**
 * Fluid radial Venom reveal wrapper (<= 480ms, zero jagged strokes, non-blocking).
 * Mounts the snapshot Canvas overlay ONLY while actively animating (0% idle GPU burn).
 */
@Composable
fun VenomThemeTransition(
    isDark: Boolean,
    enabled: Boolean = LocalVenomFlipEnabled.current,
    controller: VenomToggleController? = LocalVenomToggleController.current,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) {
        runCatching {
            android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }

    val snapshot = controller?.capturedSnapshot
    val generation = controller?.flipGeneration ?: 0
    val tapOrigin = controller?.origin
    val progress = remember { Animatable(1f) }
    val rimColor = MaterialTheme.colorScheme.primary

    LaunchedEffect(generation, snapshot, enabled, reducedMotion) {
        if (controller == null || snapshot == null) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        if (VenomFlipMath.shouldInstantCut(enabled, reducedMotion)) {
            progress.snapTo(1f)
            controller.clearStaleSnapshot()
            return@LaunchedEffect
        }
        controller.isAnimating = true
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = VenomFlipMath.FLIP_DURATION_MS,
                easing = FastOutSlowInEasing,
            ),
        )
        controller.clearStaleSnapshot()
    }

    Box(modifier = modifier.fillMaxSize()) {
        content()

        // Overlay mounts STRICTLY while actively animating; zero pointerInput interception
        if (snapshot != null && progress.value < 0.999f) {
            val revealPath = remember { Path() }
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
            ) {
                val w = size.width
                val h = size.height
                if (w <= 1f || h <= 1f) return@Canvas
                val ox = tapOrigin?.x ?: (w * 0.5f)
                val oy = tapOrigin?.y ?: (h * 0.5f)
                val maxR = VenomFlipMath.computeMaxRadius(w, h, ox, oy)
                val p = progress.value.coerceIn(0f, 1f)
                val r = maxR * p

                // Punch out a clean smooth circle revealing the new theme underneath
                revealPath.reset()
                revealPath.addOval(
                    androidx.compose.ui.geometry.Rect(
                        left = ox - r,
                        top = oy - r,
                        right = ox + r,
                        bottom = oy + r,
                    ),
                )
                clipPath(revealPath, clipOp = androidx.compose.ui.graphics.ClipOp.Difference) {
                    drawImage(
                        image = snapshot,
                        dstSize = IntSize(w.toInt(), h.toInt()),
                    )
                }

                // Subtle soft specular fluid edge (no jagged black comic stroke)
                val haloAlpha = (1f - p) * (if (isDark) 0.34f else 0.28f)
                if (haloAlpha > 0.01f && r > 4f) {
                    drawCircle(
                        color = rimColor.copy(alpha = haloAlpha),
                        radius = r,
                        center = Offset(ox, oy),
                        style = Stroke(width = 3.5f),
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = haloAlpha * 0.65f),
                        radius = maxOf(1f, r - 1.5f),
                        center = Offset(ox, oy),
                        style = Stroke(width = 1.4f),
                    )
                }
            }
        }
    }
}
