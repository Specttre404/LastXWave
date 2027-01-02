package com.specttre404.lastxwave.ui.splash

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/**
 * Single-stage handoff straight into Feed: AndroidX `installSplashScreen()` owns the
 * sole launch animation — zero redundant loading screen or double-splash delay.
 */
@Composable
fun LastXWaveSplashScreen(
    onAnimationFinish: () -> Unit = {},
    onAnimationComplete: () -> Unit = onAnimationFinish,
    modifier: Modifier = Modifier,
) {
    val isDark = isSystemInDarkTheme()
    val splashBg = if (isDark) Color(0xFF0B0D12) else Color(0xFFF5F6FA)

    LaunchedEffect(Unit) {
        onAnimationComplete()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(splashBg),
    )
}

@Composable
fun SplashScreen(
    onAnimationFinish: () -> Unit = {},
    onAnimationComplete: () -> Unit = onAnimationFinish,
    isDark: Boolean = isSystemInDarkTheme(),
    modifier: Modifier = Modifier,
) {
    val splashBg = if (isDark) Color(0xFF0B0D12) else Color(0xFFF5F6FA)

    LaunchedEffect(Unit) {
        onAnimationComplete()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(splashBg),
    )
}
