package com.specttre404.lastxwave.util

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PowerTweaksHelperTest {

    @Test
    fun testStartPageOptionFromId() {
        val options = listOf(
            StartPageOption.FEED,
            StartPageOption.DISCOVER,
            StartPageOption.PLAYLISTS,
            StartPageOption.DOWNLOADS,
        )

        for (option in options) {
            val resolved = StartPageOption.fromId(option.id)
            assertThat(resolved).isEqualTo(option)
        }

        val fallback = StartPageOption.fromId("invalid_page")
        assertThat(fallback).isEqualTo(StartPageOption.FEED)
    }

    @Test
    fun testListCoverSizeFromId() {
        val sizes = listOf(
            ListCoverSize.COMPACT,
            ListCoverSize.STANDARD,
            ListCoverSize.LARGE,
        )

        for (size in sizes) {
            val resolved = ListCoverSize.fromId(size.id)
            assertThat(resolved).isEqualTo(size)
            assertThat(resolved.dpSize).isGreaterThan(0)
        }

        val fallback = ListCoverSize.fromId("invalid_size")
        assertThat(fallback).isEqualTo(ListCoverSize.STANDARD)
    }

    @Test
    fun testSanitizeShareUrl() {
        val rawYtUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ&si=xyz123&utm_source=share"
        val sanitizedYt = PowerTweaksHelper.sanitizeShareUrl(rawYtUrl)

        assertThat(sanitizedYt).contains("v=dQw4w9WgXcQ")
        assertThat(sanitizedYt).doesNotContain("si=xyz123")
        assertThat(sanitizedYt).doesNotContain("utm_source")

        val rawSpotifyUrl = "https://open.spotify.com/track/4uLU6hMCjMI75M1A2tKUQC?si=789abc"
        val sanitizedSpotify = PowerTweaksHelper.sanitizeShareUrl(rawSpotifyUrl)

        assertThat(sanitizedSpotify).doesNotContain("si=789abc")
        assertThat(sanitizedSpotify).contains("https://open.spotify.com/track/4uLU6hMCjMI75M1A2tKUQC")
    }
}
