package com.specttre404.lastxwave

import com.specttre404.lastxwave.data.local.LyricsAnimation
import com.specttre404.lastxwave.data.lyrics.LocalLyricsParserAndEditor
import com.specttre404.lastxwave.data.lyrics.LyricsEnhancements
import com.specttre404.lastxwave.ui.player.PrismSeekbarMath
import com.specttre404.lastxwave.ui.player.PrismSeekbarStyle
import com.specttre404.lastxwave.ui.theme.AppIconManager
import com.specttre404.lastxwave.ui.theme.AppIconStyle
import com.specttre404.lastxwave.ui.theme.ContrastUtils
import com.specttre404.lastxwave.ui.theme.fusion.EyeComfortMode
import com.specttre404.lastxwave.ui.theme.fusion.HarmoniousPrismBlendRegistry
import com.specttre404.lastxwave.ui.theme.fusion.PrismMaterialPreset
import com.specttre404.lastxwave.ui.theme.fusion.PrismSurfaceTone
import com.specttre404.lastxwave.ui.theme.fusion.PrismThemeEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class HarmoniousPrism2027OverhaulTest {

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
    fun packageContractUsesCleanLastxwaveIdentity() {
        val gradle = projectFile("app/build.gradle.kts").readText()
        assertTrue(gradle.contains("""namespace = "com.specttre404.lastxwave""""))
        assertTrue(gradle.contains("""applicationId = "com.specttre404.lastxwave""""))
        assertTrue(gradle.contains("isDebuggable = false"))
        assertTrue(gradle.contains("useLegacyPackaging = false"))

        val manifest = projectFile("app/src/main/AndroidManifest.xml").readText()
        assertTrue(manifest.contains("""android:allowBackup="false""""))
        assertTrue(manifest.contains("""android:authorities="${'$'}{applicationId}.fileprovider""""))
        assertTrue(manifest.contains("""android:theme="@style/Theme.LastXWave.Starting""""))
        assertFalse(manifest.contains("com.lastwave.app"))
        assertFalse(manifest.contains("com.specttre404.lastwavex"))

        val shortcuts = projectFile("app/src/main/res/xml/shortcuts.xml").readText()
        assertTrue(shortcuts.contains("""android:targetPackage="com.specttre404.lastxwave""""))
        assertFalse(shortcuts.contains("com.lastwave.app"))

        val proguard = projectFile("app/proguard-rules.pro").readText()
        assertTrue(proguard.contains("com.specttre404.lastxwave.playback.NativeAudioEngine"))
        assertFalse(proguard.contains("com.lastwave.app"))
    }

    @Test
    fun harmoniousPrism2027TrioAndFiveStateContrastContract() {
        assertEquals(100, HarmoniousPrismBlendRegistry.totalTrioPercent())
        assertEquals(45, HarmoniousPrismBlendRegistry.TRIO_PRECISION_PERCENT)
        assertEquals(30, HarmoniousPrismBlendRegistry.TRIO_OPTICAL_PERCENT)
        assertEquals(25, HarmoniousPrismBlendRegistry.TRIO_MOTION_PERCENT)
        assertEquals(100, HarmoniousPrismBlendRegistry.totalBlendPercent())
        assertEquals(
            listOf(21, 13, 11, 17, 9, 4, 14, 7, 4),
            HarmoniousPrismBlendRegistry.pillars.map { it.weightPercent },
        )

        // Bright yellow (60°), lime (100°), cyan (185°), violet (275°)
        val testHues = listOf(60f, 100f, 185f, 275f)
        for (tone in PrismSurfaceTone.entries) {
            for (hue in testHues) {
                for (mono in listOf(false, true)) {
                    for (comfort in EyeComfortMode.entries) {
                        val pal = PrismThemeEngine.buildPalette(
                            tone = tone,
                            systemIsDark = tone != PrismSurfaceTone.TINTED_LIGHT,
                            seedHueDeg = hue,
                            tintChroma = 0.85f,
                            monochrome = mono,
                            eyeComfortMode = comfort,
                            dotMatrixEnabled = true,
                            hourOfDay = 22,
                        )
                        val fillRatio = ContrastUtils.contrastRatio(pal.onAccent, pal.accentFill)
                        assertTrue(
                            "onAccent contrast failed ($fillRatio) on tone=$tone hue=$hue mono=$mono",
                            fillRatio >= 4.5f,
                        )
                        val inkRatio = ContrastUtils.contrastRatio(pal.accentInk, pal.bg)
                        assertTrue(
                            "accentInk contrast failed ($inkRatio) on tone=$tone hue=$hue mono=$mono",
                            inkRatio >= 4.5f,
                        )
                        if (tone == PrismSurfaceTone.OBSIDIAN_OLED) {
                            assertEquals(
                                "OLED bg must remain pure #000000 even with Eye-Comfort",
                                androidx.compose.ui.graphics.Color.Black,
                                pal.bg,
                            )
                        }
                    }
                }
            }
        }
        assertEquals(PrismMaterialPreset.SOLID, PrismMaterialPreset.fromTintSlider(0.95f))
        assertEquals(PrismMaterialPreset.REALISTIC, PrismMaterialPreset.fromTintSlider(0.15f))
    }

    @Test
    fun legacyPlayerLayoutAndBackgroundCanvasArePurged() {
        val prefs = projectFile("app/src/main/java/com/specttre404/lastxwave/data/local/SettingsPreferences.kt").readText()
        assertFalse(prefs.contains("enum class PlayerStyle"))
        assertFalse(prefs.contains("enum class PlayerBackgroundStyle"))

        val settingsScreen = projectFile("app/src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt").readText()
        assertFalse(settingsScreen.contains("Player Layout Architecture"))
        assertFalse(settingsScreen.contains("Player Background Canvas"))

        val diag = projectFile("app/src/main/java/com/specttre404/lastxwave/ui/settings/SettingsSystemDiagnosticsSection.kt").readText()
        assertFalse(diag.contains("fun SettingsPlayerStyleSheet"))
        assertFalse(diag.contains("fun SettingsPlayerBgStyleSheet"))
    }

    @Test
    fun allSixLyricsOptionsParsingOffsetAndVisibilityLock() {
        assertEquals(6, LyricsAnimation.entries.size)

        val enhancedLrc = """
            [offset:500]
            [00:10.00][00:30.25]<00:10.00>Hello <00:10.50>prism world
            [00:40.125]
        """.trimIndent()
        assertEquals(500L, LyricsEnhancements.extractLrcOffsetMs(enhancedLrc))
        val parsed = LocalLyricsParserAndEditor.parseLrc(enhancedLrc)
        assertEquals(3, parsed.size)
        assertEquals(10_500L, parsed[0].timestampMs)
        assertEquals("Hello prism world", parsed[0].text)
        assertEquals(30_750L, parsed[1].timestampMs)
        assertEquals("♪", parsed[2].text)

        val tokens = LyricsEnhancements.parseWordKaraokeTokens("<00:10.00>Hello <00:10.50>world")
        assertEquals(2, tokens.size)
        assertEquals("Hello", tokens[0].text)
        assertEquals(10_500L, tokens[1].timestampMs)

        assertEquals(9_500L, LyricsEnhancements.computeSeekPositionWithOffset(10_000L, 500L, 60_000L))
        assertEquals(0L, LyricsEnhancements.computeSeekPositionWithOffset(100L, 500L, 60_000L))

        val constellations = projectFile("app/src/main/java/com/specttre404/lastxwave/ui/player/ConstellationsLyricsView.kt").readText()
        val inkPath = projectFile("app/src/main/java/com/specttre404/lastxwave/ui/player/InkPathLyricsView.kt").readText()
        assertFalse(constellations.contains(".background(Color.Black)"))
        assertFalse(inkPath.contains(".background(Color.Black)"))
        assertTrue(constellations.contains("LocalPrismSurfacePalette"))
        assertTrue(inkPath.contains("LocalPrismSurfacePalette"))

        val lyricsView = projectFile("app/src/main/java/com/specttre404/lastxwave/ui/player/LyricsView.kt").readText()
        assertTrue(lyricsView.contains("delay(3_500L)"))
    }

    @Test
    fun allNineOsSeekbarStylesClampingAndTenPercentHaptics() {
        assertEquals(9, PrismSeekbarStyle.entries.size)
        assertEquals(0f, PrismSeekbarMath.clampProgress(-0.5f), 0.0001f)
        assertEquals(1f, PrismSeekbarMath.clampProgress(1.8f), 0.0001f)
        assertEquals(0f, PrismSeekbarMath.clampProgress(Float.NaN), 0.0001f)
        assertEquals(0f, PrismSeekbarMath.clampProgress(Float.POSITIVE_INFINITY), 0.0001f)
        assertEquals(0.5f, PrismSeekbarMath.progressFraction(50_000L, 100_000L), 0.0001f)
        assertEquals(0f, PrismSeekbarMath.progressFraction(50_000L, 0L), 0.0001f)

        assertEquals(0, PrismSeekbarMath.hapticBucketForFraction(0.05f))
        assertEquals(1, PrismSeekbarMath.hapticBucketForFraction(0.10f))
        assertEquals(10, PrismSeekbarMath.hapticBucketForFraction(1.0f))
        assertFalse(PrismSeekbarMath.shouldFireTenPercentDetent(2, 0.25f))
        assertTrue(PrismSeekbarMath.shouldFireTenPercentDetent(2, 0.30f))
    }

    @Test
    fun launcherAliasOrderingEnablesTargetBeforeDisablingOthers() {
        assertEquals(4, AppIconStyle.entries.size)
        AppIconStyle.entries.forEach { target ->
            val steps = AppIconManager.buildOrderedToggleSteps(target)
            assertEquals(4, steps.size)
            assertEquals(target.aliasClassName to true, steps.first())
            assertEquals(1, steps.count { it.second })
            assertEquals(3, steps.drop(1).count { !it.second })
            assertTrue(steps.all { it.first.startsWith("com.specttre404.lastxwave.") })
        }
    }
}
