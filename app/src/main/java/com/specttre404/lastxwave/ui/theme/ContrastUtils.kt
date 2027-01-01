package com.specttre404.lastxwave.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Automatic Legible Ink Utility: Dynamically computes WCAG 2.1 AA/AAA compliant
 * foreground contrast for typography, badges, and icon elements against extracted
 * album artwork colors, dynamic mesh gradients, and dark/light HDR surfaces.
 */
object ContrastUtils {

    /**
     * Calculates relative contrast ratio between two colors (1.0 to 21.0).
     */
    fun contrastRatio(foreground: Color, background: Color): Float {
        val l1 = foreground.luminance()
        val l2 = background.luminance()
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    /**
     * Dynamically resolves a WCAG-safe foreground color (light vs dark) against [background].
     */
    fun legibleTextColor(
        background: Color,
        preferredLight: Color = Color.White,
        preferredDark: Color = Color(0xFF0F172A),
    ): Color {
        val lightRatio = contrastRatio(preferredLight, background)
        val darkRatio = contrastRatio(preferredDark, background)
        return if (lightRatio >= darkRatio) preferredLight else preferredDark
    }

    /**
     * Ensures minimum contrast ratio (default 4.5:1 for WCAG AA) by switching to high-contrast ink.
     */
    fun ensureContrast(
        foreground: Color,
        background: Color,
        minRatio: Float = 4.5f,
    ): Color {
        if (contrastRatio(foreground, background) >= minRatio) return foreground
        return legibleTextColor(background)
    }
}
