package com.specttre404.lastxwave

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveM11BFunctionalFixesTest {

    @Test
    fun testWaveM11B_FunctionalWiringGuardrails() {
        val glassFile = File("src/main/java/com/specttre404/lastxwave/ui/theme/fusion/LiquidGlassEngine.kt")
        assertTrue("LiquidGlassEngine.kt must exist", glassFile.exists())
        val glassText = glassFile.readText()
        assertTrue("LiquidGlassEngine must call opticsProfile inside liquidGlassSurface", glassText.contains("opticsProfile("))

        val modernLyricsFile = File("src/main/java/com/specttre404/lastxwave/ui/player/LyricsView.kt")
        assertTrue("LyricsView.kt must exist", modernLyricsFile.exists())
        val modernText = modernLyricsFile.readText()
        assertTrue("LyricsView must switch on animationStyle", modernText.contains("animationStyle"))

        val playerHostFile = File("src/main/java/com/specttre404/lastxwave/ui/player/PlayerHost.kt")
        assertTrue("PlayerHost.kt must exist", playerHostFile.exists())
        val playerHostText = (File("src/main/java/com/specttre404/lastxwave/ui/player/PlayerHost.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/player/FullPlayerControlsAndDock.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/player/FullPlayerTopAndArtworkStage.kt").readText())
        assertTrue("PlayerHost must render PlayingWaveBars", playerHostText.contains("PlayingWaveBars("))
        assertTrue("PlayerHost must use barCount = 4 in PlayingWaveBars", playerHostText.contains("val barCount = 4"))

        val settingsScreenFile = File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt")
        assertTrue("SettingsScreen.kt must exist", settingsScreenFile.exists())
        val settingsText = (File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAboutSection.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsIntegrationsSection.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsSystemDiagnosticsSection.kt").readText())
        assertTrue("SettingsScreen must pass pitchBlackMonochrome to LiquidGlassOpticsCard", settingsText.contains("pitchBlackMonochrome = misc.pitchBlackMonochrome"))
        assertTrue("SettingsScreen must pass persistedMbcPreset to AudiophileDspLabCard", settingsText.contains("persistedMbcPreset = misc.mbcPreset"))
        assertTrue("SettingsScreen must pass persistedStereoBalance to AudiophileDspLabCard", settingsText.contains("persistedStereoBalance = misc.stereoBalance"))
        assertTrue("SettingsScreen must pass persistedMonoDownmix to AudiophileDspLabCard", settingsText.contains("persistedMonoDownmix = misc.monoDownmix"))
        assertTrue("SettingsScreen must pass persistedHearingGuardLimitDb to AudiophileDspLabCard", settingsText.contains("persistedHearingGuardLimitDb = misc.hearingGuardLimitDb"))
        assertFalse("SettingsScreen must not hardcode viewModel.setLiveprogGainDb(0f)", settingsText.contains("viewModel.setLiveprogGainDb(0f)"))

        val genresFile = File("src/main/java/com/specttre404/lastxwave/ui/genres/GenresScreen.kt")
        assertTrue("GenresScreen.kt must exist", genresFile.exists())
        val genresText = genresFile.readText()
        assertTrue("GenresScreen must use expressiveStaggeredEntrance", genresText.contains("expressiveStaggeredEntrance("))

        val mainSourceDir = File("src/main/java")
        val files = mainSourceDir.walk().filter { it.isFile && it.extension == "kt" }
        for (file in files) {
            val content = file.readText()
            assertFalse(
                "Forbidden AIGC/AI SDK string found in ${file.path}",
                content.contains("import com.google.ai.client.generativeai") ||
                    content.contains("import com.openai") ||
                    content.contains("import com.anthropic") ||
                    content.contains("import com.google.mlkit") ||
                    content.contains("AIGC") ||
                    content.contains("Generative AI"),
            )
        }
    }

    @Test
    fun testWaveM11C_PolishGuardrails() {
        val settingsFile = File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt")
        val settingsText = (File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAboutSection.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsIntegrationsSection.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsSystemDiagnosticsSection.kt").readText()) +
            File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAudioDspSection.kt").readText()
        assertTrue("SettingsScreen must pass pitchBlackMonochrome to CacheQuotaCard", settingsText.contains("pitchBlackMonochrome = misc.pitchBlackMonochrome"))
        assertTrue("SettingsScreen must render Center (0.0) reset inside AudiophileDspLabCard", settingsText.contains("Center (0.0)"))

        val playerHostFile = File("src/main/java/com/specttre404/lastxwave/ui/player/PlayerHost.kt")
        val playerHostText = (File("src/main/java/com/specttre404/lastxwave/ui/player/PlayerHost.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/player/FullPlayerControlsAndDock.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/player/FullPlayerTopAndArtworkStage.kt").readText())
        assertTrue("PlayerHost must use Icons.Rounded.KeyboardArrowDown", playerHostText.contains("Icons.Rounded.KeyboardArrowDown"))
        assertTrue("PlayerHost must pass effectivePitchBlack to LastWaveXPlayerRoot", playerHostText.contains("pitchBlackMonochrome = effectivePitchBlack"))

        val miniPlayerFile = File("src/main/java/com/specttre404/lastxwave/ui/player/ExpressiveMiniPlayer.kt")
        val miniText = miniPlayerFile.readText()
        assertTrue("ExpressiveMiniPlayer must call expressivePressScale", miniText.contains(".expressivePressScale("))

        val genresViewModelFile = File("src/main/java/com/specttre404/lastxwave/ui/genres/GenresViewModel.kt")
        val genresVmText = genresViewModelFile.readText()
        assertTrue("GenresViewModel must define fun refresh()", genresVmText.contains("fun refresh()"))

        val genresScreenFile = File("src/main/java/com/specttre404/lastxwave/ui/genres/GenresScreen.kt")
        val genresScreenText = genresScreenFile.readText()
        assertTrue("GenresScreen must call expressivePressScale", genresScreenText.contains(".expressivePressScale("))
    }
}

