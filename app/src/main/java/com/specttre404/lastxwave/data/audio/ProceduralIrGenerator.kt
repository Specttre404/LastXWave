package com.specttre404.lastxwave.data.audio

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln

enum class ConvolutionRoomPreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val frameCount: Int,
    val decaySeconds: Float,
    val damping: Float,
    val earlyDensity: Int,
    val seed: Long,
) {
    STUDIO_BOOTH(
        id = "studio_booth",
        label = "Studio Booth",
        subtitle = "Tight 180 ms vocal booth",
        frameCount = 8_640,
        decaySeconds = 0.042f,
        damping = 0.58f,
        earlyDensity = 6,
        seed = 0x51A0_1001L,
    ),
    VINYL_ROOM(
        id = "vinyl_room",
        label = "Vinyl Room",
        subtitle = "Warm 310 ms damped den",
        frameCount = 14_880,
        decaySeconds = 0.078f,
        damping = 0.64f,
        earlyDensity = 9,
        seed = 0x51A0_2002L,
    ),
    TOKYO_CLUB(
        id = "tokyo_club",
        label = "Tokyo Club",
        subtitle = "Punchy 340 ms low-mid room",
        frameCount = 16_320,
        decaySeconds = 0.095f,
        damping = 0.42f,
        earlyDensity = 12,
        seed = 0x51A0_3003L,
    ),
    CATHEDRAL(
        id = "cathedral",
        label = "Cathedral",
        subtitle = "Lush 341 ms hall (16,384 taps)",
        frameCount = 16_384,
        decaySeconds = 0.145f,
        damping = 0.22f,
        earlyDensity = 16,
        seed = 0x51A0_4004L,
    ),
    CAR_CABIN(
        id = "car_cabin",
        label = "Car Cabin",
        subtitle = "Crisp 95 ms dash acoustics",
        frameCount = 4_560,
        decaySeconds = 0.024f,
        damping = 0.70f,
        earlyDensity = 8,
        seed = 0x51A0_5005L,
    );

    companion object {
        const val CUSTOM_WAV_ID = "custom_wav"
        const val OFF_ID = "off"

        fun fromId(id: String?): ConvolutionRoomPreset? =
            entries.firstOrNull { it.id == id }
    }
}

/**
 * Pure-Kotlin deterministic procedural stereo impulse response generator.
 * Synthesizes early reflections, frequency-damped exponential tail, and decorrelated
 * L/R diffusion capped safely to [MAX_FRAMES] and peak-normalized to -3 dBFS.
 */
object ProceduralIrGenerator {

    const val SAMPLE_RATE = 48_000
    const val MAX_FRAMES = 16_384
    const val TARGET_PEAK_LINEAR = 0.70794578f // -3 dBFS

    data class GeneratedIr(
        val preset: ConvolutionRoomPreset,
        val left: FloatArray,
        val right: FloatArray,
        val sampleRate: Int = SAMPLE_RATE,
    ) {
        val frameCount: Int get() = left.size
        val durationMs: Int get() = ((frameCount * 1000L) / sampleRate).toInt()
    }

    fun generate(preset: ConvolutionRoomPreset): GeneratedIr {
        val frames = preset.frameCount.coerceIn(256, MAX_FRAMES)
        val left = FloatArray(frames)
        val right = FloatArray(frames)

        // Direct impulse anchor with tiny stereo width offset
        left[0] = 0.92f
        right[0] = 0.88f

        var stateL = preset.seed xor -0x61c8864680b583ebL
        var stateR = (preset.seed.rotateLeft(17)) xor -0x4498517a7b3558c5L

        fun nextSignedL(): Float {
            stateL = stateL * 6364136223846793005L + 1442695040888963407L
            val u = ((stateL ushr 40).toInt() and 0xFFFFFF) / 16777216f
            return (u * 2f) - 1f
        }

        fun nextSignedR(): Float {
            stateR = stateR * 6364136223846793005L + 1442695040888963407L
            val u = ((stateR ushr 40).toInt() and 0xFFFFFF) / 16777216f
            return (u * 2f) - 1f
        }

        // 1. Decorrelated early reflections (first ~45 ms)
        val maxEarlySamples = minOf(frames - 1, (SAMPLE_RATE * 0.045f).toInt())
        for (k in 1..preset.earlyDensity) {
            val frac = k.toFloat() / (preset.earlyDensity + 1f)
            val tapL = (12 + (frac * maxEarlySamples * (0.85f + 0.15f * nextSignedL())).toInt()).coerceIn(1, frames - 1)
            val tapR = (12 + (frac * maxEarlySamples * (0.85f + 0.15f * nextSignedR())).toInt()).coerceIn(1, frames - 1)
            val gain = (0.55f / (1f + k * 0.28f)) * if (k % 2 == 0) -1f else 1f
            left[tapL] += gain
            right[tapR] += gain * 0.96f
        }

        // 2. Frequency-damped diffuse exponential tail
        val invDecay = 1f / (preset.decaySeconds * SAMPLE_RATE).coerceAtLeast(1f)
        val baseDamp = preset.damping.coerceIn(0.05f, 0.92f)
        var lpL = 0f
        var lpR = 0f

        for (n in 1 until frames) {
            val progress = n.toFloat() / frames.toFloat()
            val env = exp(-n * invDecay)
            val tailFade = if (progress > 0.85f) (1f - progress) / 0.15f else 1f
            val dynamicDamp = (baseDamp + (1f - baseDamp) * progress * 0.5f).coerceIn(0.05f, 0.96f)
            val rawL = nextSignedL() * env * tailFade * 0.42f
            val rawR = nextSignedR() * env * tailFade * 0.42f
            lpL = rawL * (1f - dynamicDamp) + lpL * dynamicDamp
            lpR = rawR * (1f - dynamicDamp) + lpR * dynamicDamp
            left[n] += lpL
            right[n] += lpR
        }

        // 3. Peak-normalize to -3 dBFS headroom (safe against downstream convolution buildup)
        var peak = 0f
        for (n in 0 until frames) {
            val aL = abs(left[n])
            val aR = abs(right[n])
            if (aL > peak) peak = aL
            if (aR > peak) peak = aR
        }
        val norm = if (peak > 1e-6f) TARGET_PEAK_LINEAR / peak else 1f
        for (n in 0 until frames) {
            left[n] *= norm
            right[n] *= norm
        }

        return GeneratedIr(preset = preset, left = left, right = right)
    }

    fun peakDb(ir: GeneratedIr): Float {
        var peak = 0f
        for (i in ir.left.indices) {
            peak = maxOf(peak, abs(ir.left[i]), abs(ir.right[i]))
        }
        return if (peak > 1e-9f) (20.0 * ln(peak.toDouble()) / ln(10.0)).toFloat() else -96f
    }
}
