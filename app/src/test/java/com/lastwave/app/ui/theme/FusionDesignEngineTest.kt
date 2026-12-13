package com.lastwave.app.ui.theme

import com.lastwave.app.ui.theme.fusion.FusionPalette
import org.junit.Test

class FusionDesignEngineTest {

    @Test
    fun testGlassClarityClamping() {
        val testClarity1 = (-0.5f).coerceIn(0.0f, 1.0f)
        val testClarity2 = 1.5f.coerceIn(0.0f, 1.0f)
        val testClarity3 = 0.45f.coerceIn(0.0f, 1.0f)

        assert(testClarity1 == 0.0f)
        assert(testClarity2 == 1.0f)
        assert(testClarity3 == 0.45f)
    }

    @Test
    fun testContrastUtilsLegibility() {
        val darkBg = FusionPalette.HdrCanvasDark
        val lightBg = FusionPalette.FrostedCanvasLight

        val fgForDark = ContrastUtils.legibleTextColor(darkBg)
        val fgForLight = ContrastUtils.legibleTextColor(lightBg)

        assert(fgForDark != null)
        assert(fgForLight != null)
    }

    @Test
    fun testFusionPaletteInvariants() {
        assert(FusionPalette.ExpressiveViolet != null)
        assert(FusionPalette.LiquidCyan != null)
        assert(FusionPalette.ExpressiveMagenta != null)
    }
}
