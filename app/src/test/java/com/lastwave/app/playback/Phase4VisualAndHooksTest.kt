package com.lastwave.app.playback

import com.google.common.truth.Truth.assertThat
import com.lastwave.app.ui.theme.DualKawaseBlur
import org.junit.Test

class Phase4VisualAndHooksTest {

    @Test
    fun testDualKawaseBlurApiSupport() {
        val isSupported = DualKawaseBlur.isNativeRenderEffectSupported()
        // Runs on JVM test runner where SDK_INT is 0
        assertThat(isSupported).isFalse()
    }

    @Test
    fun testPlayableTrackData() {
        val track = PlayableTrack(
            title = "Test Track",
            artist = "Test Artist",
            album = "Test Album",
            artworkUrl = "https://example.com/art.jpg",
        )
        assertThat(track.title).isEqualTo("Test Track")
        assertThat(track.artist).isEqualTo("Test Artist")
        assertThat(track.album).isEqualTo("Test Album")
    }
}
