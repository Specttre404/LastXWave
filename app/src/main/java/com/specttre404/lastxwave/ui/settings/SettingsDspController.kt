package com.specttre404.lastxwave.ui.settings

import android.content.Context
import android.net.Uri
import com.specttre404.lastxwave.data.audio.ConvolutionRoomPreset
import com.specttre404.lastxwave.data.audio.ProceduralIrGenerator
import com.specttre404.lastxwave.data.audio.WavImpulseResponseParser
import com.specttre404.lastxwave.playback.NativeAudioEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Cohesive DSP helper handling both real RIFF/WAVE Impulse Response decoding and
 * bundled procedural room presets fed into the native C++20 partitioned convolver.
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
        preDelayMs: Float,
        nativeAudioEngine: NativeAudioEngine,
    ): IrLoadResult = withContext(Dispatchers.IO) {
        val rawBytes = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                stream.readBytes()
            }
        }.getOrNull()

        if (rawBytes == null || rawBytes.isEmpty()) {
            return@withContext IrLoadResult(false, "Ghost WAV — couldn't open that impulse file")
        }

        val parsed = WavImpulseResponseParser.parseToStereoFloatPcm(rawBytes)
            ?: return@withContext IrLoadResult(false, "Unsupported WAV — drop 16/24-bit PCM or 32-bit Float")

        val loaded = nativeAudioEngine.loadImpulseResponse(
            leftIr = parsed.left,
            rightIr = parsed.right,
            sampleRate = parsed.sampleRate,
            wetMix = wetMix,
        )
        if (loaded) {
            nativeAudioEngine.setConvolutionParams(wetMix, preDelayMs)
            IrLoadResult(
                success = true,
                statusMessage = "Custom IR locked • ${parsed.sampleRate} Hz • ${parsed.frameCount} taps (${parsed.durationMs} ms)",
            )
        } else {
            IrLoadResult(false, "Native C++20 rig sleeping — fallback active")
        }
    }

    suspend fun loadProceduralPreset(
        preset: ConvolutionRoomPreset,
        wetMix: Float,
        preDelayMs: Float,
        nativeAudioEngine: NativeAudioEngine,
    ): IrLoadResult = withContext(Dispatchers.Default) {
        val ir = ProceduralIrGenerator.generate(preset)
        val loaded = nativeAudioEngine.loadImpulseResponse(
            leftIr = ir.left,
            rightIr = ir.right,
            sampleRate = ir.sampleRate,
            wetMix = wetMix,
        )
        if (loaded) {
            nativeAudioEngine.setConvolutionParams(wetMix, preDelayMs)
            IrLoadResult(
                success = true,
                statusMessage = "${preset.label} locked • ${ir.sampleRate} Hz • ${ir.frameCount} taps (${ir.durationMs} ms)",
            )
        } else {
            IrLoadResult(false, "${preset.label} staged — native C++20 rig idle")
        }
    }

    fun clearImpulseResponse(nativeAudioEngine: NativeAudioEngine): String {
        nativeAudioEngine.clearImpulseResponse()
        return "Convolution IR bypassed — dry signal clean"
    }

    data class AutoEqImportResult(
        val profile: com.specttre404.lastxwave.data.audio.PeqProfile?,
        val statusMessage: String,
    )

    suspend fun importAutoEqTxt(
        context: Context,
        uri: Uri,
        nativeAudioEngine: NativeAudioEngine,
    ): AutoEqImportResult = withContext(Dispatchers.IO) {
        val rawText = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()
        if (rawText.isNullOrBlank()) {
            return@withContext AutoEqImportResult(null, "Ghost file — couldn't read that AutoEQ .txt")
        }
        val fileName = uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.')?.ifBlank { "AutoEQ Curve" } ?: "AutoEQ Curve"
        val profile = com.specttre404.lastxwave.data.audio.ParametricEqParser.parseAutoEqTxt(rawText, fileName)
        if (profile.bands.isEmpty()) {
            return@withContext AutoEqImportResult(null, "Zero valid Filter lines spotted in that .txt")
        }
        nativeAudioEngine.setParametricEq(true, profile.preampDb, profile.bands)
        AutoEqImportResult(
            profile = profile,
            statusMessage = "AutoEQ locked • ${profile.bands.size} PEQ bands • Preamp ${"%.1f".format(profile.preampDb)} dB",
        )
    }
}
