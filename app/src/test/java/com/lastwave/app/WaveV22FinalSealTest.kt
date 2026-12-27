package com.lastwave.app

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
    }
}
