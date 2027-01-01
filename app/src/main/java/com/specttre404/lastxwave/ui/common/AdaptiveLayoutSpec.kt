package com.specttre404.lastxwave.ui.common

enum class AdaptiveWidthClass {
    COMPACT,
    MEDIUM,
    EXPANDED,
}

/**
 * Pure adaptive screen classifier for phones, foldables, and tablets.
 */
object AdaptiveLayoutSpec {

    const val MEDIUM_MIN_DP = 600
    const val EXPANDED_MIN_DP = 840
    const val TWO_PANE_PLAYER_MIN_DP = 720

    fun resolveAdaptiveWidthClass(widthDp: Int): AdaptiveWidthClass = when {
        widthDp >= EXPANDED_MIN_DP -> AdaptiveWidthClass.EXPANDED
        widthDp >= MEDIUM_MIN_DP -> AdaptiveWidthClass.MEDIUM
        else -> AdaptiveWidthClass.COMPACT
    }

    fun shouldUseNavigationRail(widthDp: Int): Boolean = widthDp >= MEDIUM_MIN_DP

    fun shouldUseTwoPanePlayer(widthDp: Int): Boolean = widthDp >= TWO_PANE_PLAYER_MIN_DP
}
