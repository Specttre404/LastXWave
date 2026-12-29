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

    fun applyAppIcon(context: Context, style: AppIconStyle): Boolean {
        val pm = context.packageManager
        val plan = buildComponentTogglePlan(style)
        return runCatching {
            plan.forEach { (className, enabled) ->
                val state = if (enabled) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                } else {
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                }
                pm.setComponentEnabledSetting(
                    ComponentName(context.packageName, className),
                    state,
                    PackageManager.DONT_KILL_APP,
                )
            }
            true
        }.getOrDefault(false)
    }
}
