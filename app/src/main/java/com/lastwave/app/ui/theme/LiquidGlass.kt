package com.lastwave.app.ui.theme

import android.os.Build
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Shared opt-in flag for Settings > Experimental > Liquid Glass. */
val LocalLiquidGlass = staticCompositionLocalOf { false }

// Background-only source for surfaces inside the captured scrolling content.
val LocalLiquidGlassBackdrop = staticCompositionLocalOf<Any?> { null }
// Separate source for overlays; never attach it to a parent of its consumers.
val LocalLiquidGlassOverlayBackdrop = staticCompositionLocalOf<Any?> { null }

/** Keeps glass inside Material's visual bounds while retaining its outer touch target. */
@Composable
fun LiquidGlassSurface(
    onClick: () -> Unit,
    glassModifier: Modifier,
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    color: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = contentColorFor(color),
    tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 0.dp,
    border: BorderStroke? = null,
    interactionSource: MutableInteractionSource? = null,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = shape,
        color = Color.Transparent,
        contentColor = contentColor,
        interactionSource = interactionSource,
        enabled = enabled,
    ) {
        Surface(
            modifier = glassModifier,
            shape = shape,
            color = color,
            contentColor = contentColor,
            tonalElevation = tonalElevation,
            shadowElevation = shadowElevation,
            border = border,
            content = content,
        )
    }
}

/** Background blur with sibling capture; never blurs foreground lyrics or controls. */
@Composable
fun BackdropBlur(
    radius: Dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val background = MaterialTheme.colorScheme.surface
    val view = LocalView.current
    val blurSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        view.isHardwareAccelerated && !view.isInEditMode
    Box(modifier) {
        Box(
            modifier = Modifier.matchParentSize().then(
                if (blurSupported) {
                    Modifier.blur(radius)
                } else Modifier
            ),
            content = content,
        )
        Box(Modifier.matchParentSize().background(background.copy(alpha = 0.74f)))
    }
}

enum class LiquidGlassPreset(val blur: Float, val lensHeight: Float, val lensAmount: Float) {
    MiniPlayer(12f, 12f, 16f),
    BottomNavigation(12f, 12f, 16f),
    PlayerControls(8f, 8f, 10f),
    FloatingControls(8f, 8f, 10f),
    ModalSheet(20f, 12f, 10f),
    ContextMenu(18f, 10f, 10f),
    Overlay(16f, 10f, 10f),
    Card(10f, 6f, 6f),
}

@Composable
fun isLiquidGlassBackdropSupported(): Boolean = false

@Composable
fun Modifier.liquidGlassSource(
    backdrop: Any? = null,
): Modifier = this

@Composable
fun liquidGlassContainerColor(
    color: Color,
    enabled: Boolean = LocalLiquidGlass.current,
    backdrop: Any? = LocalLiquidGlassBackdrop.current,
): Color {
    val isDark = LocalIsDarkTheme.current
    val isPitchBlack = LocalPitchBlackOled.current
    val reduceTransparency = LocalReduceTransparency.current
    return when {
        isPitchBlack -> Color.Black
        reduceTransparency -> color
        enabled -> color.copy(alpha = if (isDark) 0.64f else 0.78f)
        else -> color
    }
}

@Composable
fun isLiquidGlassEnabled(): Boolean = LocalLiquidGlass.current

/** Canvas glass decoration; foreground content is drawn once without a render effect. */
@Composable
fun Modifier.liquidGlassChrome(
    shape: Shape,
    enabled: Boolean,
    preset: LiquidGlassPreset = LiquidGlassPreset.Card,
    backdrop: Any? = LocalLiquidGlassBackdrop.current,
): Modifier {
    if (!enabled) return this
    val isDark = LocalIsDarkTheme.current
    return canvasLiquidGlassChrome(shape, isDark)
}

fun Modifier.canvasLiquidGlassChrome(shape: Shape, isDark: Boolean = true): Modifier = drawWithCache {
    onDrawWithContent {
        drawContent()
        val highlightColor = if (isDark) {
            Color.White.copy(alpha = 0.16f)
        } else {
            Color.White.copy(alpha = 0.45f)
        }
        val shadowColor = if (isDark) {
            Color.Black.copy(alpha = 0.35f)
        } else {
            Color.Black.copy(alpha = 0.12f)
        }
        val borderBrush = Brush.linearGradient(
            colors = listOf(highlightColor, Color.Transparent, shadowColor),
            start = Offset(0f, 0f),
            end = Offset(size.width, size.height),
        )
        drawOutline(
            outline = shape.createOutline(size, layoutDirection, this),
            brush = borderBrush,
            style = Stroke(width = 1.dp.toPx()),
        )
    }
}
