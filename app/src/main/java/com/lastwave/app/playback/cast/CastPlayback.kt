package com.lastwave.app.playback.cast

import com.lastwave.app.playback.MusicPlayer

internal class CastPlayback(
    private val player: MusicPlayer,
) {
    val active: Boolean get() = false
    fun initialize() {}
    fun load(state: Any?) {}
    fun play() {}
    fun pause() {}
    fun seek(positionMs: Long) {}
    fun setSpeed(speed: Float) {}
    fun disconnect() {}
}
