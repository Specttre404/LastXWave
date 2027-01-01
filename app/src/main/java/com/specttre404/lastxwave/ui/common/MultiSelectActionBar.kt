package com.specttre404.lastxwave.ui.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled
import com.specttre404.lastxwave.ui.theme.TabularNumericStyle
import com.specttre404.lastxwave.ui.theme.fusion.rememberPrismCornerShape

/**
 * Reusable floating Harmonious Prism batch action bar for multi-select mode
 * across Playlists, Downloads, and Queue.
 */
@Composable
fun MultiSelectActionBar(
    selectedCount: Int,
    allSelected: Boolean,
    onToggleSelectAll: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    onGhost: (() -> Unit)? = null,
    onStashOffline: (() -> Unit)? = null,
    onMoveToCrate: (() -> Unit)? = null,
    onDedupe: (() -> Unit)? = null,
) {
    val visible = selectedCount > 0
    val view = LocalView.current
    val isPitchBlack = LocalPitchBlackOled.current
    val shape = rememberPrismCornerShape(24.dp)

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
        modifier = modifier,
    ) {
        Surface(
            shape = shape,
            color = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.primaryContainer,
            contentColor = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
            border = BorderStroke(
                1.dp,
                if (isPitchBlack) Color.White.copy(alpha = 0.35f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
            ),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "$selectedCount picked",
                    style = TabularNumericStyle.copy(fontWeight = FontWeight.ExtraBold),
                    modifier = Modifier.padding(end = 6.dp),
                )
                TextButton(onClick = {
                    ExpressiveHaptics.tick(view)
                    onToggleSelectAll()
                }) {
                    Text(if (allSelected) "Unpick All" else "Pick All", fontWeight = FontWeight.SemiBold)
                }
                if (onStashOffline != null) {
                    TextButton(onClick = {
                        ExpressiveHaptics.confirm(view)
                        onStashOffline()
                    }) {
                        Text("Stash", fontWeight = FontWeight.Bold)
                    }
                }
                if (onMoveToCrate != null) {
                    TextButton(onClick = {
                        ExpressiveHaptics.confirm(view)
                        onMoveToCrate()
                    }) {
                        Text("Crate", fontWeight = FontWeight.Bold)
                    }
                }
                if (onDedupe != null) {
                    TextButton(onClick = {
                        ExpressiveHaptics.tick(view)
                        onDedupe()
                    }) {
                        Text("Dedupe", fontWeight = FontWeight.Bold)
                    }
                }
                if (onGhost != null) {
                    TextButton(onClick = {
                        ExpressiveHaptics.confirm(view)
                        onGhost()
                    }) {
                        Text("Ghost", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = {
                    ExpressiveHaptics.tick(view)
                    onClear()
                }) {
                    Text("Lock In")
                }
            }
        }
    }
}
