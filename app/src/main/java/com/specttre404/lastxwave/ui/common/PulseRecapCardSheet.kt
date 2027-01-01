package com.specttre404.lastxwave.ui.common

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.provider.MediaStore
import android.text.TextPaint
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.specttre404.lastxwave.data.stats.PlayEventSample
import com.specttre404.lastxwave.data.stats.PulseRecapAnalytics
import com.specttre404.lastxwave.data.stats.PulseRecapSnapshot
import com.specttre404.lastxwave.data.stats.RecapWindow
import com.specttre404.lastxwave.ui.theme.TabularNumericStyle
import com.specttre404.lastxwave.ui.theme.fusion.LiquidGlassPreset
import com.specttre404.lastxwave.ui.theme.fusion.LocalLiquidGlass
import com.specttre404.lastxwave.ui.theme.fusion.LocalLiquidGlassOverlayBackdrop
import com.specttre404.lastxwave.ui.theme.fusion.liquidGlassChrome
import com.specttre404.lastxwave.ui.theme.fusion.safeLinearGradient
import com.specttre404.lastxwave.ui.theme.fusion.toClampedSrgb
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PulseRecapCardSheet(
    events: List<PlayEventSample>,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedWindow by remember { mutableStateOf(RecapWindow.MONTH_30D) }

    val snapshot = remember(events, selectedWindow) {
        PulseRecapAnalytics.computePulseRecap(events = events, window = selectedWindow)
    }
    val primaryColor = MaterialTheme.colorScheme.primary.toClampedSrgb()
    val tertiaryColor = MaterialTheme.colorScheme.tertiary.toClampedSrgb()
    val primaryArgb = primaryColor.toArgb()
    val tertiaryArgb = tertiaryColor.toArgb()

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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = primaryColor)
                Column {
                    Text("Offline Pulse Recap", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("100% local analytics — zero cloud beacons", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RecapWindow.entries.forEach { w ->
                    FilterChip(
                        selected = selectedWindow == w,
                        onClick = { selectedWindow = w },
                        label = { Text(w.algoLabel, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            // Live Prism Preview Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        safeLinearGradient(
                            colors = listOf(Color(0xFF0A0F1F), primaryColor.copy(alpha = 0.55f), tertiaryColor.copy(alpha = 0.45f)),
                        ),
                    )
                    .padding(18.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(selectedWindow.algoLabel.uppercase(), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = Color.White.copy(alpha = 0.85f))
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.42f),
                            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.25f)),
                        ) {
                            Text(
                                text = "${snapshot.currentStreakDays}d Streak · Best ${snapshot.longestStreakDays}d",
                                style = TabularNumericStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        RecapStatPill("Spins", "${snapshot.totalSpins}")
                        RecapStatPill("Minutes", "${snapshot.totalMinutes}")
                        RecapStatPill("Lossless", "${snapshot.losslessPercent}%")
                    }

                    Text("24-Hour Listening Clock · ${snapshot.peakHourLabel}", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.86f))
                    val maxBucket = (snapshot.hourlyBuckets.maxOrNull() ?: 1).coerceAtLeast(1)
                    Canvas(modifier = Modifier.fillMaxWidth().height(54.dp)) {
                        val barW = (size.width / (24 * 1.38f)).coerceAtLeast(2f)
                        val gap = (size.width - barW * 24) / 23f
                        snapshot.hourlyBuckets.forEachIndexed { idx, count ->
                            val frac = (count.toFloat() / maxBucket.toFloat()).coerceIn(0.08f, 1f)
                            val bh = size.height * frac
                            val x = idx * (barW + gap)
                            drawRoundRect(
                                color = if (idx == snapshot.peakHour) Color.White else primaryColor.copy(alpha = 0.82f),
                                topLeft = Offset(x, size.height - bh),
                                size = Size(barW, bh),
                                cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                            )
                        }
                    }

                    if (snapshot.topArtists.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Top Artists", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color.White)
                            snapshot.topArtists.take(5).forEachIndexed { idx, item ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${idx + 1}. ${item.name}", style = MaterialTheme.typography.bodySmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    Text("${item.spins}×", style = TabularNumericStyle.copy(fontSize = 11.sp), color = Color.White.copy(alpha = 0.8f))
                                }
                            }
                        }
                    }

                    if (snapshot.topBops.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Top Bops", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color.White)
                            snapshot.topBops.take(5).forEachIndexed { idx, item ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${idx + 1}. ${item.name}", style = MaterialTheme.typography.bodySmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    Text("${item.spins}×", style = TabularNumericStyle.copy(fontSize = 11.sp), color = Color.White.copy(alpha = 0.8f))
                                }
                            }
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        scope.launch {
                            val bmp = renderPulseRecapBitmapSoftware(snapshot, selectedWindow.algoLabel, primaryArgb, tertiaryArgb)
                            dropRecapCard(context, bmp, selectedWindow.algoLabel, snapshot)
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Drop Recap Card")
                }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val bmp = renderPulseRecapBitmapSoftware(snapshot, selectedWindow.algoLabel, primaryArgb, tertiaryArgb)
                            stashRecapPng(context, bmp)
                        }
                    },
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun RecapStatPill(label: String, value: String) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(value, style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.ExtraBold), color = Color.White)
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.76f))
    }
}

