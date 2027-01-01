package com.specttre404.lastxwave

import com.specttre404.lastxwave.ui.theme.fusion.LiquidGlassEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveUiOptics1Test {

    private fun findFile(path: String): File {
        val f1 = File(path)
        if (f1.exists()) return f1
        val f2 = File("../$path")
        if (f2.exists()) return f2
        return f1
    }

    @Test
    fun testLegacyPlayerBackgroundStyleIsPurged() {
        val prefsText = findFile("src/main/java/com/specttre404/lastxwave/data/local/SettingsPreferences.kt").readText()
        assertFalse("PlayerBackgroundStyle must be purged", prefsText.contains("enum class PlayerBackgroundStyle"))
        val backdropText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/PlayerBackgroundBackdrop.kt").readText()
        assertFalse("PlayerBackgroundBackdrop must contain ZERO AMOLED_BLACK", backdropText.contains("AMOLED_BLACK"))
        assertTrue("PlayerBackgroundBackdrop must honor LocalPrismSurfacePalette", backdropText.contains("LocalPrismSurfacePalette"))
    }

    @Test
    fun testLiquidGlassEngine_ComputeGlassBodyAlphaMonotonicity() {
        val alpha0 = LiquidGlassEngine.computeGlassBodyAlpha(0.0f)
        val alpha50 = LiquidGlassEngine.computeGlassBodyAlpha(0.5f)
        val alpha100 = LiquidGlassEngine.computeGlassBodyAlpha(1.0f)

        assertTrue(alpha0 < alpha50)
        assertTrue(alpha50 < alpha100)
        assertTrue(alpha0 in 0.10f..0.20f)
        assertTrue(alpha100 in 0.80f..0.95f)

        val reduceAlpha = LiquidGlassEngine.computeGlassBodyAlpha(0.5f, reduceTransparency = true)
        assertEquals(1.0f, reduceAlpha, 0.001f)
    }

    @Test
    fun testThemeCompositionLocalsAndPrismPalettePipeline() {
        val themeText = findFile("src/main/java/com/specttre404/lastxwave/ui/theme/Theme.kt").readText()
        assertTrue("Theme.kt must provide LocalGlassClarity", themeText.contains("LocalGlassClarity provides"))
        assertTrue("Theme.kt must provide LocalGlassTintBalance", themeText.contains("LocalGlassTintBalance provides"))
        assertTrue("Theme.kt must provide LocalPrismSurfacePalette", themeText.contains("LocalPrismSurfacePalette provides"))

        val engineText = findFile("src/main/java/com/specttre404/lastxwave/ui/theme/fusion/LiquidGlassEngine.kt").readText()
        assertTrue("LiquidGlassEngine must read LocalGlassClarity inside liquidGlassContainerColor", engineText.contains("LocalGlassClarity.current"))
        assertTrue("LiquidGlassEngine must read LocalGlassTintBalance inside liquidGlassContainerColor", engineText.contains("LocalGlassTintBalance.current"))
    }

    @Test
    fun testGenreMoodSection_DarkModeContrastHandling() {
        val sectionText = findFile("src/main/java/com/specttre404/lastxwave/ui/search/GenreMoodSection.kt").readText()
        assertTrue("GenreMoodSection must read LocalIsDarkTheme", sectionText.contains("LocalIsDarkTheme"))
        assertTrue("GenreMoodSection must read LocalPitchBlackOled", sectionText.contains("LocalPitchBlackOled"))
    }

    @Test
    fun testLyricsView_FourDistinctVisualModesAndDepthBlur() {
        val lyricsText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/LyricsView.kt").readText()
        assertTrue("LyricsView must handle APPLE_FLUID", lyricsText.contains("APPLE_FLUID"))
        assertTrue("LyricsView must handle CINEMATIC_BLUR", lyricsText.contains("CINEMATIC_BLUR"))
        assertTrue("LyricsView must handle KINETIC_SLIDE", lyricsText.contains("KINETIC_SLIDE"))
        assertTrue("LyricsView must handle CARD_POP", lyricsText.contains("CARD_POP"))
        assertTrue("LyricsView must apply blur modifier on CINEMATIC_BLUR", lyricsText.contains(".blur("))
        assertTrue("LyricsView must clip card shape on CARD_POP", lyricsText.contains("RoundedCornerShape(18.dp)"))
    }

    @Test
    fun testSingleStageSplashExitAnimation() {
        val mainText = findFile("src/main/java/com/specttre404/lastxwave/MainActivity.kt").readText()
        assertTrue("MainActivity must wire installSplashScreen", mainText.contains("installSplashScreen()"))
        assertTrue("MainActivity must configure setOnExitAnimationListener", mainText.contains("setOnExitAnimationListener"))
        assertTrue("MainActivity must bound splash timeout <= 250ms", mainText.contains("delay(250L)"))
    }
}
