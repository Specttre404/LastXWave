package com.specttre404.lastxwave.playback

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class Phase4VisualAndHooksTest {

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
