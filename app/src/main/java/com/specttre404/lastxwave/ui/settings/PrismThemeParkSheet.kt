package com.specttre404.lastxwave.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.specttre404.lastxwave.data.repository.ThemeUiState
import com.specttre404.lastxwave.ui.common.ExpressiveHaptics
import com.specttre404.lastxwave.ui.theme.ThemeViewModel
import com.specttre404.lastxwave.ui.theme.fusion.EyeComfortMode
import com.specttre404.lastxwave.ui.theme.fusion.LocalPrismSurfacePalette
import com.specttre404.lastxwave.ui.theme.fusion.PrismMaterialPreset
import com.specttre404.lastxwave.ui.theme.fusion.PrismSeedMode
import com.specttre404.lastxwave.ui.theme.fusion.PrismSurfaceTone
import com.specttre404.lastxwave.ui.theme.fusion.PrismThemeEngine
import com.specttre404.lastxwave.ui.theme.fusion.prismDotMatrix
import kotlin.math.roundToInt

/**
 * Harmonious Prism 2027 Theme Park Sheet:
 * - 5 Orthogonal Surface Tones (+ local Solar Schedule hours, zero GPS)
 * - 3 Independent Modifiers: Monochrome (chroma=0), Eye-Comfort Warmth (3400K), Dot Matrix
 * - Seed Mode (Album Art Dynamic vs Custom Hue 0-360°), Tint Chroma (0-100%)
 * - Single Continuous Liquid Glass Tint Slider (0-100%) synced with 4-tier OriginOS preset
 * - Capsule Corner Radius (12-36dp)
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun PrismThemeParkSheet(
    themeState: ThemeUiState,
    themeViewModel: ThemeViewModel,
    onDismiss: () -> Unit,
) {
    val palette = LocalPrismSurfacePalette.current
    val view = LocalView.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = palette.s1,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .prismDotMatrix(palette.dotMatrixEnabled, palette.ink),
            ) {
                Text(
                    "Harmonious Prism Theme Park",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.ink,
                )
                Text(
                    "45% Precision / 30% Optical / 25% Motion · 5-state surface engine",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkMuted,
                )
            }

            Text("Surface Tone", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.ink)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PrismSurfaceTone.entries.forEach { tone ->
                    val selected = themeState.surfaceTone == tone
                    FilterChip(
                        selected = selected,
                        onClick = {
                            ExpressiveHaptics.select(view)
                            themeViewModel.setSurfaceTone(tone)
                        },
                        label = { Text(tone.algoLabel, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            if (themeState.surfaceTone == PrismSurfaceTone.SOLAR_SCHEDULE) {
                Surface(shape = RoundedCornerShape(16.dp), color = palette.s2, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "Local Solar Hours (Zero GPS): ${themeState.solarSunriseHour}:00 – ${themeState.solarSunsetHour}:00",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.ink,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text("Sunrise: ${themeState.solarSunriseHour}:00", style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                        Slider(
                            value = themeState.solarSunriseHour.toFloat(),
                            onValueChange = { themeViewModel.setSolarHours(it.roundToInt(), themeState.solarSunsetHour) },
                            valueRange = 4f..10f,
                        )
                        Text("Sunset: ${themeState.solarSunsetHour}:00", style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                        Slider(
                            value = themeState.solarSunsetHour.toFloat(),
                            onValueChange = { themeViewModel.setSolarHours(themeState.solarSunriseHour, it.roundToInt()) },
                            valueRange = 16f..22f,
                        )
                    }
                }
            }

            // 3 Independent Orthogonal Modifiers
            Surface(shape = RoundedCornerShape(18.dp), color = palette.s2, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Monochrome (chroma = 0)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.ink)
                            Text("Achromatic surfaces + inverted primary fills", style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                        }
                        Switch(
                            checked = themeState.prismMonochrome,
                            onCheckedChange = { ExpressiveHaptics.toggle(view); themeViewModel.setPrismMonochrome(it) },
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Dot Matrix Headers", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.ink)
                            Text("Micro-grid strictly on headers & atomic telemetry", style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                        }
                        Switch(
                            checked = themeState.dotMatrixEnabled,
                            onCheckedChange = { ExpressiveHaptics.toggle(view); themeViewModel.setDotMatrixEnabled(it) },
                        )
                    }
                    Text("Eye-Comfort Warmth (Media Exempt)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.ink)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EyeComfortMode.entries.forEach { mode ->
                            FilterChip(
                                selected = themeState.eyeComfortMode == mode,
                                onClick = { ExpressiveHaptics.select(view); themeViewModel.setEyeComfortMode(mode) },
                                label = { Text(mode.algoLabel, style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                }
            }

            // Seed Mode & Hue / Chroma
            Text("Seed Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.ink)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrismSeedMode.entries.forEach { sm ->
                    FilterChip(
                        selected = themeState.seedMode == sm,
                        onClick = { ExpressiveHaptics.select(view); themeViewModel.setSeedMode(sm) },
                        label = { Text(sm.algoLabel, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            if (themeState.seedMode == PrismSeedMode.CUSTOM_HUE) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Custom Seed Hue: ${themeState.customSeedHueDeg.roundToInt()}°", style = MaterialTheme.typography.labelMedium, color = palette.ink)
                    Box(
                        Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(PrismThemeEngine.hslToSrgb(themeState.customSeedHueDeg, 0.80f, 0.55f)),
                    )
                }
                Slider(
                    value = themeState.customSeedHueDeg,
                    onValueChange = { themeViewModel.setCustomSeedHueDeg(it) },
                    valueRange = 0f..360f,
                )
            }

            Text("Tint Chroma: ${(themeState.tintChroma * 100f).roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = palette.ink)
            Slider(
                value = themeState.tintChroma,
                onValueChange = { themeViewModel.setTintChroma(it) },
                valueRange = 0f..1f,
            )

            // Single Continuous Liquid Glass Tint Slider synced with 4-tier OriginOS Preset
            Text(
                "Liquid Glass Tint: ${(themeState.glassTintBalance * 100f).roundToInt()}% (${themeState.materialPreset.algoLabel})",
                style = MaterialTheme.typography.labelMedium,
                color = palette.ink,
            )
            Slider(
                value = themeState.glassTintBalance,
                onValueChange = { themeViewModel.setLiquidGlassTintSlider(it) },
                valueRange = 0f..1f,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrismMaterialPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = themeState.materialPreset == preset,
                        onClick = { ExpressiveHaptics.select(view); themeViewModel.setMaterialPreset(preset) },
                        label = { Text(preset.algoLabel, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            Text("Capsule Corner Radius: ${themeState.capsuleCornerRadiusDp.roundToInt()}dp", style = MaterialTheme.typography.labelMedium, color = palette.ink)
            Slider(
                value = themeState.capsuleCornerRadiusDp,
                onValueChange = { themeViewModel.setCapsuleCornerRadiusDp(it) },
                valueRange = 12f..36f,
            )

            Spacer(Modifier.height(12.dp))
        }
    }
}
