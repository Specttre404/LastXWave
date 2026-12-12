package com.lastwave.app.playback.sync

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class ListenTogetherState(
    val inRoom: Boolean = false,
    val roomCode: String? = null,
    val isHost: Boolean = false,
    val connectedPeersCount: Int = 0,
    val driftMs: Long = 0L,
)

@Singleton
class ListenTogetherManager @Inject constructor() {

    private val _state = MutableStateFlow(ListenTogetherState())
    val state: StateFlow<ListenTogetherState> = _state.asStateFlow()

    fun createRoom(): String {
        val code = (100000..999999).random().toString()
        _state.value = ListenTogetherState(
            inRoom = true,
            roomCode = code,
            isHost = true,
            connectedPeersCount = 1,
        )
        return code
    }

    fun joinRoom(code: String) {
        _state.value = ListenTogetherState(
            inRoom = true,
            roomCode = code,
            isHost = false,
            connectedPeersCount = 2,
        )
    }

    fun leaveRoom() {
        _state.value = ListenTogetherState()
    }
}
