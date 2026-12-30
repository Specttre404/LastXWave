package com.lastwave.app.ui.theme.fusion

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lastwave.app.ui.theme.LocalDisplayOptics
import com.lastwave.app.ui.theme.LocalHighContrast
import com.lastwave.app.ui.theme.LocalIsDarkTheme
import com.lastwave.app.ui.theme.LocalPitchBlackOled
import com.lastwave.app.ui.theme.LocalReduceTransparency
import com.lastwave.app.ui.theme.LocalReducedMotion
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.OpticalSizeValue
import dev.chrisbanes.haze.glass.hazeGlass
import dev.chrisbanes.haze.glass.hazeGlassContainer
import dev.chrisbanes.haze.hazeSource

/** Shared opt-in flag for Settings > Experimental > Liquid Glass. */
val LocalLiquidGlass = staticCompositionLocalOf { false }

// Background-only source for surfaces inside the captured scrolling content.
val LocalLiquidGlassBackdrop = staticCompositionLocalOf<Any?> { null }
// Separate source for overlays; never attach it to a parent of its consumers.
val LocalLiquidGlassOverlayBackdrop = staticCompositionLocalOf<Any?> { null }

val LocalGlassClarity = compositionLocalOf { 0.45f }
val LocalTranslucentMaterialStyle = compositionLocalOf { TranslucentMaterialStyle.NATURAL }
val LocalGlassTintBalance = compositionLocalOf { 0.35f }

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
fun isLiquidGlassBackdropSupported(): Boolean {
    val view = LocalView.current
    return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        view.isHardwareAccelerated &&
        !view.isInEditMode
}

@Composable
fun Modifier.liquidGlassSource(
    backdrop: Any? = null,
): Modifier {
    val isPitchBlack = LocalPitchBlackOled.current
    val reduceTransparency = LocalReduceTransparency.current
    val target = backdrop ?: LocalLiquidGlassBackdrop.current
    if (isPitchBlack || reduceTransparency || target !is HazeState) return this
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return this
    return this.hazeSource(state = target)
}

@Composable
fun liquidGlassContainerColor(
    color: Color,
    enabled: Boolean = LocalLiquidGlass.current,
    backdrop: Any? = LocalLiquidGlassBackdrop.current,
): Color {
    val isDark = LocalIsDarkTheme.current
    val isPitchBlack = LocalPitchBlackOled.current
    val reduceTransparency = LocalReduceTransparency.current
    val clarity = LocalGlassClarity.current.coerceIn(0f, 1f)
    val tintBalance = LocalGlassTintBalance.current.coerceIn(0f, 1f)
    val translucentAlpha = if (isDark) {
        (0.56f - clarity * 0.28f).coerceIn(0.24f, 0.56f)
    } else {
        (0.76f - clarity * 0.28f).coerceIn(0.44f, 0.76f)
    }

    val targetTint = if (isDark) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer
    val neutralColor = if (isDark) Color(0xFF0E131D) else Color(0xFFF3F6FB)
    val baseSurface = androidx.compose.ui.graphics.lerp(neutralColor, color, 0.35f)
    val blendedColor = androidx.compose.ui.graphics.lerp(
        baseSurface,
        targetTint,
        (tintBalance * if (isDark) 0.58f else 0.48f).coerceIn(0f, 0.62f),
    )

    return when {
        isPitchBlack -> Color.Black
        reduceTransparency -> color
        enabled -> blendedColor.copy(alpha = translucentAlpha)
        else -> color
    }
}

@Composable
fun isLiquidGlassEnabled(): Boolean = LocalLiquidGlass.current

