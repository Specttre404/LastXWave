package com.specttre404.lastxwave.ui.common

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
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
import com.specttre404.lastxwave.R
import com.specttre404.lastxwave.ui.theme.LocalReducedMotion
import com.specttre404.lastxwave.ui.theme.fusion.PrismMotionTokens

/**
 * Unified Harmonious Prism 2027 vector icon registry (`24dp` grid, `1.85dp` stroke,
 * rounded caps/joins) shared identically across Full Player, Mini Player,
 * Notification Player, Lockscreen Player, and Lyrics Player.
 */
object PrismTransportIcons {
    val playRes: Int = R.drawable.ic_prism_play
    val pauseRes: Int = R.drawable.ic_prism_pause
    val skipNextRes: Int = R.drawable.ic_prism_skip_next
    val skipPreviousRes: Int = R.drawable.ic_prism_skip_previous
    val shuffleRes: Int = R.drawable.ic_prism_shuffle
    val shuffleOffRes: Int = R.drawable.ic_prism_shuffle_off
    val repeatAllRes: Int = R.drawable.ic_prism_repeat_all
    val repeatOffRes: Int = R.drawable.ic_prism_repeat_off
    val repeatOneRes: Int = R.drawable.ic_prism_repeat_one
    val heartOutlineRes: Int = R.drawable.ic_prism_heart_outline
    val heartFilledRes: Int = R.drawable.ic_prism_heart_filled
    val lyricsRes: Int = R.drawable.ic_prism_lyrics
    val queueRes: Int = R.drawable.ic_prism_queue
    val eqRes: Int = R.drawable.ic_prism_eq
    val sleepTimerRes: Int = R.drawable.ic_prism_sleep_timer
    val outputRes: Int = R.drawable.ic_prism_output
    val shareRes: Int = R.drawable.ic_prism_share
    val moreRes: Int = R.drawable.ic_prism_more
}

@Composable
fun PrismTransportIcon(
    resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    activeDot: Boolean = false,
    @Suppress("UNUSED_PARAMETER") activeOutline: Boolean = false,
    dotColor: Color = MaterialTheme.colorScheme.secondary,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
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
                (fadeIn(tween(110)) + scaleIn(PrismMotionTokens.spatialExpressive(false), initialScale = 0.72f)) togetherWith
                    (fadeOut(tween(80)) + scaleOut(tween(80), targetScale = 0.72f))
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

@Composable
fun PrismAnimatedLikeIcon(
    isLiked: Boolean,
    modifier: Modifier = Modifier,
    activeTint: Color = Color(0xFFFF4D8D),
    inactiveTint: Color = LocalContentColor.current,
) {
    val reducedMotion = LocalReducedMotion.current
    AnimatedContent(
        targetState = isLiked,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(tween(60)) togetherWith fadeOut(tween(60))
            } else {
                (fadeIn(tween(100)) + scaleIn(PrismMotionTokens.spatialExpressive(false), initialScale = 0.62f)) togetherWith
                    (fadeOut(tween(70)) + scaleOut(tween(70), targetScale = 0.75f))
            }
        },
        label = "prismLikePop",
        modifier = modifier,
    ) { liked ->
        Icon(
            painter = painterResource(if (liked) PrismTransportIcons.heartFilledRes else PrismTransportIcons.heartOutlineRes),
            contentDescription = if (liked) "Unlike" else "Like",
            tint = if (liked) activeTint else inactiveTint,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
