package com.specttre404.lastxwave.playback

object PlaybackRecoveryGuard {
    const val MAX_MID_TRACK_RECOVERIES = 2
    const val PREMATURE_END_THRESHOLD_MS = 8_000L
    const val MIN_DURATION_FOR_PREMATURE_GUARD_MS = 15_000L
    const val STALL_WATCHDOG_MS = 4_500L

    fun isPrematureTrackEnd(positionMs: Long, durationMs: Long): Boolean {
        if (durationMs < MIN_DURATION_FOR_PREMATURE_GUARD_MS) return false
        if (positionMs <= 1_000L) return false
        val remainingMs = durationMs - positionMs
        return remainingMs > PREMATURE_END_THRESHOLD_MS
    }

    fun canAttemptMidTrackRecovery(attemptsForCurrentTrack: Int): Boolean {
        return attemptsForCurrentTrack < MAX_MID_TRACK_RECOVERIES
    }

    fun shouldTriggerEarlyTransition(positionMs: Long, durationMs: Long, crossfadeMs: Long): Boolean {
        if (crossfadeMs <= 0L || durationMs <= 20_000L || positionMs < 10_000L) return false
        val remainingMs = durationMs - positionMs
        return remainingMs in 1L..crossfadeMs
    }
}
