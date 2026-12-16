package com.lastwave.app

import com.lastwave.app.data.filter.AiMusicShield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveM7AAiShieldTest {

    @Test
    fun testParseCennoxCsv_ExtractsQuotedAndUnquotedArtistNames() {
        val csv = """
            artist_name,spotify_id
            "The Velvet Sundown",12345
            Ghostwriter,67890
            "Band, With Comma",11111
        """.trimIndent()

        val parsed = AiMusicShield.parseCennoxCsv(csv)
        assertTrue(parsed.contains("the velvet sundown"))
        assertTrue(parsed.contains("ghostwriter"))
        assertTrue(parsed.contains("band with comma"))
    }

    @Test
    fun testExtractChannelIds_ParsesValidYouTubeChannelIds() {
        val rawText = """
            Check out UC1234567890123456789012 and UCabcdefghijklmnopqrstuv!
            Ignore INVALID_ID_123.
        """.trimIndent()

        val channels = AiMusicShield.extractChannelIds(rawText)
        assertEquals(2, channels.size)
        assertTrue(channels.contains("UC1234567890123456789012"))
        assertTrue(channels.contains("UCabcdefghijklmnopqrstuv"))
    }

    @Test
    fun testArtistTokenExtraction_SplitsCollaborationsWithoutSplittingCommasInBandNames() {
        val tokens = AiMusicShield.extractArtistTokens("Artist A feat. Artist B x Artist C")
        assertTrue(tokens.contains("artist a feat artist b x artist c"))
        assertTrue(tokens.contains("artist a"))
        assertTrue(tokens.contains("artist b"))
        assertTrue(tokens.contains("artist c"))

        val earthWind = AiMusicShield.extractArtistTokens("Earth, Wind & Fire")
        assertTrue(earthWind.contains("earth wind fire"))
    }

    @Test
    fun testMatchesAiHeuristic_DetectsSyntheticAudioAndProtectsHumanNames() {
        assertTrue(AiMusicShield.matchesAiHeuristic("Bohemian Rhapsody (AI Cover)", "Someone", null, null))
        assertTrue(AiMusicShield.matchesAiHeuristic("Midnight Rain", "Artist", "Suno AI Album", null))
        assertTrue(AiMusicShield.matchesAiHeuristic("Lo-Fi Chill", "Artist", null, "Made with Udio"))
        assertTrue(AiMusicShield.matchesAiHeuristic("Track", "Virtual Singer", null, "Altered or synthetic content"))

        assertFalse(AiMusicShield.matchesAiHeuristic("Amish Paradise", "Weird Al Yankovic", "Bad Hair Day", null))
        assertFalse(AiMusicShield.matchesAiHeuristic("7 Days", "Craig David", "Born to Do It", null))
        assertFalse(AiMusicShield.matchesAiHeuristic("Pedestal", "Aiko", "Single", null))
        assertFalse(AiMusicShield.matchesAiHeuristic("Chandelier", "Sia", "1000 Forms of Fear", null))
        assertFalse(AiMusicShield.matchesAiHeuristic("September", "Earth, Wind & Fire", "Best of", null))
    }

    @Test
    fun testLiveCallSites_WireAiMusicShieldInCoreComponents() {
        val playerFile = File("src/main/java/com/lastwave/app/playback/MusicPlayer.kt")
        assertTrue(playerFile.exists())
        assertTrue("MusicPlayer must inject AiMusicShield", playerFile.readText().contains("AiMusicShield"))

        val prefsFile = File("src/main/java/com/lastwave/app/data/local/SettingsPreferences.kt")
        assertTrue(prefsFile.exists())
        assertTrue("SettingsPreferences must default aiMusicShieldEnabled to true", prefsFile.readText().contains("aiMusicShieldEnabled: Boolean = true"))

        val settingsFile = File("src/main/java/com/lastwave/app/ui/settings/SettingsScreen.kt")
        assertTrue(settingsFile.exists())
        assertTrue("SettingsScreen must render Anti-AI Shield section", settingsFile.readText().contains("Anti-AI Music Shield"))

        val menuFile = File("src/main/java/com/lastwave/app/ui/common/TrackContextMenuSheet.kt")
        assertTrue(menuFile.exists())
        assertTrue("TrackContextMenuSheet must invoke blockArtistAsAi", menuFile.readText().contains("blockArtistAsAi"))
    }
}
