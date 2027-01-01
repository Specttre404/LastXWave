package com.specttre404.lastxwave

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import com.specttre404.lastxwave.ui.theme.fusion.HarmoniousPrismMath
import com.specttre404.lastxwave.ui.theme.fusion.harmonizeColorStops
import com.specttre404.lastxwave.ui.theme.fusion.harmonizeGradientColors
import com.specttre404.lastxwave.ui.theme.fusion.toClampedSrgb
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveV28A1ColorSpaceFixTest {

    private fun projectFile(relativePath: String): File {
        val candidates = listOf(
            File(relativePath),
            File("../$relativePath"),
            File("app/$relativePath"),
        )
        return candidates.firstOrNull { it.exists() } ?: File(relativePath)
    }

    @Test
    fun harmonizeGradientColorsUnifiesMixedExtendedSrgbAndSrgb() {
        val extended = HarmoniousPrismMath.extendedLuminanceColor(
            base = Color(0xFF7CEEFF),
            headroomBoost = 1.48f,
            supportsHdr = true,
        )
        assertEquals(ColorSpaces.ExtendedSrgb, extended.colorSpace)
        val result = harmonizeGradientColors(listOf(extended, Color.Transparent, Color.White, Color.Black))
        assertEquals(4, result.size)
        assertEquals("All stops must share exactly one ColorSpace", 1, result.map { it.colorSpace }.distinct().size)
        assertEquals(ColorSpaces.ExtendedSrgb, result[0].colorSpace)

        val clamped = extended.toClampedSrgb()
        assertEquals(ColorSpaces.Srgb, clamped.colorSpace)
        assertTrue(clamped.red in 0f..1f && clamped.green in 0f..1f && clamped.blue in 0f..1f)
    }

    @Test
    fun harmonizeColorStopsPreservesPositionsAndUnifiesColorSpace() {
        val extended = Color(1.3f, 0.8f, 0.4f, 0.9f, ColorSpaces.ExtendedSrgb)
        val stops = harmonizeColorStops(
            0f to extended,
            0.5f to Color.White.copy(alpha = 0.25f),
            1f to Color.Transparent,
        )
        assertEquals(3, stops.size)
        assertEquals(0f, stops[0].first, 0.0001f)
        assertEquals(0.5f, stops[1].first, 0.0001f)
        assertEquals(1f, stops[2].first, 0.0001f)
        assertEquals(1, stops.map { it.second.colorSpace }.distinct().size)
        assertEquals(ColorSpaces.ExtendedSrgb, stops[0].second.colorSpace)
    }

    @Test
    fun noRawBrushGradientsOrUnharmonizedHazeInputsInExtendedColorSpaceFiles() {
        val srcRoot = projectFile("app/src/main/java/com/specttre404/lastxwave")
        val rawBrushRegex = Regex("""Brush\.(linear|vertical|horizontal|radial|sweep)Gradient\(""")
        val offenders = mutableListOf<String>()

        srcRoot.walkTopDown()
            .filter { it.isFile && it.extension == "kt" && it.name != "SafeColorSpaceGradients.kt" }
            .forEach { file ->
                val text = file.readText()
                if (text.contains("ColorSpaces.ExtendedSrgb") || text.contains("extendedLuminanceColor(")) {
                    if (rawBrushRegex.containsMatchIn(text)) {
                        offenders.add("${file.name}: raw Brush.*Gradient found alongside extended ColorSpace")
                    }
                }
            }
        assertTrue("Mixed ColorSpace gradient risk detected: $offenders", offenders.isEmpty())

        val engine = projectFile("app/src/main/java/com/specttre404/lastxwave/ui/theme/fusion/LiquidGlassEngine.kt").readText()
        assertTrue("LiquidGlassEngine must clamp Haze tint to Srgb", engine.contains("prismOptics.tintColor.copy(alpha = glassAlpha).toClampedSrgb()"))
        assertTrue("LiquidGlassEngine must clamp Haze edgeOutline color to Srgb", engine.contains("edgeOutline(color = safeOutlineColor"))
        assertFalse("LiquidGlassEngine must not call raw Brush.linearGradient", engine.contains("Brush.linearGradient("))
    }
}
