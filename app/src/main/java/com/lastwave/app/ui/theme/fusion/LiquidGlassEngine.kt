package com.lastwave.app.ui.theme.fusion

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val LocalGlassClarity = compositionLocalOf { 0.45f }

object LiquidGlassEngine {

    fun Modifier.liquidGlassSurface(
        shape: Shape = RoundedCornerShape(20.dp),
        clarity: Float = 0.45f,
        elevation: Dp = 8.dp,
        tint: Color = Color(0xFF0D121F),
        isDark: Boolean = true,
    ): Modifier {
        val clampedClarity = clarity.coerceIn(0.0f, 1.0f)
        val alpha = (0.22f + (1.0f - clampedClarity) * 0.56f).coerceIn(0.18f, 0.85f)
        val bodyColor = tint.copy(alpha = alpha)

        val rimColors = if (isDark) {
            listOf(
                Color.White.copy(alpha = 0.36f),
                Color(0xFF7F52FF).copy(alpha = 0.42f),
                Color.White.copy(alpha = 0.08f),
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.85f),
                Color(0xFF00E5FF).copy(alpha = 0.50f),
                Color.Black.copy(alpha = 0.12f),
            )
        }

        val blurRadius = (16.dp * clampedClarity).coerceAtLeast(1.dp)

        return this
            .blur(blurRadius)
            .clip(shape)
            .background(bodyColor)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = rimColors,
                    start = Offset(0f, 0f),
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
                ),
                shape = shape,
            )
    }

    @Composable
    fun Modifier.liquidTouchLens(
        onTap: (() -> Unit)? = null,
    ): Modifier {
        var isPressed by remember { mutableStateOf(false) }

        return this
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
}
