package com.specttre404.lastxwave.ui.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Nightlife
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.specttre404.lastxwave.ui.theme.fusion.expressivePressScale

data class GenreItem(
    val name: String,
    val icon: ImageVector,
    val accentColor: Color,
)

val GENRE_ITEMS = listOf(
    GenreItem("Pop", Icons.Rounded.Mic, Color(0xFFEC4899)),
    GenreItem("Rock", Icons.Rounded.MusicNote, Color(0xFFEF4444)),
    GenreItem("Hip-Hop", Icons.Rounded.Headphones, Color(0xFFA855F7)),
    GenreItem("Lo-Fi", Icons.Rounded.Nightlight, Color(0xFF6366F1)),
    GenreItem("Electronic", Icons.Rounded.Bolt, Color(0xFF06B6D4)),
    GenreItem("Indie", Icons.Rounded.Explore, Color(0xFF10B981)),
    GenreItem("Bollywood", Icons.Rounded.GraphicEq, Color(0xFFF97316)),
    GenreItem("Jazz", Icons.Rounded.Piano, Color(0xFFEAB308)),
    GenreItem("Metal", Icons.Rounded.Movie, Color(0xFF64748B)),
    GenreItem("Classical", Icons.Rounded.AutoAwesome, Color(0xFF8B5CF6)),
    GenreItem("Synthwave", Icons.Rounded.Nightlife, Color(0xFFF43F5E)),
    GenreItem("R&B", Icons.Rounded.MusicNote, Color(0xFFD946EF)),
)

@Composable
fun GenreMoodSection(
    onGenreSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "Explore Genres & Moods",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 12.dp),
        )

        val chunked = GENRE_ITEMS.chunked(2)
        chunked.forEach { pair ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                for (item in pair) {
                    GenreCard(
                        item = item,
                        onClick = { onGenreSelect(item.name) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun GenreCard(
    item: GenreItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isPitchBlack = com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled.current
    val isDark = com.specttre404.lastxwave.ui.theme.LocalIsDarkTheme.current
    val interactionSource = remember { MutableInteractionSource() }

    val containerColor = when {
        isPitchBlack -> Color.Black
        isDark -> Color(0xCC121726)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f)
    }

    val border = when {
        isPitchBlack -> BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
        isDark -> BorderStroke(1.dp, item.accentColor.copy(alpha = 0.30f))
        else -> BorderStroke(1.dp, item.accentColor.copy(alpha = 0.34f))
    }

    val gradientWash = when {
        isPitchBlack -> Color.Transparent
        isDark -> item.accentColor.copy(alpha = 0.26f)
        else -> item.accentColor.copy(alpha = 0.16f)
    }

    val baseInk = if (isPitchBlack || isDark) Color.White else MaterialTheme.colorScheme.onSurface
    val textColor = com.specttre404.lastxwave.ui.theme.ContrastUtils.ensureContrast(
        foreground = baseInk,
        background = if (isPitchBlack) Color.Black else containerColor.copy(alpha = 1f),
        minRatio = 4.5f,
    )
    val iconTint = if (isPitchBlack) {
        Color.White
    } else {
        com.specttre404.lastxwave.ui.theme.ContrastUtils.ensureContrast(
            foreground = item.accentColor,
            background = if (isDark) Color(0xFF121726) else Color(0xFFF1F5F9),
            minRatio = 3.0f,
        )
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = border,
        shadowElevation = if (isPitchBlack) 0.dp else 4.dp,
        interactionSource = interactionSource,
        modifier = modifier
            .height(64.dp)
            .expressivePressScale(interactionSource),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (!isPitchBlack) {
                        Modifier.background(
                            Brush.linearGradient(
                                colors = listOf(gradientWash, Color.Transparent, item.accentColor.copy(alpha = if (isDark) 0.08f else 0.05f)),
                            ),
                        )
                    } else Modifier
                )
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = if (isPitchBlack) Color.White.copy(alpha = 0.16f) else item.accentColor.copy(alpha = 0.20f),
                    modifier = Modifier.size(36.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.name,
                            tint = iconTint,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                )
            }
        }
    }
}
