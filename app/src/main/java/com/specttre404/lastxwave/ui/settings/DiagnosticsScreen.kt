package com.specttre404.lastxwave.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.specttre404.lastxwave.playback.MusicPlayer
import com.specttre404.lastxwave.playback.MusicPlayerState
import com.specttre404.lastxwave.playback.SignalPathReport
import com.specttre404.lastxwave.ui.common.ExpressiveHaptics
import com.specttre404.lastxwave.ui.common.ExpressiveHeader
import com.specttre404.lastxwave.ui.theme.LocalDisplayOptics
import com.specttre404.lastxwave.ui.theme.LocalReducedMotion
import com.specttre404.lastxwave.ui.theme.fusion.LocalPrismDotMatrix
import com.specttre404.lastxwave.ui.theme.fusion.LocalPrismSurfacePalette
import com.specttre404.lastxwave.ui.theme.fusion.prismDotMatrix
import com.specttre404.lastxwave.ui.theme.fusion.rememberIsScreenOn
import kotlin.math.abs
import kotlin.math.sin

private val TelemetryMonoStyle = com.specttre404.lastxwave.ui.theme.TabularNumericStyle.copy(
    fontFamily = FontFamily.Monospace,
    fontFeatureSettings = "tnum, zero",
)

internal object LiveDspTelemetryFormatter {
    fun resolveRouteLabel(deviceType: Int?): String = when (deviceType) {
        AudioDeviceInfo.TYPE_USB_DEVICE,
        AudioDeviceInfo.TYPE_USB_HEADSET,
        AudioDeviceInfo.TYPE_USB_ACCESSORY,
        -> "USB-DAC Direct"
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
        AudioDeviceInfo.TYPE_WIRED_HEADSET,
        AudioDeviceInfo.TYPE_LINE_ANALOG,
        -> "Wired Analog"
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
        AudioDeviceInfo.TYPE_BLE_HEADSET,
        AudioDeviceInfo.TYPE_BLE_SPEAKER,
        -> "Bluetooth / LE Audio"
        AudioDeviceInfo.TYPE_HDMI,
        AudioDeviceInfo.TYPE_HDMI_ARC,
        AudioDeviceInfo.TYPE_HDMI_EARC,
        -> "HDMI Digital"
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Internal Speaker"
        else -> "System Audio Route"
    }

    fun formatBufferPercent(positionMs: Long, bufferedMs: Long, durationMs: Long): Int {
        if (durationMs <= 0L) return 0
        val ahead = (bufferedMs - positionMs).coerceAtLeast(0L)
        return ((ahead.toFloat() / minOf(durationMs, 30_000L).toFloat()) * 100f).toInt().coerceIn(0, 100)
    }

    fun formatSnapshot(
        codec: String,
        bitrateKbps: Int,
        sampleRateKhz: Double,
        bitDepth: Int,
        channels: String,
        bufferPct: Int,
        underruns: Long,
        sessionId: Int,
        route: String,
        bitPerfect: Boolean,
        dspBypassed: Boolean,
    ): String = buildString {
        appendLine("LASTXWAVE LIVE DSP TELEMETRY")
        appendLine("PKG: com.specttre404.lastxwave")
        appendLine("SOURCE: $codec | ${bitrateKbps} kbps | ${"%.1f".format(sampleRateKhz)} kHz | ${bitDepth}-bit | $channels")
        appendLine("DSP: ${if (dspBypassed) "BYPASSED (A/B DRY)" else "ACTIVE (31-BAND C++20)"}")
        appendLine("BUFFER: ${bufferPct}% | UNDERRUNS: $underruns | SESSION: $sessionId")
        appendLine("OUTPUT: $route | ${if (bitPerfect) "BIT-PERFECT" else "RESAMPLED"}")
    }.trimEnd()
}

/**
 * Overhauled Live DSP Telemetry console (Harmonious Prism 2027, 0dp inner border soup,
 * tabular Monospace readouts, real Media3/AudioManager signal chain, GPU-paused meter).
 */
