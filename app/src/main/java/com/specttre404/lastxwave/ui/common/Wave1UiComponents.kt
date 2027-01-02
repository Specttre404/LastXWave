@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.specttre404.lastxwave.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.specttre404.lastxwave.data.generate.FlowTunerState
import com.specttre404.lastxwave.data.generate.MoodActivityPill
import com.specttre404.lastxwave.data.generate.QueueTuningChip
import com.specttre404.lastxwave.data.generate.TasteScoreBreakdown
import com.specttre404.lastxwave.data.local.CatalogVariant
import com.specttre404.lastxwave.data.stats.LedgerWindow
import com.specttre404.lastxwave.data.stats.SignalLedgerSummary
import com.specttre404.lastxwave.security.GhostSessionPolicy
import com.specttre404.lastxwave.ui.theme.TabularNumericStyle
import com.specttre404.lastxwave.ui.theme.fusion.LiquidGlassPreset
import com.specttre404.lastxwave.ui.theme.fusion.LocalLiquidGlass
import com.specttre404.lastxwave.ui.theme.fusion.LocalLiquidGlassOverlayBackdrop
import com.specttre404.lastxwave.ui.theme.fusion.LocalPrismSurfacePalette
import com.specttre404.lastxwave.ui.theme.fusion.liquidGlassChrome

private val FLOW_GENRE_OPTIONS = listOf("Electronic", "Indie", "Hip-Hop", "Rock", "Pop", "Ambient", "Jazz", "Classical")

