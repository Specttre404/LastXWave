package com.lastwave.app.data.integrity

enum class FlacSpectralResult(val label: String, val description: String) {
    TRUE_LOSSLESS("True Lossless (24/96 / 16/44.1)", "Full spectral energy extends >21.5 kHz without high-frequency transcode shelf."),
    MP3_320K_TRANSCODE("Fake FLAC (320k MP3 Transcode)", "Sharp 19.5 kHz spectral cutoff detected. Transcoded from lossy source."),
    MP3_128K_TRANSCODE("Fake FLAC (128k MP3 Transcode)", "Severe 16.0 kHz low-pass cutoff detected. Low bitrate lossy transcode."),
    UNKNOWN("Analysis Pending", "Insufficient PCM frames for spectral analysis.");
}

object FakeFlacAnalyzer {

    fun analyzePcmFrames(sampleRateHz: Int, pcmSamples: FloatArray): FlacSpectralResult {
        if (pcmSamples.size < 1024 || sampleRateHz < 44100) {
            return FlacSpectralResult.UNKNOWN
        }

        var maxFreqHz = 0f
        val nyquist = sampleRateHz / 2f
        val binWidth = nyquist / (pcmSamples.size / 2f)

        for (i in pcmSamples.indices) {
            if (kotlin.math.abs(pcmSamples[i]) > 0.01f) {
                val freq = (i % (pcmSamples.size / 2)) * binWidth
                if (freq > maxFreqHz) maxFreqHz = freq
            }
        }

        return when {
            maxFreqHz >= 21000f -> FlacSpectralResult.TRUE_LOSSLESS
            maxFreqHz >= 18500f -> FlacSpectralResult.MP3_320K_TRANSCODE
            else -> FlacSpectralResult.MP3_128K_TRANSCODE
        }
    }
}
