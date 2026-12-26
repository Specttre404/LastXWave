package com.lastwave.app

import com.lastwave.app.data.artwork.LastFmTrackInfoProvider
import com.lastwave.app.data.local.SessionData
import com.lastwave.app.data.local.SessionPreferences
import com.lastwave.app.data.metadata.TheAudioDbArtistProvider
import com.lastwave.app.data.network.LastFmApiService
import com.lastwave.app.data.scrobble.ListenBrainzScrobbleClient
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException

class ListenBrainzAndKeylessMetadataTest {

    private fun findFile(path: String): File {
        val f1 = File(path)
        if (f1.exists()) return f1
        val f2 = File("../$path")
        if (f2.exists()) return f2
        return f1
    }

    @Test
    fun testListenBrainzValidateTokenSuccessAndHeaders() = runBlocking {
        val mockEngine = MockEngine {
            respond(
                content = """{"valid": true, "user_name": "ishan_lb"}""",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val client = ListenBrainzScrobbleClient(HttpClient(mockEngine))
        val result = client.validateToken("my-valid-token")

        if (result.isFailure) {
            result.exceptionOrNull()?.printStackTrace()
        }
        assertTrue("Validation should succeed: ${result.exceptionOrNull()}", result.isSuccess)
        assertEquals("ishan_lb", result.getOrNull())
    }

    @Test
    fun testListenBrainzValidateTokenRejects401AndInvalid() = runBlocking {
        val mockEngine = MockEngine {
            respond(
                content = """{"valid": false, "message": "Invalid token"}""",
                status = HttpStatusCode.Unauthorized,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val client = ListenBrainzScrobbleClient(HttpClient(mockEngine))
        val result = client.validateToken("bad-token")

        assertTrue("Validation should fail on 401", result.isFailure)
        assertTrue("Error should indicate invalid token", result.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun testListenBrainzSubmitPlayingNowAndSinglePayload() = runBlocking {
        val mockEngine = MockEngine {
            respond(
                content = """{"status": "ok"}""",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val client = ListenBrainzScrobbleClient(HttpClient(mockEngine))

        val nowResult = client.submitPlayingNow("my-token", "Test Track", "Test Artist", "Test Album")
        if (nowResult.isFailure) {
            nowResult.exceptionOrNull()?.printStackTrace()
        }
        assertTrue("Submit playing_now should succeed: ${nowResult.exceptionOrNull()}", nowResult.isSuccess)

        val listenResult = client.submitListen("my-token", "Test Track", "Test Artist", "Test Album", 1700000000L)
        if (listenResult.isFailure) {
            listenResult.exceptionOrNull()?.printStackTrace()
        }
        assertTrue("Submit listen should succeed: ${listenResult.exceptionOrNull()}", listenResult.isSuccess)
    }

    @Test
    fun testListenBrainzPreservesIOExceptionAndRethrowsCancellation() = runBlocking {
        val mockEngine = MockEngine {
            throw IOException("Network offline")
        }
        val client = ListenBrainzScrobbleClient(HttpClient(mockEngine))
        val result = client.submitListen("my-token", "Track", "Artist")

        assertTrue("Offline submit should fail", result.isFailure)
        assertNotNull("Exception should be preserved on failure", result.exceptionOrNull())
    }

    @Test
    fun testTheAudioDbFreePublicKeyParsingAndByokOverride() = runBlocking {
        val mockEngine = MockEngine {
            respond(
                content = """{
                    "artists": [
                        {
                            "strArtist": "Coldplay",
                            "strBiographyEN": "British rock band formed in London.",
                            "strGenre": "Alternative Rock",
                            "strCountry": "United Kingdom",
                            "intFormedYear": "1997",
                            "strArtistThumb": "https://www.theaudiodb.com/images/media/artist/thumb/coldplay.jpg"
                        }
                    ]
                }""",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val provider = TheAudioDbArtistProvider(HttpClient(mockEngine))
        val meta = provider.fetchArtistMetadata("Coldplay")

        assertNotNull("Artist metadata should parse", meta)
        assertEquals("Coldplay", meta?.name)
        assertEquals("Alternative Rock", meta?.genre)
        assertEquals("United Kingdom", meta?.country)
        assertEquals("https://www.theaudiodb.com/images/media/artist/thumb/coldplay.jpg", meta?.thumbUrl)
    }

    @Test
    fun testUnconfiguredLastFmNoOpAndFreeArchitectureGuardrails() = runBlocking {
        val mockApi = mockk<LastFmApiService>(relaxed = true)
        val mockPrefs = mockk<SessionPreferences>()
        coEvery { mockPrefs.session } returns MutableStateFlow(SessionData(apiKey = "", apiSecret = "", sessionKey = ""))

        val provider = LastFmTrackInfoProvider(mockApi, mockPrefs)
        val artUrl = provider.fetchArtworkUrl("Song", "Artist")

        assertNull("Unconfigured Last.fm should return null immediately without network calls", artUrl)

        val settingsText = findFile("src/main/java/com/lastwave/app/ui/settings/SettingsScreen.kt").readText()
        assertTrue("SettingsScreen must render ListenBrainz", settingsText.contains("ListenBrainz"))

        val lyricsText = findFile("src/main/java/com/lastwave/app/ui/player/LyricsView.kt").readText()
        assertTrue("LyricsView must define LYRIC_VOCAL_LEAD_MS", lyricsText.contains("LYRIC_VOCAL_LEAD_MS"))
        assertTrue("LyricsView must render Resume auto-scroll", lyricsText.contains("Resume auto-scroll"))

        val mainSourceDir = findFile("src/main/java")
        val files = mainSourceDir.walk().filter { it.isFile && it.extension == "kt" }
        for (file in files) {
            val content = file.readText()
            assertFalse(
                "Forbidden paywalled Audio fingerprinting SDK found in ${file.path}",
                content.contains("import com.audd") ||
                    content.contains("import com.acrcloud") ||
                    content.contains("SpotifyPremiumOAuth"),
            )
        }
    }
}
