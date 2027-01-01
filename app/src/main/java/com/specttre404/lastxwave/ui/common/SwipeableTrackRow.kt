package com.specttre404.lastxwave.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

import androidx.compose.runtime.staticCompositionLocalOf

data class TrackSwipePrefs(
    val leftAction: TrackSwipeAction = TrackSwipeAction.ADD_TO_QUEUE,
    val rightAction: TrackSwipeAction = TrackSwipeAction.PLAY_NEXT,
)

val LocalTrackSwipePrefs = staticCompositionLocalOf { TrackSwipePrefs() }
val LocalToggleLikeTrack = staticCompositionLocalOf<(com.specttre404.lastxwave.playback.PlayableTrack) -> Unit> { {} }

enum class TrackSwipeAction(val id: String, val label: String) {
    PLAY_NEXT("play_next", "Play Next"),
    ADD_TO_QUEUE("add_to_queue", "Queue Up"),
    TOGGLE_LIKE("toggle_like", "Like Bop"),
    OFF("off", "Off");

    companion object {
        fun fromId(id: String?): TrackSwipeAction =
            entries.firstOrNull { it.id == id } ?: OFF
    }
}

/**
 * Spring-snapping horizontal swipe wrapper for track rows. Never removes the row —
 * fires the configured action with haptic confirmation and snaps smoothly back.
 * Zero drag overhead when both directions are set to [TrackSwipeAction.OFF].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeableTrackRow(
    leftAction: TrackSwipeAction,
    rightAction: TrackSwipeAction,
    onTriggerAction: (TrackSwipeAction) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    if (leftAction == TrackSwipeAction.OFF && rightAction == TrackSwipeAction.OFF) {
        content()
        return
    }

    val view = LocalView.current
    val thresholdPx = with(LocalDensity.current) { 72.dp.toPx() }
    var lastHapticFired by remember { mutableStateOf(false) }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> if (rightAction != TrackSwipeAction.OFF) {
                    ExpressiveHaptics.confirm(view)
                    onTriggerAction(rightAction)
                }
                SwipeToDismissBoxValue.EndToStart -> if (leftAction != TrackSwipeAction.OFF) {
                    ExpressiveHaptics.confirm(view)
                    onTriggerAction(leftAction)
                }
                SwipeToDismissBoxValue.Settled -> Unit
            }
            // Always snap back cleanly without removing the row
            false
        },
        positionalThreshold = { thresholdPx },
    )

    LaunchedEffect(dismissState.targetValue) {
        val armed = dismissState.targetValue != SwipeToDismissBoxValue.Settled
        if (armed && !lastHapticFired) {
            ExpressiveHaptics.tick(view)
            lastHapticFired = true
        } else if (!armed) {
            lastHapticFired = false
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        enableDismissFromStartToEnd = rightAction != TrackSwipeAction.OFF,
        enableDismissFromEndToStart = leftAction != TrackSwipeAction.OFF,
        backgroundContent = {
            val isStart = dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd
            val activeAction = if (isStart) rightAction else leftAction
            val bgColor = when (activeAction) {
                TrackSwipeAction.PLAY_NEXT -> MaterialTheme.colorScheme.primaryContainer
                TrackSwipeAction.ADD_TO_QUEUE -> MaterialTheme.colorScheme.secondaryContainer
                TrackSwipeAction.TOGGLE_LIKE -> MaterialTheme.colorScheme.tertiaryContainer
                TrackSwipeAction.OFF -> Color.Transparent
            }
            val fgColor = when (activeAction) {
                TrackSwipeAction.PLAY_NEXT -> MaterialTheme.colorScheme.onPrimaryContainer
                TrackSwipeAction.ADD_TO_QUEUE -> MaterialTheme.colorScheme.onSecondaryContainer
                TrackSwipeAction.TOGGLE_LIKE -> MaterialTheme.colorScheme.onTertiaryContainer
                TrackSwipeAction.OFF -> Color.Transparent
            }
            val icon = when (activeAction) {
                TrackSwipeAction.PLAY_NEXT -> Icons.Filled.PlayArrow
                TrackSwipeAction.ADD_TO_QUEUE -> Icons.AutoMirrored.Filled.QueueMusic
                TrackSwipeAction.TOGGLE_LIKE -> Icons.Filled.Favorite
                TrackSwipeAction.OFF -> Icons.Filled.PlayArrow
            }
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(bgColor.copy(alpha = 0.90f))
                    .padding(horizontal = 20.dp),
                horizontalArrangement = if (isStart) Arrangement.Start else Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (activeAction != TrackSwipeAction.OFF) {
                    if (isStart) {
                        Icon(icon, contentDescription = activeAction.label, tint = fgColor, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(activeAction.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = fgColor)
                    } else {
                        Text(activeAction.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = fgColor)
                        Spacer(Modifier.width(8.dp))
                        Icon(icon, contentDescription = activeAction.label, tint = fgColor, modifier = Modifier.size(20.dp))
                    }
                }
            }
        },
        content = { content() },
    )
}
