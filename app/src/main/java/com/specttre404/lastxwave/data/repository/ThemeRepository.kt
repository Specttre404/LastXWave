package com.specttre404.lastxwave.data.repository

import android.app.WallpaperManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import com.specttre404.lastxwave.data.artwork.ArtworkNormalizer
import com.specttre404.lastxwave.data.artwork.ArtworkRepository
import com.specttre404.lastxwave.data.local.AccentMode
import com.specttre404.lastxwave.data.local.MiscSettings
import com.specttre404.lastxwave.data.local.SettingsPreferences
import com.specttre404.lastxwave.data.local.ThemeMode
import com.specttre404.lastxwave.data.local.ThemePreferences
import com.specttre404.lastxwave.data.local.ThemePrefs
import com.specttre404.lastxwave.ui.theme.fusion.EyeComfortMode
import com.specttre404.lastxwave.ui.theme.fusion.PrismMaterialPreset
import com.specttre404.lastxwave.ui.theme.fusion.PrismSeedMode
import com.specttre404.lastxwave.ui.theme.fusion.PrismSurfacePalette
import com.specttre404.lastxwave.ui.theme.fusion.PrismSurfaceTone
import com.specttre404.lastxwave.ui.theme.fusion.PrismThemeEngine
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

data class ThemeUiState(
    val darkColorScheme: ColorScheme,
    val lightColorScheme: ColorScheme,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val surfaceTone: PrismSurfaceTone = PrismSurfaceTone.SYSTEM,
    val colorScheme: ColorScheme,
    val amoled: Boolean,
    val mode: AccentMode,
    val accentColorHex: String,
    val useCustomFont: Boolean = true,
    val liquidGlass: Boolean = true,
    val glassClarity: Float = 0.45f,
    val reduceTransparency: Boolean = false,
    val highContrastEnabled: Boolean = false,
    val translucentMaterialStyle: com.specttre404.lastxwave.ui.theme.fusion.TranslucentMaterialStyle = com.specttre404.lastxwave.ui.theme.fusion.TranslucentMaterialStyle.NATURAL,
    val glassTintBalance: Float = 0.42f,
    val pitchBlackMonochrome: Boolean = false,
    val prismMonochrome: Boolean = false,
    val eyeComfortMode: EyeComfortMode = EyeComfortMode.OFF,
    val dotMatrixEnabled: Boolean = false,
    val seedMode: PrismSeedMode = PrismSeedMode.ALBUM_ART,
    val customSeedHueDeg: Float = 188f,
    val tintChroma: Float = 0.55f,
    val materialPreset: PrismMaterialPreset = PrismMaterialPreset.NATURAL,
    val capsuleCornerRadiusDp: Float = 24f,
    val solarSunriseHour: Int = 6,
    val solarSunsetHour: Int = 19,
    val darkPalette: PrismSurfacePalette = PrismThemeEngine.buildPalette(
        tone = PrismSurfaceTone.TINTED_CHARCOAL,
        systemIsDark = true,
        seedHueDeg = 188f,
    ),
    val lightPalette: PrismSurfacePalette = PrismThemeEngine.buildPalette(
        tone = PrismSurfaceTone.TINTED_LIGHT,
        systemIsDark = false,
        seedHueDeg = 188f,
    ),
    val uiScaleFactor: Float = 1.0f,
    val glassPerformanceMode: com.specttre404.lastxwave.ui.theme.fusion.GlassPerformanceMode = com.specttre404.lastxwave.ui.theme.fusion.GlassPerformanceMode.BALANCED,
    val prismCornerScale: com.specttre404.lastxwave.ui.theme.fusion.PrismCornerScale = com.specttre404.lastxwave.ui.theme.fusion.PrismCornerScale.BALANCED,
    val uiDensityMode: com.specttre404.lastxwave.ui.theme.fusion.UiDensityMode = com.specttre404.lastxwave.ui.theme.fusion.UiDensityMode.COZY,
    val symbioteSpeedStyle: com.specttre404.lastxwave.ui.theme.fusion.SymbioteSpeedStyle = com.specttre404.lastxwave.ui.theme.fusion.SymbioteSpeedStyle.CINEMATIC,
    val codecPillStyle: com.specttre404.lastxwave.ui.theme.fusion.CodecPillStyle = com.specttre404.lastxwave.ui.theme.fusion.CodecPillStyle.FULL,
    val hideMiniPlayerOnScrollDown: Boolean = false,
    val customAccentColorArgb: Long = 0L,
    val accentIntensity: Float = 1.0f,
    val selectedFontFamily: com.specttre404.lastxwave.ui.theme.AppFontFamily = com.specttre404.lastxwave.ui.theme.AppFontFamily.GOOGLE_SANS_FLEX,
)

