package com.lastwave.app.ui.theme

import android.graphics.Bitmap
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.PixelCopy
import android.view.View
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

class SymbioteToggleController {
    var lastToggleOffset by mutableStateOf(Offset.Unspecified)
    var capturedSnapshot by mutableStateOf<ImageBitmap?>(null)

    fun setToggleOrigin(offset: Offset) {
        lastToggleOffset = offset
    }

    fun captureAndSetOrigin(view: View, origin: Offset, onCaptured: () -> Unit = {}) {
        lastToggleOffset = origin
        val width = view.width.coerceAtLeast(1)
        val height = view.height.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

        val activity = generateSequence(view.context) { (it as? android.content.ContextWrapper)?.baseContext }
            .filterIsInstance<android.app.Activity>()
            .firstOrNull()
        val window = activity?.window

        if (window != null) {
            runCatching {
                PixelCopy.request(
                    window,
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
    var animDirectionIsDark by remember { mutableStateOf(isDark) }
    val progress = remember { Animatable(0f) }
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

    val isOverlayActive = isAnimating || (isDark != committedIsDark)
    val activeDirIsDark = if (isDark != committedIsDark) isDark else animDirectionIsDark

    val cachedRuntimeShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                val shaderSource = """
                    uniform shader composable;
                    uniform float2 iResolution;
                    uniform float2 iCenter;
                    uniform float iProgress;
                    uniform float iIsDark;

                    half4 main(float2 fragCoord) {
                        float2 d = fragCoord - iCenter;
                        float dist = length(d);
                        float angle = atan(d.y, d.x);
                        float maxR = length(iResolution) * 1.4;
                        float baseR = (iIsDark > 0.5) ? (iProgress * maxR) : ((1.0 - iProgress) * maxR);
                        float wave = sin(angle * 5.0 + iProgress * 7.0) * 0.14
                                   + cos(angle * 9.0 - iProgress * 5.0) * 0.08
                                   + sin(angle * 15.0 + iProgress * 11.0) * 0.04;
                        float tendrilR = max(0.0, baseR * (1.0 + wave));
                        float edge = smoothstep(tendrilR - 24.0, tendrilR + 24.0, dist);
                        float keepOld = (iIsDark > 0.5) ? edge : (1.0 - edge);

                        float rim = smoothstep(42.0, 0.0, abs(dist - tendrilR)) * sin(iProgress * 3.14159);
                        half rimA = half(clamp(rim * 0.92, 0.0, 0.92));
                        half4 symbioteRim = half4(rimA * 0.04, rimA * 0.05, rimA * 0.08, rimA);

                        half4 oldColor = composable.eval(fragCoord);
                        half4 maskedOld = oldColor * half(keepOld);
                        half4 outColor = symbioteRim + maskedOld * (1.0 - rimA);
                        outColor.rgb = min(outColor.rgb, half3(outColor.a));
                        return outColor;
                    }
                """.trimIndent()
                RuntimeShader(shaderSource)
            }.getOrNull()
        } else null
    }

    val useAgsl = !reduceMotion && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && cachedRuntimeShader != null

    LaunchedEffect(isDark) {
        if (isDark != committedIsDark) {
            animDirectionIsDark = isDark
            isAnimating = true
            progress.snapTo(0f)
            val duration = if (reduceMotion) 180 else 650
            try {
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = duration, easing = FastOutSlowInEasing),
                )
            } finally {
                committedIsDark = isDark
                isAnimating = false
                controller?.capturedSnapshot = null
                onAnimationEnd()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    if (!isOverlayActive) {
                        // Snapshot is captured on demand via PixelCopy
                    }
                    drawContent()
                },
        ) {
            content()
        }

        val snap = controller?.capturedSnapshot
        if (isOverlayActive && snap != null) {
            if (reduceMotion) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = (1f - progress.value).coerceIn(0f, 1f) },
                ) {
                    drawImage(snap)
                }
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            compositingStrategy = CompositingStrategy.Offscreen
                            if (useAgsl && cachedRuntimeShader != null && size.width > 0f && size.height > 0f) {
                                runCatching {
                                    val origin = if (toggleOffset != Offset.Unspecified) {
                                        toggleOffset
                                    } else if (controller.lastToggleOffset != Offset.Unspecified) {
                                        controller.lastToggleOffset
                                    } else {
                                        Offset(size.width * 0.85f, size.height * 0.10f)
                                    }
                                    cachedRuntimeShader.setFloatUniform("iResolution", size.width, size.height)
                                    cachedRuntimeShader.setFloatUniform("iCenter", origin.x, origin.y)
                                    cachedRuntimeShader.setFloatUniform("iProgress", progress.value)
                                    cachedRuntimeShader.setFloatUniform("iIsDark", if (activeDirIsDark) 1f else 0f)
                                    renderEffect = RenderEffect.createRuntimeShaderEffect(cachedRuntimeShader, "composable").asComposeRenderEffect()
                                }
                            }
                        },
                ) {
                    if (useAgsl) {
                        drawImage(snap)
                    } else {
                        val origin = if (toggleOffset != Offset.Unspecified) {
                            toggleOffset
                        } else if (controller.lastToggleOffset != Offset.Unspecified) {
                            controller.lastToggleOffset
                        } else {
                            Offset(size.width * 0.85f, size.height * 0.10f)
                        }

                        val cx = origin.x
                        val cy = origin.y
                        val maxRadius = hypot(
                            maxOf(cx, size.width - cx),
                            maxOf(cy, size.height - cy),
                        ) * 1.15f

                        val p = progress.value
                        val currentRadius = if (activeDirIsDark) maxRadius * p else maxRadius * (1f - p)

                        val symbiotePath = Path().apply {
                            val tendrils = 12
                            val baseR = currentRadius
                            var prevX = 0f
                            var prevY = 0f
                            for (i in 0..tendrils) {
                                val angle = (i.toFloat() / tendrils.toFloat()) * (Math.PI * 2.0)
                                val distortion = sin(angle * 3.0 + p * 8.0) * (baseR * 0.22f)
                                val r = (baseR + distortion).coerceAtLeast(0.0)
                                val px = cx + (r * cos(angle)).toFloat()
                                val py = cy + (r * sin(angle)).toFloat()

                                if (i == 0) {
                                    moveTo(px, py)
                                } else {
                                    val cp1x = (prevX + px) / 2f + 15f * sin(i * 1.5f)
                                    val cp1y = (prevY + py) / 2f + 15f * cos(i * 1.5f)
                                    cubicTo(cp1x, cp1y, cp1x, cp1y, px, py)
                                }
                                prevX = px
                                prevY = py
                            }
                            close()
                        }

                        clipPath(
                            path = symbiotePath,
                            clipOp = if (activeDirIsDark) ClipOp.Difference else ClipOp.Intersect,
                        ) {
                            drawImage(snap)
                        }

                        drawPath(
                            path = symbiotePath,
                            color = Color.Black.copy(alpha = (sin(p * Math.PI) * 0.85f).toFloat()),
                            style = Stroke(width = 18f),
                        )
                    }
                }
            }
        }
    }
}
