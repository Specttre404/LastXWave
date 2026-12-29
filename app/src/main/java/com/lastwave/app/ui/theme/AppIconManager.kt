package com.lastwave.app.ui.theme

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

enum class AppIconStyle(
    val id: String,
    val algoLabel: String,
    val aliasClassName: String,
) {
    PRISM_DEFAULT("prism_default", "Prism Crest", "com.lastwave.app.MainActivityDefaultAlias"),
    STEALTH_MONOCHROME("stealth_mono", "Stealth Ink", "com.lastwave.app.MainActivityStealthAlias"),
    CYBER_CYAN("cyber_cyan", "Cyber Cyan", "com.lastwave.app.MainActivityCyberAlias"),
    OBSIDIAN_VENOM("obsidian_venom", "Venom Chrome", "com.lastwave.app.MainActivityVenomAlias");

    companion object {
        fun fromId(id: String?): AppIconStyle =
            entries.firstOrNull { it.id == id } ?: PRISM_DEFAULT
    }
}

object AppIconManager {

    /**
     * Pure planner guaranteeing exactly ONE launcher activity-alias is enabled at any time.
     */
    fun buildComponentTogglePlan(selected: AppIconStyle): Map<String, Boolean> =
        AppIconStyle.entries.associate { style ->
            style.aliasClassName to (style == selected)
        }

    /**
     * Enables the target alias BEFORE disabling the remaining 3 so Android's launcher
     * never observes zero enabled icons mid-switch. Uses explicit com.lastwave.app.*
     * component class names (independent of applicationId com.specttre404.lastwavex).
     */
    fun applyAppIcon(context: Context, style: AppIconStyle): Result<Unit> = runCatching {
        val pm = context.packageManager
        val plan = buildComponentTogglePlan(style)
        // 1. Enable target alias first
        val enableEntry = plan.entries.first { it.value }
        pm.setComponentEnabledSetting(
            ComponentName(context.packageName, enableEntry.key),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP,
        )
        // 2. Disable all other aliases afterwards
        plan.entries.filterNot { it.value }.forEach { (className, _) ->
            pm.setComponentEnabledSetting(
                ComponentName(context.packageName, className),
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP,
            )
        }
    }
}
