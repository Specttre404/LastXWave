package com.specttre404.lastxwave

import com.specttre404.lastxwave.data.local.HyperLocalRegion
import com.specttre404.lastxwave.data.repository.HomeArtistItem
import com.specttre404.lastxwave.data.scrobble.ListenBrainzStatsClient
import com.specttre404.lastxwave.data.stats.CardTier
import com.specttre404.lastxwave.data.stats.PraharRagaRecapEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveF2BStatsTwinRagaChartsTest {

    private fun findFile(path: String): File {
        val f1 = File(path)
        if (f1.exists()) return f1
        val f2 = File("../$path")
        if (f2.exists()) return f2
        return f1
    }

    @Test
    fun testPraharRagaRecapEngine_ClassifiesHourBucketsAccurately() {
        assertEquals("Raga Bhairav", PraharRagaRecapEngine.classifyPraharRaga(5).ragaName)
        assertEquals("Raga Bilawal", PraharRagaRecapEngine.classifyPraharRaga(10).ragaName)
        assertEquals("Raga Vrindavani Sarang", PraharRagaRecapEngine.classifyPraharRaga(14).ragaName)
        assertEquals("Raga Yaman", PraharRagaRecapEngine.classifyPraharRaga(18).ragaName)
        assertEquals("Raga Darbari Kanada", PraharRagaRecapEngine.classifyPraharRaga(22).ragaName)
        assertEquals("Raga Malkauns", PraharRagaRecapEngine.classifyPraharRaga(2).ragaName)
    }

    @Test
    fun testPraharRagaRecapEngine_BuildsTradingCardsWithTiers() {
        val topArtists = listOf(
            HomeArtistItem(name = "Artist A", playCount = 30L, artworkUrl = null),
            HomeArtistItem(name = "Artist B", playCount = 15L, artworkUrl = null),
            HomeArtistItem(name = "Artist C", playCount = 10L, artworkUrl = null),
            HomeArtistItem(name = "Artist D", playCount = 5L, artworkUrl = null),
        )

        val cards = PraharRagaRecapEngine.buildTradingCards(topArtists, totalPlays = 60L)
        assertEquals(4, cards.size)
        assertEquals(CardTier.DIAMOND, cards[0].tier)
        assertEquals(CardTier.PLATINUM, cards[1].tier)
        assertEquals(CardTier.GOLD, cards[3].tier)
        assertEquals(50, cards[0].sharePercent)
    }

    @Test
    fun testListenBrainzStatsClient_ParsesSitewideAndAudioTwinsJson() {
        val sitewideJson = """
            {
              "payload": {
                "artists": [
                  {"artist_name": "Radiohead", "listen_count": 15400},
                  {"artist_name": "Daft Punk", "listen_count": 12800}
                ]
              }
            }
        """.trimIndent()

        val artists = ListenBrainzStatsClient.parseSitewideArtistsJson(sitewideJson)
        assertEquals(2, artists.size)
        assertEquals("Radiohead", artists[0].artistName)
        assertEquals(15400L, artists[0].listenCount)

        val twinsJson = """
            {
              "payload": {
                "similar_users": [
                  {"username": "audiophile_99", "similarity": 0.88},
                  {"username": "indie_listener", "similarity": 0.74}
                ]
              }
            }
        """.trimIndent()

        val twins = ListenBrainzStatsClient.parseAudioTwinsJson(twinsJson)
        assertEquals(2, twins.size)
        assertEquals("audiophile_99", twins[0].username)
        assertEquals(88, twins[0].similarityPercent)
        assertEquals("indie_listener", twins[1].username)
        assertEquals(74, twins[1].similarityPercent)
    }

    @Test
    fun testHyperLocalRegion_ZeroGpsPrivacyAndEnumParsing() {
        assertTrue(HyperLocalRegion.entries.size >= 10)
        assertEquals(HyperLocalRegion.INDIA_HINDI, HyperLocalRegion.fromId("in_hi"))
        assertEquals(HyperLocalRegion.INDIA_PUNJABI, HyperLocalRegion.fromId("in_pa"))
        assertEquals(HyperLocalRegion.GLOBAL, HyperLocalRegion.fromId("global"))
        assertEquals(HyperLocalRegion.INDIA_HINDI, HyperLocalRegion.fromId("unknown_fallback"))

        val manifestText = findFile("src/main/AndroidManifest.xml").readText()
        assertFalse("AndroidManifest.xml must contain ZERO ACCESS_FINE_LOCATION", manifestText.contains("ACCESS_FINE_LOCATION"))
        assertFalse("AndroidManifest.xml must contain ZERO ACCESS_COARSE_LOCATION", manifestText.contains("ACCESS_COARSE_LOCATION"))
    }

    @Test
    fun testTrackContextMenuSheet_PurgedLastFmAndUsesMusicBrainz() {
        val menuText = findFile("src/main/java/com/specttre404/lastxwave/ui/common/TrackContextMenuSheet.kt").readText()
        assertFalse("TrackContextMenuSheet must contain ZERO Open in Last.fm", menuText.contains("Open in Last.fm"))
        assertTrue("TrackContextMenuSheet must contain Open in MusicBrainz", menuText.contains("Open in MusicBrainz"))
    }

    @Test
    fun testListenBrainzStatsClientUsesKotlinxSerialization() {
        val clientText = findFile("src/main/java/com/specttre404/lastxwave/data/scrobble/ListenBrainzStatsClient.kt").readText()
        assertTrue("ListenBrainzStatsClient must use kotlinx.serialization.json", clientText.contains("kotlinx.serialization.json"))
        assertFalse("ListenBrainzStatsClient must contain ZERO org.json imports", clientText.contains("import org.json"))
        assertTrue("ListenBrainzStatsClient must define fetchUserListeningStats", clientText.contains("fetchUserListeningStats("))
    }

    @Test
    fun testPulseAndTradingCardsSectionWiredInHomeScreen() {
        val sectionFile = findFile("src/main/java/com/specttre404/lastxwave/ui/stats/PulseAndTradingCardsSection.kt")
        assertTrue("PulseAndTradingCardsSection.kt must exist", sectionFile.exists())

        val homeText = findFile("src/main/java/com/specttre404/lastxwave/ui/home/HomeScreen.kt").readText()
        assertTrue("HomeScreen must render PulseAndTradingCardsSection", homeText.contains("PulseAndTradingCardsSection("))
    }
}
