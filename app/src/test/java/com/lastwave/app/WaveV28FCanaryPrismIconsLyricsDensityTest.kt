package com.lastwave.app

import com.lastwave.app.data.local.LyricsAnimation
import com.lastwave.app.data.lyrics.LyricsEnhancements
import com.lastwave.app.ui.theme.UiDensityPreset
import com.lastwave.app.ui.theme.computeScaledDensity
import com.lastwave.app.ui.theme.fusion.HarmoniousPrismBlendRegistry
import com.lastwave.app.ui.theme.fusion.PrismMaterialTier
import com.lastwave.app.ui.theme.fusion.concentricCornerDp
import com.lastwave.app.ui.theme.fusion.resolveTranslucentMaterialOptics
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveV28FCanaryPrismIconsLyricsDensityTest {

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
    fun testCanaryNightlyMigrationAndApi38LockSafety() {
        val wrapper = projectFile("gradle/wrapper/gradle-wrapper.properties").readText()
        assertTrue(
            "Gradle wrapper must point to verified Gradle 9.10 Release Nightly",
            wrapper.contains("gradle-9.10.0-20261225021112+0000-bin.zip"),
        )
        val toml = projectFile("gradle/libs.versions.toml").readText()
        assertTrue("libs.versions.toml must pin coroutines 1.12.0-rc01", toml.contains("coroutines = \"1.12.0-rc01\""))
        assertTrue("libs.versions.toml must pin okio 3.19.0", toml.contains("okio = \"3.19.0\""))
        assertTrue("libs.versions.toml must pin mediarouter 1.9.1", toml.contains("mediarouter = \"1.9.1\""))

        val boxedLockPattern = Regex("""synchronized\s*\(\s*(true|false|\d+|"[^"]*"|is[A-Z]\w*|[a-z]+\.toString\(\))""")
        val srcDir = projectFile("src/main/java/com/lastwave/app")
        srcDir.walkTopDown().filter { it.isFile && it.extension == "kt" }.forEach { kt ->
            val content = kt.readText()
            assertFalse("Suspect boxed-primitive synchronized() lock in ${kt.name}", boxedLockPattern.containsMatchIn(content))
        }
    }

    @Test
    fun testHarmoniousPrism9OsBlendAndOpticsMath() {
        val pillars = HarmoniousPrismBlendRegistry.pillars
        assertEquals(9, pillars.size)
        assertEquals(100, HarmoniousPrismBlendRegistry.totalBlendPercent())
        assertEquals(listOf(22, 20, 14, 11, 9, 8, 6, 5, 5), pillars.map { it.weightPercent })

        assertEquals(20f, concentricCornerDp(28f, 8f), 0.001f)
        assertEquals(8f, concentricCornerDp(10f, 8f), 0.001f)

        val darkResults = PrismMaterialTier.entries.map { tier ->
            resolveTranslucentMaterialOptics(tier, clarity = 0.5f, tintBalance = 0.4f, isDark = true)
        }
        val lightResults = PrismMaterialTier.entries.map { tier ->
            resolveTranslucentMaterialOptics(tier, clarity = 0.5f, tintBalance = 0.4f, isDark = false)
        }
        assertTrue(darkResults.map { it.blurDp }.distinct().size == 4)
        assertTrue(lightResults.all { it.tintColor.alpha > 0f && it.blurDp in 4f..34f })
        assertTrue(darkResults.all { it.tintColor.alpha > 0f && it.blurDp in 4f..34f })
    }

    @Test
    fun testPrismTransportIconsAcrossAllFiveSurfaces() {
        val drawables = listOf(
            "ic_prism_play.xml",
            "ic_prism_pause.xml",
            "ic_prism_skip_next.xml",
            "ic_prism_skip_previous.xml",
            "ic_prism_shuffle.xml",
            "ic_prism_repeat_all.xml",
            "ic_prism_repeat_one.xml",
        )
        drawables.forEach { name ->
            val file = projectFile("src/main/res/drawable/$name")
            assertTrue("Missing Harmonious Prism drawable: $name", file.exists())
            val xml = file.readText()
            assertTrue("$name must be valid vector XML", xml.contains("<vector") && xml.contains("</vector>"))
            assertFalse("$name must NOT put translateY on <path>", xml.contains("android:translateY"))
        }

        val fullControls = projectFile("src/main/java/com/lastwave/app/ui/player/FullPlayerControlsAndDock.kt").readText()
        assertTrue(fullControls.contains("PrismTransportIcons"))
        assertTrue(fullControls.contains("PrismAnimatedPlayPauseIcon"))
        assertFalse(fullControls.contains("Icons.Rounded.PlayArrow"))
        assertFalse(fullControls.contains("Icons.Rounded.Pause"))
        assertFalse(fullControls.contains("Icons.Rounded.SkipNext"))
        assertFalse(fullControls.contains("Icons.Rounded.SkipPrevious"))

        val miniPlayer = projectFile("src/main/java/com/lastwave/app/ui/player/ExpressiveMiniPlayer.kt").readText()
        assertTrue(miniPlayer.contains("PrismTransportIcons"))
        assertTrue(miniPlayer.contains("PrismAnimatedPlayPauseIcon"))
        assertFalse(miniPlayer.contains("Icons.Rounded.PlayArrow"))

        val service = projectFile("src/main/java/com/lastwave/app/playback/MusicPlaybackService.kt").readText()
        listOf(
            "R.drawable.ic_prism_play",
            "R.drawable.ic_prism_pause",
            "R.drawable.ic_prism_skip_next",
            "R.drawable.ic_prism_skip_previous",
            "R.drawable.ic_prism_shuffle",
            "R.drawable.ic_prism_repeat_all",
            "R.drawable.ic_prism_repeat_one",
        ).forEach { ref ->
            assertTrue("MusicPlaybackService must reference $ref", service.contains(ref))
        }

        val lyrics = projectFile("src/main/java/com/lastwave/app/ui/player/LyricsView.kt").readText()
        assertTrue(lyrics.contains("PrismTransportIcons.shuffleRes"))
        assertTrue(lyrics.contains("PrismTransportIcons.skipPreviousRes"))
        assertTrue(lyrics.contains("PrismTransportIcons.skipNextRes"))
        assertTrue(lyrics.contains("PrismTransportIcons.repeatAllRes"))
        assertTrue(lyrics.contains("PrismAnimatedPlayPauseIcon"))
    }

    @Test
    fun testAllSixLyricsMotionModesAndProgressMath() {
        assertEquals(6, LyricsAnimation.entries.size)
        assertEquals(0f, LyricsEnhancements.computeLyricLineProgress(500L, 1_000L, 3_000L), 0.001f)
        assertEquals(0.5f, LyricsEnhancements.computeLyricLineProgress(2_000L, 1_000L, 3_000L), 0.001f)
        assertEquals(1f, LyricsEnhancements.computeLyricLineProgress(5_000L, 1_000L, 3_000L), 0.001f)
        assertEquals(1f, LyricsEnhancements.computeLyricLineProgress(2_000L, 2_000L, 2_000L), 0.001f)
        assertEquals(0f, LyricsEnhancements.computeLyricLineProgress(1_000L, 2_000L, 2_000L), 0.001f)

        val words = listOf("One", "Two", "Three", "Four")
        val mid = LyricsEnhancements.computeActiveWordProgress(words, 0.5f)
        assertEquals(2, mid.activeWordIndex)
        assertEquals(0f, mid.activeWordFraction, 0.001f)
        assertEquals(-1, LyricsEnhancements.computeActiveWordProgress(emptyList(), 0.5f).activeWordIndex)

        val lyricsText = projectFile("src/main/java/com/lastwave/app/ui/player/LyricsView.kt").readText()
        LyricsAnimation.entries.forEach { mode ->
            assertTrue("LyricsView must handle $mode", lyricsText.contains("LyricsAnimation.${mode.name}"))
        }
        assertTrue("LyricsView must auto-resume after manual scroll", lyricsText.contains("delay(3_000L)"))
        assertTrue("LyricsView must compute line progress deterministically", lyricsText.contains("computeLyricLineProgress"))
    }

    @Test
    fun testUiDensityScaleCalibrationAndClamping() {
        assertEquals(5, UiDensityPreset.entries.size)
        UiDensityPreset.entries.forEach { preset ->
            val (d, f) = computeScaledDensity(baseDensity = 3.0f, baseFontScale = 1.0f, userScale = preset.scale)
            assertTrue(d.isFinite() && d in 0.5f..8.0f)
            assertTrue(f.isFinite() && f in 0.85f..1.30f)
            assertEquals(3.0f * preset.scale, d, 0.001f)
        }
        val (dLow, fLow) = computeScaledDensity(3.0f, 1.0f, 0.2f)
        assertEquals(3.0f * UiDensityPreset.MIN_SCALE, dLow, 0.001f)
        assertTrue(fLow in 0.85f..1.30f)
        val (dHigh, fHigh) = computeScaledDensity(3.0f, 1.0f, 5.0f)
        assertEquals(3.0f * UiDensityPreset.MAX_SCALE, dHigh, 0.001f)
        assertTrue(fHigh in 0.85f..1.30f)

        val mainText = projectFile("src/main/java/com/lastwave/app/MainActivity.kt").readText()
        assertFalse("MainActivity must NOT double-scale LocalDensity", mainText.contains("LocalDensity provides customDensity"))
        val themeText = projectFile("src/main/java/com/lastwave/app/ui/theme/Theme.kt").readText()
        assertTrue("Theme.kt must provide calibratedDensity at root", themeText.contains("computeScaledDensity("))
    }

    @Test
    fun testWebsiteRepoParityLegacyComparisonAndInstallGuide() {
        val docsBytes = projectFile("docs/index.html").readBytes()
        val websiteBytes = projectFile("website/index.html").readBytes()
        assertTrue("docs/index.html and website/index.html must be byte-identical", docsBytes.contentEquals(websiteBytes))
        assertFalse("docs/index.html must NOT have UTF-8 BOM", docsBytes.size >= 3 && docsBytes[0] == 0xEF.toByte() && docsBytes[1] == 0xBB.toByte() && docsBytes[2] == 0xBF.toByte())

        val html = docsBytes.toString(Charsets.UTF_8)
        val readme = projectFile("README.md").readText()
        val neonRegex = Regex("""\bneon\b""", RegexOption.IGNORE_CASE)
        assertFalse("Website contains Neon", neonRegex.containsMatchIn(html))
        assertFalse("README contains Neon", neonRegex.containsMatchIn(readme))

        listOf("fonts.googleapis.com", "cdn.jsdelivr.net", "unpkg.com", "google-analytics").forEach { cdn ->
            assertFalse("Website must NOT call external host $cdn", html.contains(cdn, ignoreCase = true))
        }
        listOf("Elevate your", "Unlock the future", "Experience seamless", "Revolutionize your").forEach { slop ->
            assertFalse("Website contains banned slop: $slop", html.contains(slop, ignoreCase = true))
        }

        val requiredInBoth = listOf(
            "22%", "20%", "14%", "11%", "9%", "8%", "6%", "5%",
            "Android 18 Beta 2", "iOS 27.4", "OriginOS 7", "One UI 9.5", "ColorOS 17",
            "Nothing OS 5.0", "HyperOS 4", "MagicOS 11", "HarmonyOS 7",
            "Material 3 Expressive", "Liquid Glass", "Living Flow Design", "Lucent",
            "Effortless Aesthetics", "Harmony Design",
            "Curated Android Daily Drivers", "Recommended by Ishan",
            "Legacy", "Allow restricted settings", "Install unknown apps", "apksigner",
            "LastWave-v2.8-universal.apk",
        )
        requiredInBoth.forEach { token ->
            assertTrue("docs/index.html missing token: $token", html.contains(token))
            assertTrue("README.md missing token: $token", readme.contains(token))
        }
    }
}
