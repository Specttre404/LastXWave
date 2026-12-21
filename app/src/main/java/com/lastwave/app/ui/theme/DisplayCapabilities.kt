package com.lastwave.app.ui.theme

import android.app.Activity
import android.content.pm.ActivityInfo
import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces

@Immutable
data class DisplayOpticsState(
    val activeRefreshRateHz: Float = 60f,
    val maxSupportedRefreshRateHz: Float = 60f,
    val isUltraHighRefresh: Boolean = false,
    val supportsWideColor: Boolean = false,
    val supportsHdr: Boolean = false,
    val targetBitDepth: Int = 8,
)

val LocalDisplayOptics = staticCompositionLocalOf {
    DisplayOpticsState()
}

object DisplayCapabilities {

    fun selectBestRefreshRate(supportedRates: List<Float>, fallbackRate: Float = 60f): Float {
        return supportedRates.filter { it > 0f }.maxOrNull() ?: fallbackRate
    }

    fun resolveTargetBitDepth(supportsHdr: Boolean, supportsWideColor: Boolean, sdkInt: Int): Int {
        return when {
            supportsHdr && sdkInt >= 34 -> 12
            supportsHdr || supportsWideColor -> 10
            else -> 8
        }
    }

    @Suppress("DEPRECATION")
    fun configureUltraDisplay(activity: Activity, pitchBlackMonochrome: Boolean = false): DisplayOpticsState {
        var activeRate = 60f
        var maxRate = 60f
        var isWideColor = false
        var isHdr = false

        runCatching {
            val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                activity.display ?: activity.windowManager.defaultDisplay
            } else {
                activity.windowManager.defaultDisplay
            }

            val currentMode = display.mode
            val modes = display.supportedModes.filter {
                it.physicalWidth == currentMode.physicalWidth &&
                    it.physicalHeight == currentMode.physicalHeight
            }
            val bestMode = modes.maxByOrNull { it.refreshRate } ?: currentMode
            maxRate = selectBestRefreshRate(modes.map { it.refreshRate }, currentMode.refreshRate)
            activeRate = currentMode.refreshRate

            val attrs = activity.window.attributes
            var changed = false
            if (attrs.preferredDisplayModeId != bestMode.modeId) {
                attrs.preferredDisplayModeId = bestMode.modeId
                changed = true
            }
            if (attrs.preferredRefreshRate != bestMode.refreshRate) {
                attrs.preferredRefreshRate = bestMode.refreshRate
                changed = true
            }
            if (changed) {
                activity.window.attributes = attrs
            }

            isWideColor = display.isWideColorGamut
            isHdr = display.isHdr

            if (isHdr && !pitchBlackMonochrome) {
                activity.window.colorMode = ActivityInfo.COLOR_MODE_HDR
            } else if (isWideColor && !pitchBlackMonochrome) {
                activity.window.colorMode = ActivityInfo.COLOR_MODE_WIDE_COLOR_GAMUT
            } else {
                activity.window.colorMode = ActivityInfo.COLOR_MODE_DEFAULT
            }

            if (Build.VERSION.SDK_INT >= 35) {
                val headroom = if (isHdr && !pitchBlackMonochrome) 1.6f else 1.0f
                activity.window.desiredHdrHeadroom = headroom
            }
        }

        val targetBitDepth = resolveTargetBitDepth(isHdr, isWideColor, Build.VERSION.SDK_INT)

        return DisplayOpticsState(
            activeRefreshRateHz = activeRate,
            maxSupportedRefreshRateHz = maxRate,
            isUltraHighRefresh = maxRate >= 120f,
            supportsWideColor = isWideColor,
            supportsHdr = isHdr,
            targetBitDepth = targetBitDepth,
        )
    }

    fun boostAccentForWideGamut(color: Color, supportsWideColor: Boolean): Color {
        return if (supportsWideColor && Build.VERSION.SDK_INT >= 26) {
            color.convert(ColorSpaces.DisplayP3)
        } else {
            color
        }
    }
}
