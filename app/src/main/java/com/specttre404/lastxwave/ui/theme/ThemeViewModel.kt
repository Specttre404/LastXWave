package com.specttre404.lastxwave.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.specttre404.lastxwave.data.local.AccentMode
import com.specttre404.lastxwave.data.local.ThemeMode
import com.specttre404.lastxwave.data.repository.ThemeRepository
import com.specttre404.lastxwave.ui.theme.fusion.EyeComfortMode
import com.specttre404.lastxwave.ui.theme.fusion.PrismMaterialPreset
import com.specttre404.lastxwave.ui.theme.fusion.PrismSeedMode
import com.specttre404.lastxwave.ui.theme.fusion.PrismSurfaceTone
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ThemeViewModel @Inject constructor(
    private val themeRepository: ThemeRepository,
) : ViewModel() {

    val uiState = themeRepository.uiState

    fun setManualAccent(color: Color) = viewModelScope.launch { themeRepository.setManualAccent(color) }
    fun setMode(mode: AccentMode) = viewModelScope.launch { themeRepository.setMode(mode) }
    fun setAmoled(enabled: Boolean) = viewModelScope.launch { themeRepository.setAmoled(enabled) }
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { themeRepository.setThemeMode(mode) }
    fun setSurfaceTone(tone: PrismSurfaceTone) = viewModelScope.launch { themeRepository.setSurfaceTone(tone) }
    fun setPrismMonochrome(enabled: Boolean) = viewModelScope.launch { themeRepository.setPrismMonochrome(enabled) }
    fun setEyeComfortMode(mode: EyeComfortMode) = viewModelScope.launch { themeRepository.setEyeComfortMode(mode) }
    fun setDotMatrixEnabled(enabled: Boolean) = viewModelScope.launch { themeRepository.setDotMatrixEnabled(enabled) }
    fun setSeedMode(mode: PrismSeedMode) = viewModelScope.launch { themeRepository.setSeedMode(mode) }
    fun setCustomSeedHueDeg(hue: Float) = viewModelScope.launch { themeRepository.setCustomSeedHueDeg(hue) }
    fun setTintChroma(chroma: Float) = viewModelScope.launch { themeRepository.setTintChroma(chroma) }
    fun setLiquidGlassTintSlider(value: Float) = viewModelScope.launch { themeRepository.setLiquidGlassTintSlider(value) }
    fun setMaterialPreset(preset: PrismMaterialPreset) = viewModelScope.launch { themeRepository.setMaterialPreset(preset) }
    fun setCapsuleCornerRadiusDp(radiusDp: Float) = viewModelScope.launch { themeRepository.setCapsuleCornerRadiusDp(radiusDp) }
    fun setSolarHours(sunriseHour: Int, sunsetHour: Int) = viewModelScope.launch { themeRepository.setSolarHours(sunriseHour, sunsetHour) }
}
