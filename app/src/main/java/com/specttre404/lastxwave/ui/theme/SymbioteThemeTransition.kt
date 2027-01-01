package com.specttre404.lastxwave.ui.theme

import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.PixelCopy
import android.view.View
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

class SymbioteToggleController {
    var lastToggleOffset by mutableStateOf(Offset.Unspecified)
    var capturedSnapshot by mutableStateOf<ImageBitmap?>(null)
    var isRunning by mutableStateOf(false)
    var targetIsDark by mutableStateOf(false)

    fun setToggleOrigin(offset: Offset) {
        lastToggleOffset = offset
    }

    fun clearStaleSnapshotIfUnchanged(expectedIsDark: Boolean, currentIsDark: Boolean) {
        if (!isRunning && expectedIsDark == currentIsDark) {
            capturedSnapshot = null
        }
    }

    fun captureAndSetOrigin(view: View, origin: Offset, onCaptured: () -> Unit = {}) {
        lastToggleOffset = origin

        val isReduceMotion = runCatching {
            Settings.Global.getFloat(
                view.context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)

        if (isReduceMotion || isRunning) {
            onCaptured()
            return
        }

        val width = view.width.coerceAtLeast(1)
        val height = view.height.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

        val activity = generateSequence(view.context) { (it as? android.content.ContextWrapper)?.baseContext }
            .filterIsInstance<android.app.Activity>()
            .firstOrNull()
        val window = activity?.window

        if (window != null) {
            val _ = runCatching {
                val loc = IntArray(2)
                view.rootView.getLocationInWindow(loc)
                val rect = android.graphics.Rect(loc[0], loc[1], loc[0] + width, loc[1] + height)
                PixelCopy.request(
                    window,
                    rect,
                    bitmap,
                    { result ->
                        if (result == PixelCopy.SUCCESS) {
                            capturedSnapshot = bitmap.asImageBitmap()
                        } else {
                            val _ = runCatching {
                                val canvas = android.graphics.Canvas(bitmap)
                                view.rootView.draw(canvas)
                                capturedSnapshot = bitmap.asImageBitmap()
                            }
                        }
                        onCaptured()
                    },
                    Handler(Looper.getMainLooper()),
                )
            }.onFailure {
                val _ = runCatching {
                    val canvas = android.graphics.Canvas(bitmap)
                    view.rootView.draw(canvas)
                    capturedSnapshot = bitmap.asImageBitmap()
                }
                onCaptured()
            }
        } else {
            val _ = runCatching {
                val canvas = android.graphics.Canvas(bitmap)
                view.rootView.draw(canvas)
                capturedSnapshot = bitmap.asImageBitmap()
            }
            onCaptured()
        }
    }
}

private class SymbioteFieldCache {
    var field: SymbioteField? = null
    val boundaryPath: Path = Path()
}

private fun easeInOutQuint(u: Float): Float {
    val t = u.coerceIn(0f, 1f)
    return if (t < 0.5f) {
        16f * t * t * t * t * t
    } else {
        val inv = -2f * t + 2f
        1f - (inv * inv * inv * inv * inv) * 0.5f
    }
}

val LocalSymbioteToggleController = staticCompositionLocalOf<SymbioteToggleController?> { null }

/**
 * Outward-burst Venom Symbiote theme morph for BOTH Light -> Dark and Dark -> Light.
 *
 * Always expands **outward (`0f -> 1f`)** from `(originX, originY)` punching out the
 * captured old-theme snapshot via `ClipOp.Difference` so the new theme erupts smoothly
 * from the user's finger with zero 4-corner inward collapse.
 */
@Composable
fun SymbioteThemeTransition(
    isDark: Boolean,
    toggleOffset: Offset = Offset.Unspecified,
    onAnimationEnd: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    var isAnimating by remember { mutableStateOf(false) }
    var committedIsDark by remember { mutableStateOf(isDark) }
    var sweepProgress by remember { mutableFloatStateOf(0f) }
    var lastSize by remember { mutableStateOf(IntSize.Zero) }
    val controller = LocalSymbioteToggleController.current
    val symbioteSpeed = com.specttre404.lastxwave.ui.theme.fusion.LocalSymbioteSpeedStyle.current
    val fieldCache = remember { SymbioteFieldCache() }
    val context = LocalContext.current

    val isOverlayActive = isAnimating || (isDark != committedIsDark)
    val activeDirIsDark = isDark

    fun finishImmediately() {
        isAnimating = false
        committedIsDark = isDark
        sweepProgress = 0f
        if (controller != null) {
            controller.isRunning = false
            controller.capturedSnapshot = null
        }
        onAnimationEnd()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                if (isOverlayActive) finishImmediately()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (isOverlayActive) finishImmediately()
        }
    }

