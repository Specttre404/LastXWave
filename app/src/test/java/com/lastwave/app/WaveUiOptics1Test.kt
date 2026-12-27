package com.lastwave.app

import com.lastwave.app.data.local.PlayerBackgroundStyle
import com.lastwave.app.ui.theme.fusion.LiquidGlassEngine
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
    fun testPlayerBackgroundStyle_AmoledBlackIsPurgedAndMappedToFluidGradient() {
        assertFalse("PlayerBackgroundStyle entries must contain ZERO AMOLED_BLACK", PlayerBackgroundStyle.entries.any { it.name == "AMOLED_BLACK" })
        assertEquals(PlayerBackgroundStyle.FLUID_GRADIENT, PlayerBackgroundStyle.fromId("amoled_black"))
        assertEquals(PlayerBackgroundStyle.FLUID_GRADIENT, PlayerBackgroundStyle.fromName("AMOLED_BLACK"))

        val backdropText = findFile("src/main/java/com/lastwave/app/ui/player/PlayerBackgroundBackdrop.kt").readText()
        assertFalse("PlayerBackgroundBackdrop.kt must contain ZERO AMOLED_BLACK", backdropText.contains("AMOLED_BLACK"))
        assertTrue("PlayerBackgroundBackdrop.kt must handle BLURRED_GLASS", backdropText.contains("BLURRED_GLASS"))
        assertTrue("PlayerBackgroundBackdrop.kt must handle FLUID_GRADIENT", backdropText.contains("FLUID_GRADIENT"))
        assertTrue("PlayerBackgroundBackdrop.kt must handle DYNAMIC_MONET", backdropText.contains("DYNAMIC_MONET"))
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
    fun testThemeCompositionLocalsAndMd3SchemeBuilderOpticsPipeline() {
        val themeText = findFile("src/main/java/com/lastwave/app/ui/theme/Theme.kt").readText()
        assertTrue("Theme.kt must provide LocalGlassClarity", themeText.contains("LocalGlassClarity provides"))
        assertTrue("Theme.kt must provide LocalGlassTintBalance", themeText.contains("LocalGlassTintBalance provides"))

        val engineText = findFile("src/main/java/com/lastwave/app/ui/theme/fusion/LiquidGlassEngine.kt").readText()
        assertTrue("LiquidGlassEngine must read LocalGlassClarity inside liquidGlassContainerColor", engineText.contains("LocalGlassClarity.current"))
        assertTrue("LiquidGlassEngine must read LocalGlassTintBalance inside liquidGlassContainerColor", engineText.contains("LocalGlassTintBalance.current"))
    }

    @Test
    fun testGenreMoodSection_DarkModeContrastHandling() {
        val sectionText = findFile("src/main/java/com/lastwave/app/ui/search/GenreMoodSection.kt").readText()
        assertTrue("GenreMoodSection must read LocalIsDarkTheme", sectionText.contains("LocalIsDarkTheme"))
        assertTrue("GenreMoodSection must read LocalPitchBlackOled", sectionText.contains("LocalPitchBlackOled"))
    }

    @Test
    fun testLyricsView_FourDistinctVisualModesAndDepthBlur() {
        val lyricsText = findFile("src/main/java/com/lastwave/app/ui/player/LyricsView.kt").readText()
        assertTrue("LyricsView must handle APPLE_FLUID", lyricsText.contains("APPLE_FLUID"))
        assertTrue("LyricsView must handle CINEMATIC_BLUR", lyricsText.contains("CINEMATIC_BLUR"))
        assertTrue("LyricsView must handle KINETIC_SLIDE", lyricsText.contains("KINETIC_SLIDE"))
        assertTrue("LyricsView must handle CARD_POP", lyricsText.contains("CARD_POP"))
        assertTrue("LyricsView must apply blur modifier on CINEMATIC_BLUR", lyricsText.contains(".blur("))
        assertTrue("LyricsView must clip card shape on CARD_POP", lyricsText.contains("RoundedCornerShape(18.dp)"))
    }

    @Test
    fun testLaunchBrandAnimation_ProcessFlagAndGraphicsLayerDraw() {
        val animText = findFile("src/main/java/com/lastwave/app/ui/common/LaunchBrandAnimation.kt").readText()
        assertTrue("LaunchBrandAnimation must use process-level hasPlayedInProcess flag", animText.contains("hasPlayedInProcess"))
        assertTrue("LaunchBrandAnimation must use graphicsLayer for zero-layout passes", animText.contains("graphicsLayer"))
        assertTrue("LaunchBrandAnimation must read LocalReducedMotion", animText.contains("LocalReducedMotion.current"))
    }
}