/**
 * Pure software `Bitmap.Config.ARGB_8888` renderer — zero `ComposeView`, zero hardware-bitmap risk.
 */
private suspend fun renderPulseRecapBitmapSoftware(
    snapshot: PulseRecapSnapshot,
    windowLabel: String,
    primaryArgb: Int,
    tertiaryArgb: Int,
): Bitmap = withContext(Dispatchers.Default) {
    val w = 1080
    val h = 1350
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(out)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.shader = LinearGradient(
        0f, 0f, w.toFloat(), h.toFloat(),
        intArrayOf(0xFF0A0F1F.toInt(), primaryArgb, tertiaryArgb),
        floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP,
    )
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
    paint.shader = null

    val pad = 84f
    val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        textSize = 56f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xCCFFFFFF.toInt()
        textSize = 32f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    canvas.drawText("LastXWave Pulse", pad, pad + 56f, headerPaint)
    canvas.drawText("$windowLabel · ${snapshot.currentStreakDays}d Streak (Best ${snapshot.longestStreakDays}d)", pad, pad + 110f, subPaint)

    // Key counters
    val bigPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        textSize = 68f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    canvas.drawText("${snapshot.totalSpins}", pad, 310f, bigPaint)
    canvas.drawText("SPINS", pad, 352f, subPaint)
    canvas.drawText("${snapshot.totalMinutes}", pad + 310f, 310f, bigPaint)
    canvas.drawText("MINUTES", pad + 310f, 352f, subPaint)
    canvas.drawText("${snapshot.losslessPercent}%", pad + 640f, 310f, bigPaint)
    canvas.drawText("LOSSLESS", pad + 640f, 352f, subPaint)

    // 24-hour listening heatmap
    canvas.drawText("Peak Hour: ${snapshot.peakHourLabel}", pad, 448f, subPaint)
    val chartTop = 480f
    val chartH = 180f
    val chartW = w - pad * 2
    val barW = (chartW / (24 * 1.4f)).coerceAtLeast(10f)
    val gap = (chartW - barW * 24) / 23f
    val maxBucket = (snapshot.hourlyBuckets.maxOrNull() ?: 1).coerceAtLeast(1)
    snapshot.hourlyBuckets.forEachIndexed { i, count ->
        val bh = (chartH * (count.toFloat() / maxBucket.toFloat())).coerceAtLeast(14f)
        val x = pad + i * (barW + gap)
        paint.color = if (i == snapshot.peakHour) 0xFFFFFFFF.toInt() else 0xB8FFFFFF.toInt()
        canvas.drawRoundRect(RectF(x, chartTop + chartH - bh, x + barW, chartTop + chartH), barW / 2f, barW / 2f, paint)
    }

    var y = 760f
    val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        textSize = 38f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    canvas.drawText("Top Artists", pad, y, sectionPaint)
    y += 50f
    snapshot.topArtists.take(5).forEachIndexed { i, item ->
        canvas.drawText("${i + 1}. ${item.name}  —  ${item.spins}×", pad, y, subPaint)
        y += 46f
    }
    y += 30f
    canvas.drawText("Top Bops", pad, y, sectionPaint)
    y += 50f
    snapshot.topBops.take(5).forEachIndexed { i, item ->
        canvas.drawText("${i + 1}. ${item.name}  —  ${item.spins}×", pad, y, subPaint)
        y += 46f
    }

    out
}

private fun dropRecapCard(context: Context, bmp: Bitmap, windowLabel: String, snapshot: PulseRecapSnapshot) {
    runCatching {
        val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        val file = File(dir, "pulse_recap_${System.currentTimeMillis()}.png")
        file.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "$windowLabel · ${snapshot.totalSpins} spins · ${snapshot.losslessPercent}% lossless\nLastXWave Offline Pulse")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Drop Pulse Recap").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.onFailure {
        Toast.makeText(context, "Couldn't drop recap card", Toast.LENGTH_SHORT).show()
    }
}

private fun stashRecapPng(context: Context, bmp: Bitmap) {
    runCatching {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "LastXWave_Pulse_${System.currentTimeMillis()}.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/LastXWave")
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        if (uri != null) {
            context.contentResolver.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            Toast.makeText(context, "Stashed in Pictures/LastXWave", Toast.LENGTH_SHORT).show()
        }
    }.onFailure {
        Toast.makeText(context, "Stash error", Toast.LENGTH_SHORT).show()
    }
}
