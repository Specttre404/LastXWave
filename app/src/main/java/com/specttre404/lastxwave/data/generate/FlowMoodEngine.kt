package com.specttre404.lastxwave.data.generate

import kotlin.math.abs

enum class MoodActivityPill(
    val id: String,
    val label: String,
    val minBpm: Int,
    val maxBpm: Int,
    val prefersFamiliarity: Float,
) {
    ENERGIZE("energize", "Energize", 118, 165, 0.55f),
    WORKOUT("workout", "Workout", 128, 185, 0.65f),
    FOCUS("focus", "Focus", 68, 114, 0.45f),
    COMMUTE("commute", "Commute", 92, 136, 0.60f),
    LATE_NIGHT("late_night", "Late Night", 60, 106, 0.50f),
    DEEP_CUTS("deep_cuts", "Deep Cuts", 60, 200, 0.12f),
}

enum class QueueTuningChip(val id: String, val label: String) {
    FAMILIAR("familiar", "Familiar"),
    DEEP_CUTS("deep_cuts", "Deep Cuts"),
    HIGHER_ENERGY("higher_energy", "Higher Energy"),
    SAME_VIBE("same_vibe", "Same Vibe"),
    SAME_TEMPO("same_tempo", "Same Tempo"),
    SHUFFLE_TAIL("shuffle_tail", "Shuffle Tail"),
}

data class FlowTunerState(
    val activeGenres: Set<String> = emptySet(),
    val minBpm: Int = 60,
    val maxBpm: Int = 200,
    /** 0f = maximum familiarity (most played), 1f = maximum discovery (deep cuts). */
    val discoveryBalance: Float = 0.45f,
    val includeUnofficial: Boolean = false,
)

data class FlowTrackCandidate<T>(
    val payload: T,
    val key: String,
    val genre: String = "",
    val bpm: Int = 110,
    val playCount: Int = 0,
    val energy: Float = 0.5f,
    val isUnofficial: Boolean = false,
)

/**
 * Pure deterministic Flow Tuner, Mood/Activity Pill ranker, and Queue Tuning ("Up Next") shaper.
 */
object FlowMoodEngine {

    fun <T> rankForFlow(
        candidates: List<FlowTrackCandidate<T>>,
        tuner: FlowTunerState,
        mood: MoodActivityPill? = null,
    ): List<T> {
        if (candidates.isEmpty()) return emptyList()
        val loBpm = mood?.minBpm ?: tuner.minBpm
        val hiBpm = mood?.maxBpm ?: tuner.maxBpm
        val discovery = mood?.let { 1f - it.prefersFamiliarity } ?: tuner.discoveryBalance.coerceIn(0f, 1f)
        val maxPlays = candidates.maxOf { it.playCount }.coerceAtLeast(1).toFloat()

        return candidates
            .filter { c -> tuner.includeUnofficial || !c.isUnofficial }
            .filter { c -> tuner.activeGenres.isEmpty() || c.genre.lowercase() in tuner.activeGenres.map { it.lowercase() } }
            .sortedByDescending { c ->
                val bpmFit = if (c.bpm in loBpm..hiBpm) 1.0 else 0.15
                val famNorm = c.playCount / maxPlays
                val famOrDisc = discovery * (1f - famNorm) + (1f - discovery) * famNorm
                val moodBonus = when (mood) {
                    MoodActivityPill.WORKOUT, MoodActivityPill.ENERGIZE -> c.energy.toDouble()
                    MoodActivityPill.LATE_NIGHT, MoodActivityPill.FOCUS -> (1f - c.energy).toDouble()
                    MoodActivityPill.DEEP_CUTS -> (1f - famNorm).toDouble()
                    else -> 0.5
                }
                bpmFit * 2.0 + famOrDisc * 2.2 + moodBonus * 1.4
            }
            .map { it.payload }
    }

    /**
     * Reshapes ONLY the remaining queue after [currentIndex], never interrupting the active track.
     */
    fun <T> tuneUpcomingQueue(
        queue: List<FlowTrackCandidate<T>>,
        currentIndex: Int,
        chip: QueueTuningChip,
        shuffleSeed: Int = 42,
    ): List<T> {
        if (queue.size <= currentIndex + 2 || currentIndex < 0) {
            return queue.map { it.payload }
        }
        val anchor = queue[currentIndex]
        val head = queue.take(currentIndex + 1).map { it.payload }
        val tail = queue.drop(currentIndex + 1)

        val reshaped = when (chip) {
            QueueTuningChip.FAMILIAR -> tail.sortedByDescending { it.playCount }
            QueueTuningChip.DEEP_CUTS -> tail.sortedBy { it.playCount }
            QueueTuningChip.HIGHER_ENERGY -> tail.sortedByDescending { it.energy * 100f + it.bpm * 0.25f }
            QueueTuningChip.SAME_VIBE -> tail.sortedByDescending { cand ->
                (if (cand.genre.equals(anchor.genre, ignoreCase = true) && anchor.genre.isNotBlank()) 2.0 else 0.0) -
                    abs(cand.energy - anchor.energy)
            }
            QueueTuningChip.SAME_TEMPO -> tail.sortedBy { abs(it.bpm - anchor.bpm) }
            QueueTuningChip.SHUFFLE_TAIL -> tail.sortedBy { (it.key.hashCode() * 31 + shuffleSeed) and Int.MAX_VALUE }
        }
        return head + reshaped.map { it.payload }
    }
}
