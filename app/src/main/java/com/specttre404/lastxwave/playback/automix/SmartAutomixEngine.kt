package com.specttre404.lastxwave.playback.automix

import android.os.Build
import com.specttre404.lastxwave.playback.PlayableTrack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

data class AutomixTransitionPlan(
    val shouldAutomix: Boolean,
    val isLongTrackOomGuard: Boolean = false,
    val isMediaTekGuardActive: Boolean = false,
    val isSameAlbumGapless: Boolean = false,
    val transitionDurationMs: Long = 8000L,
    val speedRampFactor: Float = 1.0f,
    val reason: String = "Normal Automix",
)

data class BeatMatchPlan(
    val transitionDurationMs: Long,
    val incomingStartTempoRatio: Float,
    val outgoingGainCurve: List<Float>,
    val incomingGainCurve: List<Float>,
    val isTempoStretchEligible: Boolean,
)

@Singleton
class SmartAutomixEngine @Inject constructor() {

    private val _automixProgress = MutableStateFlow<Float?>(null)
    val automixProgress: StateFlow<Float?> = _automixProgress.asStateFlow()

    companion object {
        const val OOM_GUARD_DURATION_MS = 480_000L // 8 minutes

        fun isMediaTekChipset(): Boolean {
            val hardware = Build.HARDWARE.lowercase(Locale.ROOT)
            val board = Build.BOARD.lowercase(Locale.ROOT)
            val manufacturer = Build.MANUFACTURER.lowercase(Locale.ROOT)
            return hardware.contains("mt") || hardware.contains("mediatek") ||
                board.contains("mt") || board.contains("mediatek") ||
                manufacturer.contains("mediatek")
        }
    }

    fun calculateBeatIntervalMs(bpm: Int): Long {
        val safeBpm = bpm.coerceIn(60, 200)
        return 60_000L / safeBpm
    }

    fun calculatePhraseDurationMs(bpm: Int, bars: Int = 8): Long {
        val beatMs = calculateBeatIntervalMs(bpm)
        return beatMs * 4 * bars.coerceIn(4, 16)
    }

    fun computeBeatMatchedTransition(
        outgoingBpm: Float,
        incomingBpm: Float,
        phraseBars: Int = 8,
    ): BeatMatchPlan {
        val outBpm = outgoingBpm.takeIf { it > 0f } ?: 120f
        val inBpm = incomingBpm.takeIf { it > 0f } ?: 120f

        val effectiveInBpm = when {
            kotlin.math.abs(outBpm * 2f - inBpm) < 6f -> inBpm / 2f
            kotlin.math.abs(outBpm / 2f - inBpm) < 6f -> inBpm * 2f
            else -> inBpm
        }

        val bpmDeltaPct = kotlin.math.abs(outBpm - effectiveInBpm) / outBpm
        val isTempoStretchEligible = bpmDeltaPct <= 0.12f

        val totalBeats = (phraseBars.coerceIn(4, 16) * 4)
        val transitionDurationMs = ((totalBeats * 60_000f) / outBpm).toLong().coerceIn(3_000L, 16_000L)

        val tempoRatio = if (isTempoStretchEligible) {
            (outBpm / effectiveInBpm).coerceIn(0.88f, 1.12f)
        } else 1.0f

        val steps = 10
        val outGains = mutableListOf<Float>()
        val inGains = mutableListOf<Float>()

        for (i in 0..steps) {
            val t = i.toFloat() / steps.toFloat()
            val angle = (t * Math.PI / 2.0)
            outGains.add(kotlin.math.cos(angle).toFloat())
            inGains.add(kotlin.math.sin(angle).toFloat())
        }

        return BeatMatchPlan(
            transitionDurationMs = transitionDurationMs,
            incomingStartTempoRatio = tempoRatio,
            outgoingGainCurve = outGains,
            incomingGainCurve = inGains,
            isTempoStretchEligible = isTempoStretchEligible,
        )
    }

    fun evaluateTransition(
        outgoing: PlayableTrack?,
        incoming: PlayableTrack?,
        durationMs: Long,
        automixEnabled: Boolean,
    ): AutomixTransitionPlan {
        if (!automixEnabled || outgoing == null || incoming == null) {
            return AutomixTransitionPlan(shouldAutomix = false, reason = "Automix disabled or null track")
        }

        // 1. Smart Album-Gapless Skip
        val sameAlbum = !outgoing.album.isNullOrBlank() &&
            outgoing.album.equals(incoming.album, ignoreCase = true)
        if (sameAlbum) {
            return AutomixTransitionPlan(
                shouldAutomix = false,
                isSameAlbumGapless = true,
                reason = "Same album consecutive tracks: gapless flow preserved",
            )
        }

        // 2. >8-Minute Track OOM Guard
        val isLongTrack = durationMs > OOM_GUARD_DURATION_MS
        if (isLongTrack) {
            return AutomixTransitionPlan(
                shouldAutomix = true,
                isLongTrackOomGuard = true,
                transitionDurationMs = 3000L, // Short boundary fade
                reason = "Track > 8 min: boundary fade OOM guard active",
            )
        }

        // 3. MediaTek SoC Speed-Change Guard
        val isMediaTek = isMediaTekChipset()
        val clampedSpeedRamp = if (isMediaTek) 1.02f else 1.08f

        return AutomixTransitionPlan(
            shouldAutomix = true,
            isMediaTekGuardActive = isMediaTek,
            transitionDurationMs = 8000L,
            speedRampFactor = clampedSpeedRamp,
            reason = if (isMediaTek) "MediaTek guard clamped tempo ramp" else "Harmonic Automix transition",
        )
    }

    fun updateTransitionProgress(progress: Float?) {
        _automixProgress.value = progress
    }
}
