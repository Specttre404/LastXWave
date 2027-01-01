package com.specttre404.lastxwave

import com.specttre404.lastxwave.data.filter.AiFilterVerdict
import com.specttre404.lastxwave.data.filter.AiMusicShield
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
    fun testParseFlowTubeManifestAndSnapshot() {
        val manifestJson = """{"snapshotUrl": "snapshot_latest.json"}"""
        val snapshotUrl = AiMusicShield.parseFlowTubeManifestSnapshotUrl(manifestJson)
        assertEquals("snapshot_latest.json", snapshotUrl)

        val snapshotJson = """
            {
                "ids": ["UC1234567890123456789012"],
                "handles": ["@aibotartist"],
                "names": ["Neural Band"]
            }
        """.trimIndent()
        val res = AiMusicShield.parseFlowTubeSnapshot(snapshotJson)
        val artists = res.first
        val channels = res.second
        assertTrue(channels.contains("UC1234567890123456789012"))
        assertTrue(artists.contains("aibotartist"))
        assertTrue(artists.contains("neural band"))
    }

    @Test
    fun testResolveFlowTubeSnapshotUrl_ResolvesOriginRelativeAndAbsoluteUrls() {
        assertEquals("https://cdn.example.com/snap.json", AiMusicShield.resolveFlowTubeSnapshotUrl("https://cdn.example.com/snap.json"))
        assertEquals("https://ailist.flow-tube.org/v1/aislist/snap.json", AiMusicShield.resolveFlowTubeSnapshotUrl("/v1/aislist/snap.json"))
        assertEquals("https://ailist.flow-tube.org/v1/aislist/snap.json", AiMusicShield.resolveFlowTubeSnapshotUrl("snap.json"))
    }

    @Test
    fun testEvaluateRules_PrecedenceAndCollaborationMatching() {
        val communityArtists = setOf("ghostwriter", "boomy ai")
        val communityChannels = setOf("UC1234567890123456789012")
        val userBlocked = setOf("blocked bot")
        val whitelisted = setOf("ghostwriter")

        // Whitelist overrides community blocklist
        val verdict1 = AiMusicShield.evaluateRules(
            enabled = true, title = "Track A", artist = "Ghostwriter", album = null,
            channelId = null, description = null, communityArtists = communityArtists,
            communityChannels = communityChannels, userBlocked = userBlocked, whitelisted = whitelisted
        )
        assertEquals(AiFilterVerdict.ALLOWED, verdict1)

        // Channel ID match
        val verdict2 = AiMusicShield.evaluateRules(
            enabled = true, title = "Track B", artist = "Unknown", album = null,
            channelId = "UC1234567890123456789012", description = null, communityArtists = communityArtists,
            communityChannels = communityChannels, userBlocked = userBlocked, whitelisted = emptySet()
        )
        assertEquals(AiFilterVerdict.BLOCKED_AI_CHANNEL_ID, verdict2)

        // Collaboration user blocklist match
        val verdict3 = AiMusicShield.evaluateRules(
            enabled = true, title = "Track C", artist = "Human Artist & Blocked Bot", album = null,
            channelId = null, description = null, communityArtists = communityArtists,
            communityChannels = communityChannels, userBlocked = userBlocked, whitelisted = emptySet()
        )
        assertEquals(AiFilterVerdict.BLOCKED_USER_RULE, verdict3)

        // Disabled shield allows all
        val verdictDisabled = AiMusicShield.evaluateRules(
            enabled = false, title = "AI Cover", artist = "Boomy AI", album = null,
            channelId = null, description = null, communityArtists = communityArtists,
            communityChannels = communityChannels, userBlocked = userBlocked, whitelisted = emptySet()
        )
        assertEquals(AiFilterVerdict.ALLOWED, verdictDisabled)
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
        val tokens = AiMusicShield.extractArtistTokens("Artist A feat. Artist B & Artist C")
        assertTrue(tokens.contains("artist a"))
        assertTrue(tokens.contains("artist b"))
        assertTrue(tokens.contains("artist c"))

        val earthWind = AiMusicShield.extractArtistTokens("Earth, Wind & Fire")
        assertTrue(earthWind.contains("earth wind fire"))
    }

    @Test
    fun testUnicodeNormalization_PreservesNonLatinScripts() {
        val norm = AiMusicShield.normalizeName("Arijit Singh \u0905\u0930\u093F\u091C\u0940\u0924")
        assertTrue(norm.contains("arijit singh"))
        assertTrue(norm.contains("\u0905\u0930\u093F\u091C\u0940\u0924"))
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
        val playerFile = File("src/main/java/com/specttre404/lastxwave/playback/MusicPlayer.kt")
        assertTrue(playerFile.exists())
        val playerText = playerFile.readText()
        assertTrue("MusicPlayer must inject AiMusicShield", playerText.contains("AiMusicShield"))
        assertTrue("MusicPlayer must call isAiTrack", playerText.contains("isAiTrack("))
        assertTrue("MusicPlayer must call syncCommunityBlocklists", playerText.contains("syncCommunityBlocklists("))

        val prefsFile = File("src/main/java/com/specttre404/lastxwave/data/local/SettingsPreferences.kt")
        assertTrue(prefsFile.exists())
        assertTrue("SettingsPreferences must default aiMusicShieldEnabled to true", prefsFile.readText().contains("aiMusicShieldEnabled: Boolean = true"))

        val settingsFile = File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt")
        assertTrue(settingsFile.exists())
        val settingsText = settingsFile.readText()
        assertTrue("SettingsScreen must render LiquidGlassOpticsCard", settingsText.contains("LiquidGlassOpticsCard("))
        assertTrue("SettingsScreen must render Anti-AI Shield section", settingsText.contains("Anti-AI Music Shield"))

        val menuFile = File("src/main/java/com/specttre404/lastxwave/ui/common/TrackContextMenuSheet.kt")
        assertTrue(menuFile.exists())
        assertTrue("TrackContextMenuSheet must invoke blockArtistAsAi", menuFile.readText().contains("blockArtistAsAi"))
    }
}
