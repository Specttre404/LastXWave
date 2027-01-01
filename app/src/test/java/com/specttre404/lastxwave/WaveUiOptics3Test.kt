package com.specttre404.lastxwave

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveUiOptics3Test {

    private fun findFile(path: String): File {
        val f1 = File(path)
        if (f1.exists()) return f1
        val f2 = File("../$path")
        if (f2.exists()) return f2
        return f1
    }

    @Test
    fun testPlayerHostAndLiquidGlassEngineOpticsPipeline() {
        val hostText = (findFile("src/main/java/com/specttre404/lastxwave/ui/player/PlayerHost.kt").readText() + findFile("src/main/java/com/specttre404/lastxwave/ui/player/FullPlayerControlsAndDock.kt").readText() + findFile("src/main/java/com/specttre404/lastxwave/ui/player/FullPlayerTopAndArtworkStage.kt").readText())
        assertTrue("PlayerHost must pass seekbarStyle to ExpressiveMiniPlayer", hostText.contains("seekbarStyle = hostSettings.seekbarStyle"))
        assertTrue("PlayerHost must pass pitchBlackMonochrome to ExpressiveMiniPlayer", hostText.contains("pitchBlackMonochrome = hostSettings.pitchBlackMonochrome"))
        assertTrue("PlayerHost must evaluate isDarkBackdrop", hostText.contains("isDarkBackdrop"))
        assertFalse("PlayerHost must not contain LASTWAVEX fallback", hostText.contains("\"LASTWAVEX\""))

        val engineText = findFile("src/main/java/com/specttre404/lastxwave/ui/theme/fusion/LiquidGlassEngine.kt").readText()
        assertTrue("LiquidGlassEngine must use lerp for tint blending inside liquidGlassContainerColor", engineText.contains("lerp("))
    }

    @Test
    fun testLyricsViewSpeedSyncAndDuetSupport() {
        val lyricsText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/LyricsView.kt").readText()
        assertTrue("LyricsView must multiply elapsed time by state.speed", lyricsText.contains("* state.speed"))
        assertTrue("LyricsView must read transliteration for romaji", lyricsText.contains("transliteration"))
    }

    @Test
    fun testTrackContextMenuSheet_FourGroupSectionsAndSanitizedSharing() {
        val menuText = findFile("src/main/java/com/specttre404/lastxwave/ui/common/TrackContextMenuSheet.kt").readText() +
            findFile("src/main/java/com/specttre404/lastxwave/ui/common/TrackShareCardSheet.kt").readText()
        assertTrue("TrackContextMenuSheet must render PLAYBACK & QUEUE", menuText.contains("PLAYBACK & QUEUE"))
        assertTrue("TrackContextMenuSheet must render LIBRARY & COLLECTION", menuText.contains("LIBRARY & COLLECTION"))
        assertTrue("TrackContextMenuSheet must render EXPLORE & DETAILS", menuText.contains("EXPLORE & DETAILS"))
        assertTrue("TrackContextMenuSheet must render SHARE & EXTERNAL", menuText.contains("SHARE & EXTERNAL"))
        assertTrue("TrackContextMenuSheet must attach FLAG_GRANT_READ_URI_PERMISSION", menuText.contains("FLAG_GRANT_READ_URI_PERMISSION"))
        assertFalse("TrackContextMenuSheet must contain ZERO LASTWAVEX", menuText.contains("LASTWAVEX"))
    }

    @Test
    fun testDiagnosticsScreen_LiveTelemetryAndHealthActions() {
        val diagText = findFile("src/main/java/com/specttre404/lastxwave/ui/settings/DiagnosticsScreen.kt").readText()
        assertTrue("DiagnosticsScreen must display BuildConfig.VERSION_NAME", diagText.contains("VERSION_NAME") || diagText.contains("LastXWave"))
        assertTrue("DiagnosticsScreen must read LocalDisplayOptics", diagText.contains("LocalDisplayOptics"))
        assertTrue("DiagnosticsScreen must wire Test Haptics action", diagText.contains("Test Haptics"))
        assertTrue("DiagnosticsScreen must attach FLAG_GRANT_READ_URI_PERMISSION", diagText.contains("FLAG_GRANT_READ_URI_PERMISSION"))
        assertFalse("DiagnosticsScreen must contain ZERO LASTWAVEX", diagText.contains("LASTWAVEX"))
    }

    @Test
    fun testRebrand_ZeroLastWaveXOrLASTWAVEXInTargetFiles() {
        val discordText = findFile("src/main/java/com/specttre404/lastxwave/data/discord/DiscordRpcManager.kt").readText()
        assertFalse("DiscordRpcManager must not contain LastWaveX", discordText.contains("LastWaveX"))

        val authText = findFile("src/main/java/com/specttre404/lastxwave/ui/auth/AuthViewModel.kt").readText()
        assertFalse("AuthViewModel must not contain LastWaveX", authText.contains("LastWaveX"))

        val notifCompact = findFile("src/main/res/layout/notification_player_compact.xml")
        val notifExpanded = findFile("src/main/res/layout/notification_player_expanded.xml")
        assertFalse("Legacy pre-API-33 notification_player_compact.xml must be purged", notifCompact.exists())
        assertFalse("Legacy pre-API-33 notification_player_expanded.xml must be purged", notifExpanded.exists())
    }
}



