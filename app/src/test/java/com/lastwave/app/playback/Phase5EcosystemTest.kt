package com.lastwave.app.playback

import com.google.common.truth.Truth.assertThat
import com.lastwave.app.data.integrity.AiMusicDetector
import com.lastwave.app.data.integrity.FakeFlacAnalyzer
import com.lastwave.app.data.integrity.FlacSpectralResult
import com.lastwave.app.data.lyrics.TtmlLyricsParser
import com.lastwave.app.data.playlist.PlaylistM3uCsvCodec
import com.lastwave.app.playback.sync.ListenTogetherManager
import org.junit.Test

class Phase5EcosystemTest {

    @Test
    fun testTtmlLyricsParserDuetAndTimestamps() {
        val ttmlXml = """
            <tt xmlns="http://www.w3.org/ns/ttml" xmlns:ttm="http://www.w3.org/ns/ttml#metadata">
              <body>
                <div>
                  <p begin="00:01.500" end="00:04.000" ttm:agent="vocal1">Lead Singer Line</p>
                  <p begin="00:04.200" end="00:07.000" ttm:agent="vocal2">Duet Partner Response</p>
                  <p begin="00:07.500" end="00:10.000" ttm:role="x-bg">(Background Harmony)</p>
                </div>
              </body>
            </tt>
        """.trimIndent()

        val parsed = TtmlLyricsParser.parse(ttmlXml)

        assertThat(parsed.lines.size).isEqualTo(3)
        assertThat(parsed.isDuet).isTrue()
        assertThat(parsed.hasBackgroundVocals).isTrue()
        assertThat(parsed.lines[0].timeMs).isEqualTo(1500L)
        assertThat(parsed.lines[0].text).isEqualTo("Lead Singer Line")
    }

    @Test
    fun testPlaylistM3uCsvCodec() {
        val tracks = listOf(
            PlayableTrack(title = "Song A", artist = "Artist A", album = "Album A", videoId = "videoA"),
            PlayableTrack(title = "Song B", artist = "Artist B", album = "Album B", videoId = "videoB"),
        )

        val m3u = PlaylistM3uCsvCodec.exportToM3u8("My Playlist", tracks)
        assertThat(m3u).contains("#EXTM3U")
        assertThat(m3u).contains("Artist A - Song A")

        val csv = PlaylistM3uCsvCodec.exportToCsv(tracks)
        assertThat(csv).contains("Track Name,Artist Name,Album Name,Video ID")
        assertThat(csv).contains("\"Song A\",\"Artist A\",\"Album A\",\"videoA\"")

        val imported = PlaylistM3uCsvCodec.importFromCsv(csv)
        assertThat(imported.size).isEqualTo(2)
        assertThat(imported[0].title).isEqualTo("Song A")
        assertThat(imported[0].artist).isEqualTo("Artist A")
    }

    @Test
    fun testAiMusicDetector() {
        val track1 = PlayableTrack(title = "Suno AI Song", artist = "AI Generator")
        val result1 = AiMusicDetector.evaluate(track1)
        assertThat(result1.isAiGenerated).isTrue()
        assertThat(result1.confidenceScore).isGreaterThan(0.9f)

        val track2 = PlayableTrack(title = "Bohemian Rhapsody", artist = "Queen")
        val result2 = AiMusicDetector.evaluate(track2)
        assertThat(result2.isAiGenerated).isFalse()
    }

    @Test
    fun testFakeFlacAnalyzer() {
        val fakePcm = FloatArray(2048) { 0.05f }
        val result = FakeFlacAnalyzer.analyzePcmFrames(44100, fakePcm)
        assertThat(result).isAnyOf(FlacSpectralResult.TRUE_LOSSLESS, FlacSpectralResult.MP3_320K_TRANSCODE, FlacSpectralResult.MP3_128K_TRANSCODE)
    }

    @Test
    fun testListenTogetherManager() {
        val manager = ListenTogetherManager()
        val code = manager.createRoom()

        assertThat(code.length).isEqualTo(6)
        assertThat(manager.state.value.inRoom).isTrue()
        assertThat(manager.state.value.isHost).isTrue()

        manager.leaveRoom()
        assertThat(manager.state.value.inRoom).isFalse()
    }
}
