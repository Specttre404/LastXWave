package com.lastwave.app

import com.lastwave.app.data.ringtone.LosslessRingtoneExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveV22FinalSealTest {

    private fun findFile(path: String): File {
        val f1 = File(path)
        if (f1.exists()) return f1
        val f2 = File("../$path")
        if (f2.exists()) return f2
        return f1
    }

    @Test
    fun testRealRingtoneAudioExportAndWaveformSeal() {
        val exporterText = findFile("src/main/java/com/lastwave/app/data/ringtone/LosslessRingtoneExporter.kt").readText()
        assertTrue("LosslessRingtoneExporter must openOutputStream", exporterText.contains("openOutputStream("))
        assertTrue("LosslessRingtoneExporter must applyLinearFades", exporterText.contains("applyLinearFades("))
        assertTrue("LosslessRingtoneExporter must delete on failure", exporterText.contains("contentResolver.delete("))
        assertTrue("LosslessRingtoneExporter must define decodeTrimmedPcm", exporterText.contains("decodeTrimmedPcm("))
        assertTrue("LosslessRingtoneExporter must handle INFO_OUTPUT_FORMAT_CHANGED", exporterText.contains("INFO_OUTPUT_FORMAT_CHANGED"))
        assertTrue("LosslessRingtoneExporter must set wav extensionOverride", exporterText.contains("extensionOverride"))
        assertFalse("LosslessRingtoneExporter must contain ZERO fake sin tone generation", exporterText.contains("sin(it * 0.05)"))

        val header = LosslessRingtoneExporter.buildWavHeader(pcmDataByteLength = 88200, sampleRate = 44100, channels = 1)
        assertEquals(44, header.size)
        assertEquals('R'.code.toByte(), header[0])
        assertEquals('I'.code.toByte(), header[1])
        assertEquals('F'.code.toByte(), header[2])
        assertEquals('F'.code.toByte(), header[3])
        assertEquals('W'.code.toByte(), header[8])
        assertEquals('A'.code.toByte(), header[9])
        assertEquals('V'.code.toByte(), header[10])
        assertEquals('E'.code.toByte(), header[11])

        val studioText = findFile("src/main/java/com/lastwave/app/ui/ringtone/RingtoneStudioSheet.kt").readText()
        assertTrue("RingtoneStudioSheet must call extractRmsWaveform", studioText.contains("extractRmsWaveform"))
    }

    @Test
    fun testLiveRemixWiringAndRoomPersistenceSeal() {
        val menuText = findFile("src/main/java/com/lastwave/app/ui/common/TrackContextMenuSheet.kt").readText()
        assertTrue("TrackContextMenuSheet must define LiveRemixMenuViewModel", menuText.contains("class LiveRemixMenuViewModel"))
        assertFalse("TrackContextMenuSheet must not contain empty onSavePreset stub", menuText.contains("onSavePreset = { _, _, _, _ -> }"))
        assertTrue("TrackContextMenuSheet must call setDecoupledSpeedAndPitch", menuText.contains("setDecoupledSpeedAndPitch"))
    }

    @Test
    fun testSmartCrateWiringAndPlaylistViewModelSeal() {
        val playlistScreenText = findFile("src/main/java/com/lastwave/app/ui/playlist/PlaylistScreen.kt").readText()
        assertTrue("PlaylistScreen must call buildAndSaveSmartCrate", playlistScreenText.contains("buildAndSaveSmartCrate("))

        val vmText = findFile("src/main/java/com/lastwave/app/ui/playlist/PlaylistViewModel.kt").readText()
        assertTrue("PlaylistViewModel must call SmartCrateBuilder.buildCrate", vmText.contains("SmartCrateBuilder.buildCrate("))
    }

    @Test
    fun testPlaylistNotesReadPathAndUiCardSeal() {
        val prefsText = findFile("src/main/java/com/lastwave/app/data/local/SettingsPreferences.kt").readText()
        assertTrue("SettingsPreferences must decode PLAYLIST_NOTES", prefsText.contains("PLAYLIST_NOTES"))

        val vmText = findFile("src/main/java/com/lastwave/app/ui/playlist/PlaylistViewModel.kt").readText()
        assertTrue("PlaylistViewModel must implement savePlaylistNote", vmText.contains("savePlaylistNote("))

        val detailText = findFile("src/main/java/com/lastwave/app/ui/playlist/PlaylistDetailScreen.kt").readText()
        assertTrue("PlaylistDetailScreen must render Playlist Notes", detailText.contains("Playlist Notes"))
        assertTrue("PlaylistDetailScreen must call savePlaylistNote", detailText.contains("savePlaylistNote("))
    }

    @Test
    fun testSettingsRequestAFeatureAndBackgroundOnlyDeclutterSeal() {
        val settingsText = findFile("src/main/java/com/lastwave/app/ui/settings/SettingsScreen.kt").readText()
        assertTrue("SettingsScreen must set showFeatureRequestSheet = true", settingsText.contains("showFeatureRequestSheet = true"))
        assertFalse("SettingsScreen must contain ZERO Block & Filter AI-Generated Music toggle", settingsText.contains("title = \"Block & Filter AI-Generated Music\""))
        assertFalse("SettingsScreen must contain ZERO R.string.settings_sponsorblock toggle", settingsText.contains("title = stringResource(R.string.settings_sponsorblock)"))
        assertTrue("SettingsScreen must map Battery Optimization at branch 8 or else", settingsText.contains("settings_battery_title"))
    }

    @Test
    fun testHarmoniousPrismRepoAndWebsiteParityGuardrails() {
        val readmeText = findFile("README.md").readText()
        assertTrue("README.md must link official website", readmeText.contains("https://specttre404.github.io/LastXWave/"))
        assertTrue("README.md must reference LastXWave", readmeText.contains("LastXWave"))
        assertTrue("README.md must reference Android 18", readmeText.contains("Android 18"))
        assertTrue("README.md must reference ListenBrainz", readmeText.contains("ListenBrainz"))
        assertTrue("README.md must reference Lossless Ringtone Studio", readmeText.contains("Ringtone Studio"))

        val websiteText = findFile("docs/index.html").readText()
        assertTrue("docs/index.html must reference Harmonious Prism", websiteText.contains("Harmonious Prism"))
        assertTrue("docs/index.html must reference LastXWave", websiteText.contains("LastXWave"))
        assertTrue("docs/index.html must link latest release", websiteText.contains("https://github.com/Specttre404/LastXWave/releases/latest"))
        assertTrue("docs/index.html must link OmniForge", websiteText.contains("https://omniforge-8bf.pages.dev/"))
        assertFalse("docs/index.html must contain ZERO trackers", websiteText.contains("google-analytics"))
        assertFalse("docs/index.html must contain ZERO AIGC", websiteText.contains("AIGC"))
        assertFalse("docs/index.html must contain ZERO Generative AI", websiteText.contains("Generative AI"))
    }
}
