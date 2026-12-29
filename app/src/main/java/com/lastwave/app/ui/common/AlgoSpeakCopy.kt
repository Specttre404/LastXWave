package com.lastwave.app.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Global toggle letting listeners switch between LastXWave's signature
 * AlgoSpeak voice (default ON) and crisp Standard Technical English.
 */
val LocalAlgoSpeakEnabled = staticCompositionLocalOf { true }

object AlgoSpeakCopy {
    fun resolve(
        algoSpeak: Boolean,
        algoText: String,
        standardText: String,
    ): String = if (algoSpeak) algoText else standardText

    @Composable
    fun copy(
        algoText: String,
        standardText: String,
    ): String = resolve(LocalAlgoSpeakEnabled.current, algoText, standardText)
}
