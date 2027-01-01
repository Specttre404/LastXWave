package com.specttre404.lastxwave.data.metadata

data class NativeAudioProperties(
    val sampleRateHz: Long,
    val bitrateKbps: Long,
    val channels: Long,
    val durationMs: Long,
)

object TagLibNativeBridge {

    init {
        runCatching { System.loadLibrary("lastwave_audio") }
    }

    external fun nativeReadAudioProperties(filePath: String): LongArray?
    external fun nativeWriteMetadataAndLyrics(
        filePath: String,
        title: String?,
        artist: String?,
        album: String?,
        syncedLyrics: String?,
    ): Boolean

    fun readAudioProperties(filePath: String): NativeAudioProperties? {
        val result = runCatching { nativeReadAudioProperties(filePath) }.getOrNull() ?: return null
        if (result.size < 4) return null
        return NativeAudioProperties(
            sampleRateHz = result[0],
            bitrateKbps = result[1],
            channels = result[2],
            durationMs = result[3],
        )
    }
}
