package com.specttre404.lastxwave.playback

/**
 * Pure state machine for the Full Player A–B Loop Repeater.
 * Tap 1 sets A, Tap 2 sets B (clamped to >= A + 1000 ms), Tap 3 clears cleanly.
 */
data class AbLoopState(
    val pointAMs: Long? = null,
    val pointBMs: Long? = null,
) {
    val isActive: Boolean get() = pointAMs != null && pointBMs != null && pointBMs > pointAMs
    val isSettingB: Boolean get() = pointAMs != null && pointBMs == null
}

object AbLoopController {

    const val MIN_LOOP_WINDOW_MS = 1_000L

    fun resolveNextTap(
        currentPosMs: Long,
        durationMs: Long,
        state: AbLoopState,
    ): AbLoopState {
        val safePos = currentPosMs.coerceAtLeast(0L)
        val safeDur = durationMs.coerceAtLeast(0L)
        return when {
            state.pointAMs == null -> AbLoopState(pointAMs = safePos, pointBMs = null)
            state.pointBMs == null -> {
                val minB = state.pointAMs + MIN_LOOP_WINDOW_MS
                val targetB = if (safePos > minB) safePos else minB
                val clampedB = if (safeDur > minB) targetB.coerceAtMost(safeDur) else targetB
                AbLoopState(pointAMs = state.pointAMs, pointBMs = clampedB)
            }
            else -> AbLoopState(pointAMs = null, pointBMs = null)
        }
    }

    fun shouldWrapToA(currentPosMs: Long, state: AbLoopState): Boolean {
        val a = state.pointAMs ?: return false
        val b = state.pointBMs ?: return false
        return b > a && currentPosMs >= b
    }

    fun formatBadge(state: AbLoopState): String = when {
        state.pointAMs == null -> "A–B"
        state.pointBMs == null -> "A ${formatShort(state.pointAMs)} → ?"
        else -> "A ${formatShort(state.pointAMs)} ⇄ B ${formatShort(state.pointBMs)}"
    }

    private fun formatShort(ms: Long): String {
        val total = (ms.coerceAtLeast(0L) / 1000L)
        return "%d:%02d".format(total / 60L, total % 60L)
    }
}
