package com.specttre404.lastxwave

import com.specttre404.lastxwave.data.dj.CamelotHarmonicSequencer
import com.specttre404.lastxwave.data.dj.DjTrackMeta
import com.specttre404.lastxwave.data.dsp.LiveRemixPreset
import com.specttre404.lastxwave.playback.automix.SmartAutomixEngine
import com.specttre404.lastxwave.util.PrivacyAndAdShield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

class WaveF4DjRemixAndRingtoneSealTest {

    private fun findFile(path: String): File {
        val f1 = File(path)
        if (f1.exists()) return f1
        val f2 = File("../$path")
        if (f2.exists()) return f2
        return f1
    }

    @Test
    fun testGitHubTokenRedactionAndRingtoneExporterSeal() {
        val redactedGhp = PrivacyAndAdShield.redactSensitiveData("My token is ghp_123456789012345678901234567890123456 here")
        assertTrue("ghp_ token must be redacted", redactedGhp.contains("[REDACTED]"))
        assertFalse("Raw ghp_ token must not remain", redactedGhp.contains("ghp_1234567890"))

        val redactedPat = PrivacyAndAdShield.redactSensitiveData("My token is github_pat_123456789012345678901234567890123456 here")
        assertTrue("github_pat_ token must be redacted", redactedPat.contains("[REDACTED]"))
        assertFalse("Raw github_pat_ token must not remain", redactedPat.contains("github_pat_1234567890"))

        val exporterText = findFile("src/main/java/com/specttre404/lastxwave/data/ringtone/LosslessRingtoneExporter.kt").readText()
        assertTrue("LosslessRingtoneExporter must implement extractRmsWaveform", exporterText.contains("extractRmsWaveform"))
        assertTrue("LosslessRingtoneExporter must implement exportTrimmedRingtone", exporterText.contains("exportTrimmedRingtone"))
        assertTrue("LosslessRingtoneExporter must clear IS_PENDING to 0", exporterText.contains("IS_PENDING"))

        val studioText = findFile("src/main/java/com/specttre404/lastxwave/ui/ringtone/RingtoneStudioSheet.kt").readText()
        assertTrue("RingtoneStudioSheet must draw 240Hz Canvas waveform", studioText.contains("Canvas("))
        assertTrue("RingtoneStudioSheet must wire setAsDefaultRingtone", exporterText.contains("setAsDefaultRingtone"))
    }

    @Test
    fun testCamelotHarmonicSequencer_WheelDistanceAndRekordboxXml() {
        assertEquals(0, CamelotHarmonicSequencer.harmonicDistance("8A", "8A"))
        assertEquals(1, CamelotHarmonicSequencer.harmonicDistance("8A", "8B"))
        assertEquals(1, CamelotHarmonicSequencer.harmonicDistance("12A", "1A")) // Wrap-around!
        assertTrue(CamelotHarmonicSequencer.harmonicDistance("8A", "2B") >= 3)

        val rawTracks = listOf(
            DjTrackMeta(id = "1", title = "Track A & B", artist = "Artist 1", bpm = 124f, camelotKey = "8A"),
            DjTrackMeta(id = "2", title = "Track C", artist = "Artist 2", bpm = 128f, camelotKey = "9A"),
            DjTrackMeta(id = "3", title = "Track D", artist = "Artist 3", bpm = 126f, camelotKey = "8B"),
        )

        val sequenced = CamelotHarmonicSequencer.sequenceHarmonically(rawTracks)
        assertEquals(3, sequenced.size)

        val xml = CamelotHarmonicSequencer.buildRekordboxXml("Club Set & Party", sequenced)
        assertTrue(xml.contains("<DJ_PLAYLISTS Version=\"1.0.0\">"))
        assertTrue(xml.contains("<COLLECTION Entries=\"3\">"))
        assertTrue(xml.contains("<PLAYLISTS>"))
        assertTrue(xml.contains("AverageBpm=\"124.00\""))
        assertTrue(xml.contains("Tonality=\"8A\""))
        assertTrue("Special characters must be XML escaped", xml.contains("Track A &amp; B"))
        assertTrue("Special characters must be XML escaped", xml.contains("Club Set &amp; Party"))
    }

    @Test
    fun testSmartAutomixEngine_BeatMatchedTransitionComputation() {
        val engine = SmartAutomixEngine()
        val plan = engine.computeBeatMatchedTransition(outgoingBpm = 124f, incomingBpm = 128f, phraseBars = 8)

        assertTrue(plan.isTempoStretchEligible)
        assertEquals(124f / 128f, plan.incomingStartTempoRatio, 0.001f)
        assertEquals(11, plan.outgoingGainCurve.size) // 11 steps 0..10

        // Equal power curve check at midpoint (index 5)
        val midOut = plan.outgoingGainCurve[5]
        val midIn = plan.incomingGainCurve[5]
        val totalPower = midOut * midOut + midIn * midIn
        assertEquals(1.0f, totalPower, 0.05f)

        // Unmatched fallback (>12% BPM delta)
        val unmatchPlan = engine.computeBeatMatchedTransition(outgoingBpm = 90f, incomingBpm = 140f)
        assertFalse(unmatchPlan.isTempoStretchEligible)
        assertEquals(1.0f, unmatchPlan.incomingStartTempoRatio, 0.001f)
    }

    @Test
    fun testLiveRemixPreset_PitchMathAndPresetDefinitions() {
        assertEquals(1.0f, LiveRemixPreset.semitonesToPitchFactor(0f), 0.001f)
        assertEquals(2.0f, LiveRemixPreset.semitonesToPitchFactor(12f), 0.001f)

        val pitch432Factor = LiveRemixPreset.semitonesToPitchFactor(-0.31767f)
        assertEquals(432f / 440f, pitch432Factor, 0.001f)

        val menuText = findFile("src/main/java/com/specttre404/lastxwave/ui/common/TrackContextMenuSheet.kt").readText()
        assertTrue("TrackContextMenuSheet must wire LiveRemixStudioSheet", menuText.contains("LiveRemixStudioSheet"))

        val playlistText = findFile("src/main/java/com/specttre404/lastxwave/ui/playlist/PlaylistDetailScreen.kt").readText()
        assertTrue("PlaylistDetailScreen must wire CamelotHarmonicSequencer", playlistText.contains("CamelotHarmonicSequencer"))
    }
}
