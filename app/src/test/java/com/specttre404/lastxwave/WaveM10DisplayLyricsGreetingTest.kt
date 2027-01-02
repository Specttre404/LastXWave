package com.specttre404.lastxwave

import com.specttre404.lastxwave.ui.common.FestiveGreetingEngine
import com.specttre404.lastxwave.ui.theme.DisplayCapabilities
import com.specttre404.lastxwave.ui.theme.DisplayOpticsState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

class WaveM10DisplayLyricsGreetingTest {

    @Test
    fun testFestiveGreetingEngine_ResolvesTimeOfDayAndFestivals() {
        val dateNormal = LocalDate.of(2026, 5, 10)
        val morningGreeting = FestiveGreetingEngine.resolve("Ishan", date = dateNormal, hour = 8)
        assertEquals("Good Morning, Ishan", morningGreeting.headline)
        assertFalse(morningGreeting.isFestive)

        val eveningGreeting = FestiveGreetingEngine.resolve("", date = dateNormal, hour = 18)
        assertEquals("Good Evening, Listener", eveningGreeting.headline)

        val christmasDate = LocalDate.of(2026, 12, 25)
        val christmasGreeting = FestiveGreetingEngine.resolve("Ishan", date = christmasDate, hour = 10, festiveEnabled = true)
        assertTrue(christmasGreeting.isFestive)
        assertEquals("Merry Christmas, Ishan!", christmasGreeting.headline)
        assertEquals("CHRISTMAS SEASON", christmasGreeting.badgeLabel)

        val diwaliDate = LocalDate.of(2026, 11, 8)
        val diwaliGreeting = FestiveGreetingEngine.resolve("Ishan", date = diwaliDate, hour = 19, festiveEnabled = true)
        assertTrue(diwaliGreeting.isFestive)
        assertEquals("Happy Diwali, Ishan!", diwaliGreeting.headline)

        val holiDate = LocalDate.of(2026, 3, 3)
        val holiGreeting = FestiveGreetingEngine.resolve("Ishan", date = holiDate, hour = 12, festiveEnabled = true)
        assertTrue(holiGreeting.isFestive)
        assertEquals("Happy Holi, Ishan!", holiGreeting.headline)

        val ganeshDate = LocalDate.of(2026, 9, 14)
        val ganeshGreeting = FestiveGreetingEngine.resolve("Ishan", date = ganeshDate, hour = 11, festiveEnabled = true)
        assertTrue(ganeshGreeting.isFestive)
        assertEquals("Ganpati Bappa Morya, Ishan!", ganeshGreeting.headline)

        val festiveDisabledGreeting = FestiveGreetingEngine.resolve("Ishan", date = christmasDate, hour = 10, festiveEnabled = false)
        assertFalse(festiveDisabledGreeting.isFestive)
        assertEquals("Good Morning, Ishan", festiveDisabledGreeting.headline)
    }

    @Test
    fun testDisplayCapabilities_PureHelpers() {
        val bestRate = DisplayCapabilities.selectBestRefreshRate(listOf(60f, 120f, 144f, 240f))
        assertEquals(240f, bestRate, 0.01f)

        val sdrDepth = DisplayCapabilities.resolveTargetBitDepth(supportsHdr = false, supportsWideColor = false, sdkInt = 34)
        assertEquals(8, sdrDepth)

        val hdr10Depth = DisplayCapabilities.resolveTargetBitDepth(supportsHdr = true, supportsWideColor = true, sdkInt = 33)
        assertEquals(10, hdr10Depth)

        val hdr12Depth = DisplayCapabilities.resolveTargetBitDepth(supportsHdr = true, supportsWideColor = true, sdkInt = 34)
        assertEquals(12, hdr12Depth)
    }

    @Test
    fun testDisplayOpticsState_BitDepthAndRefreshRates() {
        val sdrOptics = DisplayOpticsState(activeRefreshRateHz = 60f, maxSupportedRefreshRateHz = 60f, isUltraHighRefresh = false, supportsWideColor = false, supportsHdr = false, targetBitDepth = 8)
        assertEquals(8, sdrOptics.targetBitDepth)
        assertFalse(sdrOptics.isUltraHighRefresh)

        val highRefreshOptics = DisplayOpticsState(activeRefreshRateHz = 240f, maxSupportedRefreshRateHz = 240f, isUltraHighRefresh = true, supportsWideColor = true, supportsHdr = true, targetBitDepth = 12)
        assertEquals(12, highRefreshOptics.targetBitDepth)
        assertTrue(highRefreshOptics.isUltraHighRefresh)
        assertEquals(240f, highRefreshOptics.maxSupportedRefreshRateHz, 0.01f)
    }

