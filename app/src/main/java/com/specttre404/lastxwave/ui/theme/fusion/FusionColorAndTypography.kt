package com.specttre404.lastxwave.ui.theme.fusion

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.specttre404.lastxwave.ui.theme.LocalIsDarkTheme

object FusionPalette {
    val HdrCanvasDark = Color(0xFF05070D)
    val HdrGlassElevatedDark = Color(0xFF0D121F)
    val HdrCardInteractiveDark = Color(0xFF151D30)
    val AmoledBlack = Color(0xFF000000)

    val FrostedCanvasLight = Color(0xFFF5F7FB)
    val FrostedGlassLight = Color(0xFFFFFFFF)

    val ExpressiveViolet = Color(0xFF7F52FF)
    val LiquidCyan = Color(0xFF00E5FF)
    val ExpressiveMagenta = Color(0xFFFF2E93)

    val SuccessDark = Color(0xFF34D399)
    val SuccessLight = Color(0xFF059669)
    val WarningDark = Color(0xFFFBBF24)
    val WarningLight = Color(0xFFD97706)
    val ErrorDark = Color(0xFFF87171)
    val ErrorLight = Color(0xFFDC2626)
    val InfoDark = Color(0xFF38BDF8)
    val InfoLight = Color(0xFF0284C7)
    val CobaltDark = Color(0xFF818CF8)
    val CobaltLight = Color(0xFF3B5BDB)
    val VioletDark = Color(0xFFC084FC)
    val VioletLight = Color(0xFF7C3AED)
}

enum class ExpressiveDomain {
    GENERAL,
    AUDIO,
    APPEARANCE,
    SYSTEM,
    POWER_TWEAKS,
}

@Composable
fun semanticColor(dark: Color, light: Color): Color =
    if (LocalIsDarkTheme.current) dark else light

@Composable
fun vividDomainColor(domain: ExpressiveDomain): Color = when (domain) {
    ExpressiveDomain.GENERAL -> semanticColor(FusionPalette.CobaltDark, FusionPalette.CobaltLight)
    ExpressiveDomain.AUDIO -> semanticColor(FusionPalette.InfoDark, FusionPalette.InfoLight)
    ExpressiveDomain.APPEARANCE -> semanticColor(FusionPalette.VioletDark, FusionPalette.VioletLight)
    ExpressiveDomain.SYSTEM -> semanticColor(FusionPalette.SuccessDark, FusionPalette.SuccessLight)
    ExpressiveDomain.POWER_TWEAKS -> semanticColor(FusionPalette.WarningDark, FusionPalette.WarningLight)
}

@Composable
fun FusionIconBadge(
    icon: ImageVector,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    isGlass: Boolean = false,
) {
    val bgColors = if (isGlass) {
        listOf(FusionPalette.LiquidCyan.copy(alpha = 0.20f), FusionPalette.ExpressiveViolet.copy(alpha = 0.15f))
    } else {
        listOf(FusionPalette.ExpressiveViolet.copy(alpha = 0.25f), FusionPalette.ExpressiveMagenta.copy(alpha = 0.20f))
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(bgColors))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.40f), Color.White.copy(alpha = 0.05f)),
                ),
                shape = CircleShape,
            )
            .padding(4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isGlass) FusionPalette.LiquidCyan else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(iconSize),
        )
    }
}
