package com.specttre404.lastxwave.data.ringtone

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import androidx.compose.runtime.Immutable
import com.specttre404.lastxwave.util.runCatchingCancellable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteOrder

@Immutable
enum class RingtoneExportFormat(
    val id: String,
    val label: String,
    val extension: String,
    val mimeType: String,
) {
    LOSSLESS_FLAC("flac", "Lossless FLAC (16-bit / 48 kHz)", "flac", "audio/flac"),
    UNIVERSAL_M4A("m4a", "Universal AAC (320 kbps M4A)", "m4a", "audio/mp4"),
}

@Immutable
enum class RingtoneTarget(
    val id: String,
    val label: String,
    val ringtoneManagerType: Int,
    val directoryName: String,
) {
    RINGTONE("ringtone", "Ringtone", RingtoneManager.TYPE_RINGTONE, "Ringtones"),
    ALARM("alarm", "Alarm", RingtoneManager.TYPE_ALARM, "Alarms"),
    NOTIFICATION("notification", "Ping / Notif", RingtoneManager.TYPE_NOTIFICATION, "Notifications");

    companion object {
        fun fromId(id: String?): RingtoneTarget =
            entries.firstOrNull { it.id == id } ?: RINGTONE
    }
}

object LosslessRingtoneExporter {

    data class PreviewPcm(
        val samples: ShortArray,
        val sampleRate: Int,
        val channels: Int,
    )

    private data class DecodedPcm(
        val samples: ShortArray,
        val sampleRate: Int,
        val channels: Int,
    )

    suspend fun decodePreviewPcmWithFades(
        context: Context,
        sourceUri: Uri,
        startMs: Long,
        endMs: Long,
        applyFades: Boolean,
    ): PreviewPcm? = withContext(Dispatchers.IO) {
        val decoded = decodeTrimmedPcm(context, sourceUri, startMs, endMs) ?: return@withContext null
        val safeStart = RingtonePeakAnalyzer.snapToZeroCrossing(decoded.samples, 0)
        val safeEnd = RingtonePeakAnalyzer.snapToZeroCrossing(decoded.samples, decoded.samples.lastIndex)
        val trimmed = decoded.samples.copyOfRange(safeStart, (safeEnd + 1).coerceAtMost(decoded.samples.size))
        if (applyFades) {
            RingtonePeakAnalyzer.applyLinearFades(trimmed, decoded.sampleRate, decoded.channels)
        }
        PreviewPcm(trimmed, decoded.sampleRate, decoded.channels)
    }

    private fun decodeTrimmedPcm(
        context: Context,
        sourceUri: Uri,
        startMs: Long,
        endMs: Long,
    ): DecodedPcm? {
        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        return try {
            extractor.setDataSource(context, sourceUri, null)
            var trackIndex = -1
            var inputFormat: MediaFormat? = null

            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME)
                if (mime?.startsWith("audio/") == true) {
                    trackIndex = i
                    inputFormat = format
                    break
                }
            }

            if (trackIndex < 0 || inputFormat == null) return null

