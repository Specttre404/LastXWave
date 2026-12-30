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
    val safeAccentIntensity = themeState.accentIntensity.coerceIn(0.55f, 1.45f)
    val boostedColorScheme = remember(
        activeColorScheme,
        displayOptics.supportsWideColor,
        themeState.pitchBlackMonochrome,
        safeAccentIntensity,
    ) {
        if (!themeState.pitchBlackMonochrome) {
            val srgbSpace = androidx.compose.ui.graphics.colorspace.ColorSpaces.Srgb
            val wideFactor = if (displayOptics.supportsWideColor) 1.0f else 0.94f
            val effectiveVibrance = (safeAccentIntensity * wideFactor).coerceIn(0.55f, 1.65f)
            val p = com.lastwave.app.ui.theme.fusion.HarmoniousPrismMath
                .boostVividChroma(DisplayCapabilities.boostAccentForWideGamut(activeColorScheme.primary, displayOptics.supportsWideColor).convert(srgbSpace), effectiveVibrance)
            val s = com.lastwave.app.ui.theme.fusion.HarmoniousPrismMath
                .boostVividChroma(DisplayCapabilities.boostAccentForWideGamut(activeColorScheme.secondary, displayOptics.supportsWideColor).convert(srgbSpace), effectiveVibrance)
            val t = com.lastwave.app.ui.theme.fusion.HarmoniousPrismMath
                .boostVividChroma(DisplayCapabilities.boostAccentForWideGamut(activeColorScheme.tertiary, displayOptics.supportsWideColor).convert(srgbSpace), effectiveVibrance)
            val pc = com.lastwave.app.ui.theme.fusion.HarmoniousPrismMath
                .boostVividChroma(activeColorScheme.primaryContainer.convert(srgbSpace), (0.65f + safeAccentIntensity * 0.35f).coerceIn(0.55f, 1.40f))
            activeColorScheme.copy(
                primary = p,
                secondary = s,
                tertiary = t,
                primaryContainer = pc,
                surfaceTint = p,
            )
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
            val _ = runCatching {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isDark
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    val baseDensity = androidx.compose.ui.platform.LocalDensity.current
    val (scaledDensityVal, scaledFontVal) = computeScaledDensity(
        baseDensity = baseDensity.density,
        baseFontScale = baseDensity.fontScale,
        userScale = themeState.uiScaleFactor,
    )
    val calibratedDensity = remember(scaledDensityVal, scaledFontVal) {
        androidx.compose.ui.unit.Density(density = scaledDensityVal, fontScale = scaledFontVal)
    }

    val resolvedTypography = remember(themeState.useCustomFont, themeState.selectedFontFamily) {
        if (!themeState.useCustomFont) SystemTypography
        else buildAppTypography(themeState.selectedFontFamily)
    }
    MaterialTheme(
        colorScheme = boostedColorScheme,
        typography = resolvedTypography,
        shapes = LastWaveShapes,
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            CompositionLocalProvider(
                androidx.compose.ui.platform.LocalDensity provides calibratedDensity,
                LocalUiDensityScale provides themeState.uiScaleFactor.coerceIn(UiDensityPreset.MIN_SCALE, UiDensityPreset.MAX_SCALE),
                com.lastwave.app.ui.theme.fusion.LocalLiquidGlass provides themeState.liquidGlass,
                LocalIsDarkTheme provides isDark,
                LocalPitchBlackOled provides (themeState.pitchBlackMonochrome && isDark),
                LocalReduceTransparency provides themeState.reduceTransparency,
                LocalHighContrast provides themeState.highContrastEnabled,
                LocalReducedMotion provides isReducedMotion,
                com.lastwave.app.ui.theme.fusion.LocalGlassClarity provides themeState.glassClarity,
                com.lastwave.app.ui.theme.fusion.LocalAccentIntensity provides safeAccentIntensity,
                com.lastwave.app.ui.theme.fusion.LocalTranslucentMaterialStyle provides themeState.translucentMaterialStyle,
                com.lastwave.app.ui.theme.fusion.LocalGlassTintBalance provides themeState.glassTintBalance,
                com.lastwave.app.ui.theme.fusion.LocalGlassPerformanceMode provides themeState.glassPerformanceMode,
                com.lastwave.app.ui.theme.fusion.LocalPrismCornerScale provides themeState.prismCornerScale,
                com.lastwave.app.ui.theme.fusion.LocalUiDensityMode provides themeState.uiDensityMode,
                com.lastwave.app.ui.theme.fusion.LocalSymbioteSpeedStyle provides themeState.symbioteSpeedStyle,
                com.lastwave.app.ui.theme.fusion.LocalCodecPillStyle provides themeState.codecPillStyle,
                dev.chrisbanes.haze.LocalHazePerformanceMode provides themeState.glassPerformanceMode.toHazePerformanceMode(),
            ) {
                androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxSize()) {
                    content()
                }
            }
        }
    }
}

