package com.lastwave.app.ui.feed

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lastwave.app.ui.theme.fusion.FusionFilterPill
import com.lastwave.app.ui.theme.fusion.FusionGlassCard
import com.lastwave.app.ui.theme.fusion.FusionIconBadge
import com.lastwave.app.ui.theme.fusion.FusionSectionHeader

@Composable
fun HdrQualityPill(
    label: String,
    modifier: Modifier = Modifier,
    isGlass: Boolean = false,
) {
    val bgColors = if (isGlass) {
        listOf(Color(0xFF00E5FF).copy(alpha = 0.25f), Color(0xFF7F52FF).copy(alpha = 0.25f))
    } else {
        listOf(Color(0xFF7F52FF).copy(alpha = 0.25f), Color(0xFFFF2E93).copy(alpha = 0.25f))
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .border(
                1.dp,
                Brush.horizontalGradient(bgColors),
                RoundedCornerShape(8.dp),
            )
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
            ),
            color = if (isGlass) Color(0xFF00E5FF) else MaterialTheme.colorScheme.primary,
        )
    }
}

fun Modifier.hdrArtworkRim(isGlass: Boolean = false): Modifier {
    val borderColors = if (isGlass) {
        listOf(Color(0xFF00E5FF), Color(0xFF7F52FF))
    } else {
        listOf(Color(0xFF7F52FF), Color(0xFFFF2E93))
    }
    return this.border(
        width = 1.dp,
        brush = Brush.linearGradient(borderColors),
        shape = RoundedCornerShape(12.dp),
    )
}

@Composable
fun HdrSectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    FusionSectionHeader(title = title, subtitle = subtitle, modifier = modifier)
}

@Composable
fun HdrCategoryFilterPill(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FusionFilterPill(label = label, isSelected = isSelected, onClick = onClick, modifier = modifier)
}
