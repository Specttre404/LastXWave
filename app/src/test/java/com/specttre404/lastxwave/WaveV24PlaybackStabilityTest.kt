package com.specttre404.lastxwave

import com.specttre404.lastxwave.playback.PlaybackRecoveryGuard
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveV24PlaybackStabilityTest {

    private fun findFile(path: String): File {
        val f1 = File(path)
        if (f1.exists()) return f1
        val f2 = File("../$path")
        if (f2.exists()) return f2
        return f1
    }

    @Test
    fun testPrematureEofGuardMath() {
        assertTrue(PlaybackRecoveryGuard.isPrematureTrackEnd(positionMs = 42_000L, durationMs = 210_000L))
        assertFalse(PlaybackRecoveryGuard.isPrematureTrackEnd(positionMs = 207_500L, durationMs = 210_000L))
        assertFalse(PlaybackRecoveryGuard.isPrematureTrackEnd(positionMs = 5_000L, durationMs = 0L))

        assertTrue(PlaybackRecoveryGuard.canAttemptMidTrackRecovery(attemptsForCurrentTrack = 0))
        assertTrue(PlaybackRecoveryGuard.canAttemptMidTrackRecovery(attemptsForCurrentTrack = 1))
        assertFalse(PlaybackRecoveryGuard.canAttemptMidTrackRecovery(attemptsForCurrentTrack = 2))
    }

    @Test
    fun testCrossfadeAndAutomixPrematureSkipGuard() {
        assertFalse(PlaybackRecoveryGuard.shouldTriggerEarlyTransition(positionMs = 5_000L, durationMs = 210_000L, crossfadeMs = 4_000L))
        assertFalse(PlaybackRecoveryGuard.shouldTriggerEarlyTransition(positionMs = 180_000L, durationMs = 210_000L, crossfadeMs = 0L))
        assertFalse(PlaybackRecoveryGuard.shouldTriggerEarlyTransition(positionMs = 5_000L, durationMs = 15_000L, crossfadeMs = 4_000L))

        assertTrue(PlaybackRecoveryGuard.shouldTriggerEarlyTransition(positionMs = 207_000L, durationMs = 210_000L, crossfadeMs = 4_000L))
    }

    @Test
    fun testMusicPlayerWiredWithRecoveryAndStallWatchdog() {
        val playerText = findFile("src/main/java/com/specttre404/lastxwave/playback/MusicPlayer.kt").readText()
        assertTrue("MusicPlayer must use PlaybackRecoveryGuard.isPrematureTrackEnd", playerText.contains("PlaybackRecoveryGuard.isPrematureTrackEnd"))
        assertTrue("MusicPlayer must use PlaybackRecoveryGuard.canAttemptMidTrackRecovery", playerText.contains("PlaybackRecoveryGuard.canAttemptMidTrackRecovery"))
        assertTrue("MusicPlayer must use PlaybackRecoveryGuard.shouldTriggerEarlyTransition", playerText.contains("PlaybackRecoveryGuard.shouldTriggerEarlyTransition"))
        assertTrue("MusicPlayer must check STALL_WATCHDOG_MS", playerText.contains("STALL_WATCHDOG_MS"))
        assertTrue("MusicPlayer must invalidateCache inside recoverMidTrack", playerText.contains("invalidateCache"))
        assertTrue("MusicPlayer must update lastKnownGoodPositionMs", playerText.contains("lastKnownGoodPositionMs ="))
        assertTrue("MusicPlayer must check lastObservedPositionMs in stall watchdog", playerText.contains("lastObservedPositionMs"))
    }

    @Test
    fun testSymbioteContextUnwrapAndUsbDacGainHook() {
        val symbioteText = findFile("src/main/java/com/specttre404/lastxwave/ui/theme/SymbioteThemeTransition.kt").readText()
        assertTrue("SymbioteThemeTransition must unwrap baseContext to Activity", symbioteText.contains("baseContext"))
        assertTrue("SymbioteThemeTransition must accept onCaptured callback", symbioteText.contains("onCaptured"))

        val mainText = findFile("src/main/java/com/specttre404/lastxwave/MainActivity.kt").readText()
        assertTrue("MainActivity must wire UsbDacVolumeController.onDacGainChanged", mainText.contains("onDacGainChanged"))
        assertTrue("MainActivity must call setOutputVolume in onDacGainChanged", mainText.contains("setOutputVolume"))
        assertTrue("MainActivity must clear onDacGainChanged in onDestroy", mainText.contains("onDacGainChanged = null"))
    }
}
