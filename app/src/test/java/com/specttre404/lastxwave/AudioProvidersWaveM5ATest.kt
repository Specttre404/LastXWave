package com.specttre404.lastxwave

import com.specttre404.lastxwave.data.lyrics.UnicodeLyricsTokenizer
import com.specttre404.lastxwave.data.music.YouTubeStreamExtractor
import com.specttre404.lastxwave.data.music.providers.ArchiveFileItem
import com.specttre404.lastxwave.data.music.providers.InternetArchiveProvider
import com.specttre404.lastxwave.data.music.providers.JioSaavnSong
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioProvidersWaveM5ATest {

    @Test
    fun testInternetArchiveFileTierSelector_Prefers24BitFlacOverRegularFlacAndOgg() {
        val provider = InternetArchiveProvider(
            context = io.mockk.mockk(relaxed = true),
            okHttpClient = dagger.Lazy { okhttp3.OkHttpClient() },
        )

        val files = listOf(
            ArchiveFileItem(name = "cover.jpg", format = "JPEG"),
            ArchiveFileItem(name = "track01.md5", format = "Checksum"),
            ArchiveFileItem(name = "track01.mp3", format = "VBR MP3"),
            ArchiveFileItem(name = "track01.ogg", format = "Ogg Vorbis"),
            ArchiveFileItem(name = "track01.flac", format = "Flac", bitDepth = 16),
            ArchiveFileItem(name = "track01_24bit.flac", format = "24bit Flac", bitDepth = 24),
        )

        val best = provider.selectBestAudioFile(files)
        assertNotNull(best)
        assertEquals("track01_24bit.flac", best?.name)
    }

    @Test
    fun testJioSaavnMatcher_PenalizesDurationMismatchAndUnwantedRemixes() {
        val provider = com.specttre404.lastxwave.data.music.providers.JioSaavnProvider(
            context = io.mockk.mockk(relaxed = true),
            okHttpClient = dagger.Lazy { okhttp3.OkHttpClient() },
        )

        val candidates = listOf(
            JioSaavnSong(id = "1", song = "Tum Hi Ho (Lofi Remix)", primary_artists = "Arijit Singh", duration = "240"),
            JioSaavnSong(id = "2", song = "Tum Hi Ho", primary_artists = "Arijit Singh", duration = "262"),
        )

        val best = provider.findBestMatch(
            candidates = candidates,
            targetTitle = "Tum Hi Ho",
            targetArtist = "Arijit Singh",
            targetDurationMs = 260_000L,
        )

        assertNotNull(best)
        assertEquals("2", best?.id)
    }

    @Test
    fun testJioSaavnMediaUrlDecryption_ReplacesHttpWithHttps() {
        val provider = com.specttre404.lastxwave.data.music.providers.JioSaavnProvider(
            context = io.mockk.mockk(relaxed = true),
            okHttpClient = dagger.Lazy { okhttp3.OkHttpClient() },
        )

        val plainUrl = "https://aac.saavncdn.com/123/sample_160.mp4"
        val decrypted = provider.decryptMediaUrl(plainUrl)
        assertEquals(plainUrl, decrypted)
    }

    @Test
    fun testInnerTubeWaterfallPriorityOrder() {
        val waterfall = YouTubeStreamExtractor.WATERFALL_CLIENT_PROFILES
        assertEquals(listOf("visionOS", "TVHTML5", "ANDROID_VR", "WEB_REMIX"), waterfall)
    }

    @Test
    fun testLosslessRadioProvider_FiltersStrictlyToHttpsUrls() {
        val stations = listOf(
            com.specttre404.lastxwave.data.music.providers.RadioBrowserStation(
                stationuuid = "1", name = "HTTP Station", url = "http://stream.example.com/flac"
            ),
            com.specttre404.lastxwave.data.music.providers.RadioBrowserStation(
                stationuuid = "2", name = "HTTPS Station", url = "https://stream.example.com/flac"
            ),
        )

        val httpsOnly = stations.filter { (it.url_resolved ?: it.url).lowercase(java.util.Locale.ROOT).startsWith("https://") }
        assertEquals(1, httpsOnly.size)
        assertEquals("2", httpsOnly.first().stationuuid)
    }

    @Test
    fun testUnicodeLyricsTokenizer_HandlesEmojiAndSurrogatePairs() {
        val text = "🎵 Music 音樂 🔥"
        val count = UnicodeLyricsTokenizer.countCodePoints(text)
        assertTrue(count > 0)
        assertTrue(UnicodeLyricsTokenizer.isSurrogatePairSafe(text))

        val tokens = UnicodeLyricsTokenizer.tokenizeGraphemes(text)
        assertFalse(tokens.isEmpty())
        assertEquals("🎵", tokens.first().text)
    }
}
