package com.specttre404.lastxwave

import com.specttre404.lastxwave.data.artwork.LastFmTrackInfoProvider
import com.specttre404.lastxwave.data.local.SessionData
import com.specttre404.lastxwave.data.local.SessionPreferences
import com.specttre404.lastxwave.data.metadata.TheAudioDbArtistProvider
import com.specttre404.lastxwave.data.network.LastFmApiService
import com.specttre404.lastxwave.data.scrobble.ListenBrainzScrobbleClient
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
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
        var capturedAuth = ""
        var capturedUa = ""
        val mockEngine = MockEngine { request ->
            capturedAuth = request.headers[HttpHeaders.Authorization].orEmpty()
            capturedUa = request.headers[HttpHeaders.UserAgent].orEmpty()
            respond(
                content = """{"valid": true, "user_name": "ishan_lb"}""",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val client = ListenBrainzScrobbleClient(HttpClient(mockEngine))
        val result = client.validateToken("my-valid-token")

        assertTrue("Validation should succeed: ${result.exceptionOrNull()?.message}", result.isSuccess)
        assertEquals("ishan_lb", result.getOrNull())
        assertEquals("Token my-valid-token", capturedAuth)
        assertTrue("User-Agent should contain LastXWave/2.1", capturedUa.contains("LastXWave/2.1"))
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
        val capturedBodies = mutableListOf<String>()
        val mockEngine = MockEngine { request ->
            capturedBodies.add((request.body as TextContent).text)
            respond(
                content = """{"status": "ok"}""",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val client = ListenBrainzScrobbleClient(HttpClient(mockEngine))

        val nowResult = client.submitPlayingNow("my-token", "Test Track", "Test Artist", "Test Album", durationMs = 215000L)
        assertTrue("Submit playing_now should succeed", nowResult.isSuccess)
        assertTrue("Playing_now body must contain listen_type:playing_now", capturedBodies.first().contains(""""listen_type":"playing_now""""))
        assertTrue("Playing_now body must contain duration_ms:215000", capturedBodies.first().contains(""""duration_ms":215000"""))

        val listenResult = client.submitListen("my-token", "Test Track", "Test Artist", "Test Album", 1700000000L, durationMs = 215000L)
        assertTrue("Submit listen should succeed", listenResult.isSuccess)
        assertTrue("Single body must contain listen_type:single", capturedBodies.last().contains(""""listen_type":"single""""))
        assertTrue("Single body must contain listened_at:1700000000", capturedBodies.last().contains(""""listened_at":1700000000"""))
    }

    @Test
    fun testListenBrainzPreservesIOExceptionAndRethrowsCancellation() = runBlocking {
        val mockEngine = MockEngine {
            throw IOException("Network offline")
        }
        val client = ListenBrainzScrobbleClient(HttpClient(mockEngine))
        val result = client.submitListen("my-token", "Track", "Artist")

        assertTrue("Offline submit should fail", result.isFailure)
        assertTrue("Exception should be IOException", result.exceptionOrNull() is IOException)

        val cancelingEngine = MockEngine {
            throw CancellationException("Coroutine canceled")
        }
        val cancelingClient = ListenBrainzScrobbleClient(HttpClient(cancelingEngine))
        var caughtCancellation = false
        try {
            cancelingClient.submitListen("my-token", "Track", "Artist")
        } catch (_: CancellationException) {
            caughtCancellation = true
        }
        assertTrue("CancellationException must be rethrown untouched", caughtCancellation)
    }

    @Test
    fun testTheAudioDbFreePublicKeyParsingAndByokOverride() = runBlocking {
        val capturedUrls = mutableListOf<String>()
        val mockEngine = MockEngine { request ->
            capturedUrls.add(request.url.toString())
            respond(
                content = """{
                    "artists": [
                        {
                            "strArtist": "Coldplay",
                            "strBiographyEN": "British rock band \"Coldplay\" formed in London.",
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

        val metaDefault = provider.fetchArtistMetadata("Coldplay")
        assertNotNull("Artist metadata should parse", metaDefault)
        assertEquals("Coldplay", metaDefault?.name)
        assertTrue("Escaped quote in bio must parse cleanly", metaDefault?.bio?.contains("\"Coldplay\"") == true)
        assertTrue("Default call must use key 123", capturedUrls.first().contains("/json/123/search.php"))

        val metaByok = provider.fetchArtistMetadata("Coldplay BYOK", customApiKey = "my-byok-key")
        assertNotNull("BYOK artist metadata should parse", metaByok)
        assertTrue("Custom BYOK call must use custom key", capturedUrls.last().contains("/json/my-byok-key/search.php"))
    }

    @Test
    fun testUnconfiguredLastFmNoOpAndFreeArchitectureGuardrails() = runBlocking {
        val mockApi = mockk<LastFmApiService>(relaxed = true)
        val mockPrefs = mockk<SessionPreferences>()
        coEvery { mockPrefs.session } returns MutableStateFlow(SessionData(apiKey = "", apiSecret = "", sessionKey = ""))

        val provider = LastFmTrackInfoProvider(mockApi, mockPrefs)
        val artUrl = provider.fetchArtworkUrl("Song", "Artist")

        assertNull("Unconfigured Last.fm should return null immediately without network calls", artUrl)

        val settingsText = (findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt").readText() + findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAboutSection.kt").readText() + findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsIntegrationsSection.kt").readText() + findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsSystemDiagnosticsSection.kt").readText())
        assertTrue("SettingsScreen must render ListenBrainz", settingsText.contains("ListenBrainz"))
        assertTrue("SettingsScreen must call validateAndSaveListenBrainzToken", settingsText.contains("validateAndSaveListenBrainzToken"))

        val lyricsText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/LyricsView.kt").readText()
        assertTrue("LyricsView must call collectIsDraggedAsState", lyricsText.contains("collectIsDraggedAsState"))
        assertFalse("LyricsView must not use listState.isScrollInProgress", lyricsText.contains("listState.isScrollInProgress"))

        val scrobbleText = findFile("src/main/java/com/specttre404/lastxwave/data/repository/ScrobbleRepository.kt").readText()
        assertTrue("ScrobbleRepository must call listenBrainzClient.submitListen", scrobbleText.contains("listenBrainzClient.submitListen"))

        val artistRepoText = findFile("src/main/java/com/specttre404/lastxwave/data/repository/ArtistRepository.kt").readText()
        assertTrue("ArtistRepository must call theAudioDbArtistProvider.fetchArtistMetadata", artistRepoText.contains("theAudioDbArtistProvider.fetchArtistMetadata"))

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



