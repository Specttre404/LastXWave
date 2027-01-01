package com.specttre404.lastxwave

import com.specttre404.lastxwave.playback.PlaybackSkipCircuitBreaker
import com.specttre404.lastxwave.ui.player.LyricsSafety
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class StabilityAndPlaybackGuardrailTest {

    private fun findFile(path: String): File {
        val f1 = File(path)
        if (f1.exists()) return f1
        val f2 = File("../$path")
        if (f2.exists()) return f2
        return f1
    }

    @Test
    fun testLyricsSafetyTargetIndexBounds() {
        assertNull("Empty lines should return null index", LyricsSafety.safeTargetIndex(0, 0))
        assertNull("Negative index should return null", LyricsSafety.safeTargetIndex(-1, 10))
        assertNull("Index beyond size should return null", LyricsSafety.safeTargetIndex(10, 10))
        assertEquals("Valid index should be returned", Integer.valueOf(5), LyricsSafety.safeTargetIndex(5, 10))
    }

    @Test
    fun testLyricsSafetySeekPositionMsBounds() {
        assertEquals("Negative seek ms should coerce to 0L", 0L, LyricsSafety.safeSeekPositionMs(-500L, 200000L))
        assertEquals("Seek ms beyond duration should coerce to duration", 200000L, LyricsSafety.safeSeekPositionMs(250000L, 200000L))
        assertEquals("Zero duration should coerce to 0L", 0L, LyricsSafety.safeSeekPositionMs(10000L, 0L))
        assertEquals("Valid seek ms within duration should be preserved", 45000L, LyricsSafety.safeSeekPositionMs(45000L, 200000L))
    }

    @Test
    fun testPlaybackSkipCircuitBreakerLimitsConsecutiveSkips() {
        PlaybackSkipCircuitBreaker.recordManualPlay()
        assertTrue("Skip 1 should be allowed", PlaybackSkipCircuitBreaker.shouldAllowSkip())
        assertTrue("Skip 2 should be allowed", PlaybackSkipCircuitBreaker.shouldAllowSkip())
        assertTrue("Skip 3 should be allowed", PlaybackSkipCircuitBreaker.shouldAllowSkip())
        assertFalse("Skip 4 should trip circuit breaker and pause", PlaybackSkipCircuitBreaker.shouldAllowSkip())

        PlaybackSkipCircuitBreaker.recordSuccess()
        assertTrue("After recording success, skip 1 should be allowed again", PlaybackSkipCircuitBreaker.shouldAllowSkip())
    }

    @Test
    fun testStabilitySourceGuardrails() {
        val appModuleText = findFile("src/main/java/com/specttre404/lastxwave/di/AppModule.kt").readText()
        assertTrue("AppModule must wire CoroutineExceptionHandler in provideApplicationScope", appModuleText.contains("CoroutineExceptionHandler"))

        val lyricsViewFile = findFile("src/main/java/com/specttre404/lastxwave/ui/player/LyricsView.kt")
        val lyricsViewText = lyricsViewFile.readText()
        assertTrue("LyricsView must be over 1000 lines", lyricsViewFile.readLines().size > 1000)
        assertTrue("LyricsView must use AnimatedPlayPauseIcon", lyricsViewText.contains("AnimatedPlayPauseIcon"))
        assertTrue("LyricsView must call LyricsSafety.safeTargetIndex", lyricsViewText.contains("LyricsSafety.safeTargetIndex("))
        assertTrue("LyricsView must call LyricsSafety.safeSeekPositionMs", lyricsViewText.contains("LyricsSafety.safeSeekPositionMs("))

        val playerText = findFile("src/main/java/com/specttre404/lastxwave/playback/MusicPlayer.kt").readText()
        assertTrue("MusicPlayer must contain nullable mediaCache", (playerText.contains("private val mediaCache: Cache? by lazy") || playerText.contains("internal val mediaCache: Cache? by lazy")))
        assertTrue("MusicPlayer must contain 15s timeout", playerText.contains("future.get(15,"))
        assertFalse("MusicPlayer must not use CoroutineStart.LAZY in resolutionRequests", playerText.contains("CoroutineStart.LAZY"))
        assertTrue("MusicPlayer must reference PlaybackSkipCircuitBreaker", playerText.contains("PlaybackSkipCircuitBreaker"))
        assertTrue("MusicPlayer must call PlaybackSkipCircuitBreaker.recordSuccess()", playerText.contains("PlaybackSkipCircuitBreaker.recordSuccess()"))

        val recordManualPlayCount = playerText.split("PlaybackSkipCircuitBreaker.recordManualPlay()").size - 1
        assertTrue("MusicPlayer must recordManualPlay at least 4 times", recordManualPlayCount >= 4)

        assertTrue("MusicPlayer must log Ticker loop recovered from error", playerText.contains("Ticker loop recovered from error"))
        assertTrue("MusicPlayer must catch TimeoutException in ResolvingDataSource", playerText.contains("TimeoutException"))

        val agslText = findFile("src/main/java/com/specttre404/lastxwave/ui/theme/fusion/AgslShaderEngine.kt").readText()
        assertTrue("AgslShaderEngine must check isFinite()", agslText.contains("isFinite()"))

        val updaterText = findFile("src/main/java/com/specttre404/lastxwave/data/update/AppUpdateManager.kt").readText()
        assertFalse("AppUpdateManager must not contain ACTION_INSTALL_PACKAGE", updaterText.contains("ACTION_INSTALL_PACKAGE"))
        assertFalse("AppUpdateManager must not contain canRequestPackageInstalls", updaterText.contains("canRequestPackageInstalls"))

        val shellText = findFile("src/main/java/com/specttre404/lastxwave/ui/shell/MainShell.kt").readText()
        assertFalse("MainShell must not contain ACTION_INSTALL_PACKAGE", shellText.contains("ACTION_INSTALL_PACKAGE"))
        assertFalse("MainShell must not contain canRequestPackageInstalls", shellText.contains("canRequestPackageInstalls"))
    }
}

