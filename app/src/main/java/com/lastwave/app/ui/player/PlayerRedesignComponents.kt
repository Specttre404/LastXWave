package com.lastwave.app.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import com.lastwave.app.ui.theme.fusion.expressiveGlassPress
import com.lastwave.app.ui.theme.fusion.expressiveSpringBounce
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lastwave.app.playback.PlayableTrack
import com.lastwave.app.playback.ResolvedStreamTelemetry
import com.lastwave.app.ui.feed.HdrQualityPill
import androidx.compose.material3.TextButton
import com.lastwave.app.ui.theme.fusion.LiquidGlassEngine.liquidGlassSurface
import com.lastwave.app.ui.theme.fusion.LiquidGlassEngine.liquidTouchLens
import com.lastwave.app.ui.theme.fusion.rememberExpressiveMorphShape

@Composable
fun PlayerEditorialTopBar(
    telemetry: ResolvedStreamTelemetry,
    isAiGenerated: Boolean,
    onCollapse: () -> Unit,
    onOpenSignalPath: () -> Unit,
    onOpenMoreOptions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent)))
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onCollapse,
            modifier = Modifier.liquidGlassSurface(CircleShape),
        ) {
            Icon(
                Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Collapse Player",
                tint = Color.White,
                modifier = Modifier.size(28.dp),
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "NOW PLAYING",
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 1.2.sp,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = Color.White.copy(alpha = 0.65f),
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { onOpenSignalPath() },
            ) {
                if (isAiGenerated) {
                    HdrQualityPill("AI AUDIO", isGlass = true)
                }
                HdrQualityPill(
                    label = telemetry.tier.badge,
                    isGlass = true,
                )
            }
        }

        IconButton(
            onClick = onOpenMoreOptions,
            modifier = Modifier.liquidGlassSurface(CircleShape),
        ) {
            Icon(
                Icons.Default.MoreVert,
                contentDescription = "More Options",
                tint = Color.White,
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
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track?.title ?: "No Track Selected",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp,
                ),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = track?.artist ?: "Unknown Artist",
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                color = Color.White.copy(alpha = 0.75f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable {
                    track?.artist?.let { onOpenArtist(it) }
                },
            )
        }
        Spacer(Modifier.width(12.dp))
        IconButton(
            onClick = onToggleLike,
            modifier = Modifier.liquidTouchLens(),
        ) {
            Icon(
                imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = if (isLiked) "Unlike" else "Like",
                tint = if (isLiked) Color(0xFFFF2E93) else Color.White.copy(alpha = 0.75f),
                modifier = Modifier.size(28.dp),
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
    val playPauseShape = rememberExpressiveMorphShape(isPlaying)
    val shuffleSource = remember { MutableInteractionSource() }
    val prevSource = remember { MutableInteractionSource() }
    val playPauseSource = remember { MutableInteractionSource() }
    val nextSource = remember { MutableInteractionSource() }
    val repeatSource = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onToggleShuffle,
            interactionSource = shuffleSource,
            modifier = Modifier.expressiveGlassPress(shuffleSource),
        ) {
            Icon(
                Icons.Rounded.Shuffle,
                contentDescription = "Shuffle",
                tint = if (isShuffle) Color(0xFF00E5FF) else Color.White.copy(alpha = 0.50f),
                modifier = Modifier.size(22.dp),
            )
        }

        IconButton(
            onClick = onPrevious,
            interactionSource = prevSource,
            modifier = Modifier.expressiveGlassPress(prevSource),
        ) {
            Icon(
                Icons.Rounded.SkipPrevious,
                contentDescription = "Previous",
                tint = Color.White,
                modifier = Modifier.size(32.dp),
            )
        }

        Surface(
            onClick = onPlayPause,
            interactionSource = playPauseSource,
            shape = playPauseShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier
                .size(68.dp)
                .expressiveSpringBounce(isPlaying)
                .expressiveGlassPress(playPauseSource),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(36.dp),
                )
            }
        }

        IconButton(
            onClick = onNext,
            interactionSource = nextSource,
            modifier = Modifier.expressiveGlassPress(nextSource),
        ) {
            Icon(
                Icons.Rounded.SkipNext,
                contentDescription = "Next",
                tint = Color.White,
                modifier = Modifier.size(32.dp),
            )
        }

        IconButton(
            onClick = onCycleRepeat,
            interactionSource = repeatSource,
            modifier = Modifier.expressiveGlassPress(repeatSource),
        ) {
            Icon(
                imageVector = if (repeatMode == 1) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                contentDescription = "Repeat",
                tint = if (repeatMode != 0) Color(0xFF00E5FF) else Color.White.copy(alpha = 0.50f),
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
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = Color.Transparent,
        modifier = modifier
            .padding(horizontal = 24.dp, vertical = 8.dp)
            .liquidGlassSurface(RoundedCornerShape(28.dp)),
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onOpenLyrics) {
                Text("LYRICS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color.White)
            }
            TextButton(onClick = onOpenQueue) {
                Text("QUEUE", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color.White)
            }
            TextButton(onClick = onOpenAudioControls) {
                Text("AUDIO LAB", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF00E5FF))
            }
        }
    }
}
