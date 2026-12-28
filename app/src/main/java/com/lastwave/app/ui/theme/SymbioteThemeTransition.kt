package com.lastwave.app.ui.theme

import android.os.Build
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

class SymbioteToggleController {
    var lastToggleOffset by mutableStateOf(Offset.Unspecified)

    fun setToggleOrigin(offset: Offset) {
        lastToggleOffset = offset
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
    val graphicsLayer = rememberGraphicsLayer()
    var isAnimating by remember { mutableStateOf(false) }
    var animDirectionIsDark by remember { mutableStateOf(isDark) }
    val progress = remember { Animatable(0f) }
    val controller = LocalSymbioteToggleController.current

    LaunchedEffect(isDark) {
        if (isDark != animDirectionIsDark) {
            animDirectionIsDark = isDark
            isAnimating = true
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            )
            isAnimating = false
            onAnimationEnd()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    graphicsLayer.record {
                        this@drawWithContent.drawContent()
                    }
                    drawLayer(graphicsLayer)
                    drawContent()
                },
        ) {
            content()
        }

        if (isAnimating) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val origin = if (toggleOffset != Offset.Unspecified) {
                    toggleOffset
                } else if (controller?.lastToggleOffset != null && controller.lastToggleOffset != Offset.Unspecified) {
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
                val currentRadius = if (animDirectionIsDark) maxRadius * p else maxRadius * (1f - p)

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

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    runCatching {
                        val shaderSource = """
                            uniform shader composite;
                            uniform float2 size;
                            uniform float2 center;
                            uniform float progress;
                            uniform float isDark;

                            half4 main(float2 fragCoord) {
                                float dist = distance(fragCoord, center);
                                float maxDist = length(size);
                                float r = progress * maxDist;
                                float factor = smoothstep(r - 40.0, r + 40.0, dist);
                                half4 color = composite.eval(fragCoord);
                                if (isDark > 0.5) {
                                    return mix(color, half4(0.0, 0.0, 0.0, 1.0), 1.0 - factor);
                                } else {
                                    return mix(color, half4(1.0, 1.0, 1.0, 1.0), factor);
                                }
                            }
                        """.trimIndent()
                        val runtimeShader = android.graphics.RuntimeShader(shaderSource)
                        runtimeShader.setFloatUniform("size", size.width, size.height)
                        runtimeShader.setFloatUniform("center", cx, cy)
                        runtimeShader.setFloatUniform("progress", p)
                        runtimeShader.setFloatUniform("isDark", if (animDirectionIsDark) 1f else 0f)
                    }
                }

                drawPath(
                    path = symbiotePath,
                    color = Color.Black.copy(alpha = if (animDirectionIsDark) (p * 0.95f) else ((1f - p) * 0.95f)),
                )
            }
        }
    }
}
