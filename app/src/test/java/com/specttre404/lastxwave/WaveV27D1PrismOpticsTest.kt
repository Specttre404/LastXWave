package com.specttre404.lastxwave

import com.specttre404.lastxwave.ui.settings.AccentColorHexParser
import com.specttre404.lastxwave.ui.theme.AppIconManager
import com.specttre404.lastxwave.ui.theme.AppIconStyle
import com.specttre404.lastxwave.ui.theme.fusion.CodecPillStyle
import com.specttre404.lastxwave.ui.theme.fusion.GlassPerformanceMode
import com.specttre404.lastxwave.ui.theme.fusion.PrismCornerScale
import com.specttre404.lastxwave.ui.theme.fusion.SymbioteSpeedStyle
import com.specttre404.lastxwave.ui.theme.fusion.UiDensityMode
import dev.chrisbanes.haze.HazePerformanceMode
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveV27D1PrismOpticsTest {

    private fun projectFile(relativePath: String): File {
        val candidates = listOf(File(relativePath), File("app/$relativePath"))
        return candidates.firstOrNull { it.exists() } ?: File(relativePath)
    }

    @Test
    fun testAppIconManagerGuaranteesExactlyOneEnabledAlias() {
        assertEquals(4, AppIconStyle.entries.size)
        AppIconStyle.entries.forEach { selected ->
            val plan = AppIconManager.buildComponentTogglePlan(selected)
            assertEquals("Plan must cover all 4 aliases", 4, plan.size)
            assertEquals("Exactly ONE alias must be enabled for $selected", 1, plan.values.count { it })
            assertEquals("Three aliases must be disabled for $selected", 3, plan.values.count { !it })
            assertTrue("Selected alias must be true", plan[selected.aliasClassName] == true)
        }
        assertEquals(AppIconStyle.PRISM_DEFAULT, AppIconStyle.fromId("unknown_id"))
        assertEquals(AppIconStyle.OBSIDIAN_VENOM, AppIconStyle.fromId("obsidian_venom"))
    }

    @Test
    fun testAccentColorHexParserAcceptsValidAndRejectsInvalid() {
        assertEquals(0xFF00E5FFL, AccentColorHexParser.parseHexColorOrNull("#00E5FF"))
        assertEquals(0xFF00E5FFL, AccentColorHexParser.parseHexColorOrNull("00e5ff"))
        assertEquals(0xFF9D4EDDL, AccentColorHexParser.parseHexColorOrNull("#FF9D4EDD"))
        assertEquals("#00E5FF", AccentColorHexParser.formatHexRgb(0xFF00E5FFL))
        assertNull(AccentColorHexParser.parseHexColorOrNull("#GGG"))
        assertNull(AccentColorHexParser.parseHexColorOrNull(""))
        assertNull(AccentColorHexParser.parseHexColorOrNull("   "))
        assertNull(AccentColorHexParser.parseHexColorOrNull("#12345"))
        assertNull(AccentColorHexParser.parseHexColorOrNull("#123456789"))
    }

    @Test
    fun testPrismOpticsEnumsAndScalingMath() {
        // GlassPerformanceMode mapping to Haze 2.3.0 HazePerformanceMode
        assertEquals(HazePerformanceMode.Quality, GlassPerformanceMode.ULTRA_QUALITY.toHazePerformanceMode())
        assertEquals(HazePerformanceMode.Balanced, GlassPerformanceMode.BALANCED.toHazePerformanceMode())
        assertEquals(HazePerformanceMode.Performance, GlassPerformanceMode.BATTERY_SAVER.toHazePerformanceMode())
        assertFalse(GlassPerformanceMode.BATTERY_SAVER.animateBokeh)
        assertTrue(GlassPerformanceMode.ULTRA_QUALITY.blurScale > GlassPerformanceMode.BALANCED.blurScale)
        assertEquals(GlassPerformanceMode.BALANCED, GlassPerformanceMode.fromId("missing"))

        // PrismCornerScale multipliers
        assertEquals(11.0f, PrismCornerScale.SHARP.scaledDp(20f), 0.01f)
        assertEquals(20.0f, PrismCornerScale.BALANCED.scaledDp(20f), 0.01f)
        assertEquals(27.0f, PrismCornerScale.PLUSH.scaledDp(20f), 0.01f)

        // SymbioteSpeedStyle durations (450 / 750 / 0 ms)
        assertEquals(450f, SymbioteSpeedStyle.SNAPPY.durationMs, 0.01f)
        assertEquals(750f, SymbioteSpeedStyle.CINEMATIC.durationMs, 0.01f)
        assertEquals(0f, SymbioteSpeedStyle.INSTANT.durationMs, 0.01f)

        // UiDensityMode & CodecPillStyle
        assertTrue(UiDensityMode.COMPACT.rowVerticalPaddingDp < UiDensityMode.COZY.rowVerticalPaddingDp)
        assertEquals(4, CodecPillStyle.entries.size)
        assertEquals(CodecPillStyle.HIDDEN, CodecPillStyle.fromId("hidden"))
        assertEquals(CodecPillStyle.FULL, CodecPillStyle.fromId("bad_val"))
    }

    @Test
    fun testManifestFourAliasesHaze23M3ParallaxAndZeroForbiddenTokens() {
        val manifest = projectFile("src/main/AndroidManifest.xml").readText()
        val aliasMatches = Regex("<activity-alias\\b").findAll(manifest).count()
        assertEquals("Manifest must declare 4 activity-alias icon entries", 4, aliasMatches)
        val enabledTrueCount = Regex("""<activity-alias\b[^>]*?android:enabled="true"""").findAll(manifest).count()
        assertEquals("Exactly 1 activity-alias must be enabled by default", 1, enabledTrueCount)
        AppIconStyle.entries.forEach { style ->
            val shortName = "." + style.aliasClassName.substringAfterLast('.')
            assertTrue("Manifest must include $shortName", manifest.contains("android:name=\"$shortName\""))
        }
        assertTrue(projectFile("src/main/res/mipmap-anydpi-v26/ic_launcher_stealth.xml").exists())
        assertTrue(projectFile("src/main/res/mipmap-anydpi-v26/ic_launcher_cyber.xml").exists())
        assertTrue(projectFile("src/main/res/mipmap-anydpi-v26/ic_launcher_venom.xml").exists())

        val glassText = projectFile("src/main/java/com/specttre404/lastxwave/ui/theme/fusion/LiquidGlassEngine.kt").readText()
        assertTrue(glassText.contains("ContinuousRoundedCornerShape"))
        assertTrue(glassText.contains("rimHighlight("))
        assertTrue(glassText.contains("edgeOutline("))
        assertTrue(glassText.contains("hazeGlassContainer("))

        val feedText = projectFile("src/main/java/com/specttre404/lastxwave/ui/feed/FeedScreen.kt").readText()
        assertTrue("FeedScreen must wire PrismParallaxCoverFlow", feedText.contains("PrismParallaxCoverFlow"))
        val discoverText = projectFile("src/main/java/com/specttre404/lastxwave/ui/discover/DiscoverScreen.kt").readText()
        assertTrue("DiscoverScreen must wire PrismParallaxCoverFlow", discoverText.contains("PrismParallaxCoverFlow"))
        val coverFlowText = projectFile("src/main/java/com/specttre404/lastxwave/ui/common/PrismParallaxCoverFlow.kt").readText()
        assertTrue(coverFlowText.contains("carouselParallaxScrollEffect"))

        val symbioteText = projectFile("src/main/java/com/specttre404/lastxwave/ui/theme/SymbioteThemeTransition.kt").readText()
        assertTrue(symbioteText.contains("LocalSymbioteSpeedStyle"))
        val serviceText = projectFile("src/main/java/com/specttre404/lastxwave/playback/MusicPlaybackService.kt").readText()
        assertTrue(serviceText.contains("lockscreenCoverBlurEnabled"))
        assertTrue(serviceText.contains("applyLockscreenCoverBlur"))

        // Strict policy: zero forbidden tokens & zero Standard English toggle
        val newFiles = listOf(
            "src/main/java/com/specttre404/lastxwave/ui/theme/fusion/PrismOpticsConfig.kt",
            "src/main/java/com/specttre404/lastxwave/ui/theme/AppIconManager.kt",
            "src/main/java/com/specttre404/lastxwave/ui/common/PrismParallaxCoverFlow.kt",
            "src/main/java/com/specttre404/lastxwave/ui/settings/AccentColorWheelSheet.kt",
            "src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAppearanceSection.kt",
        )
        val hdrRegex = Regex("""\bHDR\b""")
        newFiles.forEach { rel ->
            val content = projectFile(rel).readText()
            assertFalse("Forbidden AIGC token in $rel", content.contains("AIGC", ignoreCase = true))
            assertFalse("Forbidden Generative AI token in $rel", content.contains("Generative AI", ignoreCase = true))
            assertFalse("Standalone HDR token in $rel", hdrRegex.containsMatchIn(content))
            assertFalse("Standard English toggle leaked in $rel", content.contains("useAlgoSpeak"))
        }
    }
}
