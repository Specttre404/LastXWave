package com.specttre404.lastxwave.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.specttre404.lastxwave.data.audio.TrackTrimRange
import com.specttre404.lastxwave.data.audio.TrackTrimStore
import com.specttre404.lastxwave.playback.CrossfadeCurve
import com.specttre404.lastxwave.playback.SignalIntegrityVerdict
import com.specttre404.lastxwave.playback.SignalPathInspectionReport
import com.specttre404.lastxwave.playback.VarispeedMath
import com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled
import com.specttre404.lastxwave.ui.theme.TabularNumericStyle
import com.specttre404.lastxwave.ui.theme.fusion.LocalLiquidGlass
import com.specttre404.lastxwave.ui.theme.fusion.liquidGlassChrome
import com.specttre404.lastxwave.ui.theme.fusion.liquidGlassContainerColor

@Composable
fun StereoChannelRigCard(
    balance: Float,
    monoDownmix: Boolean,
    channelSwap: Boolean,
    phaseInvert: Boolean,
    onUpdate: (balance: Float, mono: Boolean, swap: Boolean, phaseInvert: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isPitchBlack = LocalPitchBlackOled.current
    val liquidGlass = LocalLiquidGlass.current
    val shape = RoundedCornerShape(22.dp)
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = if (isPitchBlack) Color.Black else liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
        ),
        border = BorderStroke(1.dp, if (isPitchBlack) Color.White.copy(alpha = 0.35f) else Color.Transparent),
        modifier = modifier.fillMaxWidth().then(if (isPitchBlack) Modifier else Modifier.liquidGlassChrome(shape, liquidGlass)),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Stereo Stage & Polarity", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                TextButton(onClick = { onUpdate(0f, monoDownmix, channelSwap, phaseInvert) }) { Text("Center Pan") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("L / R Pan", style = MaterialTheme.typography.bodySmall)
                Text(
                    when {
                        balance < -0.02f -> "L ${(-balance * 100).toInt()}%"
                        balance > 0.02f -> "R ${(balance * 100).toInt()}%"
                        else -> "Dead Center"
                    },
                    style = TabularNumericStyle,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { onUpdate(0f, monoDownmix, channelSwap, phaseInvert) },
                )
            }
            Slider(
                value = balance,
                onValueChange = { onUpdate(it.coerceIn(-1f, 1f), monoDownmix, channelSwap, phaseInvert) },
                valueRange = -1f..1f,
            )
            ToggleRow("True Mono Downmix", "Sum 0.5*(L+R) for single-ear runs", monoDownmix) { onUpdate(balance, it, channelSwap, phaseInvert) }
            ToggleRow("Swap Left ↔ Right", "Flip flipped cables or backwards rigs", channelSwap) { onUpdate(balance, monoDownmix, it, phaseInvert) }
            ToggleRow("Phase Polarity Invert (Ø)", "Flip waveform (-L, -R) cleanly", phaseInvert) { onUpdate(balance, monoDownmix, channelSwap, it) }
        }
    }
}

