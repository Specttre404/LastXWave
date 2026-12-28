package com.lastwave.app.ui.settings

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.lastwave.app.data.audio.HearPrintEqEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.pow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HearPrintSheet(
    onApplyGains: (List<Float>) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var stepIndex by remember { mutableStateOf(0) }
    val thresholds = remember { mutableStateOf(mutableMapOf<Int, Float>()) }
    var currentThresholdDb by remember { mutableStateOf(0f) }
    var isPlayingTone by remember { mutableStateOf(false) }
    var activeAudioTrack by remember { mutableStateOf<AudioTrack?>(null) }

    val currentFreq = HearPrintEqEngine.CALIBRATION_FREQS.getOrElse(stepIndex) { 1000 }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                activeAudioTrack?.stop()
                activeAudioTrack?.release()
            }
        }
    }

    LaunchedEffect(isPlayingTone, currentFreq, currentThresholdDb) {
        if (isPlayingTone) {
            withContext(Dispatchers.IO) {
                runCatching {
                    activeAudioTrack?.stop()
                    activeAudioTrack?.release()

                    val pcm = HearPrintEqEngine.generateSineTonePcm(currentFreq)
                    val scale = 10f.pow(currentThresholdDb / 20f)
                    val scaledPcm = FloatArray(pcm.size) { pcm[it] * scale }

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
                        .setBufferSizeInBytes(maxOf(minBuf, scaledPcm.size * 4))
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build()

                    track.write(scaledPcm, 0, scaledPcm.size, AudioTrack.WRITE_BLOCKING)
                    track.play()
                    activeAudioTrack = track
                }
            }
        } else {
            runCatching {
                activeAudioTrack?.stop()
                activeAudioTrack?.release()
            }
            activeAudioTrack = null
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            runCatching {
                activeAudioTrack?.stop()
                activeAudioTrack?.release()
            }
            onDismiss()
        },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "HearPrint Ear Calibration (${stepIndex + 1}/${HearPrintEqEngine.CALIBRATION_FREQS.size})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Adjust tone until barely audible at ${currentFreq}Hz",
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
                    Text(if (isPlayingTone) "Stop Test Tone" else "Play Test Tone")
                }
                Button(
                    onClick = {
                        isPlayingTone = false
                        thresholds.value[currentFreq] = currentThresholdDb
                        if (stepIndex < HearPrintEqEngine.CALIBRATION_FREQS.lastIndex) {
                            stepIndex++
                            currentThresholdDb = 0f
                        } else {
                            val gains = HearPrintEqEngine.computeCompensated15BandEq(thresholds.value)
                            onApplyGains(gains)
                            onDismiss()
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(if (stepIndex < HearPrintEqEngine.CALIBRATION_FREQS.lastIndex) "Next Frequency" else "Calculate & Apply EQ")
                }
            }
        }
    }
}
