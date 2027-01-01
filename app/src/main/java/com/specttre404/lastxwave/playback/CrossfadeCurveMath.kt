package com.specttre404.lastxwave.playback

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class CrossfadeCurve(val id: String, val algoLabel: String) {
    EQUAL_POWER("equal_power", "Equal Power"),
    LINEAR("linear", "Linear Fade"),
    DIP("dip", "Club Dip (-6 dB)");

    companion object {
        fun fromId(raw: String?): CrossfadeCurve =
            entries.firstOrNull { it.id == raw?.trim()?.lowercase() } ?: EQUAL_POWER
    }
}

object CrossfadeCurveMath {
    private const val HALF_PI = (PI * 0.5).toFloat()

    /**
     * Returns `(outgoingGain, incomingGain)` for normalized progress `[0f, 1f]`.
     */
    fun computeCrossfadeGains(
        progress: Float,
        curve: CrossfadeCurve,
    ): Pair<Float, Float> {
        val t = if (progress.isFinite()) progress.coerceIn(0f, 1f) else 0f
        return when (curve) {
            CrossfadeCurve.EQUAL_POWER -> {
                val angle = t * HALF_PI
                cos(angle).coerceIn(0f, 1f) to sin(angle).coerceIn(0f, 1f)
            }
            CrossfadeCurve.LINEAR -> (1f - t) to t
            CrossfadeCurve.DIP -> {
                val out = 1f - t
                (out * out) to (t * t)
            }
        }
    }

    /**
     * Preserves true gapless transitions for consecutive tracks belonging to the same album.
     */
    fun shouldSuppressCrossfadeForGaplessAlbum(
        currentTrack: PlayableTrack?,
        nextTrack: PlayableTrack?,
        guardEnabled: Boolean,
    ): Boolean {
        if (!guardEnabled || currentTrack == null || nextTrack == null) return false
        val curAlbum = currentTrack.album?.trim()?.lowercase().orEmpty()
        val nxtAlbum = nextTrack.album?.trim()?.lowercase().orEmpty()
        if (curAlbum.isBlank() || nxtAlbum.isBlank() || curAlbum != nxtAlbum) return false
        val curArtist = currentTrack.artist.trim().lowercase()
        val nxtArtist = nextTrack.artist.trim().lowercase()
        return curArtist.isNotBlank() && curArtist == nxtArtist
    }
}
