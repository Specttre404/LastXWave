package com.specttre404.lastxwave

import com.specttre404.lastxwave.data.feedback.FeatureCategory
import com.specttre404.lastxwave.data.feedback.GitHubFeatureRequestClient
import com.specttre404.lastxwave.data.lyrics.LyricLine
import com.specttre404.lastxwave.data.ringtone.RingtonePeakAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveF3FeatureRequestAndRingtoneStudioTest {

    private fun findFile(path: String): File {
        val f1 = File(path)
        if (f1.exists()) return f1
        val f2 = File("../$path")
        if (f2.exists()) return f2
        return f1
    }

    @Test
    fun testGitHubFeatureRequestClient_BuildsPrefilledUrlAndFormatsBody() {
        val url = GitHubFeatureRequestClient.buildPrefilledIssueUrl(
            title = "Add 32-bit Float Output Router",
            body = "Please add high-res float audio output.",
            category = FeatureCategory.PLAYBACK_DSP,
        )

        assertTrue(url.startsWith("https://github.com/Specttre404/LastXWave/issues/new?"))
        assertTrue(url.contains("labels=enhancement%2Caudio-dsp") || url.contains("labels="))
        assertTrue(url.contains("Add+32-bit+Float") || url.contains("Add%2032-bit%20Float"))

        val testToken = "sk-12345678901234567890"
        val body = GitHubFeatureRequestClient.formatIssueBody(
            description = "Test request with $testToken token",
            category = FeatureCategory.PLAYBACK_DSP,
            includeDeviceInfo = true,
            appVersion = "v2.2",
            androidVersion = "Android 15",
            refreshRateHz = 240,
            colorSpace = "DisplayP3",
        )

        assertTrue(body.contains("Playback & DSP"))
        assertTrue(body.contains("Android 15"))
        assertTrue(body.contains("240 Hz"))
        assertFalse("Secrets must be redacted by PrivacyAndAdShield", body.contains(testToken))

        val clientText = findFile("src/main/java/com/specttre404/lastxwave/data/feedback/GitHubFeatureRequestClient.kt").readText()
        assertTrue("GitHubFeatureRequestClient must target Specttre404/LastXWave", clientText.contains("Specttre404/LastXWave"))
        assertFalse("GitHubFeatureRequestClient must contain ZERO hardcoded ghp_ tokens", clientText.contains("ghp_"))
        assertFalse("GitHubFeatureRequestClient must contain ZERO hardcoded github_pat_ tokens", clientText.contains("github_pat_"))
    }

    @Test
    fun testRingtonePeakAnalyzer_PureDspPeakDetectionAndFades() {
        // 120 seconds of 1s RMS frames: peak at 45s..75s
        val rmsFrames = FloatArray(120) { idx ->
            if (idx in 45..75) 0.95f else 0.15f
        }
        val syncedLyrics = listOf(
            LyricLine(timeMs = 45_500L, text = "Chorus Hook Line"),
        )

        val suggestions = RingtonePeakAnalyzer.analyzeEnergyProfile(
            rmsFrames = rmsFrames,
            frameDurationMs = 1000L,
            totalDurationMs = 120_000L,
            syncedLyrics = syncedLyrics,
            clipLengthMs = 30_000L,
        )

        assertTrue("Suggestions must be populated", suggestions.isNotEmpty())
        val hook = suggestions.first { it.label == "Suggested Hook" }
        assertEquals(45_350L, hook.startMs) // 45500 - 150ms onset lead

        // Zero crossing test
        val samples = shortArrayOf(-500, -200, 100, 400)
        val crossing = RingtonePeakAnalyzer.snapToZeroCrossing(samples, targetIndex = 1, searchRadius = 2)
        assertTrue(crossing in 1..2)

        // Linear fades test
        val audioSamples = ShortArray(44100) { 10000 }
        RingtonePeakAnalyzer.applyLinearFades(audioSamples, sampleRate = 44100, channels = 1, fadeInMs = 100L, fadeOutMs = 100L)
        assertTrue(audioSamples[0] <= 2)
        assertTrue(audioSamples[audioSamples.lastIndex] <= 2)
        assertEquals(10000.toShort(), audioSamples[22050])
    }

    @Test
    fun testHomeScreenScrollFixAndSheetWiringGuardrails() {
        val homeText = findFile("src/main/java/com/specttre404/lastxwave/ui/home/HomeScreen.kt").readText()
        assertTrue("HomeScreen must place PulseAndTradingCardsSection inside item(key = pulse_trading_cards)", homeText.contains("item(key = \"pulse_trading_cards\")"))

        val lyricsText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/LyricsView.kt").readText()
        assertTrue("LyricsView must render SYNC offset pill", lyricsText.contains("SYNC •"))
        assertTrue("LyricsView must render Romanize pill", lyricsText.contains("Romanize"))

        val menuText = findFile("src/main/java/com/specttre404/lastxwave/ui/common/TrackContextMenuSheet.kt").readText()
        assertTrue("TrackContextMenuSheet must wire Ringtone Studio", menuText.contains("Ringtone Studio (Lossless FLAC)"))

        val diagText = findFile("src/main/java/com/specttre404/lastxwave/ui/settings/DiagnosticsScreen.kt").readText()
        assertTrue("DiagnosticsScreen must wire FeatureRequestSheet", diagText.contains("FeatureRequestSheet"))
    }
}
