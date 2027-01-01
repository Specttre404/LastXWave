package com.specttre404.lastxwave

import com.specttre404.lastxwave.ui.theme.fusion.PrismTouchController
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveV28F1RippleAboutLineageTest {

    private fun projectFile(relativePath: String): File {
        val stripped = relativePath.removePrefix("app/")
        val candidates = listOf(
            File(relativePath),
            File("../$relativePath"),
            File(stripped),
            File("app/$relativePath"),
        )
        return candidates.firstOrNull { it.exists() } ?: File(relativePath)
    }

    @Test
    fun testPrismTouchControllerThrottleCapAndIdleStop() {
        val controller = PrismTouchController()
        assertEquals(3, PrismTouchController.MAX_ACTIVE_RIPPLES)
        assertEquals(3, controller.capacity)

        val t0 = 1_000_000_000L
        assertFalse(controller.hasActiveRipples(t0))

        // Deliberate taps fill up to capacity cleanly and evict oldest on wrap
        assertTrue(controller.recordTouch(10f, 10f, t0, 1.0f, isDrag = false))
        assertTrue(controller.recordTouch(120f, 10f, t0 + 10_000_000L, 1.0f, isDrag = false))
        assertTrue(controller.recordTouch(240f, 10f, t0 + 20_000_000L, 1.0f, isDrag = false))
        assertTrue(controller.recordTouch(360f, 10f, t0 + 30_000_000L, 1.0f, isDrag = false))
        assertEquals(360f, controller.rippleX(0), 0.001f)

        // Rapid drag spam (< 110ms OR < 72px) must be rejected
        assertFalse(controller.recordTouch(500f, 10f, t0 + 50_000_000L, 0.5f, isDrag = true))
        assertFalse(controller.recordTouch(390f, 20f, t0 + 200_000_000L, 0.5f, isDrag = true))
        // Drag meeting BOTH >= 110ms AND >= 72px is accepted
        assertTrue(controller.recordTouch(500f, 10f, t0 + 200_000_000L, 0.5f, isDrag = true))

        // Active during duration, stops cleanly once elapsed >= RIPPLE_DURATION_NANOS (0% idle burn)
        assertTrue(controller.hasActiveRipples(t0 + 250_000_000L))
        assertFalse(controller.hasActiveRipples(t0 + 200_000_000L + PrismTouchController.RIPPLE_DURATION_NANOS))

        // Non-finite coords are ignored safely
        assertFalse(controller.recordTouch(Float.NaN, 10f, t0 + 900_000_000L, 1.0f, isDrag = false))
        controller.clear()
        assertFalse(controller.hasActiveRipples(t0 + 250_000_000L))
    }

    @Test
    fun testDrawPrismRipplesIsZeroAllocation() {
        val canvasText = projectFile("src/main/java/com/specttre404/lastxwave/ui/theme/fusion/HarmoniousPrismCanvas.kt").readText()
        val start = canvasText.indexOf("private fun drawPrismRipples(")
        assertTrue("drawPrismRipples must exist", start >= 0)
        val end = canvasText.indexOf("\n}\n", start)
        val body = if (end > start) canvasText.substring(start, end) else canvasText.substring(start)

        assertFalse("drawPrismRipples must NOT allocate safeRadialGradient", body.contains("safeRadialGradient("))
        assertFalse("drawPrismRipples must NOT allocate Brush.radialGradient", body.contains("Brush.radialGradient("))
        assertFalse("drawPrismRipples must NOT call extendedLuminanceColor inside loop", body.contains("extendedLuminanceColor("))
        assertFalse("drawPrismRipples must NOT instantiate Stroke() per frame", body.contains("Stroke("))
        assertTrue("HarmoniousPrismCanvas must define LocalTouchCausticRipplesEnabled", canvasText.contains("LocalTouchCausticRipplesEnabled"))
        assertTrue("HarmoniousPrismCanvas must define LocalFullPlayerExpanded", canvasText.contains("LocalFullPlayerExpanded"))
    }

    @Test
    fun testCompactAboutSheetsAndRipplesToggle() {
        val aboutText = projectFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAboutSection.kt").readText()
        listOf(
            "ChangelogSheet",
            "HarmoniousPrismBlendRegistry",
            "Ananta Dhvani",
            "LastWaveX",
            "LastXWave",
            "Vishal Kaithoju",
            "Antigravity",
            "SignalLineageSheet",
            "PrismDnaSheet",
            "CanaryStackSheet",
            "SourceAndVerifySheet",
        ).forEach { token ->
            assertTrue("SettingsAboutSection missing $token", aboutText.contains(token))
        }
        val appearanceText = projectFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAppearanceSection.kt").readText()
        assertTrue(
            "SettingsAppearanceSection must expose touchCausticRipplesEnabled toggle",
            appearanceText.contains("touchCausticRipplesEnabled"),
        )
    }

    @Test
    fun testThreeEraSignalLogAndWebsiteParity() {
        val docsBytes = projectFile("docs/index.html").readBytes()
        val websiteBytes = projectFile("website/index.html").readBytes()
        assertTrue("docs/index.html and website/index.html must be byte-for-byte identical", docsBytes.contentEquals(websiteBytes))
        assertFalse(
            "docs/index.html must have zero UTF-8 BOM",
            docsBytes.size >= 3 && docsBytes[0] == 0xEF.toByte() && docsBytes[1] == 0xBB.toByte() && docsBytes[2] == 0xBF.toByte(),
        )
        val html = docsBytes.toString(Charsets.UTF_8)
        val readme = projectFile("README.md").readText()
        val neonRegex = Regex("""\bneon\b""", RegexOption.IGNORE_CASE)
        assertFalse("Website must have ZERO Neon", neonRegex.containsMatchIn(html))
        assertFalse("README must have ZERO Neon", neonRegex.containsMatchIn(readme))
        listOf("fonts.googleapis.com", "cdn.jsdelivr.net", "unpkg.com", "google-analytics").forEach { cdn ->
            assertFalse("Website must NOT call external host $cdn", html.contains(cdn, ignoreCase = true))
        }

        val requiredInBoth = listOf(
            "LastWaveX",
            "Ananta Dhvani",
            "अनन्त ध्वनि",
            "LastXWave",
            "com.specttre404.lastxwave",
            "AGP 9.7.0-alpha02",
            "Kotlin 2.5.20-Beta1",
            "Curated Android Daily Drivers",
            "Recommended by Ishan",
            "22%", "20%", "14%", "11%", "9%", "8%", "6%", "5%",
        )
        requiredInBoth.forEach { token ->
            assertTrue("docs/index.html missing $token", html.contains(token))
            assertTrue("README.md missing $token", readme.contains(token))
        }
    }
}
