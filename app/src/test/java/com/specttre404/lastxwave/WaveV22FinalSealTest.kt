package com.specttre404.lastxwave

import com.specttre404.lastxwave.data.ringtone.LosslessRingtoneExporter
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
        val exporterText = findFile("src/main/java/com/specttre404/lastxwave/data/ringtone/LosslessRingtoneExporter.kt").readText()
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

        val studioText = findFile("src/main/java/com/specttre404/lastxwave/ui/ringtone/RingtoneStudioSheet.kt").readText()
        assertTrue("RingtoneStudioSheet must call extractRmsWaveform", studioText.contains("extractRmsWaveform"))
    }

    @Test
    fun testLiveRemixWiringAndRoomPersistenceSeal() {
        val menuText = findFile("src/main/java/com/specttre404/lastxwave/ui/common/TrackContextMenuSheet.kt").readText()
        assertTrue("TrackContextMenuSheet must define LiveRemixMenuViewModel", menuText.contains("class LiveRemixMenuViewModel"))
        assertFalse("TrackContextMenuSheet must not contain empty onSavePreset stub", menuText.contains("onSavePreset = { _, _, _, _ -> }"))
        assertTrue("TrackContextMenuSheet must call setDecoupledSpeedAndPitch", menuText.contains("setDecoupledSpeedAndPitch"))
    }

    @Test
    fun testSmartCrateWiringAndPlaylistViewModelSeal() {
        val playlistScreenText = findFile("src/main/java/com/specttre404/lastxwave/ui/playlist/PlaylistScreen.kt").readText()
        assertTrue("PlaylistScreen must call buildAndSaveSmartCrate", playlistScreenText.contains("buildAndSaveSmartCrate("))

        val vmText = findFile("src/main/java/com/specttre404/lastxwave/ui/playlist/PlaylistViewModel.kt").readText()
        assertTrue("PlaylistViewModel must call SmartCrateBuilder.buildCrate", vmText.contains("SmartCrateBuilder.buildCrate("))
    }

    @Test
    fun testPlaylistNotesReadPathAndUiCardSeal() {
        val prefsText = findFile("src/main/java/com/specttre404/lastxwave/data/local/SettingsPreferences.kt").readText()
        assertTrue("SettingsPreferences must decode PLAYLIST_NOTES", prefsText.contains("PLAYLIST_NOTES"))

        val vmText = findFile("src/main/java/com/specttre404/lastxwave/ui/playlist/PlaylistViewModel.kt").readText()
        assertTrue("PlaylistViewModel must implement savePlaylistNote", vmText.contains("savePlaylistNote("))

        val detailText = findFile("src/main/java/com/specttre404/lastxwave/ui/playlist/PlaylistDetailScreen.kt").readText()
        assertTrue("PlaylistDetailScreen must render Playlist Notes", detailText.contains("Playlist Notes"))
        assertTrue("PlaylistDetailScreen must call savePlaylistNote", detailText.contains("savePlaylistNote("))
    }

    @Test
    fun testSettingsRequestAFeatureAndBackgroundOnlyDeclutterSeal() {
        val settingsText = findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt").readText()
        assertTrue("SettingsScreen must set showFeatureRequestSheet = true", settingsText.contains("showFeatureRequestSheet = true"))
        assertFalse("SettingsScreen must contain ZERO Block & Filter AI-Generated Music toggle", settingsText.contains("title = \"Block & Filter AI-Generated Music\""))
        assertFalse("SettingsScreen must contain ZERO R.string.settings_sponsorblock toggle", settingsText.contains("title = stringResource(R.string.settings_sponsorblock)"))
        assertTrue("SettingsScreen must map Battery Optimization at branch 8 or else", settingsText.contains("settings_battery_title"))
    }

    @Test
    fun testHarmoniousPrismRepoAndWebsiteParityGuardrails() {
        val readmeText = findFile("README.md").readText()
        assertTrue("README.md must link official website", readmeText.contains("https://specttre404.github.io/LastXWave/"))
        assertTrue("README.md must reference Harmonious Prism", readmeText.contains("Harmonious Prism"))
        assertTrue("README.md must reference Song DNA", readmeText.contains("Song DNA"))
        assertTrue("README.md must reference Smart Crate", readmeText.contains("Smart Crate"))
        assertTrue("README.md must reference Prahar", readmeText.contains("Prahar"))
        assertTrue("README.md must reference Camelot", readmeText.contains("Camelot"))
        assertTrue("README.md must reference Rekordbox", readmeText.contains("Rekordbox"))
        assertTrue("README.md must reference Live Remix", readmeText.contains("Live Remix"))
        assertTrue("README.md must reference Request a Feature", readmeText.contains("Request a Feature"))
        assertTrue("README.md must reference Android Canary", readmeText.contains("Android Canary"))
        assertTrue("README.md must reference 404 / 404 tests", readmeText.contains("404 / 404"))
        assertTrue("README.md must reference ListenBrainz", readmeText.contains("ListenBrainz"))
        assertTrue("README.md must reference Ringtone Studio", readmeText.contains("Ringtone Studio"))

        assertFalse("README.md must not contain legacy 161/161", readmeText.contains("161/161"))
        assertFalse("README.md must not contain legacy 161+", readmeText.contains("161+"))
        assertFalse("README.md must not contain legacy optional Last.fm", readmeText.contains("optional Last.fm"))
        assertFalse("README.md must not contain legacy v2.0 testing phase", readmeText.contains("v2.0 is currently undergoing an extensive testing phase"))
        val readmeWithoutLineage = (readmeText.substringBefore("## 3-Era Signal Log") +
            readmeText.substringAfter("## 9-OS Harmonious Prism DNA"))
            .replace("`LastWaveX → Ananta Dhvani → LastXWave`", "")
        assertFalse("README.md outside 3-Era Signal Log must not use legacy LastWaveX brand", readmeWithoutLineage.contains("LastWaveX"))
        assertTrue("README.md 3-Era Signal Log must document LastWaveX -> Ananta Dhvani -> LastXWave", readmeText.contains("3-Era Signal Log") && readmeText.contains("LastWaveX"))
        assertFalse("README.md must not contain AnantaDhvani", readmeText.contains("AnantaDhvani"))
        assertFalse("README.md must not contain AIGC", readmeText.contains("AIGC"))
        assertFalse("README.md must not contain Generative AI", readmeText.contains("Generative AI"))

        val websiteText = findFile("docs/index.html").readText()
        assertTrue("docs/index.html must use universal selector reset", websiteText.contains("*, *::before, *::after"))
        assertTrue("docs/index.html must reference 22%", websiteText.contains("22%"))
        assertTrue("docs/index.html must reference 20%", websiteText.contains("20%"))
        assertTrue("docs/index.html must reference 14%", websiteText.contains("14%"))
        assertTrue("docs/index.html must reference 11%", websiteText.contains("11%"))
        assertTrue("docs/index.html must reference 9%", websiteText.contains("9%"))
        assertTrue("docs/index.html must reference 8%", websiteText.contains("8%"))
        assertTrue("docs/index.html must reference 6%", websiteText.contains("6%"))
        assertTrue("docs/index.html must reference 5%", websiteText.contains("5%"))
        assertFalse("docs/index.html must contain ZERO trackers", websiteText.contains("google-analytics"))
        assertFalse("docs/index.html must contain ZERO AIGC", websiteText.contains("AIGC"))
        assertFalse("docs/index.html must contain ZERO Generative AI", websiteText.contains("Generative AI"))

        val website2Text = findFile("website/index.html").readText()
        assertTrue("website/index.html must use universal selector reset", website2Text.contains("*, *::before, *::after"))
    }
}
