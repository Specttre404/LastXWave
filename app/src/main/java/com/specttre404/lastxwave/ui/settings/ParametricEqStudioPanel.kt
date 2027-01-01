package com.specttre404.lastxwave.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.specttre404.lastxwave.data.audio.ParametricEqParser
import com.specttre404.lastxwave.data.audio.PeqBand
import com.specttre404.lastxwave.data.audio.PeqFilterType
import com.specttre404.lastxwave.data.audio.PeqProfile
import com.specttre404.lastxwave.ui.theme.TabularNumericStyle
import kotlin.math.ln
import kotlin.math.pow

@Composable
fun EqModeSwitcher(
    isPeqMode: Boolean,
    onSelectPeqMode: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = !isPeqMode,
            onClick = { onSelectPeqMode(false) },
            label = { Text("31-Band GEQ", fontWeight = FontWeight.Bold) },
            modifier = Modifier.weight(1f),
        )
        FilterChip(
            selected = isPeqMode,
            onClick = { onSelectPeqMode(true) },
            label = { Text("Pro PEQ", fontWeight = FontWeight.Bold) },
            modifier = Modifier.weight(1f),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ParametricEqStudioPanel(
    peqEnabled: Boolean,
    profile: PeqProfile,
    onToggleEnabled: (Boolean) -> Unit,
    onUpdateProfile: (PeqProfile) -> Unit,
    onImportAutoEqTxt: (Uri) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val autoEqPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onImportAutoEqTxt(uri)
    }

    Column(
        modifier = modifier.fillMaxWidth().navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("16-Band Parametric Rig", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(profile.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = peqEnabled, onCheckedChange = onToggleEnabled)
        }

        // Preamp slider
        Column {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("PEQ Preamp", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Text(
                    "${if (profile.preampDb > 0f) "+" else ""}${"%.1f".format(profile.preampDb)} dB",
                    style = TabularNumericStyle,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Slider(
                value = profile.preampDb,
                onValueChange = { onUpdateProfile(profile.copy(preampDb = it.coerceIn(-18f, 12f))) },
                valueRange = -18f..12f,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { autoEqPicker.launch(arrayOf("text/plain", "*/*")) },
                modifier = Modifier.weight(1f),
            ) { Text("Import AutoEQ .txt") }
            OutlinedButton(
                onClick = onReset,
                modifier = Modifier.weight(0.65f),
            ) { Text("Reset PEQ") }
        }

        profile.bands.forEachIndexed { idx, band ->
            PeqBandEditorCard(
                index = idx,
                band = band,
                onChange = { updated ->
                    val next = profile.bands.toMutableList().apply { set(idx, updated.sanitized()) }
                    onUpdateProfile(profile.copy(bands = next))
                },
                onGhost = {
                    val next = profile.bands.toMutableList().apply { removeAt(idx) }
                    onUpdateProfile(profile.copy(bands = next))
                },
            )
        }

        if (profile.bands.size < ParametricEqParser.MAX_BANDS) {
            OutlinedButton(
                onClick = {
                    val next = profile.bands + PeqBand(PeqFilterType.PEAK, 1000f, 0f, 1.41f, true)
                    onUpdateProfile(profile.copy(bands = next))
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Add Band (${profile.bands.size}/${ParametricEqParser.MAX_BANDS})") }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PeqBandEditorCard(
    index: Int,
    band: PeqBand,
    onChange: (PeqBand) -> Unit,
    onGhost: () -> Unit,
) {
    val logMin = ln(20.0).toFloat()
    val logMax = ln(20000.0).toFloat()
    val freqNorm = ((ln(band.freqHz.coerceIn(20f, 20000f).toDouble()).toFloat() - logMin) / (logMax - logMin)).coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Band ${index + 1}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                Text(
                    "${band.freqHz.toInt()} Hz • ${if (band.gainDb > 0f) "+" else ""}${"%.1f".format(band.gainDb)} dB • Q ${"%.2f".format(band.qFactor)}",
                    style = TabularNumericStyle,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                Switch(checked = band.enabled, onCheckedChange = { onChange(band.copy(enabled = it)) })
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PeqFilterType.entries.forEach { ft ->
                    FilterChip(
                        selected = band.type == ft,
                        onClick = { onChange(band.copy(type = ft)) },
                        label = { Text(ft.shortLabel, style = MaterialTheme.typography.labelSmall) },
                    )
                }
                TextButton(onClick = onGhost) { Text("Ghost Band") }
            }
            Slider(
                value = freqNorm,
                onValueChange = { norm ->
                    val hz = Math.E.pow((logMin + norm * (logMax - logMin)).toDouble()).toFloat().coerceIn(20f, 20000f)
                    onChange(band.copy(freqHz = hz))
                },
                valueRange = 0f..1f,
            )
            Slider(
                value = band.gainDb,
                onValueChange = { onChange(band.copy(gainDb = it.coerceIn(-18f, 18f))) },
                valueRange = -18f..18f,
            )
            Slider(
                value = band.qFactor,
                onValueChange = { onChange(band.copy(qFactor = it.coerceIn(0.1f, 18.0f))) },
                valueRange = 0.1f..18.0f,
            )
        }
    }
}
