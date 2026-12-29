package com.lastwave.app.ui.settings

import android.content.Context
import android.net.Uri
import com.lastwave.app.data.audio.WavImpulseResponseParser
import com.lastwave.app.playback.NativeAudioEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Cohesive DSP helper extracted from [SettingsViewModel] to handle real
 * RIFF/WAVE Impulse Response decoding and native C++20 partitioned convolver uploads.
 */
object SettingsDspController {

    data class IrLoadResult(
        val success: Boolean,
        val statusMessage: String,
    )

    suspend fun loadImpulseResponse(
        context: Context,
        uri: Uri,
        wetMix: Float,
        nativeAudioEngine: NativeAudioEngine,
    ): IrLoadResult = withContext(Dispatchers.IO) {
        val rawBytes = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                stream.readBytes()
            }
        }.getOrNull()

        if (rawBytes == null || rawBytes.isEmpty()) {
            return@withContext IrLoadResult(false, "Could not open impulse WAV file")
        }

        val parsed = WavImpulseResponseParser.parseToStereoFloatPcm(rawBytes)
            ?: return@withContext IrLoadResult(false, "Unsupported WAV format (use 16/24-bit PCM or 32-bit Float)")

        val loaded = nativeAudioEngine.loadImpulseResponse(
            leftIr = parsed.left,
            rightIr = parsed.right,
            sampleRate = parsed.sampleRate,
            wetMix = wetMix,
        )
        if (loaded) {
            IrLoadResult(
                success = true,
                statusMessage = "IR loaded • ${parsed.sampleRate} Hz • ${parsed.frameCount} taps (${parsed.durationMs} ms)",
            )
        } else {
            IrLoadResult(false, "Native C++20 DSP engine unavailable — fallback active")
        }
    }

    fun clearImpulseResponse(nativeAudioEngine: NativeAudioEngine): String {
        nativeAudioEngine.clearImpulseResponse()
        return "Convolution IR cleared"
    }
}
