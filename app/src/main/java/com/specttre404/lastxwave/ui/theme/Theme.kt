package com.specttre404.lastxwave.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import com.specttre404.lastxwave.data.repository.ThemeUiState
import com.specttre404.lastxwave.ui.theme.fusion.LocalPrismCapsuleRadiusDp
import com.specttre404.lastxwave.ui.theme.fusion.LocalPrismDotMatrix
import com.specttre404.lastxwave.ui.theme.fusion.LocalPrismEyeComfortActive
import com.specttre404.lastxwave.ui.theme.fusion.LocalPrismSurfacePalette
import com.specttre404.lastxwave.ui.theme.fusion.LocalPrismSurfaceTone
import com.specttre404.lastxwave.ui.theme.fusion.PrismThemeEngine

val LocalIsDarkTheme = staticCompositionLocalOf { true }
val LocalReduceTransparency = staticCompositionLocalOf { false }
val LocalHighContrast = staticCompositionLocalOf { false }
val LocalReducedMotion = staticCompositionLocalOf { false }
val LocalPitchBlackOled = staticCompositionLocalOf { false }

/**
 * Harmonious Prism 2027 Root Theme:
 * 5-state orthogonal Surface Tone (`SYSTEM`, `SOLAR_SCHEDULE`, `TINTED_LIGHT`,
 * `TINTED_CHARCOAL`, `OBSIDIAN_OLED`) + independent Monochrome / Eye-Comfort / Dot Matrix.
 */
@Composable
fun LastWaveTheme(
    themeState: ThemeUiState,
    content: @Composable () -> Unit,
) {
    val isSystemDark = isSystemInDarkTheme()
    val isDark = PrismThemeEngine.resolveEffectiveIsDark(
        tone = themeState.surfaceTone,
        systemIsDark = isSystemDark,
        sunriseHour = themeState.solarSunriseHour,
        sunsetHour = themeState.solarSunsetHour,
    )
    val activePalette = if (isDark) themeState.darkPalette else themeState.lightPalette
    val activeColorScheme = if (isDark) themeState.darkColorScheme else themeState.lightColorScheme

    val context = LocalContext.current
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
            try {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            } catch (_: Throwable) {
                // Window inset controller unavailable in some transitional/non-activity hosts.
            }
        }
    }

    val baseDensity = LocalDensity.current
    val (scaledDensityVal, scaledFontVal) = computeScaledDensity(
        baseDensity = baseDensity.density,
        baseFontScale = baseDensity.fontScale,
        userScale = themeState.uiScaleFactor,
    )
    val calibratedDensity = remember(scaledDensityVal, scaledFontVal) {
        Density(density = scaledDensityVal, fontScale = scaledFontVal)
    }

    val resolvedTypography = remember(themeState.useCustomFont, themeState.selectedFontFamily) {
        if (!themeState.useCustomFont) SystemTypography
        else buildAppTypography(themeState.selectedFontFamily)
    }

    val animatedBg = androidx.compose.animation.animateColorAsState(
        targetValue = activePalette.bg,
        animationSpec = androidx.compose.animation.core.tween(if (isReducedMotion) 0 else 180),
        label = "prismUnifiedBgFade",
    ).value

    MaterialTheme(
        colorScheme = activeColorScheme,
        typography = resolvedTypography,
        shapes = LastWaveShapes,
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = animatedBg,
            contentColor = activePalette.ink,
        ) {
            CompositionLocalProvider(
                LocalDensity provides calibratedDensity,
                LocalUiDensityScale provides themeState.uiScaleFactor.coerceIn(UiDensityPreset.MIN_SCALE, UiDensityPreset.MAX_SCALE),
                LocalPrismSurfacePalette provides activePalette,
                LocalPrismSurfaceTone provides themeState.surfaceTone,
                LocalPrismDotMatrix provides themeState.dotMatrixEnabled,
                LocalPrismEyeComfortActive provides activePalette.eyeComfortActive,
                LocalPrismCapsuleRadiusDp provides themeState.capsuleCornerRadiusDp,
                com.specttre404.lastxwave.ui.theme.fusion.LocalLiquidGlass provides themeState.liquidGlass,
                LocalIsDarkTheme provides isDark,
                LocalPitchBlackOled provides (activePalette.isOled && isDark),
                LocalReduceTransparency provides themeState.reduceTransparency,
                LocalHighContrast provides themeState.highContrastEnabled,
                LocalReducedMotion provides isReducedMotion,
                com.specttre404.lastxwave.ui.theme.fusion.LocalGlassClarity provides themeState.glassClarity,
                com.specttre404.lastxwave.ui.theme.fusion.LocalAccentIntensity provides themeState.accentIntensity.coerceIn(0.55f, 1.45f),
                com.specttre404.lastxwave.ui.theme.fusion.LocalTranslucentMaterialStyle provides themeState.translucentMaterialStyle,
                com.specttre404.lastxwave.ui.theme.fusion.LocalGlassTintBalance provides themeState.glassTintBalance,
                com.specttre404.lastxwave.ui.theme.fusion.LocalGlassPerformanceMode provides themeState.glassPerformanceMode,
                com.specttre404.lastxwave.ui.theme.fusion.LocalPrismCornerScale provides themeState.prismCornerScale,
                com.specttre404.lastxwave.ui.theme.fusion.LocalUiDensityMode provides themeState.uiDensityMode,
                com.specttre404.lastxwave.ui.theme.fusion.LocalCodecPillStyle provides themeState.codecPillStyle,
                dev.chrisbanes.haze.LocalHazePerformanceMode provides themeState.glassPerformanceMode.toHazePerformanceMode(),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    content()
                }
            }
        }
    }
}
