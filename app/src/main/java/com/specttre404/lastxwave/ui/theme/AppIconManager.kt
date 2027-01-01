package com.specttre404.lastxwave.ui.theme

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * 4 Harmonious Prism adaptive launcher icon variants.
 * Safe OEM alias switching ALWAYS enables the target alias BEFORE disabling others
 * so launchers never observe 0 enabled aliases mid-switch.
 */
enum class AppIconStyle(
    val id: String,
    val algoLabel: String,
    val aliasClassName: String,
) {
    PRISM_DEFAULT("prism_default", "Prism Default", "com.specttre404.lastxwave.MainActivityDefaultAlias"),
    STEALTH_MONOCHROME("tinted_charcoal", "Tinted Charcoal", "com.specttre404.lastxwave.MainActivityStealthAlias"),
    CYBER_CYAN("obsidian_oled", "Obsidian OLED", "com.specttre404.lastxwave.MainActivityCyberAlias"),
    OBSIDIAN_VENOM("mono_matrix", "Monochrome Matrix", "com.specttre404.lastxwave.MainActivityVenomAlias");

    companion object {
        fun fromId(id: String?): AppIconStyle = when (id?.lowercase()) {
            "stealth_mono", "tinted_charcoal" -> STEALTH_MONOCHROME
            "cyber_cyan", "obsidian_oled" -> CYBER_CYAN
            "obsidian_venom", "mono_matrix" -> OBSIDIAN_VENOM
            else -> PRISM_DEFAULT
        }
    }
}

object AppIconManager {

    /**
     * Pure ordered execution plan: target alias enabled FIRST (`true`), then remaining
     * aliases disabled (`false`). Guarantees zero-gap launcher visibility on OEM skins.
     */
    fun buildOrderedToggleSteps(selected: AppIconStyle): List<Pair<String, Boolean>> {
        val enableStep = selected.aliasClassName to true
        val disableSteps = AppIconStyle.entries
            .filter { it != selected }
            .map { it.aliasClassName to false }
        return listOf(enableStep) + disableSteps
    }

    /** Pure planner guaranteeing exactly ONE launcher activity-alias is enabled at any time. */
    fun buildComponentTogglePlan(selected: AppIconStyle): Map<String, Boolean> =
        AppIconStyle.entries.associate { style ->
            style.aliasClassName to (style == selected)
        }

    fun applyAppIcon(context: Context, style: AppIconStyle): Result<Unit> = runCatching {
        val pm = context.packageManager
        val steps = buildOrderedToggleSteps(style)
        steps.forEach { (className, enable) ->
            pm.setComponentEnabledSetting(
                ComponentName(context.packageName, className),
                if (enable) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP,
            )
        }
    }
}
