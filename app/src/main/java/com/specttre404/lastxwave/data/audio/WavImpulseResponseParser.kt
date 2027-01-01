package com.specttre404.lastxwave.data.audio

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

data class ParsedImpulseResponse(
    val left: FloatArray,
    val right: FloatArray,
    val sampleRate: Int,
) {
    val frameCount: Int get() = left.size
    val durationMs: Int get() = if (sampleRate > 0) ((left.size * 1000L) / sampleRate).toInt() else 0
}

/**
 * Pure-Kotlin RIFF/WAVE Impulse Response decoder supporting 16-bit PCM,
 * 24-bit PCM, and 32-bit IEEE Float (mono or stereo). Peak-normalizes output
 * to -3 dBFS safe headroom and caps length to 16,384 frames (64 x 256 FFT partitions).
 */
object WavImpulseResponseParser {
    const val MAX_FRAMES = 16_384
    private const val TARGET_PEAK = 0.70794576f // -3 dBFS

    fun parseToStereoFloatPcm(bytes: ByteArray): ParsedImpulseResponse? {
        if (bytes.size < 44) return null
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)

        if (!matchesAscii(bytes, 0, "RIFF") || !matchesAscii(bytes, 8, "WAVE")) {
            return null
        }

        var audioFormat = -1
        var numChannels = 0
        var sampleRate = 0
        var bitsPerSample = 0
        var dataOffset = -1
        var dataSize = 0

        var offset = 12
        while (offset + 8 <= bytes.size) {
            val chunkSize = buf.getInt(offset + 4)
            if (chunkSize < 0) return null
            val payloadStart = offset + 8
            val available = bytes.size - payloadStart
            if (available < 0) return null
            val safeChunkSize = chunkSize.coerceAtMost(available)

            when {
                matchesAscii(bytes, offset, "fmt ") && safeChunkSize >= 16 -> {
                    audioFormat = buf.getShort(payloadStart).toInt() and 0xFFFF
                    numChannels = buf.getShort(payloadStart + 2).toInt() and 0xFFFF
                    sampleRate = buf.getInt(payloadStart + 4)
                    bitsPerSample = buf.getShort(payloadStart + 14).toInt() and 0xFFFF
                }
                matchesAscii(bytes, offset, "data") -> {
                    dataOffset = payloadStart
                    dataSize = safeChunkSize
                    break
                }
            }
            val paddedSize = chunkSize + (chunkSize and 1)
            val next = payloadStart.toLong() + paddedSize.toLong()
            if (next > Int.MAX_VALUE) break
            offset = next.toInt()
        }

        if (dataOffset < 0 || dataSize <= 0) return null
        if (numChannels != 1 && numChannels != 2) return null
        if (sampleRate !in 8_000..384_000) return null

        val isPcm = audioFormat == 1 || audioFormat == 0xFFFE
        val isFloat = audioFormat == 3
        val bytesPerSample = bitsPerSample / 8
        if (bytesPerSample <= 0) return null
        val supported = (isPcm && (bitsPerSample == 16 || bitsPerSample == 24 || bitsPerSample == 32)) ||
            (isFloat && bitsPerSample == 32)
        if (!supported) return null

        val blockAlign = numChannels * bytesPerSample
        val totalFrames = (dataSize / blockAlign).coerceAtMost(MAX_FRAMES)
        if (totalFrames <= 0) return null

        val left = FloatArray(totalFrames)
        val right = FloatArray(totalFrames)
        var maxPeak = 0f

        for (i in 0 until totalFrames) {
            val framePos = dataOffset + i * blockAlign
            val l = readSample(bytes, framePos, bitsPerSample, isFloat)
            val r = if (numChannels == 2) readSample(bytes, framePos + bytesPerSample, bitsPerSample, isFloat) else l
            val safeL = if (l.isFinite()) l else 0f
            val safeR = if (r.isFinite()) r else 0f
            left[i] = safeL
            right[i] = safeR
            val peak = maxOf(abs(safeL), abs(safeR))
            if (peak > maxPeak) maxPeak = peak
        }

        if (maxPeak > 1.0e-6f) {
            val scale = (TARGET_PEAK / maxPeak).coerceAtMost(4.0f)
            for (i in 0 until totalFrames) {
                left[i] = (left[i] * scale).coerceIn(-1.0f, 1.0f)
                right[i] = (right[i] * scale).coerceIn(-1.0f, 1.0f)
            }
        }

        return ParsedImpulseResponse(left = left, right = right, sampleRate = sampleRate)
    }

    private fun readSample(bytes: ByteArray, pos: Int, bits: Int, isFloat: Boolean): Float {
        return when {
            isFloat && bits == 32 -> {
                ByteBuffer.wrap(bytes, pos, 4).order(ByteOrder.LITTLE_ENDIAN).float
            }
            bits == 16 -> {
                val lo = bytes[pos].toInt() and 0xFF
                val hi = bytes[pos + 1].toInt()
                val s = (hi shl 8) or lo
                s / 32768.0f
            }
            bits == 24 -> {
                val b0 = bytes[pos].toInt() and 0xFF
                val b1 = bytes[pos + 1].toInt() and 0xFF
                val b2 = bytes[pos + 2].toInt()
                val v = (b2 shl 16) or (b1 shl 8) or b0
                v / 8388608.0f
            }
            bits == 32 -> {
                val v = ByteBuffer.wrap(bytes, pos, 4).order(ByteOrder.LITTLE_ENDIAN).int
                (v.toDouble() / 2147483648.0).toFloat()
            }
            else -> 0f
        }
    }

    private fun matchesAscii(bytes: ByteArray, offset: Int, text: String): Boolean {
        if (offset < 0 || offset + text.length > bytes.size) return false
        for (i in text.indices) {
            if (bytes[offset + i] != text[i].code.toByte()) return false
        }
        return true
    }
}
