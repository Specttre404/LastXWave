package com.specttre404.lastxwave

import com.specttre404.lastxwave.data.local.LyricsAnimation
import com.specttre404.lastxwave.data.lyrics.OfflineRomanizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveV23OpticsAndFixesTest {

    private fun findFile(path: String): File {
        val f1 = File(path)
        if (f1.exists()) return f1
        val f2 = File("../$path")
        if (f2.exists()) return f2
        return f1
    }

    @Test
    fun testOfflineRomanizer_StrictEnglishScriptGuard() {
        assertFalse(OfflineRomanizer.hasNonLatinScript("Hello world this is a test"))
        assertNull(OfflineRomanizer.romanizeOrNull("Hello world this is a test"))

        assertTrue(OfflineRomanizer.hasNonLatinScript("日本語の歌詞"))
        assertTrue(OfflineRomanizer.hasNonLatinScript("नमस्ते दुनिया"))
        assertTrue(OfflineRomanizer.hasNonLatinScript("한국어 가사"))
    }

    @Test
    fun testLyricsAnimationEnum_ConstellationsAndInkPathRegistered() {
        assertEquals(6, LyricsAnimation.entries.size)
        assertEquals(LyricsAnimation.CONSTELLATIONS, LyricsAnimation.fromId("constellations"))
        assertEquals(LyricsAnimation.INK_PATH, LyricsAnimation.fromId("ink_path"))
    }

    @Test
    fun testLyricCardAndSettingsStringLocks() {
        val cardText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/LyricCardSheet.kt").readText()
        assertFalse("LyricCardSheet must contain ZERO legacy LASTWAVE uppercase watermark", cardText.contains("text = \"LASTWAVE\""))
        assertTrue("LyricCardSheet must use LastXWave", cardText.contains("text = \"LastXWave\""))

        val settingsComponentsText = findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsRedesignComponents.kt").readText()
        assertFalse("SettingsRedesignComponents must contain ZERO Vivid HDR Pop string", settingsComponentsText.contains("Vivid HDR Pop"))
        assertTrue("SettingsRedesignComponents must use Vivid Wide-Gamut Pop", settingsComponentsText.contains("Vivid Wide-Gamut Pop"))

        val symbioteText = findFile("src/main/java/com/specttre404/lastxwave/ui/theme/SymbioteThemeTransition.kt").readText()
        assertTrue("SymbioteThemeTransition must implement SymbioteThemeTransition", symbioteText.contains("SymbioteThemeTransition"))
        assertTrue("SymbioteThemeTransition must use SymbioteField for 1:1 physics", symbioteText.contains("SymbioteField"))

        val mainActivityText = findFile("src/main/java/com/specttre404/lastxwave/MainActivity.kt").readText()
        assertTrue("MainActivity must wire SymbioteThemeTransition", mainActivityText.contains("SymbioteThemeTransition"))

        val constellationsText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/ConstellationsLyricsView.kt").readText()
        assertTrue("ConstellationsLyricsView must use LocalPrismSurfacePalette", constellationsText.contains("LocalPrismSurfacePalette"))
        assertTrue("ConstellationsLyricsView must wire onSeek", constellationsText.contains("onSeek("))

        val inkPathText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/InkPathLyricsView.kt").readText()
        assertTrue("InkPathLyricsView must use LocalPrismSurfacePalette", inkPathText.contains("LocalPrismSurfacePalette"))
        assertTrue("InkPathLyricsView must wire onSeek", inkPathText.contains("onSeek("))

        val searchText = findFile("src/main/java/com/specttre404/lastxwave/ui/search/SearchScreen.kt").readText()
        assertTrue("SearchScreen must have opaque root background", searchText.contains(".background("))

        val settingsText = findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt").readText()
        assertTrue("SettingsScreen must have MiniPlayer clearance padding", settingsText.contains("bottom = 120.dp") || settingsText.contains("bottom = 112.dp") || settingsText.contains("LocalPlayerAwareWindowInsets"))

        val playerHostText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/PlayerHost.kt").readText()
        assertTrue("PlayerHost must apply safeDrawing insets so LyricsView avoids duplicate statusBarsPadding", playerHostText.contains("WindowInsets.safeDrawing"))
    }

    @Test
    fun testMainActivityColdStartAndRefreshRateGuard() {
        val mainText = findFile("src/main/java/com/specttre404/lastxwave/MainActivity.kt").readText()
        assertTrue("MainActivity must set isInitialStateReady", mainText.contains("isInitialStateReady"))
        assertTrue("MainActivity must use setKeepOnScreenCondition", mainText.contains("setKeepOnScreenCondition"))
        assertTrue("MainActivity must disable Compose adaptive refresh rate re-voting", mainText.contains("isAdaptiveRefreshRateEnabled"))
        assertTrue("MainActivity must provide LocalSymbioteToggleController", mainText.contains("LocalSymbioteToggleController"))
        assertFalse("MainActivity must not contain legacy ObjectAnimator splash exit animation", mainText.contains("ObjectAnimator.ofFloat(splashView"))
    }

    @Test
    fun testOpaqueScreenFloorsAndTransparentDetailTopBar() {
        val feedText = findFile("src/main/java/com/specttre404/lastxwave/ui/feed/FeedScreen.kt").readText()
        assertTrue("FeedScreen must have opaque root floor", feedText.contains(".background("))

        val playlistScreenText = findFile("src/main/java/com/specttre404/lastxwave/ui/playlist/PlaylistScreen.kt").readText()
        assertTrue("PlaylistScreen must have opaque root floor", playlistScreenText.contains(".background("))

        val settingsText = findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt").readText()
        assertTrue("SettingsScreen must have opaque root floor", settingsText.contains(".background("))

        val albumText = findFile("src/main/java/com/specttre404/lastxwave/ui/album/AlbumDetailScreen.kt").readText()
        assertTrue("AlbumDetailScreen must have opaque root floor", albumText.contains(".background("))
        assertTrue("AlbumDetailScreen must use transparent TopAppBar containerColor", albumText.contains("Color.Transparent"))
        assertFalse("AlbumDetailScreen must not contain fake comment hack", albumText.contains("(containerColor = Color.Transparent when un-scrolled)"))

        val playlistText = findFile("src/main/java/com/specttre404/lastxwave/ui/playlist/PlaylistDetailScreen.kt").readText()
        assertTrue("PlaylistDetailScreen must have opaque root floor", playlistText.contains(".background("))
        assertTrue("PlaylistDetailScreen must use transparent TopAppBar containerColor", playlistText.contains("Color.Transparent"))
        assertFalse("PlaylistDetailScreen must not contain fake comment hack", playlistText.contains("(containerColor = Color.Transparent when un-scrolled)"))
    }

    @Test
    fun testSymbioteAgslAndSnapshotCapture() {
        val symbioteText = findFile("src/main/java/com/specttre404/lastxwave/ui/theme/SymbioteThemeTransition.kt").readText()
        assertTrue("SymbioteThemeTransition must use CompositingStrategy.Offscreen", symbioteText.contains("CompositingStrategy.Offscreen"))
        assertTrue("SymbioteThemeTransition must use PixelCopy", symbioteText.contains("PixelCopy"))
        assertTrue("SymbioteThemeTransition must use ClipOp.Difference", symbioteText.contains("ClipOp.Difference"))
        assertTrue("SymbioteThemeTransition must use SymbioteField", symbioteText.contains("SymbioteField"))
        assertTrue("SymbioteThemeTransition must provide LocalSymbioteToggleController", symbioteText.contains("LocalSymbioteToggleController"))
        assertFalse("SymbioteThemeTransition must NOT use RuntimeShader", symbioteText.contains("RuntimeShader"))

        val settingsText = findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt").readText()
        assertTrue("SettingsScreen must invoke LocalSymbioteToggleController", settingsText.contains("LocalSymbioteToggleController"))
    }

    @Test
    fun testAetherLyricsTrueVisualsAndContrast() {
        val constellationsText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/ConstellationsLyricsView.kt").readText()
        assertTrue("ConstellationsLyricsView must draw starburst flare", constellationsText.contains("starburst") || constellationsText.contains("drawStarburst"))
        assertTrue("ConstellationsLyricsView must support line seeking", constellationsText.contains("onSeek("))

        val inkPathText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/InkPathLyricsView.kt").readText()
        assertTrue("InkPathLyricsView must use buildAnnotatedString for multi-line progressive text reveal", inkPathText.contains("buildAnnotatedString"))
        assertTrue("InkPathLyricsView must render accent ink nib / highlight", inkPathText.contains("accentInk") || inkPathText.contains("accentFill") || inkPathText.contains("radialGradient"))
        assertTrue("InkPathLyricsView must support line seeking", inkPathText.contains("onSeek("))

        val lyricsText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/LyricsView.kt").readText()
        assertFalse("LyricsView must not contain 0.28f ultra-dim inactive alpha floor", lyricsText.contains("else 0.28f"))
        assertTrue("LyricsView must guard CARD_POP Romaji color by dark theme", lyricsText.contains("CARD_POP") && lyricsText.contains("Color.White.copy(alpha = 0.82f)"))

        val romanizerText = findFile("src/main/java/com/specttre404/lastxwave/data/lyrics/OfflineRomanizer.kt").readText()
        assertFalse("OfflineRomanizer must not contain unused isPureAscii", romanizerText.contains("fun isPureAscii"))
    }

    @Test
    fun testWaveV23Seal6FinalLocks() {
        val symbioteText = findFile("src/main/java/com/specttre404/lastxwave/ui/theme/SymbioteThemeTransition.kt").readText()
        assertTrue("SymbioteThemeTransition must use SymbioteField", symbioteText.contains("SymbioteField"))

        val settingsText = findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt").readText()
        assertTrue("SettingsScreen must compute 5-state tone segment tap origin", settingsText.contains("(idx + 0.5f) / 5f"))

        val mainText = findFile("src/main/java/com/specttre404/lastxwave/MainActivity.kt").readText()
        assertTrue("MainActivity must use isInitialStateReady", mainText.contains("isInitialStateReady"))
        assertTrue("MainActivity must use 250L splash fail-safe timeout", mainText.contains("250L"))

        val feedText = findFile("src/main/java/com/specttre404/lastxwave/ui/feed/FeedScreen.kt").readText()
        assertTrue("FeedScreen must handle OLAK5uy_", feedText.contains("OLAK5uy_"))

        val albumText = findFile("src/main/java/com/specttre404/lastxwave/ui/album/AlbumDetailScreen.kt").readText()
        assertTrue("AlbumDetailScreen must check LocalPitchBlackOled", albumText.contains("LocalPitchBlackOled"))

        val constellationsText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/ConstellationsLyricsView.kt").readText()
        assertTrue("ConstellationsLyricsView must compute lineProgress", constellationsText.contains("lineProgress"))

        val inkPathText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/InkPathLyricsView.kt").readText()
        assertTrue("InkPathLyricsView must compute lineDurationMs", inkPathText.contains("lineDurationMs"))

        val cardText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/LyricCardSheet.kt").readText()
        assertTrue("LyricCardSheet must use dark container for dark mode", cardText.contains("0xFF0E1118") || cardText.contains("Color.Black"))
    }

    @Test
    fun testWaveV23Seal8FinalGuards() {
        val gradleText = findFile("app/build.gradle.kts").readText()
        assertTrue("app/build.gradle.kts must pin minSdk = 35 (native java.nio without desugaring)", gradleText.contains("minSdk = 35"))
        assertFalse("app/build.gradle.kts must NOT use legacy desugar_jdk_libs ohne nio", gradleText.contains("\"com.android.tools:desugar_jdk_libs:2.1.5\""))

        val symbioteText = findFile("src/main/java/com/specttre404/lastxwave/ui/theme/SymbioteThemeTransition.kt").readText()
        assertTrue("SymbioteThemeTransition must use withFrameNanos", symbioteText.contains("withFrameNanos"))
        assertTrue("SymbioteThemeTransition must check ANIMATOR_DURATION_SCALE", symbioteText.contains("ANIMATOR_DURATION_SCALE"))

        val lyricsText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/LyricsView.kt").readText()
        assertTrue("LyricsView must guard CARD_POP active Romaji by isDarkTheme", lyricsText.contains("CARD_POP -> if (isDarkTheme) Color.White.copy(alpha = 0.82f)"))
        assertTrue("LyricsView must bind inactiveColor to LocalPrismSurfacePalette ink", lyricsText.contains("inactiveColor = lyricsPalette.ink"))
        assertTrue("LyricsView must pass forceDark = true to LyricCardSheet", lyricsText.contains("forceDark = true"))

        val cardText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/LyricCardSheet.kt").readText()
        assertTrue("LyricCardSheet must define forceDark parameter", cardText.contains("forceDark: Boolean = false"))
        assertTrue("LyricCardSheet must provide LocalIsDarkTheme", cardText.contains("LocalIsDarkTheme provides isDark"))
    }
}
