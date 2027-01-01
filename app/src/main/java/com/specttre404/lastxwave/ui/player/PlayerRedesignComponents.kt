package com.specttre404.lastxwave.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.specttre404.lastxwave.playback.PlayableTrack
import com.specttre404.lastxwave.playback.ResolvedStreamTelemetry
import com.specttre404.lastxwave.ui.common.ExpressiveHaptics
import com.specttre404.lastxwave.ui.common.PrismAnimatedLikeIcon
import com.specttre404.lastxwave.ui.common.PrismAnimatedPlayPauseIcon
import com.specttre404.lastxwave.ui.common.PrismTransportIcons
import com.specttre404.lastxwave.ui.feed.HdrQualityPill
import com.specttre404.lastxwave.ui.theme.PlayerArtistStyle
import com.specttre404.lastxwave.ui.theme.PlayerTitleStyle
import com.specttre404.lastxwave.ui.theme.fusion.LocalPrismSurfacePalette
import com.specttre404.lastxwave.ui.theme.fusion.expressivePressScale
import com.specttre404.lastxwave.ui.theme.fusion.rememberExpressiveMorphShape

@Composable
fun PlayerEditorialTopBar(
    telemetry: ResolvedStreamTelemetry,
    isAiGenerated: Boolean,
    onCollapse: () -> Unit,
    onOpenSignalPath: () -> Unit,
    onOpenMoreOptions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPrismSurfacePalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onCollapse) {
            Icon(
                painter = painterResource(PrismTransportIcons.skipPreviousRes),
                contentDescription = "Collapse Player",
                tint = palette.ink,
                modifier = Modifier.size(22.dp),
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clickable { onOpenSignalPath() },
        ) {
            if (isAiGenerated) HdrQualityPill("AI AUDIO", isGlass = true)
            HdrQualityPill(label = telemetry.tier.badge, isGlass = true)
        }
        IconButton(onClick = onOpenMoreOptions) {
            Icon(
                painter = painterResource(PrismTransportIcons.moreRes),
                contentDescription = "More Options",
                tint = palette.ink,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
fun PlayerTrackMetadataRow(
    track: PlayableTrack?,
    isLiked: Boolean,
    onToggleLike: () -> Unit,
    onOpenArtist: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPrismSurfacePalette.current
    val view = LocalView.current
    val likeSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track?.title ?: "No Track Selected",
                style = PlayerTitleStyle.copy(fontSize = 21.sp, lineHeight = 26.sp),
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = track?.artist ?: "Unknown Artist",
                style = PlayerArtistStyle.copy(fontSize = 14.sp),
                color = palette.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable {
                    track?.artist?.let { onOpenArtist(it) }
                },
            )
        }
        Spacer(Modifier.width(12.dp))
        IconButton(
            onClick = {
                ExpressiveHaptics.success(view)
                onToggleLike()
            },
            interactionSource = likeSource,
            modifier = Modifier.size(44.dp).expressivePressScale(likeSource),
        ) {
            PrismAnimatedLikeIcon(
                isLiked = isLiked,
                activeTint = if (palette.monochrome) palette.ink else Color(0xFFFF4D8D),
                inactiveTint = palette.inkMuted,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

@Composable
fun ExpressiveTransportDeck(
    isPlaying: Boolean,
    isShuffle: Boolean,
    repeatMode: Int,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPrismSurfacePalette.current
    val view = LocalView.current
    val playPauseShape = rememberExpressiveMorphShape(isPlaying)
    val shuffleSource = remember { MutableInteractionSource() }
    val prevSource = remember { MutableInteractionSource() }
    val playPauseSource = remember { MutableInteractionSource() }
    val nextSource = remember { MutableInteractionSource() }
    val repeatSource = remember { MutableInteractionSource() }

    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = { ExpressiveHaptics.toggle(view); onToggleShuffle() },
            interactionSource = shuffleSource,
            modifier = Modifier.size(44.dp).expressivePressScale(shuffleSource),
        ) {
            Icon(
                painter = painterResource(if (isShuffle) PrismTransportIcons.shuffleRes else PrismTransportIcons.shuffleOffRes),
                contentDescription = "Shuffle",
                tint = if (isShuffle) palette.accentInk else palette.inkMuted,
                modifier = Modifier.size(22.dp),
            )
        }
        IconButton(
            onClick = { ExpressiveHaptics.detent(view); onPrevious() },
            interactionSource = prevSource,
            modifier = Modifier.size(48.dp).expressivePressScale(prevSource),
        ) {
            Icon(
                painter = painterResource(PrismTransportIcons.skipPreviousRes),
                contentDescription = "Previous",
                tint = palette.ink,
                modifier = Modifier.size(28.dp),
            )
        }
        Surface(
            onClick = { ExpressiveHaptics.select(view); onPlayPause() },
            interactionSource = playPauseSource,
            shape = playPauseShape,
            color = palette.accentFill,
            contentColor = palette.onAccent,
            modifier = Modifier.size(68.dp).expressivePressScale(playPauseSource),
        ) {
            Box(contentAlignment = Alignment.Center) {
                PrismAnimatedPlayPauseIcon(
                    isPlaying = isPlaying,
                    tint = palette.onAccent,
                    iconSize = 34.dp,
                )
            }
        }
        IconButton(
            onClick = { ExpressiveHaptics.detent(view); onNext() },
            interactionSource = nextSource,
            modifier = Modifier.size(48.dp).expressivePressScale(nextSource),
        ) {
            Icon(
                painter = painterResource(PrismTransportIcons.skipNextRes),
                contentDescription = "Next",
                tint = palette.ink,
                modifier = Modifier.size(28.dp),
            )
        }
        IconButton(
            onClick = { ExpressiveHaptics.toggle(view); onCycleRepeat() },
            interactionSource = repeatSource,
            modifier = Modifier.size(44.dp).expressivePressScale(repeatSource),
        ) {
            val res = when (repeatMode) {
                1 -> PrismTransportIcons.repeatOneRes
                2 -> PrismTransportIcons.repeatAllRes
                else -> PrismTransportIcons.repeatOffRes
            }
            Icon(
                painter = painterResource(res),
                contentDescription = "Repeat",
                tint = if (repeatMode != 0) palette.accentInk else palette.inkMuted,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
fun PlayerFloatingActionCapsule(
    onOpenLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenAudioControls: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPrismSurfacePalette.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = palette.s1,
        modifier = modifier.padding(horizontal = 24.dp, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "LYRICS",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = palette.ink,
                modifier = Modifier.clickable { onOpenLyrics() },
            )
            Text(
                "QUEUE",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = palette.ink,
                modifier = Modifier.clickable { onOpenQueue() },
            )
            Text(
                "EQ / DSP",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = palette.accentInk,
                modifier = Modifier.clickable { onOpenAudioControls() },
            )
        }
    }
}
