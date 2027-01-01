package com.specttre404.lastxwave.data.ringtone

import androidx.compose.runtime.Immutable
import com.specttre404.lastxwave.data.lyrics.LyricLine
import kotlin.math.abs

@Immutable
data class RingtoneSuggestion(
    val label: String,
    val subtitle: String,
    val startMs: Long,
    val endMs: Long,
    val peakEnergy: Float,
)

object RingtonePeakAnalyzer {

    fun analyzeEnergyProfile(
        rmsFrames: FloatArray,
        frameDurationMs: Long,
        totalDurationMs: Long,
        syncedLyrics: List<LyricLine> = emptyList(),
        clipLengthMs: Long = 30_000L,
    ): List<RingtoneSuggestion> {
        val suggestions = mutableListOf<RingtoneSuggestion>()
        if (totalDurationMs <= 0L) return suggestions

        val clipMs = clipLengthMs.coerceIn(10_000L, totalDurationMs)
        val framesPerClip = (clipMs / frameDurationMs.coerceAtLeast(1L)).toInt().coerceAtLeast(1)

        if (rmsFrames.isEmpty()) {
            val introEnd = minOf(clipMs, totalDurationMs)
            suggestions.add(RingtoneSuggestion("Clean Intro", "0:00 → ${introEnd / 1000}s", 0L, introEnd, 0.5f))
            return suggestions
        }

        // Sliding window peak energy calculation
        var maxEnergy = -1f
        var maxStartFrame = 0

        var currentSum = 0f
        for (i in 0 until minOf(framesPerClip, rmsFrames.size)) {
            currentSum += rmsFrames[i]
        }
        maxEnergy = currentSum / framesPerClip

        for (i in 1..(rmsFrames.size - framesPerClip)) {
            currentSum = currentSum - rmsFrames[i - 1] + rmsFrames[i + framesPerClip - 1]
            val avg = currentSum / framesPerClip
            if (avg > maxEnergy) {
                maxEnergy = avg
                maxStartFrame = i
            }
        }

        var hookStartMs = (maxStartFrame * frameDurationMs).coerceIn(0L, (totalDurationMs - clipMs).coerceAtLeast(0L))

        // Snap hook start to chorus lyric onset if lyrics available
        if (syncedLyrics.isNotEmpty()) {
            val candidate = syncedLyrics.firstOrNull { line ->
                line.timeMs >= hookStartMs - 5000L && line.timeMs <= hookStartMs + 5000L && line.text.isNotBlank() && line.text != "♪"
            }
            if (candidate != null) {
                hookStartMs = (candidate.timeMs - 150L).coerceAtLeast(0L)
            }
        }

        val hookEndMs = (hookStartMs + clipMs).coerceAtMost(totalDurationMs)
        suggestions.add(
            RingtoneSuggestion(
                label = "Suggested Hook",
                subtitle = "${hookStartMs / 1000}s → ${hookEndMs / 1000}s",
                startMs = hookStartMs,
                endMs = hookEndMs,
                peakEnergy = maxEnergy,
            ),
        )

        // Peak drop (secondary high-energy section >= 15s away)
        var secondaryStartFrame = -1
        var secondaryMaxEnergy = -1f
        val minFrameDistance = (15_000L / frameDurationMs).toInt().coerceAtLeast(1)

        for (i in 0..(rmsFrames.size - framesPerClip)) {
            if (abs(i - maxStartFrame) >= minFrameDistance) {
                val avg = (i until (i + framesPerClip)).map { rmsFrames[it] }.average().toFloat()
                if (avg > secondaryMaxEnergy) {
                    secondaryMaxEnergy = avg
                    secondaryStartFrame = i
                }
            }
        }

        if (secondaryStartFrame >= 0) {
            val dropStartMs = (secondaryStartFrame * frameDurationMs).coerceIn(0L, (totalDurationMs - clipMs).coerceAtLeast(0L))
            val dropEndMs = (dropStartMs + clipMs).coerceAtMost(totalDurationMs)
            suggestions.add(
                RingtoneSuggestion(
                    label = "Peak Drop",
                    subtitle = "${dropStartMs / 1000}s → ${dropEndMs / 1000}s",
                    startMs = dropStartMs,
                    endMs = dropEndMs,
                    peakEnergy = secondaryMaxEnergy,
                ),
            )
        }

        // Clean Intro
        val introEndMs = minOf(clipMs, totalDurationMs)
        if (hookStartMs > 3000L) {
            suggestions.add(
                RingtoneSuggestion(
                    label = "Clean Intro",
                    subtitle = "0:00 → ${introEndMs / 1000}s",
                    startMs = 0L,
                    endMs = introEndMs,
                    peakEnergy = (0 until minOf(framesPerClip, rmsFrames.size)).map { rmsFrames[it] }.average().toFloat(),
                ),
            )
        }

        return suggestions
    }

    fun snapToZeroCrossing(samples: ShortArray, targetIndex: Int, searchRadius: Int = 512): Int {
        if (samples.isEmpty()) return 0
        val clampedTarget = targetIndex.coerceIn(0, samples.lastIndex)
        val start = (clampedTarget - searchRadius).coerceAtLeast(0)
        val end = (clampedTarget + searchRadius).coerceAtMost(samples.lastIndex - 1)

        var bestIdx = clampedTarget
        var minSampleDiff = Int.MAX_VALUE

        for (i in start until end) {
            val s1 = samples[i].toInt()
            val s2 = samples[i + 1].toInt()
            if ((s1 <= 0 && s2 >= 0) || (s1 >= 0 && s2 <= 0)) {
                val diff = abs(s1) + abs(s2)
                if (diff < minSampleDiff) {
                    minSampleDiff = diff
                    bestIdx = i
                }
            }
        }
        return bestIdx
    }

    fun applyLinearFades(
        samples: ShortArray,
        sampleRate: Int,
        channels: Int,
        fadeInMs: Long = 300L,
        fadeOutMs: Long = 1500L,
    ) {
        if (samples.isEmpty() || sampleRate <= 0 || channels <= 0) return
        val totalFrames = samples.size / channels
        val fadeInFrames = ((fadeInMs * sampleRate) / 1000L).toInt().coerceIn(0, totalFrames)
        val fadeOutFrames = ((fadeOutMs * sampleRate) / 1000L).toInt().coerceIn(0, totalFrames)

        // Fade in
        if (fadeInFrames > 0) {
            for (frame in 0 until fadeInFrames) {
                val alpha = frame.toFloat() / fadeInFrames.toFloat()
                for (ch in 0 until channels) {
                    val idx = frame * channels + ch
                    if (idx in samples.indices) {
                        samples[idx] = (samples[idx] * alpha).toInt().toShort()
                    }
                }
            }
        }

        // Fade out
        if (fadeOutFrames > 0) {
            val startFadeOutFrame = totalFrames - fadeOutFrames
            for (frame in startFadeOutFrame until totalFrames) {
                val alpha = (totalFrames - frame).toFloat() / fadeOutFrames.toFloat()
                for (ch in 0 until channels) {
                    val idx = frame * channels + ch
                    if (idx in samples.indices) {
                        samples[idx] = (samples[idx] * alpha).toInt().toShort()
                    }
                }
            }
        }
    }
}
