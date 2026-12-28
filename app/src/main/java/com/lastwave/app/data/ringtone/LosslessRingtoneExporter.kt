package com.lastwave.app.data.ringtone

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import androidx.compose.runtime.Immutable
import com.lastwave.app.util.runCatchingCancellable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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

object LosslessRingtoneExporter {

    private data class DecodedPcm(
        val samples: ShortArray,
        val sampleRate: Int,
        val channels: Int,
    )

    private fun decodeTrimmedPcm(
        context: Context,
        sourceUri: Uri,
        startMs: Long,
        endMs: Long,
    ): DecodedPcm? {
        val extractor = MediaExtractor()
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
            val decoder = MediaCodec.createDecoderByType(mime)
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
                        if (outBuffer != null && info.size > 0 && info.presentationTimeUs >= (startMs * 1000L - 100000L)) {
                            val shortBuf = outBuffer.asShortBuffer()
                            while (shortBuf.hasRemaining() && pcmList.size < maxSamples) {
                                pcmList.add(shortBuf.get())
                            }
                        }
                        decoder.releaseOutputBuffer(outputIndex, false)
                    }
                    outputIndex = decoder.dequeueOutputBuffer(info, 0L)
                }
            }

            decoder.stop()
            decoder.release()

            if (pcmList.isEmpty()) null else DecodedPcm(pcmList.toShortArray(), sampleRate, channels)
        } catch (_: Exception) {
            null
        } finally {
            runCatching { extractor.release() }
        }
    }

    suspend fun extractRmsWaveform(
        context: Context,
        sourceUri: Uri,
        targetBuckets: Int = 96,
    ): Pair<FloatArray, Long> = withContext(Dispatchers.IO) {
        runCatchingCancellable {
            val extractor = MediaExtractor()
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
                extractor.release()
                return@runCatchingCancellable FloatArray(targetBuckets) { 0.3f } to 180_000L
            }

            extractor.selectTrack(trackIndex)
            val durationUs = if (inputFormat.containsKey(MediaFormat.KEY_DURATION)) {
                inputFormat.getLong(MediaFormat.KEY_DURATION)
            } else 180_000_000L

            val durationMs = durationUs / 1000L
            val buckets = FloatArray(targetBuckets) { 0.2f }
            val frameBucketWidthUs = durationUs / targetBuckets.coerceAtLeast(1)

            val mime = inputFormat.getString(MediaFormat.KEY_MIME) ?: "audio/mpeg"
            val decoder = MediaCodec.createDecoderByType(mime)
            decoder.configure(inputFormat, null, null, 0)
            decoder.start()

            val info = MediaCodec.BufferInfo()
            var isEof = false
            var samplesCount = 0L

            while (!isEof && samplesCount < 500_000L) {
                val inputIndex = decoder.dequeueInputBuffer(10_000L)
                if (inputIndex >= 0) {
                    val buffer = decoder.getInputBuffer(inputIndex) ?: break
                    val sampleSize = extractor.readSampleData(buffer, 0)
                    if (sampleSize < 0) {
                        decoder.queueInputBuffer(inputIndex, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        isEof = true
                    } else {
                        val sampleTimeUs = extractor.sampleTime
                        decoder.queueInputBuffer(inputIndex, 0, sampleSize, sampleTimeUs, 0)
                        extractor.advance()
                    }
                }

                var outputIndex = decoder.dequeueOutputBuffer(info, 10_000L)
                while (outputIndex >= 0) {
                    val outBuffer = decoder.getOutputBuffer(outputIndex)
                    if (outBuffer != null && info.size > 0) {
                        val shortBuf = outBuffer.asShortBuffer()
                        val bucketIdx = ((info.presentationTimeUs / frameBucketWidthUs.toFloat()) * targetBuckets).toInt().coerceIn(0, targetBuckets - 1)
                        var sumSq = 0.0
                        var count = 0
                        while (shortBuf.hasRemaining()) {
                            val s = shortBuf.get().toDouble()
                            sumSq += s * s
                            count++
                        }
                        if (count > 0) {
                            val rms = kotlin.math.sqrt(sumSq / count).toFloat() / 32768f
                            buckets[bucketIdx] = maxOf(buckets[bucketIdx], rms)
                        }
                        samplesCount += count
                    }
                    decoder.releaseOutputBuffer(outputIndex, false)
                    outputIndex = decoder.dequeueOutputBuffer(info, 0L)
                }
            }

            decoder.stop()
            decoder.release()
            extractor.release()

            val maxRms = buckets.maxOrNull()?.coerceAtLeast(0.01f) ?: 1f
            for (i in buckets.indices) {
                buckets[i] = (buckets[i] / maxRms).coerceIn(0.1f, 1.0f)
            }

            buckets to durationMs
        }.getOrDefault(FloatArray(targetBuckets) { 0.3f } to 180_000L)
    }

    suspend fun exportTrimmedRingtone(
        context: Context,
        sourceUri: Uri,
        title: String,
        startMs: Long,
        endMs: Long,
        format: RingtoneExportFormat,
        applyFades: Boolean,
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
            if (format == RingtoneExportFormat.LOSSLESS_FLAC) {
                val tempFlacBuf = ByteArray(trimmed.size * 2 + 8192)
                val ok = runCatching {
                    com.lastwave.app.playback.NativeAudioEngine.nativeEncodePcm16ToFlac(trimmed, decoded.sampleRate, decoded.channels, tempFlacBuf)
                }.getOrDefault(false)
                if (ok) {
                    isFlac = true
                    flacBytes = tempFlacBuf
                }
            }

            val values = createRingtoneContentValues(
                title = title,
                format = format,
                extensionOverride = if (isFlac) "flac" else "wav",
                mimeTypeOverride = if (isFlac) "audio/flac" else "audio/wav",
            )
            val uri = context.contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@runCatchingCancellable Result.failure(IllegalStateException("Could not insert ringtone into MediaStore"))

            var bytesWritten = 0L
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { outStream ->
                    if (isFlac && flacBytes != null) {
                        outStream.write(flacBytes)
                        outStream.flush()
                        bytesWritten = flacBytes.size.toLong()
                    } else {
                        val pcmBytes = java.nio.ByteBuffer.allocate(trimmed.size * 2).order(java.nio.ByteOrder.LITTLE_ENDIAN).apply {
                            for (s in trimmed) putShort(s)
                        }.array()

                        val wavHeader = buildWavHeader(pcmBytes.size, decoded.sampleRate, decoded.channels)
                        outStream.write(wavHeader)
                        outStream.write(pcmBytes)
                        outStream.flush()
                        bytesWritten = (wavHeader.size + pcmBytes.size).toLong()
                    }
                }
            }.onFailure {
                context.contentResolver.delete(uri, null, null)
                return@runCatchingCancellable Result.failure(it)
            }

            if (bytesWritten > 0L && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Audio.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
            }
            Result.success(uri)
        }.getOrElse { Result.failure(it) }
    }

    fun setAsDefaultRingtone(context: Context, ringtoneUri: Uri): Boolean {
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
                RingtoneManager.TYPE_RINGTONE,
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
    ): ContentValues {
        val safeTitle = title.trim().ifBlank { "LastXWave Ringtone" }
        val ext = extensionOverride ?: format.extension
        val mime = mimeTypeOverride ?: format.mimeType
        val filename = "LastXWave_${safeTitle.replace(Regex("[^a-zA-Z0-9_]"), "_")}.$ext"

        return ContentValues().apply {
            put(MediaStore.Audio.Media.TITLE, safeTitle)
            put(MediaStore.Audio.Media.DISPLAY_NAME, filename)
            put(MediaStore.Audio.Media.MIME_TYPE, mime)
            put(MediaStore.Audio.Media.IS_RINGTONE, 1)
            put(MediaStore.Audio.Media.IS_NOTIFICATION, 0)
            put(MediaStore.Audio.Media.IS_ALARM, 0)
            put(MediaStore.Audio.Media.IS_MUSIC, 0)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Audio.Media.RELATIVE_PATH, Environment.DIRECTORY_RINGTONES + "/LastXWave")
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
        }
    }

    fun buildWavHeader(pcmDataByteLength: Int, sampleRate: Int, channels: Int, bitsPerSample: Int = 16): ByteArray {
        val totalDataLen = pcmDataByteLength + 36
        val byteRate = sampleRate * channels * (bitsPerSample / 8)
        val blockAlign = (channels * (bitsPerSample / 8)).toShort()
        val header = ByteArray(44)
        val buf = java.nio.ByteBuffer.wrap(header).order(java.nio.ByteOrder.LITTLE_ENDIAN)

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
