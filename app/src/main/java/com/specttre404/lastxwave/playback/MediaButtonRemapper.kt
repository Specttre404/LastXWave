package com.specttre404.lastxwave.playback

/**
 * Configurable BT / wired headset media-button multi-tap action remapper.
 */
enum class MediaButtonAction(val id: String, val algoLabel: String) {
    SKIP_NEXT("skip_next", "Skip Next"),
    JUMP_FORWARD_15S("jump_15s", "Jump +15s"),
    HEART_BOP("heart_bop", "Heart Bop"),
    DROP_BOOKMARK("drop_bookmark", "Drop Mix Pin"),
    FLIP_GHOST("flip_ghost", "Flip Ghost"),
    SPIN_BACK("spin_back", "Spin Back");

    companion object {
        fun fromId(raw: String?): MediaButtonAction =
            entries.firstOrNull { it.id == raw } ?: SKIP_NEXT
    }
}

/**
 * Pure deterministic multi-click detector (380 ms window for single / double / triple taps).
 */
class MediaButtonTapCounter(
    private val windowMs: Long = DEFAULT_TAP_WINDOW_MS,
) {
    private var lastTapMs: Long = -1L
    private var tapCount: Int = 0

    /**
     * Records a headset button press at [nowMs] and returns the current burst count (`1`, `2`, or `3`).
     */
    fun registerTap(nowMs: Long): Int {
        if (lastTapMs >= 0L && (nowMs - lastTapMs) in 0L..windowMs) {
            tapCount = (tapCount + 1).coerceAtMost(3)
        } else {
            tapCount = 1
        }
        lastTapMs = nowMs
        return tapCount
    }

    /**
     * Resolves whether the current burst expired and returns the finalized count, or `0` if still pending.
     */
    fun flushIfExpired(nowMs: Long): Int {
        if (tapCount <= 0 || lastTapMs < 0L) return 0
        if (nowMs - lastTapMs >= windowMs) {
            val finalized = tapCount
            reset()
            return finalized
        }
        return 0
    }

    fun reset() {
        lastTapMs = -1L
        tapCount = 0
    }

    companion object {
        const val DEFAULT_TAP_WINDOW_MS = 380L
    }
}
