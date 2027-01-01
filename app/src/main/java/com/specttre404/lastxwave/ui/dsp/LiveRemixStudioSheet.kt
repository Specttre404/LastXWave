package com.specttre404.lastxwave.ui.dsp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.specttre404.lastxwave.data.dsp.LiveRemixConfig
import com.specttre404.lastxwave.data.dsp.LiveRemixPreset
import com.specttre404.lastxwave.playback.PlayableTrack
import com.specttre404.lastxwave.ui.common.ExpressiveHaptics
import com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled
import com.specttre404.lastxwave.ui.theme.TabularNumericStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveRemixStudioSheet(
    track: PlayableTrack,
    onSavePreset: (trackKey: String, speed: Float, pitchSemitones: Float, volumeTrim: Float) -> Unit,
    onResetPreset: (trackKey: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val view = LocalView.current
    val isPitchBlack = LocalPitchBlackOled.current
    val sheetState = rememberModalBottomSheetState()
    val trackKey = track.videoId ?: "${track.artist}|${track.title}"

    var activeConfig by remember { mutableStateOf(LiveRemixPreset.ORIGINAL) }
    var speedInput by remember { mutableFloatStateOf(activeConfig.speed) }
    var pitchInput by remember { mutableFloatStateOf(activeConfig.pitchSemitones) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        scrimColor = Color.Black.copy(alpha = 0.48f),
        containerColor = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        contentWindowInsets = { WindowInsets(0) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Live Remix Studio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                        Text("${track.title} • ${track.artist}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Text("Curated Studio Presets", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(LiveRemixPreset.PRESETS, key = { it.id }) { preset ->
                    val isSelected = preset.id == activeConfig.id
                    Surface(
                        onClick = {
                            ExpressiveHaptics.tick(view)
                            activeConfig = preset
                            speedInput = preset.speed
                            pitchInput = preset.pitchSemitones
                        },
                        shape = CircleShape,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    ) {
                        Text(
                            text = preset.name,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            Text(
                text = activeConfig.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )

            // Fine-Tuning Controls
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Playback Speed", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text("${"%.2f".format(speedInput)}x", style = TabularNumericStyle.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = speedInput,
                    onValueChange = { speedInput = it },
                    valueRange = 0.70f..1.40f,
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Pitch Shift", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text("${if (pitchInput > 0) "+" else ""}${"%.1f".format(pitchInput)} semitones", style = TabularNumericStyle.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = pitchInput,
                    onValueChange = { pitchInput = it },
                    valueRange = -6.0f..6.0f,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        ExpressiveHaptics.confirm(view)
                        onSavePreset(trackKey, speedInput, pitchInput, 0f)
                        onDismiss()
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Save For This Track", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        ExpressiveHaptics.tick(view)
                        onResetPreset(trackKey)
                        activeConfig = LiveRemixPreset.ORIGINAL
                        speedInput = 1.0f
                        pitchInput = 0.0f
                    },
                    shape = CircleShape,
                    modifier = Modifier.height(48.dp),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Reset", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
