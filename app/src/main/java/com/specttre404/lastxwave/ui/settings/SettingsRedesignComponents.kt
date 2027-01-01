package com.specttre404.lastxwave.ui.settings

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import com.specttre404.lastxwave.ui.theme.fusion.LiquidGlassEngine.hazeGlassSurface
import dev.chrisbanes.haze.hazeSource
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.specttre404.lastxwave.ui.theme.fusion.ExpressiveConnectedButtonGroup
import com.specttre404.lastxwave.ui.theme.fusion.ExpressiveTonalCard
import com.specttre404.lastxwave.ui.theme.fusion.FusionIconBadge
import com.specttre404.lastxwave.ui.theme.fusion.LiquidGlassEngine.liquidGlassSurface
import com.specttre404.lastxwave.ui.theme.fusion.liquidGlassChrome

@Composable
fun CleanSectionHeader(
    title: String,
    subtitle: String? = null,
    domain: com.specttre404.lastxwave.ui.theme.fusion.ExpressiveDomain = com.specttre404.lastxwave.ui.theme.fusion.ExpressiveDomain.GENERAL,
    modifier: Modifier = Modifier,
) {
    val titleColor = com.specttre404.lastxwave.ui.theme.fusion.vividDomainColor(domain)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 6.dp, top = 8.dp, bottom = 4.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp,
            ),
            color = titleColor,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun SettingsSegmentedTabBar(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    ExpressiveConnectedButtonGroup(
        items = tabs.mapIndexed { idx, title -> title to (idx == selectedIndex) },
        onSelect = onSelect,
        modifier = modifier.fillMaxWidth(),
    )
}

