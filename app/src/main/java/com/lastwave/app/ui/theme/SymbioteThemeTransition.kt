package com.lastwave.app.ui.theme

import android.graphics.Bitmap
import android.os.Build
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
import androidx.compose.ui.draw.drawWithContent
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
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.lastwave.app.ui.theme.fusion.LocalBackdropFrozen

class SymbioteToggleController {
    var lastToggleOffset by mutableStateOf(Offset.Unspecified)
    var capturedSnapshot by mutableStateOf<ImageBitmap?>(null)
    var isRunning by mutableStateOf(false)
    var targetIsDark by mutableStateOf(false)

    fun setToggleOrigin(offset: Offset) {
        lastToggleOffset = offset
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

        if (isReduceMotion) {
            onCaptured()
            return
        }

        if (isRunning) {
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
            runCatching {
                val rect = android.graphics.Rect(0, 0, width, height)
                PixelCopy.request(
                    window,
                    rect,
                    bitmap,
                    { result ->
                        if (result == PixelCopy.SUCCESS) {
                            capturedSnapshot = bitmap.asImageBitmap()
                        } else {
                            runCatching {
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
                runCatching {
                    val canvas = android.graphics.Canvas(bitmap)
                    view.rootView.draw(canvas)
                    capturedSnapshot = bitmap.asImageBitmap()
                }
                onCaptured()
            }
        } else {
            runCatching {
                val canvas = android.graphics.Canvas(bitmap)
                view.rootView.draw(canvas)
                capturedSnapshot = bitmap.asImageBitmap()
            }
            onCaptured()
        }
    }
}

val LocalSymbioteToggleController = staticCompositionLocalOf<SymbioteToggleController?> { null }

@Composable
fun SymbioteThemeTransition(
    isDark: Boolean,
    toggleOffset: Offset = Offset.Unspecified,
    onAnimationEnd: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    var isAnimating by remember { mutableStateOf(false) }
    var committedIsDark by remember { mutableStateOf(isDark) }
    var progress by remember { mutableFloatStateOf(if (isDark) 1f else 0f) }
    val controller = LocalSymbioteToggleController.current

    val context = LocalContext.current
    val reduceMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }

    val isBackdropFrozen = LocalBackdropFrozen.current
    val isOverlayActive = isAnimating || (isDark != committedIsDark)
    val activeDirIsDark = isDark

    fun finishImmediately() {
        isAnimating = false
        committedIsDark = isDark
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

    LaunchedEffect(isBackdropFrozen) {
        if (isBackdropFrozen && isOverlayActive) {
            finishImmediately()
        }
    }

    LaunchedEffect(isDark) {
        if (isDark != committedIsDark) {
            if (reduceMotion) {
                finishImmediately()
                return@LaunchedEffect
            }

            isAnimating = true
            if (controller != null) {
                controller.isRunning = true
                controller.targetIsDark = isDark
            }

            var lastNanos = System.nanoTime()
            val targetProgress = if (isDark) 1f else 0f

            while (isAnimating) {
                val frameNanos = withFrameNanos { it }
                val dtMs = (frameNanos - lastNanos) / 1_000_000f
                lastNanos = frameNanos

                if (dtMs > 250f) {
                    finishImmediately()
                    break
                }

                val durationMs = if (isDark) 1280f else 1140f
                val delta = (dtMs / durationMs)
                progress = if (isDark) {
                    (progress + delta).coerceAtMost(1f)
                } else {
                    (progress - delta).coerceAtLeast(0f)
                }

                if ((isDark && progress >= 1f) || (!isDark && progress <= 0f)) {
                    finishImmediately()
                    break
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged {
                if (isOverlayActive) finishImmediately()
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    if (!isOverlayActive) {
                        // Snapshot captured on demand via PixelCopy
                    }
                    drawContent()
                },
        ) {
            content()
        }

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

                val boundaryPath = Path()
                SymbioteField.buildBoundaryPath(
                    originX = origin.x / density,
                    originY = origin.y / density,
                    widthDp = size.width / density,
                    heightDp = size.height / density,
                    t = progress,
                    outPath = boundaryPath,
                    density = density,
                )

                clipPath(
                    path = boundaryPath,
                    clipOp = if (activeDirIsDark) ClipOp.Difference else ClipOp.Intersect,
                ) {
                    drawImage(snap)
                }

                SymbioteField.drawSymbiote(
                    drawScope = this,
                    originX = origin.x / density,
                    originY = origin.y / density,
                    widthDp = size.width / density,
                    heightDp = size.height / density,
                    t = progress,
                    spreading = activeDirIsDark,
                    density = density,
                )
            }
        }
    }
}
