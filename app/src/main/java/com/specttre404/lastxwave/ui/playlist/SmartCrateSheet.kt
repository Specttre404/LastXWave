package com.specttre404.lastxwave.ui.playlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.specttre404.lastxwave.data.playlist.SmartCrateBuilder
import com.specttre404.lastxwave.data.playlist.SmartCrateCriteria
import com.specttre404.lastxwave.ui.common.ExpressiveHaptics
import com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartCrateSheet(
    onCreateCrate: (title: String, criteria: SmartCrateCriteria) -> Unit,
    onDismiss: () -> Unit,
) {
    val view = LocalView.current
    val isPitchBlack = LocalPitchBlackOled.current
    val sheetState = rememberModalBottomSheetState()

    var crateTitle by remember { mutableStateOf("Chill Night Crate") }
    var unplayedOnly by remember { mutableStateOf(false) }
    var losslessOnly by remember { mutableStateOf(false) }
    var selectedTag by remember { mutableStateOf("Chill") }

    val presetTags = listOf("Chill", "Focus", "Workout", "Late Night", "Acoustic", "Jazz")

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
                    Icon(Icons.Filled.Build, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Deterministic Smart Crate", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                        Text("100% Local • Zero LLMs • Zero AI SDKs", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            OutlinedTextField(
                value = crateTitle,
                onValueChange = { crateTitle = it },
                label = { Text("Crate Playlist Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            )

            Text("Mood & Vibe Preset", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(presetTags) { tag ->
                    val isSel = tag == selectedTag
                    Surface(
                        onClick = { selectedTag = tag },
                        shape = CircleShape,
                        color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    ) {
                        Text(tag, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Unplayed Gems Only", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    Text("Include only unplayed tracks (0 plays)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = unplayedOnly, onCheckedChange = { unplayedOnly = it })
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Lossless FLAC Only", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    Text("Include only 16-bit / 24-bit Hi-Res audio", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = losslessOnly, onCheckedChange = { losslessOnly = it })
            }

            Button(
                onClick = {
                    ExpressiveHaptics.confirm(view)
                    val criteria = SmartCrateCriteria(
                        title = crateTitle.ifBlank { "Smart Crate" },
                        moodOrTagKeywords = setOf(selectedTag),
                        unplayedOnly = unplayedOnly,
                        losslessOnly = losslessOnly,
                        maxTracks = 35,
                    )
                    onCreateCrate(crateTitle.ifBlank { "Smart Crate" }, criteria)
                    onDismiss()
                },
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Build Smart Crate Playlist", fontWeight = FontWeight.Bold)
            }
        }
    }
}