    // Reclaim orphaned ~18MB PixelCopy bitmap if a theme tap resolved to the same polarity
    LaunchedEffect(controller?.capturedSnapshot, isAnimating) {
        if (controller?.capturedSnapshot != null && !isAnimating && isDark == committedIsDark) {
            kotlinx.coroutines.delay(400L)
            controller.clearStaleSnapshotIfUnchanged(committedIsDark, isDark)
        }
    }

    LaunchedEffect(isDark) {
        val needsStart = isDark != committedIsDark
        if (!needsStart && !isAnimating) return@LaunchedEffect

        val reduceMotionNow = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)

        if (reduceMotionNow || symbioteSpeed.durationMs <= 0f || controller?.capturedSnapshot == null) {
            finishImmediately()
            return@LaunchedEffect
        }

        // Always burst outward from 0f -> 1f; if reversed mid-sweep, continue cleanly from remaining radius
        sweepProgress = if (isAnimating) (1f - sweepProgress).coerceIn(0f, 1f) else 0f
        isAnimating = true
        controller.isRunning = true
        controller.targetIsDark = isDark

        var lastNanos = 0L
        val durationMs = symbioteSpeed.durationMs

        while (isAnimating) {
            val frameNanos = withFrameNanos { it }
            if (lastNanos == 0L) {
                lastNanos = frameNanos
                continue
            }
            // Clamp frame dt to prevent post-PixelCopy jumps while keeping 240Hz silkiness
            val rawDtMs = (frameNanos - lastNanos) / 1_000_000f
            lastNanos = frameNanos

            if (rawDtMs <= 0f) continue
            val dtMs = rawDtMs.coerceAtMost(48f)

            sweepProgress = (sweepProgress + dtMs / durationMs).coerceAtMost(1f)
            if (sweepProgress >= 1f) {
                finishImmediately()
                break
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { newSize ->
                if (lastSize != IntSize.Zero && newSize != lastSize && isOverlayActive) {
                    finishImmediately()
                }
                lastSize = newSize
            },
    ) {
        content()

        val snap = controller?.capturedSnapshot
        if (isOverlayActive && snap != null) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        compositingStrategy = CompositingStrategy.Offscreen
                    },
            ) {
                val origin = if (toggleOffset != Offset.Unspecified) {
                    toggleOffset
                } else if (controller.lastToggleOffset != Offset.Unspecified) {
                    controller.lastToggleOffset
                } else {
                    Offset(size.width * 0.85f, size.height * 0.10f)
                }

                val ox = origin.x / density
                val oy = origin.y / density
                val wDp = size.width / density
                val hDp = size.height / density

                val existing = fieldCache.field
                val field = if (
                    existing != null &&
                    existing.widthDp == wDp &&
                    existing.heightDp == hDp &&
                    existing.originX == ox &&
                    existing.originY == oy
                ) {
                    existing
                } else {
                    SymbioteField(wDp, hDp, ox, oy).also { fieldCache.field = it }
                }

                val boundaryPath = fieldCache.boundaryPath
                boundaryPath.rewind()
                val eased = easeInOutQuint(sweepProgress)
                val fullDstSize = IntSize(
                    width = size.width.toInt().coerceAtLeast(1),
                    height = size.height.toInt().coerceAtLeast(1),
                )

                // BOTH Light -> Dark and Dark -> Light punch out the OLD snapshot OUTWARD from tap origin!
                field.render(
                    scope = this,
                    t = eased,
                    spreading = activeDirIsDark,
                    density = density,
                    outBoundaryPath = boundaryPath,
                    onDrawClippedSnapshot = {
                        clipPath(
                            path = boundaryPath,
                            clipOp = ClipOp.Difference,
                        ) {
                            drawImage(
                                image = snap,
                                dstSize = fullDstSize,
                            )
                        }
                    },
                )
            }
        }
    }
}
