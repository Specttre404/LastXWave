package com.lastwave.app

import com.lastwave.app.data.local.LyricsAnimation
import com.lastwave.app.data.lyrics.OfflineRomanizer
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
        val cardText = findFile("src/main/java/com/lastwave/app/ui/player/LyricCardSheet.kt").readText()
        assertFalse("LyricCardSheet must contain ZERO legacy LASTWAVE uppercase watermark", cardText.contains("text = \"LASTWAVE\""))
        assertTrue("LyricCardSheet must use LastXWave", cardText.contains("text = \"LastXWave\""))

        val settingsComponentsText = findFile("src/main/java/com/lastwave/app/ui/settings/SettingsRedesignComponents.kt").readText()
        assertFalse("SettingsRedesignComponents must contain ZERO Vivid HDR Pop string", settingsComponentsText.contains("Vivid HDR Pop"))
        assertTrue("SettingsRedesignComponents must use Vivid Wide-Gamut Pop", settingsComponentsText.contains("Vivid Wide-Gamut Pop"))

        val symbioteText = findFile("src/main/java/com/lastwave/app/ui/theme/SymbioteThemeTransition.kt").readText()
        assertTrue("SymbioteThemeTransition must implement SymbioteThemeTransition", symbioteText.contains("SymbioteThemeTransition"))
        assertTrue("SymbioteThemeTransition must implement cubicTo organic tendril curves", symbioteText.contains("cubicTo"))

        val mainActivityText = findFile("src/main/java/com/lastwave/app/MainActivity.kt").readText()
        assertTrue("MainActivity must wire SymbioteThemeTransition", mainActivityText.contains("SymbioteThemeTransition"))

        val constellationsText = findFile("src/main/java/com/lastwave/app/ui/player/ConstellationsLyricsView.kt").readText()
        assertTrue("ConstellationsLyricsView must background Color.Black", constellationsText.contains("Color.Black"))
        assertTrue("ConstellationsLyricsView must wire onSeek", constellationsText.contains("onSeek("))

        val inkPathText = findFile("src/main/java/com/lastwave/app/ui/player/InkPathLyricsView.kt").readText()
        assertTrue("InkPathLyricsView must background Color.Black", inkPathText.contains("Color.Black"))
        assertTrue("InkPathLyricsView must wire onSeek", inkPathText.contains("onSeek("))

        val searchText = findFile("src/main/java/com/lastwave/app/ui/search/SearchScreen.kt").readText()
        assertTrue("SearchScreen must have opaque root background", searchText.contains(".background("))

        val settingsText = findFile("src/main/java/com/lastwave/app/ui/settings/SettingsScreen.kt").readText()
        assertTrue("SettingsScreen must have MiniPlayer clearance padding", settingsText.contains("bottom = 120.dp") || settingsText.contains("bottom = 112.dp") || settingsText.contains("LocalPlayerAwareWindowInsets"))

        val lyricsText = findFile("src/main/java/com/lastwave/app/ui/player/LyricsView.kt").readText()
        assertTrue("LyricsView must use statusBarsPadding for top pill bar", lyricsText.contains("statusBarsPadding()"))
    }
}
