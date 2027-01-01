package com.specttre404.lastxwave.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.specttre404.lastxwave.ui.theme.fusion.EyeComfortMode
import com.specttre404.lastxwave.ui.theme.fusion.PrismMaterialPreset
import com.specttre404.lastxwave.ui.theme.fusion.PrismSeedMode
import com.specttre404.lastxwave.ui.theme.fusion.PrismSurfaceTone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

enum class AccentMode(val storageValue: String) {
    MANUAL("manual"),
    DYNAMIC("dynamic"),
    MONOCHROME("monochrome");

    companion object {
        fun fromStorage(value: String?): AccentMode =
            entries.firstOrNull { it.storageValue == value } ?: MANUAL
    }
}

/**
 * Compatibility bridge mapping legacy binary theme values cleanly onto the
 * 5-state [PrismSurfaceTone] contract.
 */
enum class ThemeMode(val storageValue: String) {
    SYSTEM("system"),
    SOLAR_SCHEDULE("solar_schedule"),
    LIGHT("tinted_light"),
    DARK("tinted_charcoal"),
    OBSIDIAN_OLED("obsidian_oled");

    fun toSurfaceTone(): PrismSurfaceTone = when (this) {
        SYSTEM -> PrismSurfaceTone.SYSTEM
        SOLAR_SCHEDULE -> PrismSurfaceTone.SOLAR_SCHEDULE
        LIGHT -> PrismSurfaceTone.TINTED_LIGHT
        DARK -> PrismSurfaceTone.TINTED_CHARCOAL
        OBSIDIAN_OLED -> PrismSurfaceTone.OBSIDIAN_OLED
    }

    companion object {
        fun fromStorage(value: String?): ThemeMode = when (value?.lowercase()) {
            "light", "tinted_light" -> LIGHT
            "dark", "tinted_charcoal" -> DARK
            "solar", "solar_schedule" -> SOLAR_SCHEDULE
            "oled", "obsidian_oled" -> OBSIDIAN_OLED
            else -> SYSTEM
        }

        fun fromTone(tone: PrismSurfaceTone): ThemeMode = when (tone) {
            PrismSurfaceTone.SYSTEM -> SYSTEM
            PrismSurfaceTone.SOLAR_SCHEDULE -> SOLAR_SCHEDULE
            PrismSurfaceTone.TINTED_LIGHT -> LIGHT
            PrismSurfaceTone.TINTED_CHARCOAL -> DARK
            PrismSurfaceTone.OBSIDIAN_OLED -> OBSIDIAN_OLED
        }
    }
}

data class ThemePrefs(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val surfaceTone: PrismSurfaceTone = PrismSurfaceTone.SYSTEM,
    val accentColor: String = "#00D8EE",
    val accentLight: String = "#5EEBFF",
    val accentMode: AccentMode = AccentMode.MANUAL,
    val amoled: Boolean = false,
    val liquidGlass: Boolean = true,
    val prismMonochrome: Boolean = false,
    val eyeComfortMode: EyeComfortMode = EyeComfortMode.OFF,
    val dotMatrixEnabled: Boolean = false,
    val seedMode: PrismSeedMode = PrismSeedMode.ALBUM_ART,
    val customSeedHueDeg: Float = 188f,
    val tintChroma: Float = 0.55f,
    val liquidGlassTintSlider: Float = 0.42f,
    val materialPreset: PrismMaterialPreset = PrismMaterialPreset.NATURAL,
    val capsuleCornerRadiusDp: Float = 24f,
    val solarSunriseHour: Int = 6,
    val solarSunsetHour: Int = 19,
)

