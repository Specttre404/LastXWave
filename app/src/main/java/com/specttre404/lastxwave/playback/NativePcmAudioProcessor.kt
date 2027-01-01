package com.specttre404.lastxwave.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Converts decoded Media3 PCM to Float32 and runs the C++ DSP in place.
 * The platform fallback preserves source rates through 384 kHz. Oboe output
 * instead targets its actual device rate through the native libsoxr HQ path.
 */
class NativePcmAudioProcessor(
    private val engine: NativeAudioEngine,
    private val maxOutputSampleRateHz: Int = MAX_OUTPUT_SAMPLE_RATE_HZ,
) : BaseAudioProcessor() {
    // Written on the main thread (DAC routing), read on the renderer thread.
    @Volatile
    var nativeOutputSampleRate: Int = DEFAULT_OUTPUT_SAMPLE_RATE_HZ
        private set

    val isAvailable: Boolean
        get() = engine.isAvailable

    private var nativeEncoding = NativePcmEncoding.PCM_FLOAT
    private var copyBuffer: ByteBuffer = AudioProcessor.EMPTY_BUFFER
    private var trimCombineBuffer: ByteBuffer = AudioProcessor.EMPTY_BUFFER
    private var retainedEndBuffer: ByteBuffer = AudioProcessor.EMPTY_BUFFER
    private var configuredStartTrimFrames = 0
    private var configuredEndTrimFrames = 0
    private var startTrimFramesRemaining = 0
    private var retainedEndBytes = 0
    @Volatile
    private var outputSampleRateOverrideHz: Int? = null

    fun setTrimFrameCount(startFrames: Int, endFrames: Int) {
        configuredStartTrimFrames = startFrames.coerceIn(0, MAX_TRIM_FRAMES)
        configuredEndTrimFrames = endFrames.coerceIn(0, MAX_TRIM_FRAMES)
    }

    /**
     * Begins a new input stream for gapless playback without tearing down
     * the native pipeline. Only per-stream trim accounting is reset; the
     * libsoxr resampler and every DSP filter keep their state so consecutive
     * same-format tracks join sample-exactly, exactly like one continuous
     * stream. Must only be called when the core audio format is unchanged.
     */
    fun beginStream(startFrames: Int, endFrames: Int) {
        setTrimFrameCount(startFrames, endFrames)
        startTrimFramesRemaining = configuredStartTrimFrames
        retainedEndBytes = 0
        retainedEndBuffer.clear()
    }

    /**
     * Total setter: out-of-range values are coerced into the supported window
     * (null clears the override) instead of throwing and leaving a stale
     * override from the previous track behind.
     */
    fun setOutputSampleRateOverride(sampleRateHz: Int?) {
        outputSampleRateOverrideHz =
            sampleRateHz?.coerceIn(MIN_OUTPUT_SAMPLE_RATE_HZ, MAX_OUTPUT_SAMPLE_RATE_HZ)
    }

    fun outputSampleRateFor(inputSampleRate: Int): Int =
        outputSampleRateOverrideHz
            ?: inputSampleRate.coerceIn(MIN_OUTPUT_SAMPLE_RATE_HZ, maxOutputSampleRateHz)

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (!engine.isAvailable || inputAudioFormat.channelCount !in 1..2) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        nativeEncoding = when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT -> NativePcmEncoding.PCM_I16
            C.ENCODING_PCM_24BIT -> NativePcmEncoding.PCM_I24_PACKED
            C.ENCODING_PCM_32BIT -> NativePcmEncoding.PCM_I32
            C.ENCODING_PCM_FLOAT -> NativePcmEncoding.PCM_FLOAT
            else -> return AudioProcessor.AudioFormat.NOT_SET
        }
        nativeOutputSampleRate = outputSampleRateFor(inputAudioFormat.sampleRate)
        val endTrimBytes = runCatching {
            Math.multiplyExact(configuredEndTrimFrames, inputAudioFormat.bytesPerFrame)
        }.getOrDefault(0)
        retainedEndBuffer = if (endTrimBytes > 0) {
            runCatching {
                ByteBuffer.allocateDirect(endTrimBytes).order(ByteOrder.LITTLE_ENDIAN)
            }.getOrDefault(AudioProcessor.EMPTY_BUFFER)
        } else {
            AudioProcessor.EMPTY_BUFFER
        }
        val configured = runCatching {
            engine.configureMediaProcessor(
                inputSampleRate = inputAudioFormat.sampleRate,
                outputSampleRate = nativeOutputSampleRate,
                channelCount = inputAudioFormat.channelCount,
            )
        }.getOrDefault(false)

        if (!configured) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        return AudioProcessor.AudioFormat(
            nativeOutputSampleRate,
            inputAudioFormat.channelCount,
            C.ENCODING_PCM_FLOAT,
        )
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (!inputBuffer.hasRemaining()) return
        check(!hasPendingOutput()) { "Native PCM output must be drained before more input" }

        val bytesPerFrame = inputAudioFormat.bytesPerFrame
        val frameCount = inputBuffer.remaining() / bytesPerFrame
        if (frameCount == 0) {
            inputBuffer.position(inputBuffer.limit())
            return
        }
        val originalPosition = inputBuffer.position()
        val inputByteCount = frameCount * bytesPerFrame
        val source = inputBuffer.duplicate().apply {
            limit(position() + inputByteCount)
        }
        val startTrimFrames = minOf(startTrimFramesRemaining, frameCount)
        source.position(source.position() + startTrimFrames * bytesPerFrame)
        startTrimFramesRemaining -= startTrimFrames

        if (configuredEndTrimFrames == 0) {
            processFrames(source, source.remaining() / bytesPerFrame)
            inputBuffer.position(originalPosition + inputByteCount)
            return
        }

        val totalBytes = Math.addExact(retainedEndBytes, source.remaining())
        if (trimCombineBuffer.capacity() < totalBytes) {
            trimCombineBuffer = ByteBuffer.allocateDirect(totalBytes).order(ByteOrder.LITTLE_ENDIAN)
        }
        trimCombineBuffer.clear()
        if (retainedEndBytes > 0) {
            val retained = retainedEndBuffer.duplicate().apply {
                clear()
                limit(retainedEndBytes)
            }
            trimCombineBuffer.put(retained)
        }
        trimCombineBuffer.put(source).flip()

        val endTrimBytes = configuredEndTrimFrames * bytesPerFrame
        val processByteCount = (totalBytes - endTrimBytes).coerceAtLeast(0)
        if (processByteCount > 0) {
            val processInput = trimCombineBuffer.duplicate().apply {
                clear()
                limit(processByteCount)
            }
            processFrames(processInput, processByteCount / bytesPerFrame)
        }

        retainedEndBytes = totalBytes - processByteCount
        retainedEndBuffer.clear()
        if (retainedEndBytes > 0) {
            val tail = trimCombineBuffer.duplicate().apply {
                position(processByteCount)
                limit(totalBytes)
            }
            retainedEndBuffer.put(tail)
        }
        inputBuffer.position(originalPosition + inputByteCount)
    }

    private fun processFrames(inputBuffer: ByteBuffer, frameCount: Int) {
        if (frameCount <= 0) return
        val inputByteCount = frameCount * inputAudioFormat.bytesPerFrame
        val expectedOutputFrames = if (inputAudioFormat.sampleRate == nativeOutputSampleRate) {
            frameCount
        } else {
            ((frameCount.toLong() * nativeOutputSampleRate + inputAudioFormat.sampleRate - 1L) /
                inputAudioFormat.sampleRate + RESAMPLER_OUTPUT_HEADROOM_FRAMES).toInt()
        }
        val outputByteCount = Math.multiplyExact(expectedOutputFrames, outputAudioFormat.bytesPerFrame)
        val output = replaceOutputBuffer(outputByteCount).order(ByteOrder.nativeOrder())

        val nativeInput: ByteBuffer
        val inputOffset: Int
        if (inputBuffer.isDirect) {
            nativeInput = inputBuffer
            inputOffset = inputBuffer.position()
        } else {
            if (copyBuffer.capacity() < inputByteCount) {
                copyBuffer = ByteBuffer.allocateDirect(inputByteCount).order(ByteOrder.LITTLE_ENDIAN)
            }
            copyBuffer.clear()
            val copySource = inputBuffer.duplicate()
            copySource.limit(copySource.position() + inputByteCount)
            copyBuffer.put(copySource).flip()
            nativeInput = copyBuffer
            inputOffset = 0
        }

        val processedFrames = engine.processMediaPcm(
            input = nativeInput,
            inputByteOffset = inputOffset,
            output = output,
            outputByteOffset = 0,
            frameCount = frameCount,
            encoding = nativeEncoding,
            channelCount = inputAudioFormat.channelCount,
        )
        if (processedFrames < 0) {
            throw IllegalStateException("Native PCM processing failed")
        }
        val outputCapacityFrames = output.capacity() / outputAudioFormat.bytesPerFrame
        check(processedFrames <= outputCapacityFrames) {
            "Native PCM output exceeded its buffer: $processedFrames > $outputCapacityFrames frames"
        }
        output.position(processedFrames * outputAudioFormat.bytesPerFrame)
        output.flip()
        applyStereoMirrorIfNeeded(output, processedFrames, outputAudioFormat.channelCount)
        updateLiveMetersFromFloatPcm(output, processedFrames, outputAudioFormat.channelCount)
    }

    private fun applyStereoMirrorIfNeeded(
        outputBuffer: ByteBuffer,
        frameCount: Int,
        channels: Int,
    ) {
        if (frameCount <= 0 || channels !in 1..2) return
        val bal = mirrorBalance
        val mono = mirrorMono
        val swap = mirrorChannelSwap
        val inv = mirrorPhaseInvert
        if (bal == 0f && !mono && !swap && !inv) return
        val gainL = if (bal > 0f) 1f - bal else 1f
        val gainR = if (bal < 0f) 1f + bal else 1f
        for (frame in 0 until frameCount) {
            val base = frame * channels * Float.SIZE_BYTES
            if (base + channels * Float.SIZE_BYTES > outputBuffer.limit()) break
            var l = outputBuffer.getFloat(base)
            var r = if (channels == 2) outputBuffer.getFloat(base + Float.SIZE_BYTES) else l
            l *= gainL
            r *= gainR
            if (mono && channels == 2) {
                val m = (l + r) * 0.5f
                l = m
                r = m
            }
            if (swap && channels == 2) {
                val tmp = l
                l = r
                r = tmp
            }
            if (inv) {
                l = -l
                r = -r
            }
            outputBuffer.putFloat(base, l)
            if (channels == 2) outputBuffer.putFloat(base + Float.SIZE_BYTES, r)
        }
    }

    private fun updateLiveMetersFromFloatPcm(
        outputBuffer: ByteBuffer,
        frameCount: Int,
        channels: Int,
    ) {
        if (frameCount <= 0 || channels !in 1..2) return
        val strideFrames = (frameCount / 64).coerceAtLeast(1)
        var maxL = 0f
        var maxR = 0f
        var sumSqL = 0.0
        var sumSqR = 0.0
        var sumCross = 0.0
        var sampled = 0
        var frame = 0
        while (frame < frameCount) {
            val byteIdx = frame * channels * Float.SIZE_BYTES
            if (byteIdx + channels * Float.SIZE_BYTES > outputBuffer.limit()) break
            val l = outputBuffer.getFloat(byteIdx)
            val r = if (channels == 2) outputBuffer.getFloat(byteIdx + Float.SIZE_BYTES) else l
            if (l.isFinite() && r.isFinite()) {
                val al = kotlin.math.abs(l)
                val ar = kotlin.math.abs(r)
                if (al > maxL) maxL = al
                if (ar > maxR) maxR = ar
                val ld = l.toDouble()
                val rd = r.toDouble()
                sumSqL += ld * ld
                sumSqR += rd * rd
                sumCross += ld * rd
                sampled++
            }
            frame += strideFrames
        }
        if (sampled == 0) return
        val peakLDb = if (maxL > 1e-5f) (20.0 * kotlin.math.log10(maxL.toDouble())).toFloat().coerceIn(-96f, 0f) else -96f
        val peakRDb = if (maxR > 1e-5f) (20.0 * kotlin.math.log10(maxR.toDouble())).toFloat().coerceIn(-96f, 0f) else -96f
        val rms = (sumSqL + sumSqR) / (sampled * 2.0)
        val lufs = if (rms > 1e-10) (10.0 * kotlin.math.log10(rms)).toFloat().coerceIn(-70f, 0f) else -70f
        val denom = kotlin.math.sqrt(sumSqL * sumSqR)
        val corr = if (denom > 1e-10) (sumCross / denom).toFloat().coerceIn(-1f, 1f) else 1f
        publishMeters(peakLDb, peakRDb, lufs, corr)
    }

    override fun onQueueEndOfStream() {
        if (outputAudioFormat == AudioProcessor.AudioFormat.NOT_SET) return
        // The retained input frames are encoder padding and are intentionally discarded.
        retainedEndBytes = 0
        val output = replaceOutputBuffer(
            RESAMPLER_FLUSH_CAPACITY_FRAMES * outputAudioFormat.bytesPerFrame,
        ).order(ByteOrder.nativeOrder())
        val outputFrames = engine.flushMediaProcessor(output, outputAudioFormat.channelCount)
        check(outputFrames >= 0) { "Native PCM flush failed" }
        val outputCapacityFrames = output.capacity() / outputAudioFormat.bytesPerFrame
        check(outputFrames <= outputCapacityFrames) {
            "Native PCM flush exceeded its buffer: $outputFrames > $outputCapacityFrames frames"
        }
        output.position(outputFrames * outputAudioFormat.bytesPerFrame)
        output.flip()
    }

    override fun onFlush() {
        startTrimFramesRemaining = configuredStartTrimFrames
        retainedEndBytes = 0
        retainedEndBuffer.clear()
        engine.resetMediaProcessor()
    }

    override fun onReset() {
        engine.resetMediaProcessor()
        copyBuffer = AudioProcessor.EMPTY_BUFFER
        trimCombineBuffer = AudioProcessor.EMPTY_BUFFER
        retainedEndBuffer = AudioProcessor.EMPTY_BUFFER
        configuredStartTrimFrames = 0
        configuredEndTrimFrames = 0
        startTrimFramesRemaining = 0
        retainedEndBytes = 0
    }

    internal companion object {
        private const val MIN_OUTPUT_SAMPLE_RATE_HZ = 8_000
        // Matches the native engine's accepted device-rate window (384 kHz):
        // 352.8/384 kHz Hi-Res must pass through to a capable DAC instead of
        // being force-resampled to 192 kHz while calling it Bit-Perfect.
        private const val MAX_OUTPUT_SAMPLE_RATE_HZ = 384_000
        private const val DEFAULT_OUTPUT_SAMPLE_RATE_HZ = 48_000
        private const val MAX_TRIM_FRAMES = 1_000_000
        private const val RESAMPLER_OUTPUT_HEADROOM_FRAMES = 4_096
        private const val RESAMPLER_FLUSH_CAPACITY_FRAMES = 65_536

        private val meterPeakLBits = java.util.concurrent.atomic.AtomicInteger((-96f).toBits())
        private val meterPeakRBits = java.util.concurrent.atomic.AtomicInteger((-96f).toBits())
        private val meterLufsBits = java.util.concurrent.atomic.AtomicInteger((-70f).toBits())
        private val meterCorrBits = java.util.concurrent.atomic.AtomicInteger((1f).toBits())
        private val meterUpdatedNanos = java.util.concurrent.atomic.AtomicLong(0L)

        fun publishMeters(peakLDb: Float, peakRDb: Float, lufs: Float, corr: Float) {
            meterPeakLBits.set(peakLDb.toBits())
            meterPeakRBits.set(peakRDb.toBits())
            meterLufsBits.set(lufs.toBits())
            meterCorrBits.set(corr.toBits())
            meterUpdatedNanos.set(System.nanoTime())
        }

        @Volatile private var mirrorBalance: Float = 0f
        @Volatile private var mirrorMono: Boolean = false
        @Volatile private var mirrorChannelSwap: Boolean = false
        @Volatile private var mirrorPhaseInvert: Boolean = false

        fun updateStereoChannelControls(
            balance: Float,
            monoDownmix: Boolean,
            channelSwap: Boolean,
            phaseInvert: Boolean,
        ) {
            mirrorBalance = balance.coerceIn(-1f, 1f)
            mirrorMono = monoDownmix
            mirrorChannelSwap = channelSwap
            mirrorPhaseInvert = phaseInvert
        }

        fun copyFreshMeters(out: FloatArray, maxAgeNanos: Long = 250_000_000L): Boolean {
            if (out.size < 4) return false
            val last = meterUpdatedNanos.get()
            if (last == 0L || (System.nanoTime() - last) > maxAgeNanos) return false
            out[0] = Float.fromBits(meterPeakLBits.get())
            out[1] = Float.fromBits(meterPeakRBits.get())
            out[2] = Float.fromBits(meterLufsBits.get())
            out[3] = Float.fromBits(meterCorrBits.get())
            return true
        }
    }
}
