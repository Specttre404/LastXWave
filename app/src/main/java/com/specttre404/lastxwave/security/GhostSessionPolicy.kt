package com.specttre404.lastxwave.security

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Single source of truth for Incognito / Ghost listening session state.
 * When active, zero play history, Pulse stats, YouTube history pings, or
 * ListenBrainz/Last.fm scrobbles leave the session.
 */
object GhostSessionPolicy {
    @Volatile
    private var activeFlag: Boolean = false

    private val _isGhostModeActive = MutableStateFlow(false)
    val isGhostModeActive: StateFlow<Boolean> = _isGhostModeActive.asStateFlow()

    /**
     * Pure recording gate: returns true only when activity logging is allowed.
     */
    fun shouldRecordActivity(isIncognito: Boolean): Boolean = !isIncognito

    fun shouldRecordActivityNow(): Boolean = shouldRecordActivity(activeFlag)

    fun setActive(active: Boolean) {
        activeFlag = active
        _isGhostModeActive.value = active
    }
}
