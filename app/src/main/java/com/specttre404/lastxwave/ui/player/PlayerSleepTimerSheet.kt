package com.specttre404.lastxwave.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.specttre404.lastxwave.playback.MusicPlayer
import com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled
import com.specttre404.lastxwave.ui.theme.TabularNumericStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SleepTimerModalSheet(
    sleepTimerRemainingMs: Long?,
    sleepTimerFadeOutEnabled: Boolean,
    player: MusicPlayer,
    onToggleSleepFadeOut: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val isPitchBlack = LocalPitchBlackOled.current
    var shakeEnabled by remember { mutableStateOf(player.sleepShakeToExtend) }
    var faceDownEnabled by remember { mutableStateOf(player.pauseOnFaceDownPocket) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Snooze Timer",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                if (sleepTimerRemainingMs != null && sleepTimerRemainingMs > 0L) {
                    val totalSec = sleepTimerRemainingMs / 1000L
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                        Text(
                            "%d:%02d".format(totalSec / 60L, totalSec % 60L),
                            style = TabularNumericStyle,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Soft 10s Fade-Out",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        "Dips the vibe gently before pausing — zero jump-scares",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = sleepTimerFadeOutEnabled, onCheckedChange = onToggleSleepFadeOut)
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Shake to Add +5 Min",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        "Active only while timer ticks — 0% idle drain",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = shakeEnabled,
                    onCheckedChange = {
                        shakeEnabled = it
                        player.setSleepShakeToExtend(it)
                    },
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Face-Down / Pocket Auto-Hush",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        "Flip phone down or pocket it while spinning to pause",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = faceDownEnabled,
                    onCheckedChange = {
                        faceDownEnabled = it
                        player.setPauseOnFaceDownPocket(it)
                    },
                )
            }
            val wheelMinutes = remember { listOf(5, 10, 15, 20, 30, 45, 60, 90, 120) }
            var wheelMinuteIdx by remember { mutableStateOf(4) }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, if (isPitchBlack) Color.White.copy(alpha = 0.28f) else Color.Transparent),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "Sleep Cut Wheel",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface,
                    )
                    com.specttre404.lastxwave.ui.common.PrismWheelPicker(
                        items = wheelMinutes,
                        selectedIndex = wheelMinuteIdx,
                        labelOf = { "$it min" },
                        onSelectedIndexChange = { wheelMinuteIdx = it },
                    )
                    androidx.compose.material3.Button(
                        onClick = {
                            player.setSleepTimerMinutes(wheelMinutes[wheelMinuteIdx])
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = CircleShape,
                    ) {
                        Text("Lock In ${wheelMinutes[wheelMinuteIdx]} min", fontWeight = FontWeight.Bold)
                    }
                }
            }
            val options = listOf(
                "Off" to { player.clearSleepTimer() },
                "End of Current Bop" to { player.setSleepTimerAfterCurrentTrack() },
            )
            options.forEach { (label, action) ->
                Surface(
                    onClick = {
                        action()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, if (isPitchBlack) Color.White.copy(alpha = 0.28f) else Color.Transparent),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp))
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