// Liquid Glass Optics & Refraction Control Card
@Composable
fun LiquidGlassOpticsCard(
    persistedClarity: Float,
    reduceTransparency: Boolean,
    highContrast: Boolean,
    onCommitClarity: (Float) -> Unit,
    onToggleReduceTransparency: (Boolean) -> Unit,
    onToggleHighContrast: (Boolean) -> Unit,
    persistedAccentIntensity: Float = 1.0f,
    onCommitAccentIntensity: (Float) -> Unit = {},
    translucentMaterialStyle: com.specttre404.lastxwave.ui.theme.fusion.TranslucentMaterialStyle = com.specttre404.lastxwave.ui.theme.fusion.TranslucentMaterialStyle.NATURAL,
    onSelectMaterialStyle: (com.specttre404.lastxwave.ui.theme.fusion.TranslucentMaterialStyle) -> Unit = {},
    persistedGlassTintBalance: Float = 0.35f,
    onCommitGlassTintBalance: (Float) -> Unit = {},
    pitchBlackMonochrome: Boolean = false,
    prismReflectionsEnabled: Boolean = true,
    onTogglePrismReflections: (Boolean) -> Unit = {},
    persistedPrismBokehDensity: Float = 0.75f,
    onCommitPrismBokehDensity: (Float) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var isDragging by remember { mutableStateOf(false) }
    var sliderClarity by remember(persistedClarity) { mutableFloatStateOf(persistedClarity) }
    var isIntensityDragging by remember { mutableStateOf(false) }
    var sliderIntensity by remember(persistedAccentIntensity) { mutableFloatStateOf(persistedAccentIntensity) }
    var isTintDragging by remember { mutableStateOf(false) }
    var sliderTintBalance by remember(persistedGlassTintBalance) { mutableFloatStateOf(persistedGlassTintBalance) }
    var isBokehDragging by remember { mutableStateOf(false) }
    var sliderBokehDensity by remember(persistedPrismBokehDensity) { mutableFloatStateOf(persistedPrismBokehDensity) }

    LaunchedEffect(persistedPrismBokehDensity) {
        if (!isBokehDragging) {
            sliderBokehDensity = persistedPrismBokehDensity
        }
    }

    LaunchedEffect(persistedClarity) {
        if (!isDragging) {
            sliderClarity = persistedClarity
        }
    }
    LaunchedEffect(persistedAccentIntensity) {
        if (!isIntensityDragging) {
            sliderIntensity = persistedAccentIntensity
        }
    }
    LaunchedEffect(persistedGlassTintBalance) {
        if (!isTintDragging) {
            sliderTintBalance = persistedGlassTintBalance
        }
    }

    val isDark = com.specttre404.lastxwave.ui.theme.LocalIsDarkTheme.current
    val isPitchBlack = pitchBlackMonochrome && isDark
    val glassControlsEnabled = !reduceTransparency && !isPitchBlack

    ExpressiveTonalCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FusionIconBadge(
                    icon = Icons.Filled.AutoAwesome,
                    isGlass = true,
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Harmonious Prism & Glass Optics", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Tune live Haze 2.3.0 frost, bokeh vibe & 12-bit extended luminance — zero lag, zero fluff", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            val hazeState = dev.chrisbanes.haze.rememberHazeState()
            // Real Live Optical Preview Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .clip(RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center,
            ) {
                val primaryAccent = MaterialTheme.colorScheme.primary
                val secondaryAccent = MaterialTheme.colorScheme.secondary
                val tertiaryAccent = MaterialTheme.colorScheme.tertiary
                val bgBrush = when {
                    isPitchBlack -> com.specttre404.lastxwave.ui.theme.fusion.safeLinearGradient(listOf(Color.Black, Color.Black))
                    reduceTransparency -> com.specttre404.lastxwave.ui.theme.fusion.safeLinearGradient(listOf(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.surfaceContainerHighest))
                    else -> com.specttre404.lastxwave.ui.theme.fusion.safeLinearGradient(
                        listOf(
                            com.specttre404.lastxwave.ui.theme.fusion.HarmoniousPrismMath.boostVividChroma(primaryAccent, sliderIntensity).copy(alpha = if (isDark) 0.56f else 0.34f),
                            com.specttre404.lastxwave.ui.theme.fusion.HarmoniousPrismMath.boostVividChroma(secondaryAccent, sliderIntensity).copy(alpha = if (isDark) 0.44f else 0.26f),
                            com.specttre404.lastxwave.ui.theme.fusion.HarmoniousPrismMath.boostVividChroma(tertiaryAccent, sliderIntensity).copy(alpha = if (isDark) 0.54f else 0.34f),
                        ),
                    )
                }
                // Sibling sampled background layer
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(bgBrush)
                        .hazeSource(state = hazeState),
                )

                val opticsProfile = translucentMaterialStyle.opticsProfile(sliderClarity, sliderTintBalance)
                val previewTextColor = when {
                    reduceTransparency -> MaterialTheme.colorScheme.onSurface
                    isDark || sliderClarity < 0.35f -> Color.White
                    else -> Color(0xFF0F172A)
                }
                val previewTint = if (isDark) Color(0xFF0F172A) else Color(0xFFFFFFFF)
                if (isPitchBlack) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.Black)
                            .border(1.dp, Color.White.copy(alpha = 0.32f), RoundedCornerShape(18.dp))
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "OLED Pure Black · Zero Emission",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = Color.White,
                        )
                    }
                } else {
                    androidx.compose.runtime.CompositionLocalProvider(
                        com.specttre404.lastxwave.ui.theme.fusion.LocalGlassClarity provides sliderClarity,
                        com.specttre404.lastxwave.ui.theme.fusion.LocalGlassTintBalance provides sliderTintBalance,
                        com.specttre404.lastxwave.ui.theme.fusion.LocalAccentIntensity provides sliderIntensity,
                        com.specttre404.lastxwave.ui.theme.fusion.LocalTranslucentMaterialStyle provides translucentMaterialStyle,
                        com.specttre404.lastxwave.ui.theme.fusion.LocalPrismReflectionsEnabled provides prismReflectionsEnabled,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.85f)
                                .height(44.dp)
                                .border(
                                    width = if (highContrast) 1.5.dp else 1.dp,
                                    color = Color.White.copy(alpha = if (prismReflectionsEnabled) (opticsProfile.rimSpecularAlpha * sliderIntensity).coerceIn(0.18f, 1.0f) else 0.14f),
                                    shape = RoundedCornerShape(18.dp),
                                )
                                .hazeGlassSurface(
                                    hazeState = hazeState,
                                    shape = RoundedCornerShape(18.dp),
                                )
                                .liquidGlassChrome(
                                    shape = RoundedCornerShape(18.dp),
                                    enabled = true,
                                    preset = com.specttre404.lastxwave.ui.theme.fusion.LiquidGlassPreset.Card,
                                    backdrop = hazeState,
                                )
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            val clarityLabel = if (!reduceTransparency) {
                                "${translucentMaterialStyle.title} · ${(sliderClarity * 100).toInt()}% Lens"
                            } else {
                                "Solid M3 Deck Active"
                            }
                            Text(
                                clarityLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = previewTextColor,
                            )
                        }
                    }
                }
            }

            // 120Hz Lag-Free Slider
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (reduceTransparency) "Lens Clarity: Solid M3 Active" else "Lens Clarity: ${(sliderClarity * 100).toInt()}% (${when { sliderClarity < 0.35f -> "Heavy Velvet Frost"; sliderClarity >= 0.65f -> "Crystal Optical Lens"; else -> "Balanced Prism Frost" }})",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                )
                Slider(
                    value = sliderClarity,
                    onValueChange = {
                        isDragging = true
                        sliderClarity = it
                    },
                    onValueChangeFinished = {
                        isDragging = false
                        onCommitClarity(sliderClarity)
                    },
                    enabled = glassControlsEnabled,
                    valueRange = 0.0f..1.0f,
                )
            }

            // M3 Expressive Granular Accent Intensity Slider
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Accent Chroma Intensity: ${"%.2f".format(sliderIntensity)}x (${when {
                        sliderIntensity < 0.75f -> "Minimal M3"
                        sliderIntensity > 1.15f -> "Vivid Wide-Gamut Pop"
                        else -> "Balanced Expressive"
                    }})",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                )
                Slider(
                    value = sliderIntensity,
                    onValueChange = {
                        isIntensityDragging = true
                        sliderIntensity = it
                    },
                    onValueChangeFinished = {
                        isIntensityDragging = false
                        onCommitAccentIntensity(sliderIntensity)
                    },
                    valueRange = 0.55f..1.35f,
                )
            }

            // Glass Tint Balance Slider (iOS 27.4 Ultra-Clear <-> Tinted)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Glass Tint Balance: ${(sliderTintBalance * 100).toInt()}% (${if (sliderTintBalance < 0.3f) "Neutral Smoked/Ice" else if (sliderTintBalance > 0.7f) "Deep Prism Tint" else "Balanced Adaptive"})",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                )
                Slider(
                    value = sliderTintBalance,
                    onValueChange = {
                        isTintDragging = true
                        sliderTintBalance = it
                    },
                    onValueChangeFinished = {
                        isTintDragging = false
                        onCommitGlassTintBalance(sliderTintBalance)
                    },
                    enabled = glassControlsEnabled,
                    valueRange = 0.0f..1.0f,
                )
            }

            // Translucent Material Style Selector (OriginOS 7 Realistic / Natural / Soft)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Translucent Material Style: ${translucentMaterialStyle.title}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                )
                val styles = com.specttre404.lastxwave.ui.theme.fusion.TranslucentMaterialStyle.entries
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.4f))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    styles.forEachIndexed { index, styleItem ->
                        val isSelected = styleItem == translucentMaterialStyle
                        val position = when {
                            styles.size == 1 -> com.specttre404.lastxwave.ui.common.SegmentPosition.Single
                            index == 0 -> com.specttre404.lastxwave.ui.common.SegmentPosition.Start
                            index == styles.lastIndex -> com.specttre404.lastxwave.ui.common.SegmentPosition.End
                            else -> com.specttre404.lastxwave.ui.common.SegmentPosition.Middle
                        }
                        val segmentShape = com.specttre404.lastxwave.ui.common.rememberMagneticSegmentShape(
                            selected = isSelected,
                            position = position,
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(segmentShape)
                                .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                .clickable(enabled = glassControlsEnabled) { onSelectMaterialStyle(styleItem) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = styleItem.title,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // 3-Tier Comfort Engineering Preset Chips
                val comfortList = listOf(
                "Solid" to reduceTransparency,
                "Velvet" to (!reduceTransparency && sliderClarity < 0.55f),
                "Crystal" to (!reduceTransparency && sliderClarity >= 0.55f),
            )
            ExpressiveConnectedButtonGroup(
                items = comfortList,
                onSelect = { idx ->
                    when (idx) {
                        0 -> onToggleReduceTransparency(true)
                        1 -> {
                            onToggleReduceTransparency(false)
                            sliderClarity = 0.25f
                            onCommitClarity(0.25f)
                        }
                        2 -> {
                            onToggleReduceTransparency(false)
                            sliderClarity = 0.85f
                            onCommitClarity(0.85f)
                        }
                    }
                },
            )



            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Prism Specular Reflections", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Diagonal glass-drip light sheen & 12-bit edge glints",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = prismReflectionsEnabled,
                    onCheckedChange = onTogglePrismReflections,
                    enabled = glassControlsEnabled,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Bokeh Density: ${(sliderBokehDensity * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                )
                Slider(
                    value = sliderBokehDensity,
                    onValueChange = {
                        isBokehDragging = true
                        sliderBokehDensity = it
                    },
                    onValueChangeFinished = {
                        isBokehDragging = false
                        onCommitPrismBokehDensity(sliderBokehDensity)
                    },
                    enabled = glassControlsEnabled,
                    valueRange = 0.2f..1.0f,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Increase Contrast", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("High-contrast borders & outline tones (WCAG AAA)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = highContrast,
                    onCheckedChange = onToggleHighContrast,
                )
            }
        }
    }
}
