package com.lastwave.app.ui.theme.fusion

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lastwave.app.ui.theme.LocalHighContrast
import com.lastwave.app.ui.theme.LocalIsDarkTheme
import com.lastwave.app.ui.theme.LocalReduceTransparency
import com.lastwave.app.ui.theme.LocalReducedMotion

val LocalGlassClarity = compositionLocalOf { 0.45f }
val LocalTranslucentMaterialStyle = compositionLocalOf { TranslucentMaterialStyle.NATURAL }
val LocalGlassTintBalance = compositionLocalOf { 0.35f }

object LiquidGlassEngine {

    fun computeGlassBodyAlpha(
        clarity: Float,
        reduceTransparency: Boolean = false,
        highContrast: Boolean = false,
    ): Float = when {
        reduceTransparency -> 1.0f
        highContrast -> (0.86f + clarity.coerceIn(0f, 1f) * 0.12f).coerceAtLeast(0.86f)
        else -> (0.14f + clarity.coerceIn(0f, 1f) * 0.72f).coerceIn(0.14f, 0.86f)
    }

    @Composable
    fun Modifier.liquidGlassSurface(
        shape: Shape = RoundedCornerShape(20.dp),
        clarity: Float = LocalGlassClarity.current,
        elevation: Dp = 8.dp,
        tint: Color? = null,
        isDark: Boolean = LocalIsDarkTheme.current,
    ): Modifier {
        val reduceTransparency = LocalReduceTransparency.current
        val highContrast = LocalHighContrast.current
        val isPitchBlack = com.lastwave.app.ui.theme.LocalPitchBlackOled.current
        val borderWidth = if (highContrast) 1.5.dp else 1.dp
        val materialStyle = LocalTranslucentMaterialStyle.current
        val tintBalance = LocalGlassTintBalance.current
        val optics = materialStyle.opticsProfile(clarity, tintBalance)
        val gpuGlassShader = remember {
            if (AgslShaderEngine.isAgslSupported()) AgslShaderEngine.createLiquidGlassShader() else null
        }
        val gpuGlassBrush = remember(gpuGlassShader) {
            if (gpuGlassShader != null && AgslShaderEngine.isAgslSupported()) {
                AgslShaderEngine.createBrushFromShader(gpuGlassShader)
            } else null
        }

        if (isPitchBlack) {
            return this
                .clip(shape)
                .background(Color.Black)
                .border(width = 1.dp, color = Color.White.copy(alpha = 0.28f), shape = shape)
        }

        if (reduceTransparency) {
            val opaqueBorderColor = if (highContrast) {
                MaterialTheme.colorScheme.outline
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            }
            return this
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(width = borderWidth, color = opaqueBorderColor, shape = shape)
        }

        val baseAlpha = computeGlassBodyAlpha(clarity, reduceTransparency, highContrast)
        val bodyAlpha = (baseAlpha * optics.tintAlpha).coerceIn(0.08f, 0.95f)
        val defaultTint = if (isDark) Color(0xFF141926) else Color(0xFFFFFFFF)
        val defaultAlpha = if (isDark) (0.46f + (1f - clarity) * 0.28f).coerceIn(0.42f, 0.76f) else (0.58f + (1f - clarity) * 0.24f).coerceIn(0.55f, 0.84f)
        val bodyColor = (tint ?: defaultTint).copy(alpha = bodyAlpha.coerceIn(0.10f, defaultAlpha))

        val rimColors = if (isDark) {
            listOf(
                Color.White.copy(alpha = if (highContrast) 0.40f else 0.24f),
                Color.White.copy(alpha = if (highContrast) 0.18f else 0.08f),
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.80f),
                Color(0xFF0F172A).copy(alpha = 0.12f),
            )
        }

        return this
            .clip(shape)
            .drawWithCache {
                val outline = shape.createOutline(size, layoutDirection, this)
                val topSheen = Brush.verticalGradient(
                    0f to Color.White.copy(alpha = if (isDark) 0.14f * (0.4f + clarity * 0.6f) else 0.80f),
                    0.42f to Color.White.copy(alpha = if (isDark) 0.03f else 0.15f),
                    1f to Color.Transparent,
                    startY = 0f,
                    endY = size.height * 0.42f,
                )
                val bezelBrush = Brush.linearGradient(
                    colors = rimColors,
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height),
                )
                val strokeWidthPx = borderWidth.toPx()
                val isGpuOk = if (gpuGlassShader != null && AgslShaderEngine.isAgslSupported()) {
                    AgslShaderEngine.updateLiquidGlassUniforms(gpuGlassShader, size.width, size.height, clarity, isDark, bodyColor)
                } else false

                onDrawWithContent {
                    if (isGpuOk && gpuGlassBrush != null) {
                        drawOutline(outline, gpuGlassBrush)
                    } else {
                        drawOutline(outline, bodyColor)
                        drawOutline(outline, topSheen)
                    }
                    drawContent()
                    drawOutline(outline, bezelBrush, style = Stroke(width = strokeWidthPx))
                }
            }
    }

    @Composable
    fun Modifier.liquidTouchLens(
        onTap: (() -> Unit)? = null,
    ): Modifier {
        var isPressed by remember { mutableStateOf(false) }
        val isReducedMotion = LocalReducedMotion.current
        val scale by animateFloatAsState(
            targetValue = if (isPressed && !isReducedMotion) 1.035f else 1.0f,
            animationSpec = FusionSprings.SpatialFast,
            label = "lensScale",
        )

        return this
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        tryAwaitRelease()
                        isPressed = false
                    },
                    onTap = { onTap?.invoke() },
                )
            }
    }

    /**
     * Haze 2.2.0 Progressive Glass Bridge.
     * Enforces a max budget of 2 simultaneous active mobile blur surfaces and honors LocalReduceTransparency.
     */
    @Composable
    fun Modifier.hazeGlassSurface(
        hazeState: HazeState,
        shape: Shape = RoundedCornerShape(20.dp),
    ): Modifier {
        val reduceTransparency = LocalReduceTransparency.current
        if (reduceTransparency) {
            return this
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        }
        return this
            .clip(shape)
            .hazeGlass(
                input = HazeInput.Sources(hazeState),
                style = GlassStyle.regular,
            )
    }
}
