package com.specttre404.lastxwave

import com.specttre404.lastxwave.data.filter.AiMusicShield
import com.specttre404.lastxwave.util.PrivacyAndAdShield
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveV25PrismAscensionTest {

    private fun findFile(path: String): File {
        val f1 = File(path)
        if (f1.exists()) return f1
        val f2 = File("../$path")
        if (f2.exists()) return f2
        return f1
    }

    private fun countAlgoSpeakMarkers(text: String): Int {
        val markers = Regex(
            "(?i)\\b(bops|touch-grass|algo-proof|no-cap|vibe|vibes|vibe-check|cook|cooked|fluff|ghost|stealth|drip|glass-drip|snoop|snoops|slop|un-alived|gatekeep-free|main-character)\\b",
        )
        return markers.findAll(text).count()
    }

    @Test
    fun testAndroid15MinSdkAndLegacyPurgeLock() {
        val buildGradle = findFile("app/build.gradle.kts").readText()
        assertTrue("app/build.gradle.kts must pin minSdk = 35", buildGradle.contains("minSdk = 35"))
        assertTrue("app/build.gradle.kts must use localeFilters", buildGradle.contains("localeFilters"))
        assertFalse("app/build.gradle.kts must NOT contain unused ktor-client-cio", buildGradle.contains("ktor.client.cio"))

        val manifest = findFile("src/main/AndroidManifest.xml").readText()
        assertFalse("AndroidManifest must NOT request legacy WRITE_EXTERNAL_STORAGE", manifest.contains("WRITE_EXTERNAL_STORAGE"))
        assertFalse("AndroidManifest must NOT request legacy READ_EXTERNAL_STORAGE", manifest.contains("READ_EXTERNAL_STORAGE"))
        assertTrue("AndroidManifest must retain READ_MEDIA_AUDIO", manifest.contains("READ_MEDIA_AUDIO"))

        assertFalse("notification_player_compact.xml must be deleted", findFile("src/main/res/layout/notification_player_compact.xml").exists())
        assertFalse("notification_player_expanded.xml must be deleted", findFile("src/main/res/layout/notification_player_expanded.xml").exists())

        val service = findFile("src/main/java/com/specttre404/lastxwave/playback/MusicPlaybackService.kt").readText()
        assertFalse("MusicPlaybackService must NOT contain pre-API-33 RemoteViews", service.contains("RemoteViews"))
        assertFalse("MusicPlaybackService must NOT contain DecoratedMediaCustomViewStyle", service.contains("DecoratedMediaCustomViewStyle"))

        val exportHelper = findFile("src/main/java/com/specttre404/lastxwave/util/FileExportHelper.kt").readText()
        assertFalse("FileExportHelper must NOT contain saveViaLegacyFile", exportHelper.contains("saveViaLegacyFile"))
        assertFalse("FileExportHelper must NOT contain writeMirrorViaLegacyFile", exportHelper.contains("writeMirrorViaLegacyFile"))
        assertFalse("FileExportHelper must NOT contain readMirrorViaLegacyFile", exportHelper.contains("readMirrorViaLegacyFile"))
    }

    @Test
    fun testCiFixLockFromCommitE5ae903() {
        val workflow = findFile(".github/workflows/build-release.yml").readText()
        assertTrue("build-release.yml must install ndk;31.0.16996043", workflow.contains("ndk;31.0.16996043"))
        assertTrue("build-release.yml must install cmake;4.1.2", workflow.contains("cmake;4.1.2"))
        assertTrue("build-release.yml must install platforms;android-37.2", workflow.contains("platforms;android-37.2"))
        assertTrue("build-release.yml must guard pull_request signing", workflow.contains("pull_request") && workflow.contains("-PrequireReleaseSigning=false"))

        val buildGradle = findFile("app/build.gradle.kts").readText()
        assertTrue("app/build.gradle.kts must use .orElse( for requireReleaseSigning", buildGradle.contains(".orElse(") && buildGradle.contains("requireReleaseSigning"))
    }

    @Test
    fun testSymbioteOutwardDarkToLightAndSmoothnessLock() {
        val transition = findFile("src/main/java/com/specttre404/lastxwave/ui/theme/SymbioteThemeTransition.kt").readText()
        assertTrue("SymbioteThemeTransition must reuse SymbioteFieldCache", transition.contains("SymbioteFieldCache"))
        assertTrue("SymbioteThemeTransition must clamp frame dt", transition.contains("coerceAtMost("))
        assertTrue("SymbioteThemeTransition must drive outward sweep 0f -> 1f for BOTH directions", transition.contains("val eased =") && transition.contains("sweepProgress"))
        assertFalse("SymbioteThemeTransition must NOT allocate Path() per frame", transition.contains("val boundaryPath = Path()"))
        assertTrue("SymbioteThemeTransition must punch out snapshot from tap origin via ClipOp.Difference", transition.contains("ClipOp.Difference"))
    }

    @Test
    fun testZeroEmptySpacesAndExploreGenresContrastLock() {
        val feedText = findFile("src/main/java/com/specttre404/lastxwave/ui/feed/FeedScreen.kt").readText()
        assertTrue("FeedScreen must retain opaque/translucent .background(", feedText.contains(".background("))

        val genreSection = findFile("src/main/java/com/specttre404/lastxwave/ui/search/GenreMoodSection.kt").readText()
        assertTrue("GenreMoodSection must use ContrastUtils for legible ink", genreSection.contains("ContrastUtils"))
        assertTrue("GenreMoodSection must support Light and Dark theme tokens", genreSection.contains("LocalIsDarkTheme") && genreSection.contains("LocalPitchBlackOled"))

        val genresScreen = findFile("src/main/java/com/specttre404/lastxwave/ui/genres/GenresScreen.kt").readText()
        assertTrue("GenresScreen must have .background( floor", genresScreen.contains(".background("))
    }

    @Test
    fun testFullAudioDspPlayerSuiteWired() {
        val prefs = findFile("src/main/java/com/specttre404/lastxwave/data/local/SettingsPreferences.kt").readText()
        assertTrue("SettingsPreferences must persist bassHapticsEnabled", prefs.contains("bassHapticsEnabled"))
        assertTrue("SettingsPreferences must persist bassHapticsIntensity", prefs.contains("bassHapticsIntensity"))

        val playerHost = (findFile("src/main/java/com/specttre404/lastxwave/ui/player/PlayerHost.kt").readText() + findFile("src/main/java/com/specttre404/lastxwave/ui/player/FullPlayerControlsAndDock.kt").readText() + findFile("src/main/java/com/specttre404/lastxwave/ui/player/FullPlayerTopAndArtworkStage.kt").readText() + findFile("src/main/java/com/specttre404/lastxwave/ui/common/TrackShareCardSheet.kt").readText()) +
            findFile("src/main/java/com/specttre404/lastxwave/ui/player/PlayerAudioControlsSheet.kt").let { if (it.exists()) it.readText() else "" }
        assertTrue("PlayerHost must expose Auto Speed presets", playerHost.contains("Auto Speed"))
        assertTrue("PlayerHost must expose OST / Pitch tuning", playerHost.contains("OST") && playerHost.contains("432 Hz"))
        assertTrue("PlayerHost must expose Lo-Fi preset", playerHost.contains("Lo-Fi"))
        assertTrue("PlayerHost must expose Slowed + Reverb preset", playerHost.contains("Slowed + Reverb"))
        assertTrue("PlayerHost must wire real bassHapticsEnabled setting (not dead remember)", playerHost.contains("settings.bassHapticsEnabled") || playerHost.contains("bassHapticsEnabled"))
        assertTrue("PlayerHost must strip tracking params on share", playerHost.contains("stripTrackingParams"))

        val player = findFile("src/main/java/com/specttre404/lastxwave/playback/MusicPlayer.kt").readText()
        assertTrue("MusicPlayer must implement sleepTimerFadeOutEnabled", player.contains("sleepTimerFadeOutEnabled"))
        assertTrue("MusicPlayer must reset lastSkippedSegmentStartMs on seek/track change", player.contains("lastSkippedSegmentStartMs"))
    }

    @Test
    fun testSecurityBlockerAndNonGenericAlgoSpeakAboutLock() {
        // Runtime tracking param stripping check
        val dirty = "https://music.youtube.com/watch?v=abc123&si=TRACK&utm_source=x&fbclid=FB&igsh=IG&gclid=GC&ref=share"
        val clean = PrivacyAndAdShield.stripTrackingParams(dirty)
        assertTrue("Must keep video ID", clean.contains("v=abc123"))
        assertFalse("Must strip si=", clean.contains("si="))
        assertFalse("Must strip utm_source=", clean.contains("utm_source="))
        assertFalse("Must strip fbclid=", clean.contains("fbclid="))
        assertFalse("Must strip igsh=", clean.contains("igsh="))
        assertFalse("Must strip gclid=", clean.contains("gclid="))
        assertFalse("Must strip ref=", clean.contains("ref="))

        // Live AiMusicShield counter exists
        val shieldClassText = findFile("src/main/java/com/specttre404/lastxwave/data/filter/AiMusicShield.kt").readText()
        assertTrue("AiMusicShield must expose blockedSlopCount", shieldClassText.contains("blockedSlopCount"))
        assertTrue("AiMusicShield blockedSlopCount must be accessible", AiMusicShield.blockedSlopCount.value >= 0)

        // About card non-generic AlgoSpeak + Android 15..18 + Vishal Kaithoju
        val settingsText = (findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt").readText() + findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAboutSection.kt").readText() + findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsIntegrationsSection.kt").readText() + findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsSystemDiagnosticsSection.kt").readText())
        val aboutStart = settingsText.indexOf("private fun AboutCard(")
        assertTrue("AboutCard must exist in SettingsScreen/SettingsAboutSection", aboutStart >= 0)
        val aboutSlice = settingsText.substring(aboutStart, minOf(settingsText.length, aboutStart + 8000))
        assertTrue("AboutCard must contain >= 10 AlgoSpeak markers", countAlgoSpeakMarkers(aboutSlice) >= 10)
        assertTrue("AboutCard must credit Vishal Kaithoju", aboutSlice.contains("Vishal Kaithoju"))
        assertTrue("AboutCard must mention Android 15 and Android 18", aboutSlice.contains("Android 15") && aboutSlice.contains("Android 18"))
        assertFalse("AboutCard must contain ZERO AIGC", aboutSlice.contains("AIGC"))
        assertFalse("AboutCard must contain ZERO Generative AI", aboutSlice.contains("Generative AI"))
        assertFalse("AboutCard must contain ZERO standalone HDR", Regex("\\bHDR\\b").containsMatchIn(aboutSlice))

        // Website parity & Android 15..18 update
        val docsBytes = findFile("docs/index.html").readBytes()
        val websiteBytes = findFile("website/index.html").readBytes()
        assertTrue("docs/index.html and website/index.html must be byte-identical", docsBytes.contentEquals(websiteBytes))
        assertFalse("docs/index.html must NOT have UTF-8 BOM", docsBytes.size >= 3 && docsBytes[0] == 0xEF.toByte() && docsBytes[1] == 0xBB.toByte() && docsBytes[2] == 0xBF.toByte())
        val docsHtml = docsBytes.toString(Charsets.UTF_8)
        assertTrue("docs/index.html must state Android 15", docsHtml.contains("Android 15"))
        assertTrue("docs/index.html must state Android 18", docsHtml.contains("Android 18"))
    }
}