@Singleton
class ThemePreferences @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("lw_themeMode")
        val SURFACE_TONE = stringPreferencesKey("lw_prism_surface_tone")
        val ACCENT_COLOR = stringPreferencesKey("lw_accent")
        val ACCENT_LIGHT = stringPreferencesKey("lw_accentLight")
        val ACCENT_MODE = stringPreferencesKey("lw_accentMode")
        val AMOLED = booleanPreferencesKey("lw_amoled")
        val LIQUID_GLASS = booleanPreferencesKey("lw_liquidGlass")
        val PRISM_MONO = booleanPreferencesKey("lw_prism_monochrome")
        val EYE_COMFORT = stringPreferencesKey("lw_prism_eye_comfort")
        val DOT_MATRIX = booleanPreferencesKey("lw_prism_dot_matrix")
        val SEED_MODE = stringPreferencesKey("lw_prism_seed_mode")
        val CUSTOM_HUE = floatPreferencesKey("lw_prism_custom_hue")
        val TINT_CHROMA = floatPreferencesKey("lw_prism_tint_chroma")
        val GLASS_TINT_SLIDER = floatPreferencesKey("lw_prism_glass_tint_slider")
        val MATERIAL_PRESET = stringPreferencesKey("lw_prism_material_preset")
        val CAPSULE_RADIUS_DP = floatPreferencesKey("lw_prism_capsule_radius_dp")
        val SOLAR_SUNRISE = intPreferencesKey("lw_prism_solar_sunrise")
        val SOLAR_SUNSET = intPreferencesKey("lw_prism_solar_sunset")
    }

    val prefs: Flow<ThemePrefs> = dataStore.data
        .recoverPreferences("ThemePreferences")
        .map { p ->
            val rawTone = p.readSafely(Keys.SURFACE_TONE) ?: p.readSafely(Keys.THEME_MODE)
            val tone = PrismSurfaceTone.fromStorage(rawTone)
            val slider = (p.readSafely(Keys.GLASS_TINT_SLIDER) ?: 0.42f).coerceIn(0f, 1f)
            val preset = p.readSafely(Keys.MATERIAL_PRESET)?.let { PrismMaterialPreset.fromId(it) }
                ?: PrismMaterialPreset.fromTintSlider(slider)
            ThemePrefs(
                themeMode = ThemeMode.fromTone(tone),
                surfaceTone = tone,
                accentColor = p.readSafely(Keys.ACCENT_COLOR) ?: "#00D8EE",
                accentLight = p.readSafely(Keys.ACCENT_LIGHT) ?: "#5EEBFF",
                accentMode = AccentMode.fromStorage(p.readSafely(Keys.ACCENT_MODE)),
                amoled = tone == PrismSurfaceTone.OBSIDIAN_OLED || (p.readSafely(Keys.AMOLED) ?: false),
                liquidGlass = p.readSafely(Keys.LIQUID_GLASS) ?: true,
                prismMonochrome = p.readSafely(Keys.PRISM_MONO) ?: false,
                eyeComfortMode = EyeComfortMode.fromStorage(p.readSafely(Keys.EYE_COMFORT)),
                dotMatrixEnabled = p.readSafely(Keys.DOT_MATRIX) ?: false,
                seedMode = PrismSeedMode.fromStorage(p.readSafely(Keys.SEED_MODE)),
                customSeedHueDeg = (p.readSafely(Keys.CUSTOM_HUE) ?: 188f).coerceIn(0f, 360f),
                tintChroma = (p.readSafely(Keys.TINT_CHROMA) ?: 0.55f).coerceIn(0f, 1f),
                liquidGlassTintSlider = slider,
                materialPreset = preset,
                capsuleCornerRadiusDp = (p.readSafely(Keys.CAPSULE_RADIUS_DP) ?: 24f).coerceIn(12f, 36f),
                solarSunriseHour = (p.readSafely(Keys.SOLAR_SUNRISE) ?: 6).coerceIn(0, 12),
                solarSunsetHour = (p.readSafely(Keys.SOLAR_SUNSET) ?: 19).coerceIn(13, 23),
            )
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        val tone = mode.toSurfaceTone()
        setSurfaceTone(tone)
    }

    suspend fun setSurfaceTone(tone: PrismSurfaceTone) {
        dataStore.edit {
            it[Keys.SURFACE_TONE] = tone.storageValue
            it[Keys.THEME_MODE] = ThemeMode.fromTone(tone).storageValue
            it[Keys.AMOLED] = tone == PrismSurfaceTone.OBSIDIAN_OLED
        }
    }

    suspend fun setManualAccent(color: String, light: String) {
        dataStore.edit {
            it[Keys.ACCENT_COLOR] = color
            it[Keys.ACCENT_LIGHT] = light
            it[Keys.ACCENT_MODE] = AccentMode.MANUAL.storageValue
        }
    }

    suspend fun setMode(mode: AccentMode) {
        dataStore.edit { it[Keys.ACCENT_MODE] = mode.storageValue }
    }

    suspend fun setAmoled(enabled: Boolean) {
        dataStore.edit {
            it[Keys.AMOLED] = enabled
            if (enabled) {
                it[Keys.SURFACE_TONE] = PrismSurfaceTone.OBSIDIAN_OLED.storageValue
                it[Keys.THEME_MODE] = ThemeMode.OBSIDIAN_OLED.storageValue
            }
        }
    }

    suspend fun setLiquidGlass(enabled: Boolean) {
        dataStore.edit { it[Keys.LIQUID_GLASS] = enabled }
    }

    suspend fun setPrismMonochrome(enabled: Boolean) {
        dataStore.edit { it[Keys.PRISM_MONO] = enabled }
    }

    suspend fun setEyeComfortMode(mode: EyeComfortMode) {
        dataStore.edit { it[Keys.EYE_COMFORT] = mode.storageValue }
    }

    suspend fun setDotMatrixEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.DOT_MATRIX] = enabled }
    }

    suspend fun setSeedMode(mode: PrismSeedMode) {
        dataStore.edit { it[Keys.SEED_MODE] = mode.storageValue }
    }

    suspend fun setCustomSeedHueDeg(hue: Float) {
        dataStore.edit { it[Keys.CUSTOM_HUE] = hue.coerceIn(0f, 360f) }
    }

    suspend fun setTintChroma(chroma: Float) {
        dataStore.edit { it[Keys.TINT_CHROMA] = chroma.coerceIn(0f, 1f) }
    }

    suspend fun setLiquidGlassTintSlider(value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        val syncedPreset = PrismMaterialPreset.fromTintSlider(clamped)
        dataStore.edit {
            it[Keys.GLASS_TINT_SLIDER] = clamped
            it[Keys.MATERIAL_PRESET] = syncedPreset.id
        }
    }

    suspend fun setMaterialPreset(preset: PrismMaterialPreset) {
        dataStore.edit {
            it[Keys.MATERIAL_PRESET] = preset.id
            it[Keys.GLASS_TINT_SLIDER] = preset.tintSliderValue
        }
    }

    suspend fun setCapsuleCornerRadiusDp(radiusDp: Float) {
        dataStore.edit { it[Keys.CAPSULE_RADIUS_DP] = radiusDp.coerceIn(12f, 36f) }
    }

    suspend fun setSolarHours(sunriseHour: Int, sunsetHour: Int) {
        dataStore.edit {
            it[Keys.SOLAR_SUNRISE] = sunriseHour.coerceIn(0, 12)
            it[Keys.SOLAR_SUNSET] = sunsetHour.coerceIn(13, 23)
        }
    }
}