@Composable
private fun rememberDynamicHazeGlassStyle(
    preset: LiquidGlassPreset,
    shape: Shape,
    clarity: Float,
    tintBalance: Float,
    isDark: Boolean,
    materialStyle: TranslucentMaterialStyle = LocalTranslucentMaterialStyle.current,
    reflectionsEnabled: Boolean = LocalPrismReflectionsEnabled.current,
    accentIntensity: Float = LocalAccentIntensity.current,
    perfMode: GlassPerformanceMode = LocalGlassPerformanceMode.current,
): GlassStyle {
    val safeClarity = clarity.coerceIn(0f, 1f)
    val safeTint = tintBalance.coerceIn(0f, 1f)
    val safeIntensity = accentIntensity.coerceIn(0.55f, 1.45f)
    val opticsProfile = materialStyle.opticsProfile(safeClarity, safeTint)
    val styleBlurFactor = when (materialStyle) {
        TranslucentMaterialStyle.REALISTIC -> 0.88f
        TranslucentMaterialStyle.NATURAL -> 1.0f
        TranslucentMaterialStyle.SOFT -> 1.24f
    }
    // Wide optical span: 0f = heavy frosted velvet (28dp), 1f = crystal optical lens (6dp)
    val dynamicBlurDp = (
        (28f - safeClarity * 22f).coerceIn(6f, 28f) *
            styleBlurFactor *
            (preset.blur / 12f).coerceIn(0.85f, 1.25f) *
            perfMode.blurScale
        ).coerceIn(4f, 34f)
    val vividPrimary = HarmoniousPrismMath.boostVividChroma(MaterialTheme.colorScheme.primary, safeIntensity)
    val baseTint = if (isDark) Color(0xFF0A0F1A) else Color(0xFFF5F8FD)
    val accentBlendWeight = (safeTint * if (isDark) 0.58f else 0.48f).coerceIn(0f, 0.62f)
    val tintedGlass = androidx.compose.ui.graphics.lerp(baseTint, vividPrimary, accentBlendWeight)
    val glassAlpha = if (isDark) {
        (0.52f - safeClarity * 0.28f + (opticsProfile.tintAlpha * 0.14f)).coerceIn(0.20f, 0.58f)
    } else {
        (0.72f - safeClarity * 0.28f + (opticsProfile.tintAlpha * 0.12f)).coerceIn(0.40f, 0.78f)
    }
    val continuousShape = shape as? ContinuousRoundedCornerShape
    val roundedShape = shape as? RoundedCornerShape
    val chromaStrength = if (reflectionsEnabled) {
        opticsProfile.refractionStrength * (0.45f + (1f - safeClarity) * 0.35f) * perfMode.chromaticStrengthScale
    } else {
        0f
    }
    val rimIntensity = if (reflectionsEnabled) {
        val perfScale = when (perfMode) {
            GlassPerformanceMode.ULTRA_QUALITY -> 1.15f
            GlassPerformanceMode.BALANCED -> 0.92f
            GlassPerformanceMode.BATTERY_SAVER -> 0.35f
        }
        (opticsProfile.rimSpecularAlpha * 1.45f * perfScale).coerceIn(0.18f, 1.0f)
    } else {
        0f
    }
    val specularLevel = if (reflectionsEnabled) {
        (if (isDark) 0.88f else 0.98f) * (0.65f + safeClarity * 0.35f)
    } else {
        0f
    }
    val outlineColor = if (isDark) {
        Color.White.copy(alpha = if (reflectionsEnabled) 0.28f else 0.14f)
    } else {
        Color.Black.copy(alpha = if (reflectionsEnabled) 0.14f else 0.08f)
    }
    val safeHazeTint = tintedGlass.copy(alpha = glassAlpha).toClampedSrgb()
    val safeHazeBg = tintedGlass.copy(alpha = glassAlpha * 0.68f).toClampedSrgb()
    val safeOutlineColor = outlineColor.toClampedSrgb()
    return remember(
        dynamicBlurDp,
        safeHazeTint,
        safeHazeBg,
        isDark,
        continuousShape,
        roundedShape,
        safeClarity,
        safeTint,
        chromaStrength,
        rimIntensity,
        specularLevel,
        safeOutlineColor,
        reflectionsEnabled,
    ) {
        GlassStyle.regular.then {
            when {
                continuousShape != null -> shape(continuousShape)
                roundedShape != null -> shape(roundedShape)
            }
            optics {
                copy(
                    blurRadius = OpticalSizeValue.Fixed(dynamicBlurDp.dp),
                )
            }
            tint(safeHazeTint)
            backgroundColor(safeHazeBg)
            chromaticAberrationStrength(chromaStrength)
            specularIntensity(specularLevel)
            chromaMultiplier(1.05f + safeTint * 0.45f)
            if (reflectionsEnabled && rimIntensity > 0f) {
                rimHighlight(intensity = rimIntensity, width = 1.4.dp, sides = 0.72f)
            }
            edgeOutline(color = safeOutlineColor, width = 0.85.dp, topAndBottomStrength = 1.0f)
        }
    }
}

/**
 * Haze 2.3.0 press-merge container wrapper keeping Stealth OLED bypass intact.
 */
