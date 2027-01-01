package com.specttre404.lastxwave.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Single-stage startup contract: AndroidX `SplashScreen` owns the GPU-composited
 * 200ms exit transition (`alpha` + `scaleX/Y 1.0f -> 1.06f`) synced directly to the
 * active system light/dark surface, eliminating double-splash flashes.
 */
@Composable
fun LaunchBrandAnimationOverlay(
    @Suppress("UNUSED_PARAMETER") modifier: Modifier = Modifier,
) {
    // Intentionally empty — startup animation runs inside MainActivity's SplashScreen listener.
}
