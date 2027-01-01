package com.specttre404.lastxwave.ui.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.specttre404.lastxwave.playback.PlayableTrack
import com.specttre404.lastxwave.ui.theme.LocalReducedMotion
import com.specttre404.lastxwave.ui.theme.fusion.LocalPrismSurfacePalette
import com.specttre404.lastxwave.ui.theme.fusion.safeRadialGradient
import com.specttre404.lastxwave.ui.theme.fusion.toClampedSrgb

/**
 * Authoritative single-design Harmonious Prism player root with an event-driven
 * static Ambient Prism Backdrop (cross-fades smoothly ONLY on track or seed change;
 * strictly 0% idle GPU burn; respects all 5 tones + Monochrome + Eye-Comfort).
 */
@Composable
fun LastWaveXPlayerRoot(
    dominantColor: Color = LocalPrismSurfacePalette.current.accentFill,
    accentColor: Color = LocalPrismSurfacePalette.current.accentInk,
    @Suppress("UNUSED_PARAMETER") track: PlayableTrack? = null,
    @Suppress("UNUSED_PARAMETER") isPlaying: Boolean = false,
    @Suppress("UNUSED_PARAMETER") canvasUrl: String? = null,
    pitchBlackMonochrome: Boolean = false,
    backdropModifier: Modifier = Modifier,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = modifier.fillMaxSize()) {
        PlayerBackgroundBackdrop(
            dominantColor = dominantColor,
            accentColor = accentColor,
            pitchBlackMonochrome = pitchBlackMonochrome,
            modifier = backdropModifier,
        )
        content()
    }
}

@Composable
fun PlayerBackgroundBackdrop(
    dominantColor: Color = LocalPrismSurfacePalette.current.accentFill,
    accentColor: Color = LocalPrismSurfacePalette.current.accentInk,
    pitchBlackMonochrome: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val palette = LocalPrismSurfacePalette.current
    val isReducedMotion = LocalReducedMotion.current
    val animDuration = if (isReducedMotion) 0 else 520

    val isOled = pitchBlackMonochrome || palette.isOled
    val baseColor by animateColorAsState(
        targetValue = if (isOled) Color.Black else palette.bg,
        animationSpec = tween(animDuration, easing = FastOutSlowInEasing),
        label = "prismBackdropBg",
    )
    val glowPrimary by animateColorAsState(
        targetValue = if (palette.monochrome || isOled) Color.Transparent else dominantColor.toClampedSrgb(),
        animationSpec = tween(animDuration, easing = FastOutSlowInEasing),
        label = "prismBackdropPrimary",
    )
    val glowSecondary by animateColorAsState(
        targetValue = if (palette.monochrome || isOled) Color.Transparent else accentColor.toClampedSrgb(),
        animationSpec = tween(animDuration, easing = FastOutSlowInEasing),
        label = "prismBackdropSecondary",
    )

    Box(modifier = modifier.fillMaxSize().background(baseColor)) {
        if (!isOled && !palette.monochrome) {
            val primaryAlpha = if (palette.isDark) 0.24f else 0.16f
            val secondaryAlpha = if (palette.isDark) 0.16f else 0.11f
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                if (w <= 1f || h <= 1f) return@Canvas
                val maxDim = maxOf(w, h)
                drawCircle(
                    brush = safeRadialGradient(
                        colors = listOf(glowPrimary.copy(alpha = primaryAlpha), Color.Transparent),
                        center = Offset(w * 0.22f, h * 0.18f),
                        radius = maxDim * 0.72f,
                    ),
                    radius = maxDim * 0.72f,
                    center = Offset(w * 0.22f, h * 0.18f),
                )
                drawCircle(
                    brush = safeRadialGradient(
                        colors = listOf(glowSecondary.copy(alpha = secondaryAlpha), Color.Transparent),
                        center = Offset(w * 0.84f, h * 0.68f),
                        radius = maxDim * 0.62f,
                    ),
                    radius = maxDim * 0.62f,
                    center = Offset(w * 0.84f, h * 0.68f),
                )
            }
        }
        content()
    }
}

fun resolveLocalCanvasUrl(@Suppress("UNUSED_PARAMETER") track: PlayableTrack?): String? = null
