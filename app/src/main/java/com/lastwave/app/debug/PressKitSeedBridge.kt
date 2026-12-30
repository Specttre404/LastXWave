package com.lastwave.app.debug

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import com.lastwave.app.data.local.SettingsPreferences
import com.lastwave.app.data.local.ThemeMode
import com.lastwave.app.ui.theme.SymbioteToggleController

/**
 * Zero-cost dispatch bridge between [com.lastwave.app.MainActivity] and
 * build-type-specific press-kit capture hooks. Compiles to a pure no-op
 * inside `release` via `app/src/release/java/com/lastwave/app/debug/PressKitSeedRegistry.kt`.
 */
object PressKitSeedBridge {
    const val EXTRA_SEED_ENABLED = "com.lastwave.app.DEBUG_PRESSKIT_SEED"
    const val EXTRA_SCENE = "com.lastwave.app.DEBUG_PRESSKIT_SCENE"

    fun onLaunchIntent(context: Context, intent: Intent?) {
        PressKitSeedRegistry.onLaunchIntent(context, intent)
    }

    @Composable
    fun OverlayHost(
        isDarkTheme: Boolean,
        symbioteController: SymbioteToggleController,
        settingsPreferences: SettingsPreferences,
        onSetThemeMode: (ThemeMode) -> Unit,
    ) {
        PressKitSeedRegistry.OverlayHost(
            isDarkTheme = isDarkTheme,
            symbioteController = symbioteController,
            settingsPreferences = settingsPreferences,
            onSetThemeMode = onSetThemeMode,
        )
    }
}
