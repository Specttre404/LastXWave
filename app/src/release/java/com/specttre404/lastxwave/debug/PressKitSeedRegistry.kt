package com.specttre404.lastxwave.debug

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import com.specttre404.lastxwave.data.local.SettingsPreferences
import com.specttre404.lastxwave.data.local.ThemeMode

/**
 * Release-build no-op implementation: 0 bytes of demo fixtures, cover art,
 * or press-kit overlays ship inside `app-release.apk`.
 */
object PressKitSeedRegistry {
    @Suppress("UNUSED_PARAMETER")
    fun onLaunchIntent(context: Context, intent: Intent?) = Unit

    @Composable
    @Suppress("UNUSED_PARAMETER")
    fun OverlayHost(
        isDarkTheme: Boolean,
        settingsPreferences: SettingsPreferences,
        onSetThemeMode: (ThemeMode) -> Unit,
    ) = Unit
}