@Composable
fun AnalogDynamicsRigCard(
    nightEnabled: Boolean,
    nightStrength: Float,
    tubeWarmth: Float,
    subBassHarmonics: Float,
    onUpdate: (nightEnabled: Boolean, nightStrength: Float, tubeWarmth: Float, subBassHarmonics: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isPitchBlack = LocalPitchBlackOled.current
    val liquidGlass = LocalLiquidGlass.current
    val shape = RoundedCornerShape(22.dp)
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = if (isPitchBlack) Color.Black else liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
        ),
        border = BorderStroke(1.dp, if (isPitchBlack) Color.White.copy(alpha = 0.35f) else Color.Transparent),
        modifier = modifier.fillMaxWidth().then(if (isPitchBlack) Modifier else Modifier.liquidGlassChrome(shape, liquidGlass)),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("2 AM Night Rig & Analog Glow", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            ToggleRow("2 AM Night Compressor", "Soft-knee RMS leveling so whispers pop & spikes chill", nightEnabled) {
                onUpdate(it, nightStrength, tubeWarmth, subBassHarmonics)
            }
            if (nightEnabled) {
                LabeledSliderRow("Night Squash", "${(nightStrength * 100).toInt()}%", nightStrength, 0f..1f) {
                    onUpdate(true, it, tubeWarmth, subBassHarmonics)
                }
            }
            LabeledSliderRow("Tube Warmth (2nd Harmonic)", "${(tubeWarmth * 100).toInt()}%", tubeWarmth, 0f..1f) {
                onUpdate(nightEnabled, nightStrength, it, subBassHarmonics)
            }
            LabeledSliderRow("Sub-Bass Harmonics (<95 Hz)", "${(subBassHarmonics * 100).toInt()}%", subBassHarmonics, 0f..1f) {
                onUpdate(nightEnabled, nightStrength, tubeWarmth, it)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VarispeedAndCrossfadeCard(
    vinylVarispeedLock: Boolean,
    currentSpeed: Float,
    crossfadeSec: Int,
    crossfadeCurve: CrossfadeCurve,
    keepAlbumGapless: Boolean,
    microFadeMs: Int,
    onToggleVarispeed: (Boolean) -> Unit,
    onCrossfadeSecChange: (Int) -> Unit,
    onCrossfadeCurveChange: (CrossfadeCurve) -> Unit,
    onToggleAlbumGapless: (Boolean) -> Unit,
    onMicroFadeMsChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isPitchBlack = LocalPitchBlackOled.current
    val liquidGlass = LocalLiquidGlass.current
    val shape = RoundedCornerShape(22.dp)
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = if (isPitchBlack) Color.Black else liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
        ),
        border = BorderStroke(1.dp, if (isPitchBlack) Color.White.copy(alpha = 0.35f) else Color.Transparent),
        modifier = modifier.fillMaxWidth().then(if (isPitchBlack) Modifier else Modifier.liquidGlassChrome(shape, liquidGlass)),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Turntable, Crossfade & Micro-Fade", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (vinylVarispeedLock) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                        Text(
                            VarispeedMath.formatSemitones(currentSpeed),
                            style = TabularNumericStyle,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
            ToggleRow("Vinyl Varispeed Lock", "Pitch rides turntable speed for real slowed/nightcore", vinylVarispeedLock, onToggleVarispeed)
            LabeledSliderRow("Crossfade Blend", "${crossfadeSec}s", crossfadeSec.toFloat(), 0f..12f) {
                onCrossfadeSecChange(it.toInt().coerceIn(0, 12))
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CrossfadeCurve.entries.forEach { curve ->
                    FilterChip(
                        selected = curve == crossfadeCurve,
                        onClick = { onCrossfadeCurveChange(curve) },
                        label = { Text(curve.algoLabel, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }
            ToggleRow("Keep Album Tracks Gapless", "Mute crossfade between consecutive album cuts", keepAlbumGapless, onToggleAlbumGapless)
            Text("Micro-Fade (Play / Pause / Seek)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0, 80, 200, 400).forEach { ms ->
                    FilterChip(
                        selected = microFadeMs == ms,
                        onClick = { onMicroFadeMsChange(ms) },
                        label = { Text(if (ms == 0) "Off" else "${ms} ms", style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignalPathInspectorSheet(
    report: SignalPathInspectionReport,
    onDismiss: () -> Unit,
) {
    val badgeColor = when (report.verdict) {
        SignalIntegrityVerdict.BIT_PERFECT_DIRECT -> Color(0xFF10B981)
        SignalIntegrityVerdict.STUDIO_DSP_ACTIVE -> MaterialTheme.colorScheme.primary
        SignalIntegrityVerdict.ANDROID_SRC_RESAMPLED -> Color(0xFFF59E0B)
    }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Signal Path Rig", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Surface(shape = CircleShape, color = badgeColor.copy(alpha = 0.2f), border = BorderStroke(1.dp, badgeColor)) {
                Text(
                    report.verdict.badgeLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = badgeColor,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
            Text(report.verdict.detailCopy, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            SignalHopCard("1 • Source Stream", report.sourceHop)
            SignalHopCard("2 • DSP Rig", report.dspHop)
            SignalHopCard("3 • Hardware Output", report.outputHop)
            Spacer(Modifier.height(8.dp))
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Lock In") }
        }
    }
}

@Composable
private fun SignalHopCard(label: String, detail: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(detail, style = TabularNumericStyle, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun SystemAndRadioDeckCard(
    doubleTapAction: com.specttre404.lastxwave.playback.MediaButtonAction,
    tripleTapAction: com.specttre404.lastxwave.playback.MediaButtonAction,
    autoQueueInfiniteRadio: Boolean,
    radioDiscoveryBias: com.specttre404.lastxwave.playback.RadioDiscoveryBias,
    showDualLanguageLyrics: Boolean,
    onSelectDoubleTap: (com.specttre404.lastxwave.playback.MediaButtonAction) -> Unit,
    onSelectTripleTap: (com.specttre404.lastxwave.playback.MediaButtonAction) -> Unit,
    onToggleInfiniteRadio: (Boolean) -> Unit,
    onSelectRadioBias: (com.specttre404.lastxwave.playback.RadioDiscoveryBias) -> Unit,
    onToggleDualLanguageLyrics: (Boolean) -> Unit,
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Button Remap, Infinite Radio & Dual-LRC", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Headset multi-tap hooks, auto-queue bias & bilingual lyrics", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Text("Double-Tap BT / Wired Button", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                com.specttre404.lastxwave.playback.MediaButtonAction.entries.forEach { act ->
                    FilterChip(
                        selected = doubleTapAction == act,
                        onClick = { onSelectDoubleTap(act) },
                        label = { Text(act.algoLabel, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            Text("Triple-Tap BT / Wired Button", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                com.specttre404.lastxwave.playback.MediaButtonAction.entries.forEach { act ->
                    FilterChip(
                        selected = tripleTapAction == act,
                        onClick = { onSelectTripleTap(act) },
                        label = { Text(act.algoLabel, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Auto-Queue Infinite Radio", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Keeps the deck spinning when the tail empties", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = autoQueueInfiniteRadio, onCheckedChange = onToggleInfiniteRadio)
            }

            if (autoQueueInfiniteRadio) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    com.specttre404.lastxwave.playback.RadioDiscoveryBias.entries.forEach { bias ->
                        FilterChip(
                            selected = radioDiscoveryBias == bias,
                            onClick = { onSelectRadioBias(bias) },
                            label = { Text(bias.algoLabel, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Dual-Language Synced .LRC", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Pairs stacked cue lines within 40ms cleanly", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = showDualLanguageLyrics, onCheckedChange = onToggleDualLanguageLyrics)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackTrimSheet(
    trackTitle: String,
    durationMs: Long,
    currentPositionMs: Long,
    initialTrim: TrackTrimRange,
    onLockTrim: (TrackTrimRange) -> Unit,
    onDismiss: () -> Unit,
) {
    val safeDur = durationMs.coerceAtLeast(10_000L)
    var startMs by remember(initialTrim) { mutableLongStateOf(initialTrim.startMs.coerceIn(0L, safeDur)) }
    var endMs by remember(initialTrim) { mutableLongStateOf(initialTrim.endMs.coerceIn(0L, safeDur)) }
    val effectiveEndLabel = if (endMs <= 0L) "Natural End" else formatMs(endMs)

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Trim Intro / Outro", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(trackTitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LabeledSliderRow("Intro Start", formatMs(startMs), startMs.toFloat(), 0f..safeDur.toFloat()) {
                startMs = it.toLong()
            }
            OutlinedButton(onClick = { startMs = currentPositionMs.coerceIn(0L, safeDur) }, modifier = Modifier.fillMaxWidth()) {
                Text("Stamp Current Pos (${formatMs(currentPositionMs)}) as Start")
            }
            LabeledSliderRow("Outro End", effectiveEndLabel, (if (endMs <= 0L) safeDur else endMs).toFloat(), 0f..safeDur.toFloat()) {
                endMs = it.toLong()
            }
            OutlinedButton(onClick = { endMs = currentPositionMs.coerceIn(0L, safeDur) }, modifier = Modifier.fillMaxWidth()) {
                Text("Stamp Current Pos (${formatMs(currentPositionMs)}) as End")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        onLockTrim(TrackTrimRange(0L, 0L))
                        onDismiss()
                    },
                    modifier = Modifier.weight(0.8f),
                ) { Text("Reset Trim") }
                Button(
                    onClick = {
                        onLockTrim(TrackTrimStore.sanitizeTrimRange(startMs, endMs, durationMs))
                        onDismiss()
                    },
                    modifier = Modifier.weight(1.2f),
                ) { Text("Lock Trim") }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(totalSec / 60L, totalSec % 60L)
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun LabeledSliderRow(
    label: String,
    readout: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            Text(readout, style = TabularNumericStyle, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range)
    }
}
