package com.specttre404.lastxwave.ui.theme

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import com.specttre404.lastxwave.R

/**
 * 4 Harmonious Prism Acoustic Wave adaptive launcher icon variants (zero "X" mark).
 * [backgroundRes] and [foregroundRes] are the EXACT vector drawables referenced by
 * each `<activity-alias>` adaptive icon mipmap — guaranteeing 100% 1-to-1 Drip preview parity.
 */
enum class AppIconStyle(
    val id: String,
    val algoLabel: String,
    val aliasClassName: String,
    @param:DrawableRes val backgroundRes: Int,
    @param:DrawableRes val foregroundRes: Int,
) {
    PRISM_DEFAULT(
        id = "prism_default",
        algoLabel = "Prism Default",
        aliasClassName = "com.specttre404.lastxwave.MainActivityDefaultAlias",
        backgroundRes = R.drawable.ic_launcher_background,
        foregroundRes = R.drawable.ic_launcher_foreground,
    ),
    TINTED_CHARCOAL(
        id = "tinted_charcoal",
        algoLabel = "Tinted Charcoal",
        aliasClassName = "com.specttre404.lastxwave.MainActivityStealthAlias",
        backgroundRes = R.drawable.ic_launcher_bg_charcoal,
        foregroundRes = R.drawable.ic_launcher_fg_charcoal,
    ),
    OBSIDIAN_OLED(
        id = "obsidian_oled",
        algoLabel = "Obsidian OLED",
        aliasClassName = "com.specttre404.lastxwave.MainActivityCyberAlias",
        backgroundRes = R.drawable.ic_launcher_bg_obsidian,
        foregroundRes = R.drawable.ic_launcher_fg_obsidian,
    ),
    MONOCHROME_MATRIX(
        id = "mono_matrix",
        algoLabel = "Mono Matrix",
        aliasClassName = "com.specttre404.lastxwave.MainActivityMonoAlias",
        backgroundRes = R.drawable.ic_launcher_bg_mono,
        foregroundRes = R.drawable.ic_launcher_fg_mono,
    );

    companion object {
        fun fromId(id: String?): AppIconStyle = when (id?.lowercase()) {
            "stealth_mono", "tinted_charcoal" -> TINTED_CHARCOAL
            "cyber_cyan", "obsidian_oled" -> OBSIDIAN_OLED
            "mono_matrix", "monochrome_matrix" -> MONOCHROME_MATRIX
            else -> PRISM_DEFAULT
        }
    }
}

object AppIconManager {

    /**
     * Safe OEM alias switching order: enables target alias FIRST (`true`), then disables
     * remaining aliases (`false`) so launchers never observe 0 enabled aliases mid-switch.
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
