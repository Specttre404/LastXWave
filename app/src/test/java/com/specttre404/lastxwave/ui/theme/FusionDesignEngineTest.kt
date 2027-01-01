package com.specttre404.lastxwave.ui.theme

import com.specttre404.lastxwave.ui.theme.fusion.FusionPalette
import com.specttre404.lastxwave.ui.theme.fusion.LiquidGlassEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FusionDesignEngineTest {

    @Test
    fun testGlassBodyAlphaAndAccessibility() {
        val alphaMin = LiquidGlassEngine.computeGlassBodyAlpha(0.0f)
        val alphaMid = LiquidGlassEngine.computeGlassBodyAlpha(0.45f)
        val alphaMax = LiquidGlassEngine.computeGlassBodyAlpha(1.0f)
        val alphaClampedUnder = LiquidGlassEngine.computeGlassBodyAlpha(-0.5f)
        val alphaClampedOver = LiquidGlassEngine.computeGlassBodyAlpha(2.0f)

        assertTrue(alphaMin in 0.12f..0.16f)
        assertTrue(alphaMid in 0.40f..0.55f)
        assertTrue(alphaMax in 0.84f..0.88f)
        assertTrue(alphaClampedUnder in 0.12f..0.16f)
        assertTrue(alphaClampedOver in 0.84f..0.88f)

        val reduceTransparencyAlpha = LiquidGlassEngine.computeGlassBodyAlpha(0.45f, reduceTransparency = true)
        assertEquals(1.0f, reduceTransparencyAlpha, 0.0001f)

        val highContrastAlpha = LiquidGlassEngine.computeGlassBodyAlpha(0.0f, highContrast = true)
        assertTrue(highContrastAlpha >= 0.86f)
    }

    @Test
    fun testContrastUtilsLegibility() {
        val darkBg = FusionPalette.HdrCanvasDark
        val lightBg = FusionPalette.FrostedCanvasLight

        val fgForDark = ContrastUtils.legibleTextColor(darkBg)
        val fgForLight = ContrastUtils.legibleTextColor(lightBg)

        assertNotEquals(darkBg, fgForDark)
        assertNotEquals(lightBg, fgForLight)
        assertNotEquals(fgForDark, fgForLight)

        val ratioDark = ContrastUtils.contrastRatio(fgForDark, darkBg)
        val ratioLight = ContrastUtils.contrastRatio(fgForLight, lightBg)

        assertTrue("Dark contrast ratio $ratioDark must be >= 4.5", ratioDark >= 4.5f)
        assertTrue("Light contrast ratio $ratioLight must be >= 4.5", ratioLight >= 4.5f)
    }

    @Test
    fun testFusionPaletteInvariants() {
        assertEquals(1.0f, FusionPalette.ExpressiveViolet.alpha, 0.001f)
        assertEquals(1.0f, FusionPalette.LiquidCyan.alpha, 0.001f)
        assertEquals(1.0f, FusionPalette.ExpressiveMagenta.alpha, 0.001f)
        assertNotEquals(FusionPalette.ExpressiveViolet, FusionPalette.LiquidCyan)
        assertNotEquals(FusionPalette.LiquidCyan, FusionPalette.ExpressiveMagenta)
    }
}
