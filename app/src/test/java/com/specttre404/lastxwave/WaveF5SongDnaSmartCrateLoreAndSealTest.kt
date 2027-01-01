package com.specttre404.lastxwave

import com.specttre404.lastxwave.data.dna.MusicBrainzDnaClient
import com.specttre404.lastxwave.data.lore.ArtistLoreAndVersionsRepository
import com.specttre404.lastxwave.data.lore.TrackVersionTab
import com.specttre404.lastxwave.data.playlist.CrateCandidateTrack
import com.specttre404.lastxwave.data.playlist.SmartCrateBuilder
import com.specttre404.lastxwave.data.playlist.SmartCrateCriteria
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveF5SongDnaSmartCrateLoreAndSealTest {

    private fun findFile(path: String): File {
        val f1 = File(path)
        if (f1.exists()) return f1
        val f2 = File("../$path")
        if (f2.exists()) return f2
        return f1
    }

    @Test
    fun testF4SealGuardrails_RingtoneRemixSettingsLyrics() {
        val exporterText = findFile("src/main/java/com/specttre404/lastxwave/data/ringtone/LosslessRingtoneExporter.kt").readText()
        assertTrue("LosslessRingtoneExporter must implement exportTrimmedRingtone", exporterText.contains("exportTrimmedRingtone"))
        assertTrue("LosslessRingtoneExporter must handle IS_PENDING", exporterText.contains("IS_PENDING"))

        val studioText = findFile("src/main/java/com/specttre404/lastxwave/ui/ringtone/RingtoneStudioSheet.kt").readText()
        assertTrue("RingtoneStudioSheet must wire setAsDefaultRingtone", studioText.contains("setAsDefaultRingtone"))

        val menuText = findFile("src/main/java/com/specttre404/lastxwave/ui/common/TrackContextMenuSheet.kt").readText()
        assertTrue("TrackContextMenuSheet must wire LiveRemixStudioSheet", menuText.contains("LiveRemixStudioSheet"))

        val settingsText = findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt").readText()
        assertTrue("SettingsScreen must wire FeatureRequestSheet", settingsText.contains("showFeatureRequestSheet"))

        val lyricsText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/LyricsView.kt").readText()
        assertTrue("LyricsView must handle [Singer 2]: duet alignment", lyricsText.contains("[Singer 2]:") || lyricsText.contains("Alignment.CenterEnd"))
    }

    @Test
    fun testMusicBrainzDnaClient_ParsesRelationsWithoutOrgJson() {
        val clientText = findFile("src/main/java/com/specttre404/lastxwave/data/dna/MusicBrainzDnaClient.kt").readText()
        assertTrue("MusicBrainzDnaClient must use kotlinx.serialization.json", clientText.contains("kotlinx.serialization.json"))
        assertFalse("MusicBrainzDnaClient must contain ZERO org.json imports", clientText.contains("import org.json"))

        val sampleJson = """
            {
              "relations": [
                {
                  "type": "producer",
                  "artist": { "id": "artist-1", "name": "Anthony Gonzalez" }
                },
                {
                  "type": "vocal",
                  "artist": { "id": "artist-2", "name": "Morgan Kibby" }
                }
              ]
            }
        """.trimIndent()

        val graph = MusicBrainzDnaClient.parseRecordingRelationsJson("Midnight City", "M83", "mbid-123", sampleJson)
        assertEquals("Midnight City", graph.trackTitle)
        assertEquals(2, graph.nodes.size)
        assertEquals("Anthony Gonzalez", graph.nodes[0].label)
        assertEquals("Morgan Kibby", graph.nodes[1].label)
    }

    @Test
    fun testSmartCrateBuilder_PureFilterLogic() {
        val pool = listOf(
            CrateCandidateTrack("Track 1", "Artist A", album = "Chill Album", tags = setOf("Chill"), playCount = 0, skipCount = 0, isLossless = true),
            CrateCandidateTrack("Track 2", "Artist B", album = "Rock Album", tags = setOf("Rock"), playCount = 10, skipCount = 0, isLossless = false),
            CrateCandidateTrack("Track 3", "Artist A", album = "Chill Night", tags = setOf("Chill"), playCount = 5, skipCount = 4, isLossless = true), // Skipped > 2
        )

        val unplayedCrate = SmartCrateBuilder.buildCrate(pool, SmartCrateCriteria(unplayedOnly = true))
        assertEquals(1, unplayedCrate.size)
        assertEquals("Track 1", unplayedCrate[0].name)

        val losslessCrate = SmartCrateBuilder.buildCrate(pool, SmartCrateCriteria(losslessOnly = true, maxSkipCount = 2))
        assertEquals(1, losslessCrate.size)
        assertEquals("Track 1", losslessCrate[0].name)
    }

    @Test
    fun testArtistLoreAndVersionsRepository_ParsesWikipediaWithoutOrgJson() {
        val repoText = findFile("src/main/java/com/specttre404/lastxwave/data/lore/ArtistLoreAndVersionsRepository.kt").readText()
        assertTrue("ArtistLoreAndVersionsRepository must use kotlinx.serialization.json", repoText.contains("kotlinx.serialization.json"))
        assertFalse("ArtistLoreAndVersionsRepository must contain ZERO org.json imports", repoText.contains("import org.json"))

        assertEquals(5, TrackVersionTab.entries.size)

        val sampleWikiJson = """
            {
              "title": "M83",
              "extract": "M83 is a French electronic music project formed in Antibes in 2001."
            }
        """.trimIndent()

        val summary = ArtistLoreAndVersionsRepository.parseWikipediaSummaryJson(sampleWikiJson)
        assertNotNull(summary)
        assertEquals("M83", summary?.artistName)
        assertTrue(summary?.bioSummary.orEmpty().contains("electronic music project"))
    }

    @Test
    fun testUiSheetWiring_DnaLoreAndSmartCrate() {
        val menuText = findFile("src/main/java/com/specttre404/lastxwave/ui/common/TrackContextMenuSheet.kt").readText()
        assertTrue("TrackContextMenuSheet must wire SongDnaGraphSheet", menuText.contains("SongDnaGraphSheet"))
        assertTrue("TrackContextMenuSheet must wire TrackVersionsAndLoreSheet", menuText.contains("TrackVersionsAndLoreSheet"))

        val playlistText = findFile("src/main/java/com/specttre404/lastxwave/ui/playlist/PlaylistScreen.kt").readText()
        assertTrue("PlaylistScreen must wire SmartCrateSheet", playlistText.contains("SmartCrateSheet"))
    }
}
