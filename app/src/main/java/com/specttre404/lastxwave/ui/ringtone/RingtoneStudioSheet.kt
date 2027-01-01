package com.specttre404.lastxwave.ui.ringtone

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.specttre404.lastxwave.playback.PlayableTrack
import com.specttre404.lastxwave.data.ringtone.LosslessRingtoneExporter
import com.specttre404.lastxwave.data.ringtone.RingtoneExportFormat
import com.specttre404.lastxwave.data.ringtone.RingtonePeakAnalyzer
import com.specttre404.lastxwave.data.ringtone.RingtoneSuggestion
import com.specttre404.lastxwave.ui.common.ArtworkImage
import com.specttre404.lastxwave.ui.common.ExpressiveHaptics
import com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled
import com.specttre404.lastxwave.ui.theme.TabularNumericStyle
import com.specttre404.lastxwave.ui.theme.fusion.liquidGlassChrome
import com.specttre404.lastxwave.ui.theme.fusion.liquidGlassContainerColor
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RingtoneStudioSheet(
    track: PlayableTrack,
    durationMs: Long = 180_000L,
    onDismiss: () -> Unit,
    onDownloadNow: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val isPitchBlack = LocalPitchBlackOled.current
    val sheetState = rememberModalBottomSheetState()

    val totalDurationMs = durationMs.coerceAtLeast(30_000L)
    var startMs by remember { mutableFloatStateOf(0f) }
    var endMs by remember { mutableFloatStateOf(minOf(30_000f, totalDurationMs.toFloat())) }
    var selectedFormat by remember { mutableStateOf(RingtoneExportFormat.LOSSLESS_FLAC) }
    var applyFades by remember { mutableStateOf(true) }
    var isExporting by remember { mutableStateOf(false) }
    var exportResult by remember { mutableStateOf<String?>(null) }

    val rawUrl = track.playbackUrl.orEmpty()
    val isLocalAudio = rawUrl.startsWith("file:") || rawUrl.startsWith("content:") || rawUrl.startsWith("/")
    val isOnlineStream = !isLocalAudio

    var rmsWaveform by remember { mutableStateOf(FloatArray(0)) }
    LaunchedEffect(track.playbackUrl) {
        if (isLocalAudio) {
            runCatching {
                val (wave, _) = LosslessRingtoneExporter.extractRmsWaveform(context, android.net.Uri.parse(rawUrl))
                rmsWaveform = wave
            }
        }
    }

    val suggestions = remember(totalDurationMs, rmsWaveform) {
        val frameDurMs = if (rmsWaveform.isNotEmpty()) {
            (totalDurationMs / rmsWaveform.size.toLong()).coerceAtLeast(1L)
        } else {
            1000L
        }
        RingtonePeakAnalyzer.analyzeEnergyProfile(
            rmsFrames = rmsWaveform,
            frameDurationMs = frameDurMs,
            totalDurationMs = totalDurationMs,
        )
    }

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
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.ContentCut, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Lossless Ringtone Studio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                        Text("${track.title} • ${track.artist} — no-cap local cut", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            if (isOnlineStream) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                    ),
                    border = BorderStroke(1.dp, if (isPitchBlack) Color.White.copy(alpha = 0.30f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Stash Offline First to Slice",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Online streams can't be sliced straight off the wire. Grab it offline first to access full-song RMS peaks and lossless FLAC/M4A cuts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = {
                                ExpressiveHaptics.confirm(view)
                                onDownloadNow?.invoke()
                                onDismiss()
                            },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Stash Locally First", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Suggestions
            if (!isOnlineStream && suggestions.isNotEmpty()) {
                Text("Drop & Hook Picks", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(suggestions) { sug ->
                        Surface(
                            onClick = {
                                ExpressiveHaptics.tick(view)
                                startMs = sug.startMs.toFloat()
                                endMs = sug.endMs.toFloat()
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ) {
                            Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("${sug.label} (${sug.subtitle})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Waveform Trim Readout Card
            val primaryColor = MaterialTheme.colorScheme.primary
            val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)

            if (!isOnlineStream) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val clipSec = ((endMs - startMs) / 1000f)
                    Text(
                        text = "Trim Window: ${(startMs / 1000).toInt()}s → ${(endMs / 1000).toInt()}s (${"%.1f".format(clipSec)}s clip)",
                        style = TabularNumericStyle.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )

                    // 240Hz Zero-Alloc Waveform Canvas
                    androidx.compose.foundation.Canvas(
                        modifier = Modifier.fillMaxWidth().height(40.dp),
                    ) {
                        val w = size.width
                        val h = size.height
                        val bars = 64
                        val barGap = 3.dp.toPx()
                        val barWidth = (w - (bars - 1) * barGap) / bars.toFloat()
                        val startPct = (startMs / totalDurationMs.toFloat()).coerceIn(0f, 1f)
                        val endPct = (endMs / totalDurationMs.toFloat()).coerceIn(0f, 1f)

                        for (i in 0 until bars) {
                            val pct = i / bars.toFloat()
                            val isActive = pct in startPct..endPct
                            val amp = if (rmsWaveform.isNotEmpty()) {
                                rmsWaveform[(i * rmsWaveform.size / bars).coerceIn(0, rmsWaveform.lastIndex)]
                            } else 0.18f
                            val barH = (h * amp.coerceIn(0.12f, 1.0f)).coerceAtLeast(6f)
                            val x = i * (barWidth + barGap)
                            val y = (h - barH) / 2f

                            drawRoundRect(
                                color = if (isActive) primaryColor else inactiveColor,
                                topLeft = androidx.compose.ui.geometry.Offset(x, y),
                                size = androidx.compose.ui.geometry.Size(barWidth, barH),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f),
                            )
                        }
                    }

                    Text("Start Pin", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Slider(
                        value = startMs,
                        onValueChange = { startMs = it.coerceAtMost(endMs - 5000f) },
                        valueRange = 0f..totalDurationMs.toFloat(),
                    )

                    Text("End Pin", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Slider(
                        value = endMs,
                        onValueChange = { endMs = it.coerceAtLeast(startMs + 5000f) },
                        valueRange = 0f..totalDurationMs.toFloat(),
                    )
                }
            }
            }

            // Export Settings
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Silk Fade Edges (300ms / 1.5s)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    Text("Zero pops or harsh clicks at clip cuts", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = applyFades, onCheckedChange = { applyFades = it })
            }

            Text("Format", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RingtoneExportFormat.entries.forEach { fmt ->
                    val isSel = fmt == selectedFormat
                    Surface(
                        onClick = { selectedFormat = fmt },
                        shape = CircleShape,
                        color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    ) {
                        Text(fmt.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                }
            }

            var selectedTarget by remember { mutableStateOf(com.specttre404.lastxwave.data.ringtone.RingtoneTarget.RINGTONE) }
            var isPreviewing by remember { mutableStateOf(false) }
            var previewTrack by remember { mutableStateOf<android.media.AudioTrack?>(null) }

            androidx.compose.runtime.DisposableEffect(Unit) {
                onDispose {
                    val _ = runCatching {
                        previewTrack?.stop()
                        previewTrack?.release()
                    }
                    previewTrack = null
                }
            }

            Text("Drop Target", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                com.specttre404.lastxwave.data.ringtone.RingtoneTarget.entries.forEach { tgt ->
                    val isSel = tgt == selectedTarget
                    Surface(
                        onClick = {
                            ExpressiveHaptics.tick(view)
                            selectedTarget = tgt
                        },
                        shape = CircleShape,
                        color = if (isSel) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (isSel) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurface,
                    ) {
                        Text(tgt.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                }
            }

            if (!isOnlineStream) {
                OutlinedButton(
                    onClick = {
                        ExpressiveHaptics.tick(view)
                        if (isPreviewing) {
                            val _ = runCatching {
                                previewTrack?.stop()
                                previewTrack?.release()
                            }
                            previewTrack = null
                            isPreviewing = false
                        } else {
                            scope.launch {
                                val src = track.playbackUrl?.let { android.net.Uri.parse(it) } ?: return@launch
                                val pcm = LosslessRingtoneExporter.decodePreviewPcmWithFades(
                                    context = context,
                                    sourceUri = src,
                                    startMs = startMs.toLong(),
                                    endMs = endMs.toLong(),
                                    applyFades = applyFades,
                                ) ?: return@launch
                                val channelMask = if (pcm.channels <= 1) android.media.AudioFormat.CHANNEL_OUT_MONO else android.media.AudioFormat.CHANNEL_OUT_STEREO
                                val byteSize = (pcm.samples.size * 2).coerceAtLeast(
                                    android.media.AudioTrack.getMinBufferSize(
                                        pcm.sampleRate,
                                        channelMask,
                                        android.media.AudioFormat.ENCODING_PCM_16BIT,
                                    ),
                                )
                                val at = runCatching {
                                    android.media.AudioTrack.Builder()
                                        .setAudioAttributes(
                                            android.media.AudioAttributes.Builder()
                                                .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                                                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                                                .build(),
                                        )
                                        .setAudioFormat(
                                            android.media.AudioFormat.Builder()
                                                .setSampleRate(pcm.sampleRate)
                                                .setChannelMask(channelMask)
                                                .setEncoding(android.media.AudioFormat.ENCODING_PCM_16BIT)
                                                .build(),
                                        )
                                        .setBufferSizeInBytes(byteSize)
                                        .setTransferMode(android.media.AudioTrack.MODE_STATIC)
                                        .build()
                                }.getOrNull() ?: return@launch
                                val frames = (pcm.samples.size / pcm.channels.coerceAtLeast(1)).coerceAtLeast(1)
                                at.write(pcm.samples, 0, pcm.samples.size)
                                at.setLoopPoints(0, frames, -1)
                                at.play()
                                val _ = runCatching {
                                    previewTrack?.stop()
                                    previewTrack?.release()
                                }
                                previewTrack = at
                                isPreviewing = true
                            }
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().height(42.dp),
                ) {
                    Text(if (isPreviewing) "Stop Preview Loop" else "Preview Cut (Loop + Fades)", fontWeight = FontWeight.Bold)
                }
            }

            exportResult?.let { res ->
                Text(res, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
            }

            var exportedUri by remember { mutableStateOf<android.net.Uri?>(null) }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        ExpressiveHaptics.confirm(view)
                        scope.launch {
                            isExporting = true
                            val sourceUri = track.playbackUrl?.let { android.net.Uri.parse(it) } ?: android.net.Uri.EMPTY
                            val res = LosslessRingtoneExporter.exportTrimmedRingtone(
                                context = context,
                                sourceUri = sourceUri,
                                title = track.title,
                                startMs = startMs.toLong(),
                                endMs = endMs.toLong(),
                                format = selectedFormat,
                                applyFades = applyFades,
                                target = selectedTarget,
                            )
                            isExporting = false
                            if (res.isSuccess) {
                                val uri = res.getOrNull()
                                exportedUri = uri
                                val clipSec = ((endMs - startMs) / 1000f).coerceAtLeast(0f)
                                val metaSummary = uri?.let { outUri ->
                                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                        runCatching {
                                            var mime = ""
                                            var sizeBytes = 0L
                                            context.contentResolver.query(
                                                outUri,
                                                arrayOf(
                                                    android.provider.MediaStore.Audio.Media.MIME_TYPE,
                                                    android.provider.OpenableColumns.SIZE,
                                                ),
                                                null,
                                                null,
                                                null,
                                            )?.use { cursor ->
                                                if (cursor.moveToFirst()) {
                                                    mime = cursor.getString(0).orEmpty()
                                                    sizeBytes = cursor.getLong(1)
                                                }
                                            }
                                            val fmtLabel = when {
                                                mime.contains("flac", ignoreCase = true) -> "FLAC"
                                                mime.contains("wav", ignoreCase = true) -> "WAV"
                                                mime.contains("mp4", ignoreCase = true) || mime.contains("m4a", ignoreCase = true) -> "M4A"
                                                else -> selectedFormat.extension.uppercase()
                                            }
                                            val sizeKb = (sizeBytes / 1024f).coerceAtLeast(0f)
                                            val sizeLabel = if (sizeKb >= 1024f) "%.2f MB".format(sizeKb / 1024f) else "%.0f KB".format(sizeKb)
                                            "Stashed $fmtLabel ${selectedTarget.label} • %.1fs • $sizeLabel".format(clipSec)
                                        }.getOrNull()
                                    }
                                } ?: "Stashed ${selectedFormat.extension.uppercase()} ${selectedTarget.label} • %.1fs clip!".format(clipSec)
                                exportResult = metaSummary
                            } else {
                                exportResult = res.exceptionOrNull()?.message ?: "Export glitched out"
                            }
                        }
                    },
                    enabled = !isExporting && !isOnlineStream,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isExporting) "Cooking..." else "Stash ${selectedTarget.label}", fontWeight = FontWeight.Bold)
                }

                exportedUri?.let { uri ->
                    OutlinedButton(
                        onClick = {
                            ExpressiveHaptics.confirm(view)
                            val ok = LosslessRingtoneExporter.setAsDefaultRingtone(context, uri, selectedTarget)
                            if (ok) {
                                exportResult = "Locked in as default ${selectedTarget.label}!"
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text("Set Default", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
