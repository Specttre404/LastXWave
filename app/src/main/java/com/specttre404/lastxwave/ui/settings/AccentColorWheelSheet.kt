package com.specttre404.lastxwave.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.specttre404.lastxwave.ui.theme.TabularNumericStyle
import com.specttre404.lastxwave.ui.theme.fusion.rememberPrismCornerShape

object AccentColorHexParser {
    private val HEX_6_REGEX = Regex("^[0-9A-Fa-f]{6}$")
    private val HEX_8_REGEX = Regex("^[0-9A-Fa-f]{8}$")

    /**
     * Parses `#RRGGBB`, `RRGGBB`, `#AARRGGBB`, or `AARRGGBB` into a packed ARGB `Long`.
     * Rejects empty strings, invalid hex chars, or mismatched lengths cleanly with `null`.
     */
    fun parseHexColorOrNull(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim().removePrefix("#")
        return when {
            HEX_6_REGEX.matches(cleaned) -> (0xFF000000L or cleaned.toLong(16))
            HEX_8_REGEX.matches(cleaned) -> cleaned.toLong(16) and 0xFFFFFFFFL
            else -> null
        }
    }

    fun formatHexRgb(argb: Long): String =
        "#%06X".format(argb.toInt() and 0xFFFFFF)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccentColorWheelSheet(
    initialArgb: Long,
    onApply: (Long) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val startArgb = if (initialArgb != 0L) initialArgb else 0xFF00E5FFL
    val startHsl = remember(startArgb) {
        val c = Color(startArgb.toInt())
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(c.toArgb(), hsv)
        hsv
    }
    var hue by remember(startArgb) { mutableFloatStateOf(startHsl[0]) }
    var sat by remember(startArgb) { mutableFloatStateOf(startHsl[1].coerceIn(0.15f, 1f)) }
    var valBright by remember(startArgb) { mutableFloatStateOf(startHsl[2].coerceIn(0.35f, 1f)) }
    val previewColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, valBright)))
    var hexInput by remember(startArgb) { mutableStateOf(AccentColorHexParser.formatHexRgb(startArgb)) }
    var hexError by remember { mutableStateOf(false) }

    val shape = rememberPrismCornerShape(20.dp)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Custom Drip Accent Wheel", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Dial any hue or paste a #RRGGBB hex to tint your entire rig", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Surface(
                shape = shape,
                color = previewColor,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = AccentColorHexParser.formatHexRgb(previewColor.toArgb().toLong() and 0xFFFFFFFFL),
                        style = TabularNumericStyle.copy(fontWeight = FontWeight.ExtraBold),
                        color = if ((previewColor.red * 0.299f + previewColor.green * 0.587f + previewColor.blue * 0.114f) > 0.55f) Color.Black else Color.White,
                    )
                }
            }

            Text("Hue (${hue.toInt()}°)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Slider(
                value = hue,
                onValueChange = {
                    hue = it
                    val packed = android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, valBright)).toLong() and 0xFFFFFFFFL
                    hexInput = AccentColorHexParser.formatHexRgb(packed)
                    hexError = false
                },
                valueRange = 0f..360f,
            )

            Text("Saturation (${(sat * 100).toInt()}%)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Slider(
                value = sat,
                onValueChange = {
                    sat = it
                    val packed = android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, valBright)).toLong() and 0xFFFFFFFFL
                    hexInput = AccentColorHexParser.formatHexRgb(packed)
                    hexError = false
                },
                valueRange = 0.15f..1f,
            )

            Text("Luminance (${(valBright * 100).toInt()}%)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Slider(
                value = valBright,
                onValueChange = {
                    valBright = it
                    val packed = android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, valBright)).toLong() and 0xFFFFFFFFL
                    hexInput = AccentColorHexParser.formatHexRgb(packed)
                    hexError = false
                },
                valueRange = 0.35f..1f,
            )

            OutlinedTextField(
                value = hexInput,
                onValueChange = { typed ->
                    hexInput = typed
                    val parsed = AccentColorHexParser.parseHexColorOrNull(typed)
                    if (parsed != null) {
                        val hsv = FloatArray(3)
                        android.graphics.Color.colorToHSV(parsed.toInt(), hsv)
                        hue = hsv[0]
                        sat = hsv[1].coerceIn(0.15f, 1f)
                        valBright = hsv[2].coerceIn(0.35f, 1f)
                        hexError = false
                    } else {
                        hexError = typed.isNotBlank()
                    }
                },
                singleLine = true,
                isError = hexError,
                label = { Text("Hex Code (#RRGGBB)") },
                modifier = Modifier.fillMaxWidth().clip(rememberPrismCornerShape(14.dp)),
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = {
                        onReset()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Reset Swatch")
                }
                Button(
                    onClick = {
                        val finalArgb = AccentColorHexParser.parseHexColorOrNull(hexInput)
                            ?: (previewColor.toArgb().toLong() and 0xFFFFFFFFL)
                        onApply(finalArgb)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Lock Custom Drip")
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
