package com.specttre404.lastxwave.playback

import com.google.common.truth.Truth.assertThat
import com.specttre404.lastxwave.playback.automix.SmartAutomixEngine
import org.junit.Test

class Phase3AutomixAndDspTest {

    private val automixEngine = SmartAutomixEngine()

    @Test
    fun testSameAlbumGaplessSkip() {
        val track1 = PlayableTrack(title = "Track 1", artist = "Artist", album = "Album A")
        val track2 = PlayableTrack(title = "Track 2", artist = "Artist", album = "Album A")

        val plan = automixEngine.evaluateTransition(track1, track2, durationMs = 200_000L, automixEnabled = true)

        assertThat(plan.shouldAutomix).isFalse()
        assertThat(plan.isSameAlbumGapless).isTrue()
        assertThat(plan.reason).contains("Same album")
    }

    @Test
    fun testLongTrackOomGuard() {
        val track1 = PlayableTrack(title = "Long Mix", artist = "DJ", album = "Mixes Vol 1")
        val track2 = PlayableTrack(title = "Song B", artist = "Other Artist", album = "Album B")

        val plan = automixEngine.evaluateTransition(track1, track2, durationMs = 500_000L, automixEnabled = true)

        assertThat(plan.shouldAutomix).isTrue()
        assertThat(plan.isLongTrackOomGuard).isTrue()
        assertThat(plan.transitionDurationMs).isEqualTo(3000L)
    }

    @Test
    fun testSignalPathVerifierMbcAndBalanceRevocation() {
        val verdict1 = SignalPathVerifier.evaluate(
            isBitPerfectRequested = true,
            isEqActive = false,
            isCrossfeedActive = false,
            isMbcActive = true,
            isBalanceActive = false,
            isMonoActive = false,
            isVocalAttenuated = false,
            softwareVolume = 1.0f,
            speed = 1.0f,
            pitchSemitones = 0.0f,
            isResampled = false,
        )

        assertThat(verdict1.isBitPerfectVerified).isFalse()
        assertThat(verdict1.revocationReason).contains("Multi-Band Dynamics")

        val verdict2 = SignalPathVerifier.evaluate(
            isBitPerfectRequested = true,
            isEqActive = false,
            isCrossfeedActive = false,
            isMbcActive = false,
            isBalanceActive = true,
            isMonoActive = false,
            isVocalAttenuated = false,
            softwareVolume = 1.0f,
            speed = 1.0f,
            pitchSemitones = 0.0f,
            isResampled = false,
        )

        assertThat(verdict2.isBitPerfectVerified).isFalse()
        assertThat(verdict2.revocationReason).contains("Stereo Balance")
    }
}