            extractor.selectTrack(trackIndex)
            var sampleRate = inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channels = inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)

            val mime = inputFormat.getString(MediaFormat.KEY_MIME) ?: return null
            decoder = MediaCodec.createDecoderByType(mime)
            decoder.configure(inputFormat, null, null, 0)
            decoder.start()

            extractor.seekTo(startMs * 1000L, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)

            val maxSamples = (60 * sampleRate * channels).coerceAtLeast(44100)
            val pcmList = ArrayList<Short>(maxSamples)
            val info = MediaCodec.BufferInfo()
            var isEof = false

            while (!isEof && pcmList.size < maxSamples) {
                val inputIndex = decoder.dequeueInputBuffer(10_000L)
                if (inputIndex >= 0) {
                    val buffer = decoder.getInputBuffer(inputIndex)
                    if (buffer != null) {
                        val sampleSize = extractor.readSampleData(buffer, 0)
                        if (sampleSize < 0) {
                            decoder.queueInputBuffer(inputIndex, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            isEof = true
                        } else {
                            val timeUs = extractor.sampleTime
                            if (timeUs > endMs * 1000L) {
                                isEof = true
                            }
                            decoder.queueInputBuffer(inputIndex, 0, sampleSize, timeUs, 0)
                            extractor.advance()
                        }
                    }
                }

                var outputIndex = decoder.dequeueOutputBuffer(info, 10_000L)
                while (outputIndex >= 0 || outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    if (outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        val newFmt = decoder.outputFormat
                        if (newFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRate = newFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        }
                        if (newFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channels = newFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        }
                    } else if (outputIndex >= 0) {
                        val outBuffer = decoder.getOutputBuffer(outputIndex)
                        if (outBuffer != null && info.size > 0 && info.presentationTimeUs >= (startMs * 1000L - 100_000L)) {
                            val shortBuf = outBuffer.duplicate().order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                            while (shortBuf.hasRemaining() && pcmList.size < maxSamples) {
                                pcmList.add(shortBuf.get())
                            }
                        }
                        decoder.releaseOutputBuffer(outputIndex, false)
                    }
                    outputIndex = decoder.dequeueOutputBuffer(info, 0L)
                }
            }

            if (pcmList.isEmpty()) null else DecodedPcm(pcmList.toShortArray(), sampleRate, channels)
        } catch (_: Exception) {
            null
        } finally {
            val _ = runCatching { decoder?.stop() }
            val _ = runCatching { decoder?.release() }
            val _ = runCatching { extractor.release() }
        }
    }

    suspend fun extractRmsWaveform(
        context: Context,
        sourceUri: Uri,
        targetBuckets: Int = 96,
    ): Pair<FloatArray, Long> = withContext(Dispatchers.IO) {
        val safeBuckets = targetBuckets.coerceAtLeast(1)
        runCatchingCancellable {
            val extractor = MediaExtractor()
            var decoder: MediaCodec? = null
            try {
                extractor.setDataSource(context, sourceUri, null)
                var trackIndex = -1
                var inputFormat: MediaFormat? = null

                for (i in 0 until extractor.trackCount) {
                    val format = extractor.getTrackFormat(i)
                    val mime = format.getString(MediaFormat.KEY_MIME)
                    if (mime?.startsWith("audio/") == true) {
                        trackIndex = i
                        inputFormat = format
                        break
                    }
                }

                if (trackIndex < 0 || inputFormat == null) {
                    return@runCatchingCancellable FloatArray(safeBuckets) { 0.3f } to 180_000L
                }

                extractor.selectTrack(trackIndex)
                val durationUs = if (inputFormat.containsKey(MediaFormat.KEY_DURATION)) {
                    inputFormat.getLong(MediaFormat.KEY_DURATION).coerceAtLeast(1_000_000L)
                } else {
                    180_000_000L
                }

                val durationMs = durationUs / 1000L
                val buckets = FloatArray(safeBuckets) { 0.12f }
                val frameBucketWidthUs = (durationUs / safeBuckets).coerceAtLeast(1L)

                val mime = inputFormat.getString(MediaFormat.KEY_MIME) ?: "audio/mpeg"
                decoder = MediaCodec.createDecoderByType(mime)
                decoder.configure(inputFormat, null, null, 0)
                decoder.start()

                val info = MediaCodec.BufferInfo()
                for (bucketIdx in 0 until safeBuckets) {
                    val targetUs = (bucketIdx * frameBucketWidthUs).coerceIn(0L, durationUs)
                    extractor.seekTo(targetUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                    decoder.flush()

                    var framesRead = 0
                    var attempts = 0
                    var bucketPeakRms = 0f

                    while (framesRead < 2 && attempts < 10) {
                        attempts++
                        val inputIndex = decoder.dequeueInputBuffer(8_000L)
                        if (inputIndex >= 0) {
                            val buffer = decoder.getInputBuffer(inputIndex)
                            if (buffer != null) {
                                val sampleSize = extractor.readSampleData(buffer, 0)
                                if (sampleSize < 0) {
                                    decoder.queueInputBuffer(inputIndex, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                } else {
                                    decoder.queueInputBuffer(inputIndex, 0, sampleSize, extractor.sampleTime, 0)
                                    extractor.advance()
                                }
                            }
                        }

                        var outputIndex = decoder.dequeueOutputBuffer(info, 8_000L)
                        while (outputIndex >= 0) {
                            val outBuffer = decoder.getOutputBuffer(outputIndex)
                            if (outBuffer != null && info.size > 0) {
                                val shortBuf = outBuffer.duplicate().order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                                var sumSq = 0.0
                                var count = 0
                                while (shortBuf.hasRemaining()) {
                                    val s = shortBuf.get().toDouble()
                                    sumSq += s * s
                                    count++
                                }
                                if (count > 0) {
                                    val rms = kotlin.math.sqrt(sumSq / count).toFloat() / 32768f
                                    if (rms > bucketPeakRms) bucketPeakRms = rms
                                }
                                framesRead++
                            }
                            decoder.releaseOutputBuffer(outputIndex, false)
                            if (framesRead >= 2) break
                            outputIndex = decoder.dequeueOutputBuffer(info, 0L)
                        }
                    }
                    buckets[bucketIdx] = maxOf(buckets[bucketIdx], bucketPeakRms)
                }

                val maxRms = buckets.maxOrNull()?.coerceAtLeast(0.01f) ?: 1f
                for (i in buckets.indices) {
                    buckets[i] = (buckets[i] / maxRms).coerceIn(0.1f, 1.0f)
                }

                buckets to durationMs
            } finally {
                val _ = runCatching { decoder?.stop() }
                val _ = runCatching { decoder?.release() }
                val _ = runCatching { extractor.release() }
            }
        }.getOrDefault(FloatArray(safeBuckets) { 0.3f } to 180_000L)
    }

    /**
     * Native 320 kbps AAC-LC encoder into an MP4/M4A container via Android's built-in
     * MediaCodec + MediaMuxer. Returns true only when a valid non-empty file is finalized.
     */
    private fun encodePcm16ToM4a(
        samples: ShortArray,
        sampleRate: Int,
        channels: Int,
        outputFile: File,
    ): Boolean {
        if (samples.isEmpty() || sampleRate <= 0 || channels <= 0) return false
        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        return try {
            val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, channels).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, 320_000)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16_384)
            }
            encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            encoder.start()

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var trackIndex = -1

            val pcmBytes = java.nio.ByteBuffer.allocate(samples.size * 2)
                .order(ByteOrder.LITTLE_ENDIAN)
                .apply {
                    for (s in samples) putShort(s)
                }
                .array()

            val info = MediaCodec.BufferInfo()
            var inputOffset = 0
            var inputDone = false
            var outputDone = false
            val bytesPerFrame = (channels * 2).coerceAtLeast(2)

            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = encoder.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = encoder.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            inBuf.clear()
                            val remaining = pcmBytes.size - inputOffset
                            if (remaining <= 0) {
                                val ptsUs = ((inputOffset / bytesPerFrame) * 1_000_000L) / sampleRate
                                encoder.queueInputBuffer(inIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                val chunk = minOf(remaining, inBuf.remaining())
                                val alignedChunk = (chunk / bytesPerFrame) * bytesPerFrame
                                val toCopy = if (alignedChunk > 0) alignedChunk else remaining
                                val ptsUs = ((inputOffset / bytesPerFrame) * 1_000_000L) / sampleRate
                                inBuf.put(pcmBytes, inputOffset, toCopy)
                                inputOffset += toCopy
                                val flags = if (inputOffset >= pcmBytes.size) MediaCodec.BUFFER_FLAG_END_OF_STREAM else 0
                                if (flags != 0) inputDone = true
                                encoder.queueInputBuffer(inIdx, 0, toCopy, ptsUs, flags)
                            }
                        }
                    }
                }

                var outIdx = encoder.dequeueOutputBuffer(info, 10_000L)
                while (outIdx >= 0 || outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        if (!muxerStarted) {
                            trackIndex = muxer.addTrack(encoder.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                    } else if (outIdx >= 0) {
                        val outBuf = encoder.getOutputBuffer(outIdx)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                            info.size = 0
                        }
                        if (outBuf != null && info.size > 0 && muxerStarted && trackIndex >= 0) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            muxer.writeSampleData(trackIndex, outBuf, info)
                        }
                        encoder.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                            break
                        }
                    }
                    outIdx = encoder.dequeueOutputBuffer(info, 0L)
                }
            }
            muxerStarted && outputFile.exists() && outputFile.length() > 0L
        } catch (_: Exception) {
            false
        } finally {
            val _ = runCatching { encoder?.stop() }
            val _ = runCatching { encoder?.release() }
            val _ = runCatching { if (muxerStarted) muxer?.stop() }
            val _ = runCatching { muxer?.release() }
        }
    }

    suspend fun exportTrimmedRingtone(
        context: Context,
        sourceUri: Uri,
        title: String,
        startMs: Long,
        endMs: Long,
        format: RingtoneExportFormat,
        applyFades: Boolean,
        target: RingtoneTarget = RingtoneTarget.RINGTONE,
    ): Result<Uri> = withContext(Dispatchers.IO) {
        if (sourceUri == Uri.EMPTY || sourceUri.scheme.equals("http", true) || sourceUri.scheme.equals("https", true)) {
            return@withContext Result.failure(IllegalStateException("Download this track first to trim and export a ringtone."))
        }

        runCatchingCancellable {
            val decoded = decodeTrimmedPcm(context, sourceUri, startMs, endMs)
                ?: return@runCatchingCancellable Result.failure(IllegalStateException("Could not decode audio track for ringtone export."))

            val safeStart = RingtonePeakAnalyzer.snapToZeroCrossing(decoded.samples, 0)
            val safeEnd = RingtonePeakAnalyzer.snapToZeroCrossing(decoded.samples, decoded.samples.lastIndex)
            val trimmed = decoded.samples.copyOfRange(safeStart, (safeEnd + 1).coerceAtMost(decoded.samples.size))

            if (applyFades) {
                RingtonePeakAnalyzer.applyLinearFades(trimmed, decoded.sampleRate, decoded.channels)
            }

            var flacBytes: ByteArray? = null
            var isFlac = false
            var tempM4aFile: File? = null
            var isM4a = false

            if (format == RingtoneExportFormat.LOSSLESS_FLAC) {
                val encoded = runCatching {
                    com.specttre404.lastxwave.playback.NativeAudioEngine.nativeEncodePcm16ToFlac(trimmed, decoded.sampleRate, decoded.channels)
                }.getOrNull()
                if (encoded != null && encoded.isNotEmpty()) {
                    isFlac = true
                    flacBytes = encoded
                }
            } else if (format == RingtoneExportFormat.UNIVERSAL_M4A) {
                val candidate = File(context.cacheDir, "lw_ringtone_${System.nanoTime()}.m4a")
                val ok = encodePcm16ToM4a(trimmed, decoded.sampleRate, decoded.channels, candidate)
                if (ok) {
                    isM4a = true
                    tempM4aFile = candidate
                } else {
                    val _ = runCatching { candidate.delete() }
                }
            }

            val finalExt = when {
                isFlac -> "flac"
                isM4a -> "m4a"
                else -> "wav"
            }
            val finalMime = when {
                isFlac -> "audio/flac"
                isM4a -> "audio/mp4"
                else -> "audio/wav"
            }

            val values = createRingtoneContentValues(
                title = title,
                format = format,
                extensionOverride = finalExt,
                mimeTypeOverride = finalMime,
                target = target,
            )
            val uri = context.contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                ?: run {
                    val _ = runCatching { tempM4aFile?.delete() }
                    return@runCatchingCancellable Result.failure(IllegalStateException("Could not insert ringtone into MediaStore"))
                }

            var bytesWritten = 0L
            try {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { outStream ->
                        when {
                            isFlac && flacBytes != null -> {
                                outStream.write(flacBytes)
                                outStream.flush()
                                bytesWritten = flacBytes.size.toLong()
                            }
                            isM4a && tempM4aFile != null -> {
                                tempM4aFile.inputStream().use { inStream ->
                                    bytesWritten = inStream.copyTo(outStream)
                                }
                                outStream.flush()
                            }
                            else -> {
                                val pcmBytes = java.nio.ByteBuffer.allocate(trimmed.size * 2).order(ByteOrder.LITTLE_ENDIAN).apply {
                                    for (s in trimmed) putShort(s)
                                }.array()

                                val wavHeader = buildWavHeader(pcmBytes.size, decoded.sampleRate, decoded.channels)
                                outStream.write(wavHeader)
                                outStream.write(pcmBytes)
                                outStream.flush()
                                bytesWritten = (wavHeader.size + pcmBytes.size).toLong()
                            }
                        }
                    }
                }.onFailure {
                    context.contentResolver.delete(uri, null, null)
                    return@runCatchingCancellable Result.failure(it)
                }
            } finally {
                val _ = runCatching { tempM4aFile?.delete() }
            }

            if (bytesWritten > 0L && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Audio.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
            }
            Result.success(uri)
        }.getOrElse { Result.failure(it) }
    }

    fun setAsDefaultRingtone(
        context: Context,
        ringtoneUri: Uri,
        target: RingtoneTarget = RingtoneTarget.RINGTONE,
    ): Boolean {
        if (!Settings.System.canWrite(context)) {
            val intent = android.content.Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            return false
        }

        return try {
            RingtoneManager.setActualDefaultRingtoneUri(
                context,
                target.ringtoneManagerType,
                ringtoneUri,
            )
            true
        } catch (_: Exception) {
            false
        }
    }

    fun createRingtoneContentValues(
        title: String,
        format: RingtoneExportFormat,
        extensionOverride: String? = null,
        mimeTypeOverride: String? = null,
        target: RingtoneTarget = RingtoneTarget.RINGTONE,
    ): ContentValues {
        val safeTitle = title.trim().ifBlank { "LastXWave Cut" }
        val ext = extensionOverride ?: format.extension
        val mime = mimeTypeOverride ?: format.mimeType
        val filename = "LastXWave_${target.id}_${safeTitle.replace(Regex("[^a-zA-Z0-9_]"), "_")}.$ext"

        return ContentValues().apply {
            put(MediaStore.Audio.Media.TITLE, safeTitle)
            put(MediaStore.Audio.Media.DISPLAY_NAME, filename)
            put(MediaStore.Audio.Media.MIME_TYPE, mime)
            put(MediaStore.Audio.Media.IS_RINGTONE, if (target == RingtoneTarget.RINGTONE) 1 else 0)
            put(MediaStore.Audio.Media.IS_NOTIFICATION, if (target == RingtoneTarget.NOTIFICATION) 1 else 0)
            put(MediaStore.Audio.Media.IS_ALARM, if (target == RingtoneTarget.ALARM) 1 else 0)
            put(MediaStore.Audio.Media.IS_MUSIC, 0)

            put(MediaStore.Audio.Media.RELATIVE_PATH, "${target.directoryName}/LastXWave")
            put(MediaStore.Audio.Media.IS_PENDING, 1)
        }
    }

    fun buildWavHeader(pcmDataByteLength: Int, sampleRate: Int, channels: Int, bitsPerSample: Int = 16): ByteArray {
        val totalDataLen = pcmDataByteLength + 36
        val byteRate = sampleRate * channels * (bitsPerSample / 8)
        val blockAlign = (channels * (bitsPerSample / 8)).toShort()
        val header = ByteArray(44)
        val buf = java.nio.ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)

        buf.put("RIFF".toByteArray(Charsets.US_ASCII))
        buf.putInt(totalDataLen)
        buf.put("WAVE".toByteArray(Charsets.US_ASCII))
        buf.put("fmt ".toByteArray(Charsets.US_ASCII))
        buf.putInt(16)
        buf.putShort(1.toShort())
        buf.putShort(channels.toShort())
        buf.putInt(sampleRate)
        buf.putInt(byteRate)
        buf.putShort(blockAlign)
        buf.putShort(bitsPerSample.toShort())
        buf.put("data".toByteArray(Charsets.US_ASCII))
        buf.putInt(pcmDataByteLength)

        return header
    }
}
