package com.specttre404.lastxwave.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.CarouselParallaxScrollEffectLayoutInfoProvider
import androidx.compose.material3.carousel.carouselParallaxScrollEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled
import com.specttre404.lastxwave.ui.theme.LocalReducedMotion
import com.specttre404.lastxwave.ui.theme.fusion.coloredAmbientArtworkShadow
import com.specttre404.lastxwave.ui.theme.fusion.rememberPrismCornerShape

data class ParallaxCoverItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val artworkUrl: String?,
)

/**
 * M3 1.6 uncontained carousel parallax cover flow with continuous squircle
 * corners and ambient OLED-safe artwork glow.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrismParallaxCoverFlow(
    items: List<ParallaxCoverItem>,
    onItemClick: (Int, ParallaxCoverItem) -> Unit,
    modifier: Modifier = Modifier,
    cardWidth: Dp = 196.dp,
    cardHeight: Dp = 196.dp,
) {
    if (items.isEmpty()) return
    val listState = rememberLazyListState()
    val layoutInfoProvider = remember(listState) {
        CarouselParallaxScrollEffectLayoutInfoProvider(listState)
    }
    val shape = rememberPrismCornerShape(22.dp)
    val isPitchBlack = LocalPitchBlackOled.current
    val isReducedMotion = LocalReducedMotion.current
    val accent = MaterialTheme.colorScheme.primary
    val border = if (isPitchBlack) {
        BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
    } else {
        BorderStroke(0.75.dp, Color.White.copy(alpha = 0.18f))
    }

    LazyRow(
        state = listState,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
    ) {
        itemsIndexed(
            items = items,
            key = { index, item -> "${item.id}_$index" },
        ) { index, item ->
            Column(
                modifier = Modifier
                    .width(cardWidth)
                    .clickable { onItemClick(index, item) },
            ) {
                Box(
                    modifier = Modifier
                        .width(cardWidth)
                        .height(cardHeight)
                        .coloredAmbientArtworkShadow(color = accent, isPitchBlack = isPitchBlack)
                        .then(
                            if (isReducedMotion) {
                                Modifier.clip(shape)
                            } else {
                                Modifier.carouselParallaxScrollEffect(
                                    index = index,
                                    layoutInfoProvider = layoutInfoProvider,
                                    shape = shape,
                                    border = border,
                                )
                            },
                        ),
                ) {
                    Surface(
                        shape = shape,
                        color = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        ArtworkImage(
                            name = item.title,
                            artist = item.subtitle,
                            embeddedUrl = item.artworkUrl,
                            fallbackIcon = Icons.Filled.Album,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
