package com.specttre404.lastxwave.debug

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import com.specttre404.lastxwave.data.local.SettingsPreferences
import com.specttre404.lastxwave.data.local.ThemeMode

/**
 * Zero-cost dispatch bridge between [com.specttre404.lastxwave.MainActivity] and
 * build-type-specific press-kit capture hooks. Compiles to a pure no-op
 * inside `release` via `app/src/release/java/com/specttre404/lastxwave/debug/PressKitSeedRegistry.kt`.
 */
object PressKitSeedBridge {
    const val EXTRA_SEED_ENABLED = "com.specttre404.lastxwave.DEBUG_PRESSKIT_SEED"
    const val EXTRA_SCENE = "com.specttre404.lastxwave.DEBUG_PRESSKIT_SCENE"

    fun onLaunchIntent(context: Context, intent: Intent?) {
        PressKitSeedRegistry.onLaunchIntent(context, intent)
    }

    @Composable
    fun OverlayHost(
        isDarkTheme: Boolean,
        settingsPreferences: SettingsPreferences,
        onSetThemeMode: (ThemeMode) -> Unit,
    ) {
        PressKitSeedRegistry.OverlayHost(
            isDarkTheme = isDarkTheme,
            settingsPreferences = settingsPreferences,
            onSetThemeMode = onSetThemeMode,
        )
    }
}