@Singleton
class ThemeRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val themePreferences: ThemePreferences,
    private val settingsPreferences: SettingsPreferences,
    private val paletteExtractor: NowPlayingPaletteExtractor,
    private val artworkRepository: ArtworkRepository,
    private val homeRepository: HomeRepository,
    private val applicationScope: CoroutineScope,
) {
    private val dynamicHex = MutableStateFlow<String?>(null)
    private val nowPlayingTrackKey = MutableStateFlow<String?>(null)
    private val nowPlayingHex = MutableStateFlow<String?>(null)

    init {
        applicationScope.launch {
            combine(nowPlayingTrackKey, artworkRepository.resolved) { key, resolvedMap ->
                key?.let { resolvedMap[it] }
            }.distinctUntilChanged().collect { url ->
                nowPlayingHex.value = if (url.isNullOrBlank()) null else {
                    try {
                        paletteExtractor.extractAccentHex(url)
                    } catch (cancellation: CancellationException) {
                        throw cancellation
                    } catch (error: Exception) {
                        android.util.Log.w("ThemeRepository", "Artwork accent unavailable", error)
                        null
                    } catch (error: LinkageError) {
                        android.util.Log.w("ThemeRepository", "Artwork accent unsupported", error)
                        null
                    }
                }
            }
        }

        applicationScope.launch {
            if (themePreferences.prefs.first().accentMode == AccentMode.DYNAMIC) {
                refreshWallpaperAccent()
            }
        }

        try {
            WallpaperManager.getInstance(context).addOnColorsChangedListener(
                { _, which ->
                    if (which and WallpaperManager.FLAG_SYSTEM != 0) refreshWallpaperAccent()
                },
                Handler(Looper.getMainLooper()),
            )
        } catch (_: Exception) {
        } catch (_: LinkageError) {
        }
    }

    private fun getSystemWallpaperColorHex(): String? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return runCatching {
                androidx.compose.material3.dynamicDarkColorScheme(context).primary.toHex()
            }.getOrNull()
        }
        return runCatching {
            val colors = WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
            colors?.primaryColor?.let {
                "#%02X%02X%02X".format((it.red() * 255).toInt(), (it.green() * 255).toInt(), (it.blue() * 255).toInt())
            }
        }.getOrNull()
    }

    val uiState: StateFlow<ThemeUiState> = combine(
        themePreferences.prefs,
        dynamicHex,
        nowPlayingHex,
        settingsPreferences.settings,
    ) { prefs: ThemePrefs, dynamic: String?, nowPlaying: String?, misc: MiscSettings ->
        val customHex = if (misc.customAccentColorArgb != 0L) {
            "#%06X".format(misc.customAccentColorArgb.toInt() and 0xFFFFFF)
        } else null
        val seedHex = when {
            prefs.seedMode == PrismSeedMode.CUSTOM_HUE -> PrismThemeEngine.hexFromHue(prefs.customSeedHueDeg)
            customHex != null -> customHex
            !nowPlaying.isNullOrBlank() && (misc.dynamicNowPlayingEnabled || prefs.seedMode == PrismSeedMode.ALBUM_ART) -> nowPlaying
            prefs.accentMode == AccentMode.DYNAMIC && !dynamic.isNullOrBlank() -> dynamic
            else -> prefs.accentColor.takeIf { it.startsWith("#") } ?: "#00D8EE"
        }
        val seedHueDeg = if (prefs.seedMode == PrismSeedMode.CUSTOM_HUE) {
            prefs.customSeedHueDeg
        } else {
            PrismThemeEngine.hueFromHex(seedHex, prefs.customSeedHueDeg)
        }
        val effectiveMono = prefs.prismMonochrome || prefs.accentMode == AccentMode.MONOCHROME
        val effectiveOled = prefs.surfaceTone == PrismSurfaceTone.OBSIDIAN_OLED || misc.pitchBlackMonochrome
        val darkTone = if (effectiveOled) PrismSurfaceTone.OBSIDIAN_OLED else PrismSurfaceTone.TINTED_CHARCOAL
        val darkPalette = PrismThemeEngine.buildPalette(
            tone = darkTone,
            systemIsDark = true,
            seedHueDeg = seedHueDeg,
            tintChroma = prefs.tintChroma,
            monochrome = effectiveMono,
            eyeComfortMode = prefs.eyeComfortMode,
            dotMatrixEnabled = prefs.dotMatrixEnabled,
            sunriseHour = prefs.solarSunriseHour,
            sunsetHour = prefs.solarSunsetHour,
        )
        val lightPalette = PrismThemeEngine.buildPalette(
            tone = PrismSurfaceTone.TINTED_LIGHT,
            systemIsDark = false,
            seedHueDeg = seedHueDeg,
            tintChroma = prefs.tintChroma,
            monochrome = effectiveMono,
            eyeComfortMode = prefs.eyeComfortMode,
            dotMatrixEnabled = prefs.dotMatrixEnabled,
            sunriseHour = prefs.solarSunriseHour,
            sunsetHour = prefs.solarSunsetHour,
        )
        val darkScheme = PrismThemeEngine.toColorScheme(darkPalette)
        val lightScheme = PrismThemeEngine.toColorScheme(lightPalette)

        ThemeUiState(
            darkColorScheme = darkScheme,
            lightColorScheme = lightScheme,
            themeMode = prefs.themeMode,
            surfaceTone = if (effectiveOled) PrismSurfaceTone.OBSIDIAN_OLED else prefs.surfaceTone,
            colorScheme = darkScheme,
            amoled = effectiveOled,
            mode = prefs.accentMode,
            accentColorHex = seedHex,
            useCustomFont = misc.useCustomFont,
            liquidGlass = true,
            glassClarity = misc.glassClarity,
            reduceTransparency = misc.reduceTransparency,
            highContrastEnabled = misc.highContrastEnabled,
            translucentMaterialStyle = misc.translucentMaterialStyle,
            glassTintBalance = prefs.liquidGlassTintSlider,
            pitchBlackMonochrome = effectiveOled,
            prismMonochrome = effectiveMono,
            eyeComfortMode = prefs.eyeComfortMode,
            dotMatrixEnabled = prefs.dotMatrixEnabled,
            seedMode = prefs.seedMode,
            customSeedHueDeg = prefs.customSeedHueDeg,
            tintChroma = prefs.tintChroma,
            materialPreset = prefs.materialPreset,
            capsuleCornerRadiusDp = prefs.capsuleCornerRadiusDp,
            solarSunriseHour = prefs.solarSunriseHour,
            solarSunsetHour = prefs.solarSunsetHour,
            darkPalette = darkPalette,
            lightPalette = lightPalette,
            uiScaleFactor = misc.uiScaleFactor,
            glassPerformanceMode = com.specttre404.lastxwave.ui.theme.fusion.GlassPerformanceMode.fromId(misc.glassPerformanceMode),
            prismCornerScale = com.specttre404.lastxwave.ui.theme.fusion.PrismCornerScale.fromId(misc.prismCornerScale),
            uiDensityMode = com.specttre404.lastxwave.ui.theme.fusion.UiDensityMode.fromId(misc.uiDensityMode),
            symbioteSpeedStyle = com.specttre404.lastxwave.ui.theme.fusion.SymbioteSpeedStyle.fromId(misc.symbioteSpeedStyle),
            codecPillStyle = com.specttre404.lastxwave.ui.theme.fusion.CodecPillStyle.fromId(misc.codecPillStyle),
            hideMiniPlayerOnScrollDown = misc.hideMiniPlayerOnScrollDown,
            customAccentColorArgb = misc.customAccentColorArgb,
            accentIntensity = misc.accentIntensity,
            selectedFontFamily = com.specttre404.lastxwave.ui.theme.AppFontFamily.fromId(misc.selectedFontFamily),
        )
    }.stateIn(
        applicationScope,
        SharingStarted.Eagerly,
        run {
            val dp = PrismThemeEngine.buildPalette(PrismSurfaceTone.TINTED_CHARCOAL, true, 188f)
            val lp = PrismThemeEngine.buildPalette(PrismSurfaceTone.TINTED_LIGHT, false, 188f)
            val ds = PrismThemeEngine.toColorScheme(dp)
            val ls = PrismThemeEngine.toColorScheme(lp)
            ThemeUiState(
                darkColorScheme = ds,
                lightColorScheme = ls,
                themeMode = ThemeMode.SYSTEM,
                surfaceTone = PrismSurfaceTone.SYSTEM,
                colorScheme = ds,
                amoled = false,
                mode = AccentMode.MANUAL,
                accentColorHex = "#00D8EE",
                darkPalette = dp,
                lightPalette = lp,
            )
        },
    )

    suspend fun setThemeMode(mode: ThemeMode) = themePreferences.setThemeMode(mode)
    suspend fun setSurfaceTone(tone: PrismSurfaceTone) {
        themePreferences.setSurfaceTone(tone)
        settingsPreferences.setPitchBlackMonochrome(tone == PrismSurfaceTone.OBSIDIAN_OLED)
    }
    suspend fun setPrismMonochrome(enabled: Boolean) = themePreferences.setPrismMonochrome(enabled)
    suspend fun setEyeComfortMode(mode: EyeComfortMode) = themePreferences.setEyeComfortMode(mode)
    suspend fun setDotMatrixEnabled(enabled: Boolean) = themePreferences.setDotMatrixEnabled(enabled)
    suspend fun setSeedMode(mode: PrismSeedMode) = themePreferences.setSeedMode(mode)
    suspend fun setCustomSeedHueDeg(hue: Float) = themePreferences.setCustomSeedHueDeg(hue)
    suspend fun setTintChroma(chroma: Float) = themePreferences.setTintChroma(chroma)
    suspend fun setLiquidGlassTintSlider(value: Float) = themePreferences.setLiquidGlassTintSlider(value)
    suspend fun setMaterialPreset(preset: PrismMaterialPreset) = themePreferences.setMaterialPreset(preset)
    suspend fun setCapsuleCornerRadiusDp(radiusDp: Float) = themePreferences.setCapsuleCornerRadiusDp(radiusDp)
    suspend fun setSolarHours(sunriseHour: Int, sunsetHour: Int) = themePreferences.setSolarHours(sunriseHour, sunsetHour)

    suspend fun setManualAccent(color: Color) {
        val hex = color.toHex()
        themePreferences.setManualAccent(hex, hex)
    }

    suspend fun setMode(mode: AccentMode) {
        if (mode == AccentMode.DYNAMIC) refreshWallpaperAccent()
        themePreferences.setMode(mode)
    }

    suspend fun setAmoled(enabled: Boolean) = themePreferences.setAmoled(enabled)
    suspend fun setLiquidGlass(enabled: Boolean) = themePreferences.setLiquidGlass(enabled)

    suspend fun setDynamicNowPlaying(enabled: Boolean) {
        settingsPreferences.setDynamicNowPlaying(enabled)
        if (enabled) refreshNowPlayingImmediately()
    }

    private suspend fun refreshNowPlayingImmediately() {
        runCatching {
            val page = homeRepository.fetchRecentTracks(page = 1, limit = 1).getOrNull()
            val track = page?.nowPlaying
            updateNowPlayingArtwork(track?.name, track?.artist?.displayName)
        }
    }

    fun refreshWallpaperAccent() {
        dynamicHex.value = getSystemWallpaperColorHex()
    }

    fun updateNowPlayingArtwork(trackName: String?, artistName: String?) {
        if (trackName.isNullOrBlank() || artistName.isNullOrBlank()) {
            nowPlayingTrackKey.value = null
            return
        }
        val key = ArtworkNormalizer.cacheKey(trackName, artistName)
        if (key == nowPlayingTrackKey.value) return
        nowPlayingTrackKey.value = key
        applicationScope.launch {
            try {
                artworkRepository.resolve(trackName, artistName)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
            } catch (_: LinkageError) {
            }
        }
    }

    private fun Color.toHex(): String = "#%02X%02X%02X".format(
        (red * 255).toInt(), (green * 255).toInt(), (blue * 255).toInt(),
    )
}