    @Test
    fun testSourceGuardrails_LyricsActionDisplayAndZeroAigc() {
        val playerHostFile = File("src/main/java/com/specttre404/lastxwave/ui/player/PlayerHost.kt")
        assertTrue("PlayerHost.kt must exist", playerHostFile.exists())
        val playerHostText = (File("src/main/java/com/specttre404/lastxwave/ui/player/PlayerHost.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/player/FullPlayerControlsAndDock.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/player/FullPlayerTopAndArtworkStage.kt").readText())
        assertTrue("PlayerHost must support FullPlayerTab.LYRICS", playerHostText.contains("FullPlayerTab.LYRICS"))
        assertTrue("PlayerHost must contain onTabChange with FullPlayerTab.LYRICS", playerHostText.contains("onTabChange(") && playerHostText.contains("FullPlayerTab.LYRICS"))
        assertTrue("PlayerHost must call fluidContentTransform", playerHostText.contains("fluidContentTransform("))
        assertTrue("PlayerHost must read LocalPrismSurfacePalette.current", playerHostText.contains("LocalPrismSurfacePalette.current"))

        val mainActivityFile = File("src/main/java/com/specttre404/lastxwave/MainActivity.kt")
        assertTrue("MainActivity.kt must exist", mainActivityFile.exists())
        val mainText = mainActivityFile.readText()
        assertTrue("MainActivity must call DisplayCapabilities.configureUltraDisplay", mainText.contains("configureUltraDisplay"))
        assertTrue("MainActivity must call WindowCompat.enableEdgeToEdge", mainText.contains("WindowCompat.enableEdgeToEdge("))

        val mainSourceDir = File("src/main/java")
        val files = mainSourceDir.walk().filter { it.isFile && it.extension == "kt" }
        for (file in files) {
            val content = file.readText()
            assertFalse(
                "Forbidden AIGC/AI SDK string found in ${file.path}",
                content.contains("import com.google.ai.client.generativeai") ||
                    content.contains("import com.openai") ||
                    content.contains("import com.anthropic") ||
                    content.contains("import com.google.mlkit") ||
                    content.contains("AIGC") ||
                    content.contains("Generative AI"),
            )
        }
    }

    @Test
    fun testWaveM10B_ScreenPolishingGuardrails() {
        val feedFile = File("src/main/java/com/specttre404/lastxwave/ui/feed/FeedScreen.kt")
        assertTrue("FeedScreen.kt must exist", feedFile.exists())
        val feedText = feedFile.readText()
        assertTrue("FeedScreen must call FestiveGreetingEngine.resolve", feedText.contains("FestiveGreetingEngine.resolve("))
        assertTrue("FeedScreen must use vividFestiveGlow", feedText.contains("vividFestiveGlow("))

        val discoverFile = File("src/main/java/com/specttre404/lastxwave/ui/discover/DiscoverScreen.kt")
        assertTrue("DiscoverScreen.kt must exist", discoverFile.exists())
        val discoverText = discoverFile.readText()
        assertTrue("DiscoverScreen must use expressiveStaggeredEntrance", discoverText.contains("expressiveStaggeredEntrance("))
        assertTrue("DiscoverScreen must read LocalReducedMotion.current", discoverText.contains("LocalReducedMotion.current"))

        val playlistFile = File("src/main/java/com/specttre404/lastxwave/ui/playlist/PlaylistScreen.kt")
        assertTrue("PlaylistScreen.kt must exist", playlistFile.exists())
        val playlistText = playlistFile.readText()
        assertTrue("PlaylistScreen must read compactFourColumnGrid", playlistText.contains("compactFourColumnGrid"))
        assertTrue("PlaylistScreen must render RollingMetricBadge", playlistText.contains("RollingMetricBadge("))

        val downloadsFile = File("src/main/java/com/specttre404/lastxwave/ui/settings/DownloadsScreen.kt")
        assertTrue("DownloadsScreen.kt must exist", downloadsFile.exists())
        val downloadsText = downloadsFile.readText()
        assertTrue("DownloadsScreen must render RollingMetricBadge", downloadsText.contains("RollingMetricBadge("))
        assertTrue("DownloadsScreen must use rememberMagneticSegmentShape", downloadsText.contains("rememberMagneticSegmentShape("))
    }
}

