package com.lastwave.app.ui.common

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lastwave.app.R
import com.lastwave.app.ui.theme.LocalReducedMotion
import com.lastwave.app.ui.theme.fusion.PrismMotionTokens

/**
 * Unified Harmonious Prism transport icon registry backed by the 7 shared
 * vector drawables (`R.drawable.ic_prism_*`) so Full Player, Mini Player,
 * Notification Player, Lockscreen Player, and the Lyrics Dock render 1:1.
 */
object PrismTransportIcons {
    val playRes: Int = R.drawable.ic_prism_play
    val pauseRes: Int = R.drawable.ic_prism_pause
    val skipNextRes: Int = R.drawable.ic_prism_skip_next
    val skipPreviousRes: Int = R.drawable.ic_prism_skip_previous
    val shuffleRes: Int = R.drawable.ic_prism_shuffle
    val repeatAllRes: Int = R.drawable.ic_prism_repeat_all
    val repeatOneRes: Int = R.drawable.ic_prism_repeat_one
}

@Composable
fun PrismTransportIcon(
    resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    activeDot: Boolean = false,
    activeOutline: Boolean = false,
    dotColor: Color = MaterialTheme.colorScheme.primary,
) {
    val containerMod = if (activeOutline) {
        modifier
            .border(0.75.dp, dotColor.copy(alpha = 0.45f), CircleShape)
            .padding(2.dp)
    } else {
        modifier
    }
    Box(modifier = containerMod, contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                painter = painterResource(resId),
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (activeDot) {
                Spacer(Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(dotColor),
                )
            }
        }
    }
}

@Composable
fun PrismAnimatedPlayPauseIcon(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    iconSize: Dp? = null,
) {
    val reducedMotion = LocalReducedMotion.current
    AnimatedContent(
        targetState = isPlaying,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(tween(80)) togetherWith fadeOut(tween(80))
            } else {
                (fadeIn(tween(110)) + scaleIn(PrismMotionTokens.spatialExpressive(false), initialScale = 0.68f)) togetherWith
                    (fadeOut(tween(90)) + scaleOut(tween(90), targetScale = 0.68f))
            }
        },
        label = "prismPlayPauseMorph",
        modifier = modifier,
    ) { playing ->
        Icon(
            painter = painterResource(if (playing) PrismTransportIcons.pauseRes else PrismTransportIcons.playRes),
            contentDescription = if (playing) "Pause" else "Play",
            tint = tint,
            modifier = if (iconSize != null) Modifier.size(iconSize) else Modifier.fillMaxSize(),
        )
    }
}
