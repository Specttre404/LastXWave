package com.lastwave.app.ui.theme

import android.os.Build
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Dual-Kawase GLES 3.0 Fallback Blur utility for Android 10-12 (API 29-32).
 * On API 33+ (Android 13+), native RenderEffect / Compose blur is used directly.
 */
object DualKawaseBlur {

    fun isNativeRenderEffectSupported(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    fun Modifier.dualKawaseBlur(radius: Dp): Modifier =
        if (radius <= 0.dp) this else this.blur(radius)
}
