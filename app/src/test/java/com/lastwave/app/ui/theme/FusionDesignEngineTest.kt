package com.lastwave.app.ui.theme

import com.lastwave.app.ui.theme.fusion.FusionPalette
import com.lastwave.app.ui.theme.fusion.LiquidGlassEngine
import org.junit.Test

class FusionDesignEngineTest {

    @Test
    fun testGlassBodyAlphaAndAccessibility() {
        val alphaMin = LiquidGlassEngine.computeGlassBodyAlpha(0.0f)
        val alphaMid = LiquidGlassEngine.computeGlassBodyAlpha(0.45f)
        val alphaMax = LiquidGlassEngine.computeGlassBodyAlpha(1.0f)
        val alphaClampedUnder = LiquidGlassEngine.computeGlassBodyAlpha(-0.5f)
        val alphaClampedOver = LiquidGlassEngine.computeGlassBodyAlpha(2.0f)

        assert(alphaMin in 0.18f..0.22f)
        assert(alphaMid in 0.40f..0.55f)
        assert(alphaMax in 0.80f..0.86f)
        assert(alphaClampedUnder in 0.18f..0.22f)
        assert(alphaClampedOver in 0.80f..0.86f)

        val reduceTransparencyAlpha = LiquidGlassEngine.computeGlassBodyAlpha(0.45f, reduceTransparency = true)
        assert(reduceTransparencyAlpha == 1.0f)

        val highContrastAlpha = LiquidGlassEngine.computeGlassBodyAlpha(0.0f, highContrast = true)
        assert(highContrastAlpha >= 0.86f)
    }

    @Test
    fun testContrastUtilsLegibility() {
        val darkBg = FusionPalette.HdrCanvasDark
        val lightBg = FusionPalette.FrostedCanvasLight

        val fgForDark = ContrastUtils.legibleTextColor(darkBg)
        val fgForLight = ContrastUtils.legibleTextColor(lightBg)

        assert(fgForDark != null)
        assert(fgForLight != null)

        val ratioDark = ContrastUtils.contrastRatio(fgForDark, darkBg)
        val ratioLight = ContrastUtils.contrastRatio(fgForLight, lightBg)

        assert(ratioDark >= 4.5f)
        assert(ratioLight >= 4.5f)
    }

    @Test
    fun testFusionPaletteInvariants() {
        assert(FusionPalette.ExpressiveViolet != null)
        assert(FusionPalette.LiquidCyan != null)
        assert(FusionPalette.ExpressiveMagenta != null)
    }
}