@Composable
fun Modifier.prismGlassContainer(
    mergeDistance: Dp = 18.dp,
): Modifier {
    val isPitchBlack = LocalPitchBlackOled.current
    val enabled = LocalLiquidGlass.current
    if (!enabled || isPitchBlack || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return this
    return this.hazeGlassContainer(mergeDistance = mergeDistance)
}

/**
 * Haze 2.3.0 live glass decoration with specular rim stroke.
 * Short-circuits live blur cleanly on OLED Pitch Black, Reduce Transparency,
 * or during active flings (`LocalBackdropFrozen`) for locked 120/240Hz smoothness.
 */
@Composable
fun Modifier.liquidGlassChrome(
    shape: Shape,
    enabled: Boolean,
    preset: LiquidGlassPreset = LiquidGlassPreset.Card,
    backdrop: Any? = LocalLiquidGlassBackdrop.current,
): Modifier {
    if (!enabled) return this
    val isDark = LocalIsDarkTheme.current
    val isPitchBlack = LocalPitchBlackOled.current
    val reduceTransparency = LocalReduceTransparency.current
    val isBackdropFrozen = LocalBackdropFrozen.current
    val supportsHdr = LocalDisplayOptics.current.supportsHdr
    val reflectionsEnabled = LocalPrismReflectionsEnabled.current
    val clarity = LocalGlassClarity.current
    val tintBalance = LocalGlassTintBalance.current
    val effectiveBlurActive =
        backdrop is HazeState &&
            !isPitchBlack &&
            !reduceTransparency &&
            !isBackdropFrozen &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val base = if (effectiveBlurActive) {
        val dynamicStyle = rememberDynamicHazeGlassStyle(
            preset = preset,
            shape = shape,
            clarity = clarity,
            tintBalance = tintBalance,
            isDark = isDark,
        )
        this
            .clip(shape)
            .hazeGlass(
                input = HazeInput.Sources(backdrop),
                style = dynamicStyle,
            )
    } else {
        this
    }
    return base.canvasLiquidGlassChrome(
        shape = shape,
        isDark = isDark,
        isBackdropFrozen = isBackdropFrozen || isPitchBlack,
        accentColor = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.primary,
        supportsHdr = supportsHdr && !isPitchBlack,
        reflectionsEnabled = reflectionsEnabled && !isPitchBlack,
    )
}

fun Modifier.canvasLiquidGlassChrome(
    shape: Shape,
    isDark: Boolean = true,
    isBackdropFrozen: Boolean = false,
    accentColor: Color = Color(0xFF8B9DFF),
    supportsHdr: Boolean = false,
    reflectionsEnabled: Boolean = true,
): Modifier = drawWithCache {
    onDrawWithContent {
        drawContent()
        val rawHighlight = if (isDark) {
            Color.White.copy(alpha = 0.24f)
        } else {
            Color.White.copy(alpha = 0.66f)
        }
        val highlightColor = HarmoniousPrismMath.extendedLuminanceColor(
            base = rawHighlight,
            headroomBoost = 1.40f,
            supportsHdr = supportsHdr,
        )
        val prismSheen = HarmoniousPrismMath.extendedLuminanceColor(
            base = accentColor.copy(alpha = if (isDark) 0.16f else 0.20f),
            headroomBoost = 1.28f,
            supportsHdr = supportsHdr,
        )
        val outline = shape.createOutline(size, layoutDirection, this)
        if (isBackdropFrozen) {
            drawOutline(
                outline = outline,
                color = rawHighlight,
                style = Stroke(width = 1.dp.toPx()),
            )
            return@onDrawWithContent
        }
        val shadowColor = if (isDark) {
            Color.Black.copy(alpha = 0.36f)
        } else {
            accentColor.copy(alpha = 0.14f)
        }
        if (reflectionsEnabled) {
            val diagonalReflection = safeLinearGradient(
                colors = listOf(
                    highlightColor.copy(alpha = if (isDark) 0.24f else 0.38f),
                    prismSheen.copy(alpha = if (isDark) 0.12f else 0.18f),
                    Color.Transparent,
                    highlightColor.copy(alpha = if (isDark) 0.08f else 0.16f),
                    Color.Transparent,
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width * 0.90f, size.height),
            )
            drawOutline(outline = outline, brush = diagonalReflection)
            val topSpecularEdge = safeLinearGradient(
                colors = listOf(
                    highlightColor.copy(alpha = if (isDark) 0.62f else 0.90f),
                    prismSheen.copy(alpha = if (isDark) 0.34f else 0.42f),
                    Color.Transparent,
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width * 0.65f, size.height * 0.45f),
            )
            drawOutline(outline = outline, brush = topSpecularEdge, style = Stroke(width = 1.4.dp.toPx()))
        }
        val borderBrush = safeLinearGradient(
            colors = if (reflectionsEnabled) {
                listOf(highlightColor, prismSheen, Color.Transparent, shadowColor)
            } else {
                listOf(rawHighlight.copy(alpha = if (isDark) 0.16f else 0.32f), shadowColor.copy(alpha = 0.18f))
            },
            start = Offset(0f, 0f),
            end = Offset(size.width, size.height),
        )
        drawOutline(outline = outline, brush = borderBrush, style = Stroke(width = 1.dp.toPx()))
    }
}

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
        val isPitchBlack = LocalPitchBlackOled.current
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
        val accentTarget = if (isDark) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer
        val rawTint = tint ?: if (isDark) Color(0xFF141926) else Color(0xFFFFFFFF)
        val defaultTint = androidx.compose.ui.graphics.lerp(rawTint, accentTarget, (tintBalance * 0.36f).coerceIn(0f, 0.40f))
        val defaultAlpha = if (isDark) (0.46f + (1f - clarity) * 0.28f).coerceIn(0.42f, 0.76f) else (0.58f + (1f - clarity) * 0.24f).coerceIn(0.55f, 0.84f)
        val bodyColor = defaultTint.copy(alpha = bodyAlpha.coerceIn(0.10f, defaultAlpha))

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
                val topSheen = safeVerticalGradient(
                    0f to Color.White.copy(alpha = if (isDark) 0.14f * (0.4f + clarity * 0.6f) else 0.80f),
                    0.42f to Color.White.copy(alpha = if (isDark) 0.03f else 0.15f),
                    1f to Color.Transparent,
                    startY = 0f,
                    endY = size.height * 0.42f,
                )
                val bezelBrush = safeLinearGradient(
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
    fun Modifier.harmonicGlassSurface(
        hazeState: HazeState? = null,
        shape: Shape = RoundedCornerShape(20.dp),
        clarity: Float = LocalGlassClarity.current,
        elevation: Dp = 8.dp,
        tint: Color? = null,
        isDark: Boolean = LocalIsDarkTheme.current,
    ): Modifier {
        val isPitchBlack = LocalPitchBlackOled.current
        val reduceTransparency = LocalReduceTransparency.current

        if (isPitchBlack) {
            return this
                .clip(shape)
                .background(Color.Black)
                .border(width = 1.dp, color = Color.White.copy(alpha = 0.28f), shape = shape)
        }

        if (reduceTransparency) {
            return this
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f), shape = shape)
        }

        val baseModifier = if (hazeState != null) {
            this.hazeGlassSurface(hazeState, shape)
        } else {
            this
        }

        return baseModifier.liquidGlassSurface(
            shape = shape,
            clarity = clarity,
            elevation = elevation,
            tint = tint,
            isDark = isDark,
        )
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
     * Haze 2.3.0 Progressive Glass Bridge.
     * Honors LocalReduceTransparency, LocalPitchBlackOled, and LocalBackdropFrozen.
     */
    @Composable
    fun Modifier.hazeGlassSurface(
        hazeState: HazeState,
        shape: Shape = RoundedCornerShape(20.dp),
    ): Modifier {
        val reduceTransparency = LocalReduceTransparency.current
        val isPitchBlack = LocalPitchBlackOled.current
        val isFrozen = LocalBackdropFrozen.current
        if (isPitchBlack) {
            return this
                .clip(shape)
                .background(Color.Black)
        }
        if (reduceTransparency || isFrozen) {
            return this
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        }
        val clarity = LocalGlassClarity.current
        val tintBalance = LocalGlassTintBalance.current
        val isDark = LocalIsDarkTheme.current
        val dynamicStyle = rememberDynamicHazeGlassStyle(
            preset = LiquidGlassPreset.Card,
            shape = shape,
            clarity = clarity,
            tintBalance = tintBalance,
            isDark = isDark,
        )
        return this
            .clip(shape)
            .hazeGlass(
                input = HazeInput.Sources(hazeState),
                style = dynamicStyle,
            )
    }
}