@Composable
fun MoodActivityPillStrip(
    selectedMood: MoodActivityPill?,
    onSelectMood: (MoodActivityPill?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isGhost by GhostSessionPolicy.isGhostModeActive.collectAsStateWithLifecycle()
    val palette = LocalPrismSurfacePalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isGhost) {
            Surface(
                shape = CircleShape,
                color = palette.accentFill,
                contentColor = palette.onAccent,
            ) {
                Text(
                    text = "GHOST",
                    style = TabularNumericStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 0.8.sp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
        MoodActivityPill.entries.forEach { pill ->
            val selected = selectedMood == pill
            FilterChip(
                selected = selected,
                onClick = { onSelectMood(if (selected) null else pill) },
                label = { Text(pill.label, style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false) },
            )
        }
    }
}

@Composable
fun QueueTuningChipsRow(
    activeChip: QueueTuningChip?,
    onSelectChip: (QueueTuningChip) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        QueueTuningChip.entries.forEach { chip ->
            FilterChip(
                selected = activeChip == chip,
                onClick = { onSelectChip(chip) },
                label = { Text(chip.label, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
            )
        }
    }
}

@Composable
fun CatalogVariantFilterRow(
    selectedVariants: Set<CatalogVariant>,
    onToggleVariant: (CatalogVariant) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        CatalogVariant.entries.forEach { variant ->
            FilterChip(
                selected = variant in selectedVariants,
                onClick = { onToggleVariant(variant) },
                label = { Text(variant.label, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
            )
        }
    }
}

@Composable
fun FlowTunerSheet(
    state: FlowTunerState,
    onUpdate: (FlowTunerState) -> Unit,
    onApply: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier.liquidGlassChrome(
            RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            LocalLiquidGlass.current,
            LiquidGlassPreset.ContextMenu,
            LocalLiquidGlassOverlayBackdrop.current,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Flow Tuner", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Deterministic local re-ranking — zero server profiling", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Text("Active Genres", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FLOW_GENRE_OPTIONS.forEach { genre ->
                    val on = genre in state.activeGenres
                    FilterChip(
                        selected = on,
                        onClick = {
                            val next = if (on) state.activeGenres - genre else state.activeGenres + genre
                            onUpdate(state.copy(activeGenres = next))
                        },
                        label = { Text(genre, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            Text("BPM Range: ${state.minBpm} – ${state.maxBpm} BPM", style = TabularNumericStyle.copy(fontWeight = FontWeight.Bold))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Slider(
                    value = state.minBpm.toFloat(),
                    onValueChange = { next -> onUpdate(state.copy(minBpm = next.toInt().coerceIn(40, state.maxBpm - 10))) },
                    valueRange = 40f..180f,
                    modifier = Modifier.weight(1f),
                )
                Slider(
                    value = state.maxBpm.toFloat(),
                    onValueChange = { next -> onUpdate(state.copy(maxBpm = next.toInt().coerceIn(state.minBpm + 10, 220))) },
                    valueRange = 60f..220f,
                    modifier = Modifier.weight(1f),
                )
            }

            Text(
                "Familiarity ↔ Discovery: ${(state.discoveryBalance * 100).toInt()}% Discovery",
                style = TabularNumericStyle.copy(fontWeight = FontWeight.Bold),
            )
            Slider(
                value = state.discoveryBalance,
                onValueChange = { onUpdate(state.copy(discoveryBalance = it.coerceIn(0f, 1f))) },
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Include Unofficial Variants", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Text("Live sets, remixes, covers & bootlegs", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = state.includeUnofficial, onCheckedChange = { onUpdate(state.copy(includeUnofficial = it)) })
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Close") }
                Button(onClick = { onApply(); onDismiss() }, modifier = Modifier.weight(1f)) { Text("Re-Rank Now") }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
fun SignalLedgerRecapSheet(
    summary: SignalLedgerSummary,
    onSelectWindow: (LedgerWindow) -> Unit,
    onExportJson: () -> Unit,
    onOpenRecapCard: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalPrismSurfacePalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier.liquidGlassChrome(
            RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            LocalLiquidGlass.current,
            LiquidGlassPreset.ContextMenu,
            LocalLiquidGlassOverlayBackdrop.current,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Signal Ledger", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LedgerWindow.entries.forEach { w ->
                    FilterChip(
                        selected = summary.window == w,
                        onClick = { onSelectWindow(w) },
                        label = { Text(w.algoLabel, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LedgerStatTile("Plays", "${summary.totalPlays}", Modifier.weight(1f))
                LedgerStatTile("Hours", "%.1f".format(summary.totalHours), Modifier.weight(1f))
                LedgerStatTile("Lossless", "${summary.losslessRatioPct}%", Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LedgerStatTile("Peak", summary.peakHourWindow, Modifier.weight(1f))
                LedgerStatTile("Discovery", "${summary.discoveryRatioPct}%", Modifier.weight(1f))
                LedgerStatTile("Streak", "${summary.currentStreakDays}d", Modifier.weight(1f))
            }
            if (summary.topTracks.isNotEmpty()) {
                Text("Top Tracks", style = MaterialTheme.typography.labelLarge, color = palette.accentInk)
                summary.topTracks.take(5).forEachIndexed { idx, row ->
                    Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(palette.s1).padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${idx + 1}. ${row.name} — ${row.subtitle}", style = MaterialTheme.typography.bodySmall, maxLines = 1, modifier = Modifier.weight(1f))
                        Text("${row.plays}x", style = TabularNumericStyle.copy(fontWeight = FontWeight.Bold), color = palette.accentInk)
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onExportJson, modifier = Modifier.weight(1f)) { Text("Export JSON") }
                Button(onClick = onOpenRecapCard, modifier = Modifier.weight(1f)) { Text("Recap Card") }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun LedgerStatTile(label: String, value: String, modifier: Modifier = Modifier) {
    val palette = LocalPrismSurfacePalette.current
    Column(
        modifier = modifier.clip(RoundedCornerShape(14.dp)).background(palette.s1).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
        Text(value, style = TabularNumericStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Black), color = palette.ink, maxLines = 1)
    }
}

@Composable
fun TasteBreakdownDialog(
    trackLabel: String,
    breakdown: TasteScoreBreakdown,
    onSnooze30d: () -> Unit,
    onExclude: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Taste Matrix Score") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(trackLabel, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                if (breakdown.suppressedReason != null) {
                    Text(breakdown.suppressedReason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                Text("Affinity: +${"%.2f".format(breakdown.affinity)}", style = TabularNumericStyle)
                Text("Recency: +${"%.2f".format(breakdown.recency)}", style = TabularNumericStyle)
                Text("Skip Penalty: -${"%.2f".format(breakdown.skipPenalty)}", style = TabularNumericStyle)
                Text("Total Score: ${"%.2f".format(breakdown.totalScore)}", style = TabularNumericStyle.copy(fontWeight = FontWeight.Black))
            }
        },
        confirmButton = { TextButton(onClick = { onSnooze30d(); onDismiss() }) { Text("Snooze 30d") } },
        dismissButton = {
            Row {
                TextButton(onClick = { onExclude(); onDismiss() }) { Text("Exclude") }
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        },
    )
}
