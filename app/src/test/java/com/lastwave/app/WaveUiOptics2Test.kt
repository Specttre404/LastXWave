package com.lastwave.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveUiOptics2Test {

    private fun findFile(path: String): File {
        val f1 = File(path)
        if (f1.exists()) return f1
        val f2 = File("../$path")
        if (f2.exists()) return f2
        return f1
    }

    @Test
    fun testGlobalMiniPlayerHoistedToPlayerHost() {
        val playerHostText = findFile("src/main/java/com/lastwave/app/ui/player/PlayerHost.kt").readText()
        assertTrue("PlayerHost must render ExpressiveMiniPlayer", playerHostText.contains("ExpressiveMiniPlayer("))
        assertTrue("PlayerHost must compute dynamic LocalMiniPlayerScrollClearance", playerHostText.contains("LocalMiniPlayerScrollClearance provides if (showGlobalMiniPlayer) 96.dp else 0.dp"))

        val mainShellText = findFile("src/main/java/com/lastwave/app/ui/shell/MainShell.kt").readText()
        assertFalse("MainShell must not contain duplicate ExpressiveMiniPlayer", mainShellText.contains("ExpressiveMiniPlayer("))
    }

    @Test
    fun testPlayerBackgroundBackdropAndGlassTintBlending() {
        val backdropText = findFile("src/main/java/com/lastwave/app/ui/player/PlayerBackgroundBackdrop.kt").readText()
        assertTrue("PlayerBackgroundBackdrop must use baseCanvasColor in updateFluidMeshUniforms", backdropText.contains("baseCanvasColor"))
        assertFalse("PlayerBackgroundBackdrop must not contain hardcoded Color(0xFF060709) background", backdropText.contains("Color(0xFF060709)"))

        val engineText = findFile("src/main/java/com/lastwave/app/ui/theme/fusion/LiquidGlassEngine.kt").readText()
        assertTrue("LiquidGlassEngine must use lerp for tint blending inside liquidGlassContainerColor", engineText.contains("lerp("))
    }

    @Test
    fun testLyricsViewSyncAndMusicPlaybackServiceThreshold() {
        val lyricsText = findFile("src/main/java/com/lastwave/app/ui/player/LyricsView.kt").readText()
        assertTrue("LyricsView must use withFrameMillis", lyricsText.contains("withFrameMillis"))
        assertTrue("LyricsView must check state.isBuffering", lyricsText.contains("state.isBuffering"))
        assertTrue("LyricsView must apply DstIn blendMode for soft edge fade", lyricsText.contains("BlendMode.DstIn"))
        assertTrue("LyricsView must handle manualSyncOffsetMs", lyricsText.contains("manualSyncOffsetMs"))

        val serviceText = findFile("src/main/java/com/lastwave/app/playback/MusicPlaybackService.kt").readText()
        assertTrue("MusicPlaybackService must use 600L positionJumped threshold", serviceText.contains("> 600L"))
        assertFalse("MusicPlaybackService must not use 1200L threshold", serviceText.contains("> 1200L"))
    }

    @Test
    fun testDisplayCapabilitiesAndBoostedHaptics() {
        val capsText = findFile("src/main/java/com/lastwave/app/ui/theme/DisplayCapabilities.kt").readText()
        assertTrue("DisplayCapabilities must set preferredDisplayModeId", capsText.contains("preferredDisplayModeId"))
        assertTrue("DisplayCapabilities must set preferredRefreshRate", capsText.contains("preferredRefreshRate"))
        assertTrue("DisplayCapabilities must preserve COLOR_MODE_HDR", capsText.contains("COLOR_MODE_HDR"))

        val hapticsText = findFile("src/main/java/com/lastwave/app/ui/common/ExpressiveHaptics.kt").readText()
        assertTrue("ExpressiveHaptics must use boosted tick amplitude 190", hapticsText.contains("amplitude = 190"))
        assertTrue("ExpressiveHaptics must use boosted confirm amplitude 235", hapticsText.contains("amplitude = 235"))
        assertTrue("ExpressiveHaptics must use boosted thud amplitude 255", hapticsText.contains("amplitude = 255"))
        assertTrue("ExpressiveHaptics must use background hapticExecutor", hapticsText.contains("hapticExecutor"))
    }
}
