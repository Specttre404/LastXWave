package com.specttre404.lastxwave

import com.specttre404.lastxwave.data.generate.GeneratedTrack
import com.specttre404.lastxwave.data.generate.LocalTasteSuggestionEngine
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PlaybackSyncHapticsRecommendationsTest {

    private fun findFile(path: String): File {
        val f1 = File(path)
        if (f1.exists()) return f1
        val f2 = File("../$path")
        if (f2.exists()) return f2
        return f1
    }

    @Test
    fun testLockscreenAndNotificationMediaSessionWiringGuardrails() {
        val serviceText = findFile("src/main/java/com/specttre404/lastxwave/playback/MusicPlaybackService.kt").readText()

        assertTrue("MusicPlaybackService must register ACTION_CUSTOM_LIKE", serviceText.contains("ACTION_CUSTOM_LIKE"))
        assertTrue("MusicPlaybackService must register ACTION_CUSTOM_SHUFFLE", serviceText.contains("ACTION_CUSTOM_SHUFFLE"))
        assertTrue("MusicPlaybackService must register ACTION_CUSTOM_REPEAT", serviceText.contains("ACTION_CUSTOM_REPEAT"))
        assertTrue("MusicPlaybackService must handle onCustomAction", serviceText.contains("override fun onCustomAction"))
        assertTrue("MusicPlaybackService must handle onSeekTo", serviceText.contains("override fun onSeekTo"))
        assertTrue("MusicPlaybackService must include ACTION_SEEK_TO", serviceText.contains("PlaybackStateCompat.ACTION_SEEK_TO"))
        assertTrue("MusicPlaybackService must set speed 0f when paused", serviceText.contains("if (state.isPlaying) state.speed else 0f"))
        assertTrue("MusicPlaybackService must publish METADATA_KEY_DURATION", serviceText.contains("MediaMetadataCompat.METADATA_KEY_DURATION"))
        assertTrue("MusicPlaybackService must check positionJumped > 600ms", serviceText.contains("600L"))
        assertTrue("MusicPlaybackService must collect likedTrackKeys", serviceText.contains("likedSongsManager.likedTrackKeys"))
        assertTrue("MusicPlaybackService must switch to ic_prism_heart_outline when unliked", serviceText.contains("ic_prism_heart_outline"))
        assertTrue("MusicPlaybackService must pass copy positionMs = safePos onSeekTo", serviceText.contains("copy(positionMs = safePos)"))
    }

    @Test
    fun testHapticsEnginePermissionsAndMultiTierVibrationGuardrails() {
        val manifestText = findFile("src/main/AndroidManifest.xml").readText()
        assertTrue("AndroidManifest must declare VIBRATE permission", manifestText.contains("android.permission.VIBRATE"))
        assertFalse("AndroidManifest must not declare REQUEST_INSTALL_PACKAGES", manifestText.contains("REQUEST_INSTALL_PACKAGES"))

        val hapticsText = findFile("src/main/java/com/specttre404/lastxwave/ui/common/ExpressiveHaptics.kt").readText()
        assertTrue("ExpressiveHaptics must use USAGE_TOUCH", hapticsText.contains("VibrationAttributes.USAGE_TOUCH"))
        assertTrue("ExpressiveHaptics must check areAllPrimitivesSupported", hapticsText.contains("areAllPrimitivesSupported"))
        assertTrue("ExpressiveHaptics must fallback to createOneShot", hapticsText.contains("createOneShot"))
    }

    @Test
    fun testLocalTasteSuggestionEngine_ScoringAndSkipPenalty() {
        val engine = LocalTasteSuggestionEngine(mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true))

        val playedLikedScore = engine.scoreCandidate(
            totalPlayTimeMs = 300_000L,
            playCount = 5,
            skipCount = 0,
            isLiked = true,
            isRecentlyPlayed24h = false,
        )

        val skippedScore = engine.scoreCandidate(
            totalPlayTimeMs = 10_000L,
            playCount = 1,
            skipCount = 4,
            isLiked = false,
            isRecentlyPlayed24h = false,
        )

        assertTrue("Played & liked track must score significantly higher than heavily skipped track", playedLikedScore > skippedScore)
        assertEquals("3+ skips on unplayed track should result in 0 score", 0f, skippedScore, 0.001f)
    }

    @Test
    fun testLocalTasteSuggestionEngine_ArtistDiversityAndInterleaving() {
        val engine = LocalTasteSuggestionEngine(mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true))

        val rawTracks = listOf(
            GeneratedTrack("Song 1", "Artist A", null, "https://music.youtube.com/watch?v=1"),
            GeneratedTrack("Song 2", "Artist A", null, "https://music.youtube.com/watch?v=2"),
            GeneratedTrack("Song 3", "Artist A", null, "https://music.youtube.com/watch?v=3"),
            GeneratedTrack("Song 4", "Artist B", null, "https://music.youtube.com/watch?v=4"),
            GeneratedTrack("Song 5", "Artist B", null, "https://music.youtube.com/watch?v=5"),
            GeneratedTrack("Song 6", "Artist C", null, "https://music.youtube.com/watch?v=6"),
        )

        val diversified = engine.diversifyByArtist(rawTracks, maxPerArtist = 2)

        assertEquals("Should cap Artist A to 2 tracks (5 total tracks output)", 5, diversified.size)
        assertFalse("Should interleave so same artist is not back-to-back if another exists",
            diversified[0].artist == diversified[1].artist && diversified.size > 2)
    }

    @Test
    fun testYouTubeStreamExtractor_LazyRuntimeAndCancellationGuardrails() {
        val extractorText = findFile("src/main/java/com/specttre404/lastxwave/data/music/YouTubeStreamExtractor.kt").readText()

        assertTrue("YouTubeStreamExtractor must use lazy runtime initialization", extractorText.contains("by lazy(LazyThreadSafetyMode.SYNCHRONIZED)"))
        assertTrue("YouTubeStreamExtractor must explicitly rethrow CancellationException", extractorText.contains("catch (e: kotlinx.coroutines.CancellationException)"))
    }
}
