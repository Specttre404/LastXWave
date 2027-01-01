package com.specttre404.lastxwave.ui.settings

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.specttre404.lastxwave.data.audio.HearPrintEqEngine
import com.specttre404.lastxwave.data.local.EQ_BAND_FREQS_HZ
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.pow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HearPrintSheet(
    onApplyGains: (List<Float>) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    var stepIndex by remember { mutableStateOf(0) }
    val thresholds = remember { mutableStateOf(mutableMapOf<Int, Float>()) }
    var currentThresholdDb by remember { mutableStateOf(0f) }
    var isPlayingTone by remember { mutableStateOf(false) }
    var activeAudioTrack by remember { mutableStateOf<AudioTrack?>(null) }

    val currentFreq = HearPrintEqEngine.CALIBRATION_FREQS.getOrElse(stepIndex) { 1000 }
    val targetBandFreqs = remember { EQ_BAND_FREQS_HZ.map { it.toInt() } }

    DisposableEffect(Unit) {
        onDispose {
            val _ = runCatching {
                activeAudioTrack?.stop()
                activeAudioTrack?.release()
            }
            activeAudioTrack = null
        }
    }

    // Build looping AudioTrack only when play state or frequency changes — never per slider pixel
    LaunchedEffect(isPlayingTone, currentFreq) {
        if (isPlayingTone) {
            withContext(Dispatchers.IO) {
                val _ = runCatching {
                    activeAudioTrack?.stop()
                    activeAudioTrack?.release()

                    val pcm = HearPrintEqEngine.generateSineTonePcm(currentFreq)
                    val sampleRate = 44100
                    val minBuf = AudioTrack.getMinBufferSize(
                        sampleRate,
                        AudioFormat.CHANNEL_OUT_MONO,
                        AudioFormat.ENCODING_PCM_FLOAT,
                    )
                    val track = AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                .build(),
                        )
                        .setAudioFormat(
                            AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                                .setSampleRate(sampleRate)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build(),
                        )
                        .setBufferSizeInBytes(maxOf(minBuf, pcm.size * 4))
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build()

                    track.write(pcm, 0, pcm.size, AudioTrack.WRITE_BLOCKING)
                    track.setLoopPoints(0, pcm.size, -1)
                    val initialVol = 10f.pow(currentThresholdDb / 20f).coerceIn(0.005f, 1.0f)
                    track.setVolume(initialVol)
                    track.play()
                    activeAudioTrack = track
                }
            }
        } else {
            val _ = runCatching {
                activeAudioTrack?.stop()
                activeAudioTrack?.release()
            }
            activeAudioTrack = null
        }
    }

    // Click-free live gain control on slider move
    LaunchedEffect(currentThresholdDb, activeAudioTrack) {
        val gain = 10f.pow(currentThresholdDb / 20f).coerceIn(0.005f, 1.0f)
        val _ = runCatching {
            activeAudioTrack?.setVolume(gain)
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            val _ = runCatching {
                activeAudioTrack?.stop()
                activeAudioTrack?.release()
            }
            activeAudioTrack = null
            onDismiss()
        },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "HearPrint Ear Calibration (${stepIndex + 1}/${HearPrintEqEngine.CALIBRATION_FREQS.size})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Dial this tone until it barely peeks through at ${currentFreq}Hz — zero fluff, pure ear check",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(24.dp))
            Text("${currentThresholdDb.toInt()} dB", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Slider(
                value = currentThresholdDb,
                onValueChange = { currentThresholdDb = it },
                valueRange = -12f..12f,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { isPlayingTone = !isPlayingTone },
                    colors = if (isPlayingTone) ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary) else ButtonDefaults.buttonColors(),
                ) {
                    Text(if (isPlayingTone) "Hush Tone" else "Spin Test Tone")
                }
                Button(
                    onClick = {
                        isPlayingTone = false
                        thresholds.value[currentFreq] = currentThresholdDb
                        if (stepIndex < HearPrintEqEngine.CALIBRATION_FREQS.lastIndex) {
                            stepIndex++
                            currentThresholdDb = 0f
                        } else {
                            val gains31 = HearPrintEqEngine.computeCompensatedEq(thresholds.value, targetBandFreqs)
                            onApplyGains(gains31)
                            onDismiss()
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(if (stepIndex < HearPrintEqEngine.CALIBRATION_FREQS.lastIndex) "Next Band" else "Lock 31-Band EQ")
                }
            }
        }
    }
}
