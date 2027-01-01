package com.specttre404.lastxwave.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

enum class StartPageOption(val id: String, val label: String, val tabIndex: Int) {
    FEED("feed", "Feed", 0),
    DISCOVER("discover", "Discover", 1),
    PLAYLISTS("playlists", "Playlists", 2),
    DOWNLOADS("downloads", "Downloads", 3);

    companion object {
        fun fromId(id: String?): StartPageOption = entries.firstOrNull { it.id == id } ?: FEED
    }
}

enum class ListCoverSize(val id: String, val label: String, val dpSize: Int) {
    COMPACT("compact", "Compact", 48),
    STANDARD("standard", "Standard", 56),
    LARGE("large", "Large", 68);

    companion object {
        fun fromId(id: String?): ListCoverSize = entries.firstOrNull { it.id == id } ?: STANDARD
    }
}

object PowerTweaksHelper {

    fun sanitizeShareUrl(rawUrl: String): String {
        return SafeExternalIntents.sanitizeTrackingUrl(rawUrl)
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun requestIgnoreBatteryOptimizations(context: Context) {
        if (isIgnoringBatteryOptimizations(context)) return
        val _ = runCatching {
            val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.recoverCatching {
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
        }
    }

    val isSamsungDevice: Boolean
        get() = Build.MANUFACTURER.equals("samsung", ignoreCase = true)
}
