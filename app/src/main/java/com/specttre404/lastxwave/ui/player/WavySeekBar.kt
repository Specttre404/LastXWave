package com.specttre404.lastxwave.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.specttre404.lastxwave.data.local.SeekbarStyle

/**
 * Compatibility facade delegating cleanly to the unified 9-OS [PrismSeekbar] engine.
 */
@Composable
fun WavySeekBar(
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") isTranslucent: Boolean = false,
    trackKey: String? = null,
    showTimeLabels: Boolean = true,
    seekbarStyle: SeekbarStyle = PrismSeekbarStyle.ANDROID_18_M3E,
    ambientColor: Color? = null,
    activeColor: Color? = null,
    secondaryAccentColor: Color? = null,
    @Suppress("UNUSED_PARAMETER") liquidGlass: Boolean = false,
    loopA: Long? = null,
    loopB: Long? = null,
    automixProgress: Float? = null,
) {
    PrismSeekbar(
        positionMs = positionMs,
        durationMs = durationMs,
        isPlaying = isPlaying,
        onSeek = onSeek,
        modifier = modifier,
        style = seekbarStyle,
        trackKey = trackKey,
        showTimeLabels = showTimeLabels,
        activeColor = activeColor ?: ambientColor,
        secondaryColor = secondaryAccentColor,
        loopA = loopA,
        loopB = loopB,
        automixProgress = automixProgress,
    )
}
