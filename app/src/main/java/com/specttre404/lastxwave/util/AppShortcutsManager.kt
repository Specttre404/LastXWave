package com.specttre404.lastxwave.util

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import com.specttre404.lastxwave.MainActivity
import com.specttre404.lastxwave.R

enum class AppShortcutRoute(
    val shortcutId: String,
    val shortLabel: String,
    val longLabel: String,
    val action: String,
) {
    SPIN_LAST_BOP("spin_last_bop", "Spin Last Bop", "Spin Last Bop", "com.specttre404.lastxwave.SHORTCUT_SPIN_LAST"),
    DEVICE_VAULT("device_vault", "Device Vault", "Open Device Vault", "com.specttre404.lastxwave.SHORTCUT_DEVICE_VAULT"),
    HUNT_BOPS("hunt_bops", "Hunt Bops", "Hunt Bops", "com.specttre404.lastxwave.SHORTCUT_HUNT_BOPS"),
    GHOST_MODE("ghost_mode", "Ghost Mode", "Flip Ghost Mode", "com.specttre404.lastxwave.SHORTCUT_GHOST_MODE"),
}

/**
 * Native Android `ShortcutManager` dynamic launcher shortcuts (zero conflict with 4 activity-alias icons).
 */
object AppShortcutsManager {

    fun allShortcutRoutes(): List<AppShortcutRoute> = AppShortcutRoute.entries

    fun publishDynamicShortcuts(context: Context): Boolean = runCatching {
        val manager = context.getSystemService(ShortcutManager::class.java) ?: return@runCatching false
        val infos = AppShortcutRoute.entries.mapIndexed { idx, route ->
            val iconRes = when (route) {
                AppShortcutRoute.SPIN_LAST_BOP -> R.drawable.ic_launcher_monochrome
                AppShortcutRoute.DEVICE_VAULT -> R.drawable.ic_equalizer_tile
                AppShortcutRoute.HUNT_BOPS -> R.drawable.ic_speed_tile
                AppShortcutRoute.GHOST_MODE -> R.drawable.ic_favorite_tile
            }
            val intent = Intent(context, MainActivity::class.java).apply {
                action = route.action
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            ShortcutInfo.Builder(context, route.shortcutId)
                .setShortLabel(route.shortLabel)
                .setLongLabel(route.longLabel)
                .setIcon(Icon.createWithResource(context, iconRes))
                .setRank(idx)
                .setIntent(intent)
                .build()
        }
        manager.dynamicShortcuts = infos
        true
    }.getOrDefault(false)
}