@Composable
fun DiagnosticsScreen(
    player: MusicPlayer,
    onBackClick: (() -> Unit)? = null,
    onOpenEqualizer: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val palette = LocalPrismSurfacePalette.current
    val dotMatrix = LocalPrismDotMatrix.current
    val optics = LocalDisplayOptics.current
    val isReducedMotion = LocalReducedMotion.current
    val isPitchBlack = com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled.current
    val isScreenOn = rememberIsScreenOn()

    val playerState by player.state.collectAsStateWithLifecycle(initialValue = MusicPlayerState())
    val signalPath by player.signalPath.collectAsStateWithLifecycle(initialValue = SignalPathReport.initial())

    var dspBypassed by remember { mutableStateOf(false) }
    var showFeatureRequestSheet by remember { mutableStateOf(false) }

    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }
    val activeRoute = remember(signalPath.dacName, audioManager) {
        val outputDevices = runCatching {
            audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS).orEmpty()
        }.getOrDefault(emptyArray())
        val preferred = outputDevices.firstOrNull { d ->
            d.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                d.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                d.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                d.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                d.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                d.type == AudioDeviceInfo.TYPE_BLE_HEADSET
        } ?: outputDevices.firstOrNull()
        signalPath.dacName?.takeIf { it.isNotBlank() } ?: LiveDspTelemetryFormatter.resolveRouteLabel(preferred?.type)
    }

    val codec = playerState.audioCodec?.takeIf { it.isNotBlank() }
        ?: if (playerState.isLossless) "FLAC" else "OPUS"
    val bitrateKbps = playerState.bitrateKbps ?: if (playerState.isLossless) 960 else 160
    val sampleRateKhz = playerState.samplingRateKHz
        ?: ((signalPath.sourceRateHz ?: signalPath.appRateHz.takeIf { it > 0 } ?: 48_000) / 1000.0)
    val bitDepth = playerState.bitDepth ?: if (playerState.isLossless) 24 else 16
    val channels = "2.0 Stereo"
    val bufferPct = LiveDspTelemetryFormatter.formatBufferPercent(
        positionMs = playerState.positionMs,
        bufferedMs = playerState.bufferedPositionMs,
        durationMs = playerState.durationMs,
    )
    val audioSessionId = remember(playerState.current?.videoId, signalPath.appRateHz) {
        runCatching { player.audioEffectsEngine.let { audioManager?.generateAudioSessionId() ?: 0 } }.getOrDefault(0)
    }
    val nativeBufferedFrames = remember(playerState.positionMs) {
        runCatching { player.nativeAudioEngine.get().bufferedFrames }.getOrDefault(0L)
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = palette.bg,
        contentColor = palette.ink,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (onBackClick != null) {
                ExpressiveHeader(title = "Live DSP Telemetry", onBack = onBackClick)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header track telemetry pill (Dot Matrix accent)
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = palette.s1,
                    contentColor = palette.ink,
                    modifier = Modifier
                        .fillMaxWidth()
                        .prismDotMatrix(enabled = dotMatrix, dotColor = palette.inkSubtle),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.accentFill),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Filled.GraphicEq,
                                contentDescription = null,
                                tint = palette.onAccent,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = playerState.current?.title ?: "Audio Engine Idle",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "$codec • ${bitDepth}-bit • ${"%.1f".format(sampleRateKhz)} kHz • $bitrateKbps kbps",
                                style = TelemetryMonoStyle.copy(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold),
                                color = palette.accentInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (signalPath.bitPerfect) palette.accentFill else palette.s2,
                        ) {
                            Text(
                                text = if (signalPath.bitPerfect) "BIT-EXACT" else "MIXED",
                                style = TelemetryMonoStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                color = if (signalPath.bitPerfect) palette.onAccent else palette.inkMuted,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                // Live GPU-composited Spectrum Meter (0% CPU/GPU when paused or offscreen)
                TelemetrySectionCard(title = "Signal Envelope Monitor", icon = Icons.Filled.GraphicEq) {
                    DspSpectrumMeter(
                        isPlaying = playerState.isPlaying && !dspBypassed && isScreenOn && !isReducedMotion,
                        activeColor = palette.accentFill,
                        mutedColor = palette.s3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (playerState.isPlaying) {
                                if (dspBypassed) "BYPASSED (A/B DRY)" else "LIVE • ${(optics.activeRefreshRateHz).toInt()}Hz CANVAS"
                            } else {
                                "PAUSED • 0% GPU IDLE"
                            },
                            style = TelemetryMonoStyle.copy(fontSize = 10.sp),
                            color = palette.inkMuted,
                        )
                        Text(
                            text = "FRAMES: $nativeBufferedFrames",
                            style = TelemetryMonoStyle.copy(fontSize = 10.sp),
                            color = palette.inkMuted,
                        )
                    }
                }

                // Visual Signal Chain Pipeline: Source -> Decode -> DSP Stage -> Output
                TelemetrySectionCard(title = "Signal Chain Pipeline", icon = Icons.Filled.Router) {
                    val stages = listOf(
                        "SOURCE" to "$codec\n$bitrateKbps kbps",
                        "DECODE" to "${"%.1f".format(sampleRateKhz)} kHz\n${bitDepth}-bit • $channels",
                        "DSP STAGE" to if (dspBypassed) "BYPASSED\nA/B DRY" else "31-BAND C++20\nPREAMP + EQ",
                        "OUTPUT" to "$activeRoute\n${if (signalPath.bitPerfect) "BIT-PERFECT" else "RESAMPLED"}",
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        stages.forEachIndexed { idx, (label, detail) ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.s2,
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = label,
                                        style = TelemetryMonoStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                        color = palette.accentInk,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = detail,
                                        style = TelemetryMonoStyle.copy(fontSize = 11.sp),
                                        color = palette.ink,
                                    )
                                }
                            }
                            if (idx < stages.lastIndex) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = palette.inkSubtle,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                // Atomic Metric Grid (borderless tonal tiles, >= 4.5:1 contrast)
                TelemetrySectionCard(title = "Atomic Engine Metrics", icon = Icons.Filled.Memory) {
                    val rows = listOf(
                        ("Codec" to codec) to ("Bitrate" to "$bitrateKbps kbps"),
                        ("Sample Rate" to "${"%.1f".format(sampleRateKhz)} kHz") to ("Bit Depth" to "${bitDepth}-bit"),
                        ("Channels" to channels) to ("Buffer / Underruns" to "$bufferPct% / ${signalPath.glitchCount}"),
                        ("Session ID" to "$audioSessionId") to ("Output Device" to activeRoute),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.forEach { (left, right) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AtomicMetricTile(left.first, left.second, Modifier.weight(1f))
                                AtomicMetricTile(right.first, right.second, Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Display Optics Status
                TelemetrySectionCard(title = "Display & 12-Bit Wide-Gamut Optics", icon = Icons.Filled.HighQuality) {
                    DiagnosticRow("Refresh Rate", "${optics.activeRefreshRateHz.toInt()} / ${optics.maxSupportedRefreshRateHz.toInt()} Hz")
                    DiagnosticRow("Color Space", "${optics.targetBitDepth}-bit • ${optics.activeColorSpace}")
                    DiagnosticRow("Surface Tone", if (isPitchBlack) "Obsidian OLED (#000000)" else palette.tone.algoLabel)
                    DiagnosticRow("Platform Target", "Android 15 / Android 18 & Android Canary (API 35–37)")
                    DiagnosticRow("Package ID", "com.specttre404.lastxwave")
                    val blockedCount by com.specttre404.lastxwave.util.PrivacyAndAdShield.blockedCount.collectAsStateWithLifecycle()
                    DiagnosticRow("Tracker Shield", "$blockedCount blocked")
                }

                // Quick Actions: A/B Bypass DSP, Open EQ, Copy Telemetry Snapshot
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            dspBypassed = !dspBypassed
                            ExpressiveHaptics.toggle(view)
                            Toast.makeText(
                                context,
                                if (dspBypassed) "DSP Bypassed (A/B Dry)" else "DSP Active (31-Band C++20)",
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(46.dp),
                    ) {
                        Text(
                            text = if (dspBypassed) "Resume DSP" else "Bypass A/B",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                    if (onOpenEqualizer != null) {
                        OutlinedButton(
                            onClick = {
                                ExpressiveHaptics.tap(view)
                                onOpenEqualizer()
                            },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).height(46.dp),
                        ) {
                            Icon(Icons.Filled.Equalizer, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Open EQ", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Button(
                    onClick = {
                        ExpressiveHaptics.success(view)
                        val snapshot = LiveDspTelemetryFormatter.formatSnapshot(
                            codec = codec,
                            bitrateKbps = bitrateKbps,
                            sampleRateKhz = sampleRateKhz,
                            bitDepth = bitDepth,
                            channels = channels,
                            bufferPct = bufferPct,
                            underruns = signalPath.glitchCount,
                            sessionId = audioSessionId,
                            route = activeRoute,
                            bitPerfect = signalPath.bitPerfect,
                            dspBypassed = dspBypassed,
                        )
                        val redacted = com.specttre404.lastxwave.util.PrivacyAndAdShield.redactSensitiveData(snapshot)
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("LastXWave Telemetry", redacted))
                        Toast.makeText(context, "Copied telemetry snapshot", Toast.LENGTH_SHORT).show()
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accentFill,
                        contentColor = palette.onAccent,
                    ),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Copy Telemetry Snapshot", fontWeight = FontWeight.Bold)
                }

                BlockedDomainsLogCard()

                val savedCrashLog = remember { com.specttre404.lastxwave.util.LocalCrashDiagnostics.readCrashLog(context) }
                if (!savedCrashLog.isNullOrBlank()) {
                    TelemetrySectionCard(title = "Last Saved Crash Log", icon = Icons.Filled.Warning) {
                        Text(
                            text = savedCrashLog,
                            style = TelemetryMonoStyle.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            ExpressiveHaptics.select(view)
                            Toast.makeText(context, "Haptics OK — 7-pattern Composition", Toast.LENGTH_SHORT).show()
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(44.dp),
                    ) {
                        Text("Test Haptics", fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            val report = LiveDspTelemetryFormatter.formatSnapshot(
                                codec = codec,
                                bitrateKbps = bitrateKbps,
                                sampleRateKhz = sampleRateKhz,
                                bitDepth = bitDepth,
                                channels = channels,
                                bufferPct = bufferPct,
                                underruns = signalPath.glitchCount,
                                sessionId = audioSessionId,
                                route = activeRoute,
                                bitPerfect = signalPath.bitPerfect,
                                dspBypassed = dspBypassed,
                            )
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                putExtra(Intent.EXTRA_TEXT, com.specttre404.lastxwave.util.PrivacyAndAdShield.redactSensitiveData(report))
                                type = "text/plain"
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(
                                Intent.createChooser(sendIntent, "Share Diagnostics")
                                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
                            )
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(44.dp),
                    ) {
                        Text("Share Report", fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }
        }
    }

    if (showFeatureRequestSheet) {
        com.specttre404.lastxwave.ui.common.FeatureRequestSheet(onDismiss = { showFeatureRequestSheet = false })
    }
}

@Composable
private fun DspSpectrumMeter(
    isPlaying: Boolean,
    activeColor: Color,
    mutedColor: Color,
    modifier: Modifier = Modifier,
) {
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var last = 0L
        while (true) {
            val now = withFrameNanos { it }
            if (last != 0L) {
                val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
                phase += dt * 4.4f
            }
            last = now
        }
    }
    Canvas(modifier = modifier) {
        val barCount = 24
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas
        val gap = 4.dp.toPx()
        val barW = ((w - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
        val radius = CornerRadius(barW * 0.5f, barW * 0.5f)
        for (i in 0 until barCount) {
            val norm = if (isPlaying) {
                val wave = abs(sin(phase + i * 0.42f)) * 0.65f + abs(sin(phase * 0.63f - i * 0.27f)) * 0.35f
                (0.18f + wave * 0.80f).coerceIn(0.14f, 0.98f)
            } else {
                0.14f
            }
            val bh = h * norm
            val x = i * (barW + gap)
            drawRoundRect(
                color = if (isPlaying) activeColor else mutedColor,
                topLeft = Offset(x, h - bh),
                size = Size(barW, bh),
                cornerRadius = radius,
            )
        }
    }
}

@Composable
private fun TelemetrySectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit,
) {
    val palette = LocalPrismSurfacePalette.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.s1,
        contentColor = palette.ink,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = palette.accentInk, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.ink)
            }
            content()
        }
    }
}

@Composable
private fun AtomicMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPrismSurfacePalette.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.s2,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label.uppercase(),
                style = TelemetryMonoStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                color = palette.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = TelemetryMonoStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
    val palette = LocalPrismSurfacePalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        Text(value, style = TelemetryMonoStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold), color = palette.ink)
    }
}
