package com.lastwave.app.ui.theme

import android.app.Activity
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.lastwave.app.data.repository.ThemeUiState
import com.kyant.backdrop.backdrops.rememberCanvasBackdrop

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import com.lastwave.app.data.local.ThemeMode

/** Shared composition local indicating whether the active theme is dark mode. */
val LocalIsDarkTheme = staticCompositionLocalOf { true }
val LocalReduceTransparency = staticCompositionLocalOf { false }
val LocalHighContrast = staticCompositionLocalOf { false }
val LocalReducedMotion = staticCompositionLocalOf { false }
val LocalPitchBlackOled = staticCompositionLocalOf { false }

/**
 * Wraps the whole app. Supports System Default, Light, and Dark modes.
 * Dynamically updates system bar icons, background surface, and Liquid Glass layers.
 */
// App-wide Master Theme & Smooth Ambient Motion Container
@Composable
fun LastWaveTheme(
    themeState: ThemeUiState,
    content: @Composable () -> Unit,
) {
    val isSystemDark = isSystemInDarkTheme()
    val isDark = when (themeState.themeMode) {
        ThemeMode.SYSTEM -> isSystemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    val activeColorScheme = if (isDark) themeState.darkColorScheme else themeState.lightColorScheme
    val displayOptics = LocalDisplayOptics.current
    val boostedColorScheme = remember(activeColorScheme, displayOptics.supportsWideColor, themeState.pitchBlackMonochrome) {
        if (displayOptics.supportsWideColor && !themeState.pitchBlackMonochrome) {
            val srgbSpace = androidx.compose.ui.graphics.colorspace.ColorSpaces.Srgb
            val p = DisplayCapabilities.boostAccentForWideGamut(activeColorScheme.primary, true).convert(srgbSpace)
            val s = DisplayCapabilities.boostAccentForWideGamut(activeColorScheme.secondary, true).convert(srgbSpace)
            val t = DisplayCapabilities.boostAccentForWideGamut(activeColorScheme.tertiary, true).convert(srgbSpace)
            activeColorScheme.copy(primary = p, secondary = s, tertiary = t)
        } else {
            activeColorScheme
        }
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    val isReducedMotion = remember(context) {
        runCatching {
            android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1.0f,
            ) == 0.0f
        }.getOrDefault(false)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            runCatching {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isDark
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    MaterialTheme(
        colorScheme = boostedColorScheme,
        typography = if (themeState.useCustomFont) LastWaveTypography else SystemTypography,
        shapes = LastWaveShapes,
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            CompositionLocalProvider(
                LocalLiquidGlass provides themeState.liquidGlass,
                LocalIsDarkTheme provides isDark,
                LocalPitchBlackOled provides (themeState.pitchBlackMonochrome && isDark),
                LocalReduceTransparency provides themeState.reduceTransparency,
                LocalHighContrast provides themeState.highContrastEnabled,
                LocalReducedMotion provides isReducedMotion,
                com.lastwave.app.ui.theme.fusion.LocalGlassClarity provides themeState.glassClarity,
                com.lastwave.app.ui.theme.fusion.LocalTranslucentMaterialStyle provides themeState.translucentMaterialStyle,
                com.lastwave.app.ui.theme.fusion.LocalGlassTintBalance provides themeState.glassTintBalance,
            ) {
                val primaryColor = boostedColorScheme.primary
                val secondaryColor = boostedColorScheme.secondary
                val tertiaryColor = boostedColorScheme.tertiary
                val isPitchBlack = themeState.pitchBlackMonochrome && isDark
                val reduceTransparency = themeState.reduceTransparency
                val isScreenOn = com.lastwave.app.ui.common.rememberIsScreenOn()

                val infiniteTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "themeAmbientFlow")
                val ambientPhaseState = if (!isReducedMotion) {
                    infiniteTransition.animateFloat(
                        initialValue = 0f,
                        targetValue = (Math.PI * 2).toFloat(),
                        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                            animation = androidx.compose.animation.core.tween(18000, easing = androidx.compose.animation.core.LinearEasing),
                            repeatMode = androidx.compose.animation.core.RepeatMode.Restart,
                        ),
                        label = "themeAmbientPhase",
                    )
                } else {
                    remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
                }

                androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxSize()) {
                    if (!isPitchBlack && !reduceTransparency && isScreenOn) {
                        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            if (w > 1f && h > 1f) {
                                val phase = ambientPhaseState.value
                                val alpha = if (isDark) 0.28f else 0.22f
                                val ox1 = (kotlin.math.sin(phase.toDouble()) * (w * 0.15f)).toFloat()
                                val oy1 = (kotlin.math.cos(phase.toDouble() * 0.7) * (h * 0.12f)).toFloat()
                                val ox2 = (kotlin.math.cos(phase.toDouble() * 0.8 + 1.2) * (w * 0.18f)).toFloat()
                                val oy2 = (kotlin.math.sin(phase.toDouble() * 0.6 + 0.5) * (h * 0.15f)).toFloat()

                                drawCircle(
                                    brush = androidx.compose.ui.graphics.Brush.radialGradient(
                                        colors = listOf(primaryColor.copy(alpha = alpha), primaryColor.copy(alpha = 0f)),
                                        center = androidx.compose.ui.geometry.Offset(w * 0.25f + ox1, h * 0.20f + oy1),
                                        radius = maxOf(1f, w * 0.65f),
                                    ),
                                )
                                drawCircle(
                                    brush = androidx.compose.ui.graphics.Brush.radialGradient(
                                        colors = listOf(secondaryColor.copy(alpha = alpha * 0.85f), secondaryColor.copy(alpha = 0f)),
                                        center = androidx.compose.ui.geometry.Offset(w * 0.80f + ox2, h * 0.55f + oy2),
                                        radius = maxOf(1f, w * 0.55f),
                                    ),
                                )
                                drawCircle(
                                    brush = androidx.compose.ui.graphics.Brush.radialGradient(
                                        colors = listOf(tertiaryColor.copy(alpha = alpha * 0.70f), tertiaryColor.copy(alpha = 0f)),
                                        center = androidx.compose.ui.geometry.Offset(w * 0.35f - ox1 * 0.8f, h * 0.85f - oy2 * 0.8f),
                                        radius = maxOf(1f, w * 0.60f),
                                    ),
                                )
                            }
                        }
                    }

                    if (isLiquidGlassBackdropSupported()) {
                        val backgroundColor = MaterialTheme.colorScheme.background
                        val backgroundBackdrop = rememberCanvasBackdrop {
                            val w = size.width
                            val h = size.height
                            drawRect(backgroundColor)
                            if (!isPitchBlack && !reduceTransparency && w > 1f && h > 1f) {
                                val alpha = if (isDark) 0.22f else 0.14f
                                drawCircle(
                                    brush = androidx.compose.ui.graphics.Brush.radialGradient(
                                        colors = listOf(primaryColor.copy(alpha = alpha), primaryColor.copy(alpha = 0f)),
                                        center = androidx.compose.ui.geometry.Offset(w * 0.25f, h * 0.20f),
                                        radius = maxOf(1f, w * 0.65f),
                                    ),
                                )
                                drawCircle(
                                    brush = androidx.compose.ui.graphics.Brush.radialGradient(
                                        colors = listOf(secondaryColor.copy(alpha = alpha * 0.85f), secondaryColor.copy(alpha = 0f)),
                                        center = androidx.compose.ui.geometry.Offset(w * 0.80f, h * 0.55f),
                                        radius = maxOf(1f, w * 0.55f),
                                    ),
                                )
                                drawCircle(
                                    brush = androidx.compose.ui.graphics.Brush.radialGradient(
                                        colors = listOf(tertiaryColor.copy(alpha = alpha * 0.70f), tertiaryColor.copy(alpha = 0f)),
                                        center = androidx.compose.ui.geometry.Offset(w * 0.35f, h * 0.85f),
                                        radius = maxOf(1f, w * 0.60f),
                                    ),
                                )
                            }
                        }
                        CompositionLocalProvider(
                            LocalLiquidGlassBackdrop provides backgroundBackdrop,
                            LocalLiquidGlassOverlayBackdrop provides backgroundBackdrop,
                        ) {
                            content()
                        }
                    } else {
                        content()
                    }
                }
            }
        }
    }
}

