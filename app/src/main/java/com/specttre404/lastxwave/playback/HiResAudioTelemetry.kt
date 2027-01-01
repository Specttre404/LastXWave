package com.specttre404.lastxwave.playback

enum class StreamAudioTier(
    val badge: String,
    val detail: String,
    val isLossless: Boolean,
    val isHiRes: Boolean,
) {
    HI_RES_192("HI-RES 24/192", "24-bit · 192 kHz FLAC", true, true),
    HI_RES_96("HI-RES 24/96", "24-bit · 96 kHz FLAC", true, true),
    LOSSLESS_CD("LOSSLESS FLAC", "16-bit · 44.1/48 kHz FLAC", true, false),
    HIGH_BITRATE("HQ STREAM", "High-Bitrate Opus / AAC", false, false),
    STANDARD("STANDARD", "Data-Saver Stream", false, false),
}

data class ResolvedStreamTelemetry(
    val tier: StreamAudioTier = StreamAudioTier.STANDARD,
    val codecLabel: String = "AAC / Opus",
    val bitDepth: Int = 16,
    val sampleRateHz: Int = 44100,
    val bitrateKbps: Int = 256,
    val sourceName: String = "Stream",
) {
    val formattedBadge: String
        get() = when {
            tier.isHiRes -> "${bitDepth}-bit / ${sampleRateHz / 1000} kHz FLAC"
            tier.isLossless -> "16-bit / 44.1 kHz FLAC"
            else -> "$bitrateKbps kbps $codecLabel"
        }
}

data class LosslessProviderHealth(
    val providerId: String,
    val status: String,
    val latencyMs: Long,
    val lastNote: String,
)

object HiResStreamPolicy {

    fun selectTargetQualityTier(
        isWifi: Boolean,
        autoDataSaver: Boolean,
        preferLossless: Boolean,
        wifiQuality: Int,
        cellularQuality: Int,
        fallbackQuality: Int = 27,
    ): Int {
        if (!preferLossless) return -1
        if (isWifi) return if (wifiQuality in listOf(27, 7, 6, 5)) wifiQuality else fallbackQuality
        return if (autoDataSaver) -1 else if (cellularQuality in listOf(27, 7, 6, 5)) cellularQuality else -1
    }

    fun classifyStream(
        mimeType: String?,
        codec: String?,
        sampleRateHz: Int,
        bitDepth: Int,
        bitrateKbps: Int,
        sourceName: String = "Engine",
    ): ResolvedStreamTelemetry {
        val isFlac = mimeType?.contains("flac", ignoreCase = true) == true ||
            codec?.contains("flac", ignoreCase = true) == true ||
            sourceName.contains("FLAC", ignoreCase = true)

        val tier = when {
            isFlac && (sampleRateHz >= 176400 || bitDepth >= 24) && sampleRateHz > 96000 -> StreamAudioTier.HI_RES_192
            isFlac && (sampleRateHz >= 88200 || bitDepth >= 24) -> StreamAudioTier.HI_RES_96
            isFlac -> StreamAudioTier.LOSSLESS_CD
            bitrateKbps >= 256 -> StreamAudioTier.HIGH_BITRATE
            else -> StreamAudioTier.STANDARD
        }

        return ResolvedStreamTelemetry(
            tier = tier,
            codecLabel = if (isFlac) "FLAC" else codec ?: "Opus",
            bitDepth = if (isFlac && bitDepth > 0) bitDepth else 16,
            sampleRateHz = if (sampleRateHz > 0) sampleRateHz else 44100,
            bitrateKbps = if (bitrateKbps > 0) bitrateKbps else 256,
            sourceName = sourceName,
        )
    }
}
