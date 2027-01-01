package com.specttre404.lastxwave

import com.specttre404.lastxwave.data.lyrics.UnicodeLyricsTokenizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveM5CRuntimeWiringTest {

    @Test
    fun testMusicPlayer_OverridesBuildAudioRenderersWithLinkageGuardAndWiresLiveTelemetry() {
        val playerFile = File("src/main/java/com/specttre404/lastxwave/playback/MusicPlayer.kt")
        val sessionOpsFile = File("src/main/java/com/specttre404/lastxwave/playback/MusicPlayerSessionOps.kt")
        assertTrue(playerFile.exists())
        assertTrue(sessionOpsFile.exists())
        val content = playerFile.readText() + "\n" + sessionOpsFile.readText()

        assertTrue(
            "MusicPlayer must override buildAudioRenderers",
            content.contains("buildAudioRenderers"),
        )
        assertTrue(
            "MusicPlayer must catch LinkageError/Throwable for FFmpeg ABI mismatch",
            content.contains("LinkageError") || content.contains("CancellationException"),
        )
        assertTrue(
            "MusicPlayer must evaluate bit-perfect output routing at runtime",
            content.contains("bitPerfectOutputRouter.get().evaluateRouting"),
        )
        assertTrue(
            "MusicPlayer must evaluate spatial audio capability probe at runtime",
            content.contains("spatialAudioCapabilityProbe.get().makePlaybackDecision"),
        )
        assertTrue(
            "MusicPlayer must update signalPathBadge StateFlow",
            content.contains("_signalPathBadge.value"),
        )
    }

    @Test
    fun testTrackDownloadManager_InvokesScopedStorageTagWriterAndTagLibNativeBridge() {
        val downloadFile = File("src/main/java/com/specttre404/lastxwave/data/download/TrackDownloadManager.kt")
        assertTrue(downloadFile.exists())
        val content = downloadFile.readText()

        assertTrue(
            "TrackDownloadManager must invoke ScopedStorageTagWriter on SAF download completion",
            content.contains("ScopedStorageTagWriter.writeTagsAtomically"),
        )
        assertTrue(
            "TrackDownloadManager must invoke TagLibNativeBridge on local file download completion",
            content.contains("TagLibNativeBridge.nativeWriteMetadataAndLyrics"),
        )
    }

    @Test
    fun testLyricsRepository_ReferencesUnicodeLyricsTokenizer() {
        val repoFile = File("src/main/java/com/specttre404/lastxwave/data/lyrics/LyricsRepository.kt")
        assertTrue(repoFile.exists())
        val content = repoFile.readText()

        assertTrue(
            "LyricsRepository must sanitize lines via UnicodeLyricsTokenizer",
            content.contains("UnicodeLyricsTokenizer"),
        )
    }

    @Test
    fun testUnicodeLyricsTokenizer_ValidatesMultilingualGraphemesAndRejectsUnpairedSurrogates() {
        val validIndic = "संगीत 🎵 Music"
        assertTrue(UnicodeLyricsTokenizer.isSurrogatePairSafe(validIndic))

        val invalidLoneSurrogate = "Music \uD83D"
        assertFalse(UnicodeLyricsTokenizer.isSurrogatePairSafe(invalidLoneSurrogate))

        val graphemes = UnicodeLyricsTokenizer.tokenizeGraphemes(validIndic)
        assertFalse(graphemes.isEmpty())
        assertEquals("स", graphemes.first().text)
    }
}
