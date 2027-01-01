package com.specttre404.lastxwave

import com.specttre404.lastxwave.data.filter.AiMusicShield
import com.specttre404.lastxwave.data.playlist.ImportedTrackCandidate
import com.specttre404.lastxwave.data.playlist.PlaylistAiScanner
import com.specttre404.lastxwave.data.playlist.UniversalPlaylistImporter
import com.specttre404.lastxwave.data.playlist.UniversalPlaylistSource
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class WaveF1AiShieldAndImporterTest {

    private val importer = UniversalPlaylistImporter(dagger.Lazy { okhttp3.OkHttpClient() })

    @Test
    fun testParseM3u8_ParsesExtInfArtistAndTitle() {
        val m3u8 = """
            #EXTM3U
            #EXTINF:210,Daft Punk - One More Time
            https://example.com/audio1.mp3
            #EXTINF:185,The Weeknd - Blinding Lights
            /local/audio2.flac
        """.trimIndent()

        val candidates = importer.parseM3u8(m3u8)
        assertEquals(2, candidates.size)
        assertEquals("One More Time", candidates[0].title)
        assertEquals("Daft Punk", candidates[0].artist)
        assertEquals(210_000L, candidates[0].durationMs)

        assertEquals("Blinding Lights", candidates[1].title)
        assertEquals("The Weeknd", candidates[1].artist)
        assertEquals(185_000L, candidates[1].durationMs)
    }

    @Test
    fun testParseXspf_ParsesXmlTrackTitleAndCreator() {
        val xspf = """
            <?xml version="1.0" encoding="UTF-8"?>
            <playlist version="1" xmlns="http://xspf.org/ns/0/">
              <trackList>
                <track>
                  <title>Starboy</title>
                  <creator>The Weeknd</creator>
                  <album>Starboy Album</album>
                  <duration>230000</duration>
                </track>
              </trackList>
            </playlist>
        """.trimIndent()

        val candidates = importer.parseXspf(xspf)
        assertEquals(1, candidates.size)
        assertEquals("Starboy", candidates[0].title)
        assertEquals("The Weeknd", candidates[0].artist)
        assertEquals("Starboy Album", candidates[0].album)
        assertEquals(230_000L, candidates[0].durationMs)
    }

    @Test
    fun testParseCsv_ParsesExportifyQuotedCommas() {
        val csv = """
            "Track Name","Artist Name(s)","Album Name"
            "Song, Pt. 1","Artist A, Artist B","Greatest Hits"
            "Simple Title","Solo Artist","Album 2"
        """.trimIndent()

        val candidates = importer.parseCsv(csv)
        assertEquals(2, candidates.size)
        assertEquals("Song, Pt. 1", candidates[0].title)
        assertEquals("Artist A, Artist B", candidates[0].artist)
        assertEquals("Greatest Hits", candidates[0].album)

        assertEquals("Simple Title", candidates[1].title)
        assertEquals("Solo Artist", candidates[1].artist)
    }

    @Test
    fun testDetectSource_ClassifiesUniversalProviders() {
        assertEquals(UniversalPlaylistSource.SPOTIFY, UniversalPlaylistSource.detect("https://open.spotify.com/playlist/37i9dQZF1DXcBWIGoYBM5M"))
        assertEquals(UniversalPlaylistSource.APPLE_MUSIC, UniversalPlaylistSource.detect("https://music.apple.com/us/playlist/todays-hits/pl.f4d106fed2bd41149bb88d382d57652c"))
        assertEquals(UniversalPlaylistSource.DEEZER, UniversalPlaylistSource.detect("https://www.deezer.com/playlist/3155431542"))
        assertEquals(UniversalPlaylistSource.YOUTUBE_MUSIC, UniversalPlaylistSource.detect("https://music.youtube.com/playlist?list=RDCLAK5uy_k"))
        assertEquals(UniversalPlaylistSource.LOCAL_FILE, UniversalPlaylistSource.detect("my_rock_playlist.m3u8"))
    }

    @Test
    fun testPlaylistAiScanner_ScansAndFiltersSyntheticTracksLocally() {
        val context = RuntimeEnvironment.getApplication()
        val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Unconfined)
        val shield = AiMusicShield(context, dagger.Lazy { okhttp3.OkHttpClient() }, mockk(relaxed = true), scope)
        val scanner = PlaylistAiScanner(shield)

        val candidates = listOf(
            ImportedTrackCandidate("Radioactive", "Imagine Dragons"),
            ImportedTrackCandidate("Ai Generated Chill Beats", "Suno AI Music"),
        )

        val report = scanner.scan("Test Playlist", "Spotify", candidates)
        assertEquals("Test Playlist", report.playlistTitle)
        assertEquals(2, report.totalTracks)
        assertEquals(1, report.humanTracks.size)
        assertEquals("Radioactive", report.humanTracks[0].title)
        assertEquals(1, report.flaggedAiTracks.size)
        assertEquals("Suno AI Music", report.flaggedAiTracks[0].candidate.artist)
        assertEquals(50f, report.humanPercentage, 0.01f)
    }

    @Test
    fun testAiMusicShield_ImportCustomBlocklistText() {
        val context = RuntimeEnvironment.getApplication()
        val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Unconfined)
        val shield = AiMusicShield(context, dagger.Lazy { okhttp3.OkHttpClient() }, mockk(relaxed = true), scope)

        val blocklist = """
            # Custom User AI Blocklist
            Synthetic Audio Band
            Suno Composer
        """.trimIndent()

        val added = shield.importCustomBlocklistText(blocklist)
        assertEquals(2, added)

        assertTrue(shield.isAiArtist("Synthetic Audio Band"))
        assertTrue(shield.isAiArtist("Suno Composer"))
        assertFalse(shield.isAiArtist("Coldplay"))
    }
}
