package com.specttre404.lastxwave

import android.media.AudioDeviceInfo
import androidx.compose.ui.graphics.Color
import com.specttre404.lastxwave.data.audio.TrackBookmarkStore
import com.specttre404.lastxwave.data.local.LibraryOrganizationHelpers
import com.specttre404.lastxwave.data.lyrics.LrclibCandidate
import com.specttre404.lastxwave.data.lyrics.LrclibMatchSwapper
import com.specttre404.lastxwave.data.lyrics.LyricsEnhancements
import com.specttre404.lastxwave.playback.MediaButtonTapCounter
import com.specttre404.lastxwave.playback.PersistedQueueTrack
import com.specttre404.lastxwave.playback.QueuePersistenceSnapshot
import com.specttre404.lastxwave.playback.QueuePersistenceStore
import com.specttre404.lastxwave.playback.RadioCandidate
import com.specttre404.lastxwave.playback.RadioDiscoveryBias
import com.specttre404.lastxwave.playback.SystemMediaOutputSwitcher
import com.specttre404.lastxwave.playback.rankRadioCandidates
import com.specttre404.lastxwave.service.tiles.SleepTimerTilePreset
import com.specttre404.lastxwave.service.tiles.nextSleepTimerPreset
import com.specttre404.lastxwave.ui.common.ShareCardTarget
import com.specttre404.lastxwave.ui.common.buildShareCardMetadata
import com.specttre404.lastxwave.ui.player.LyricCardAspectRatio
import com.specttre404.lastxwave.ui.player.computeOledBurnInShiftDp
import com.specttre404.lastxwave.ui.player.generateDeterministicWaveformBars
import com.specttre404.lastxwave.ui.theme.fusion.HarmoniousPrismMath
import com.specttre404.lastxwave.util.AppShortcutsManager
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveV28CSystemPlaybackStageTest {

    private fun projectFile(relative: String): File {
        val direct = File(relative)
        if (direct.exists()) return direct
        val fromRoot = File("../$relative")
        if (fromRoot.exists()) return fromRoot
        return File(relative.removePrefix("app/"))
    }

    @Test
    fun testHarmoniousPrismOpticsWiringAndChromaScaling() {
        val themeText = projectFile("app/src/main/java/com/specttre404/lastxwave/ui/theme/Theme.kt").readText()
        val engineText = projectFile("app/src/main/java/com/specttre404/lastxwave/ui/theme/fusion/LiquidGlassEngine.kt").readText()
        val canvasText = projectFile("app/src/main/java/com/specttre404/lastxwave/ui/theme/fusion/HarmoniousPrismCanvas.kt").readText()
        val mainActivityText = projectFile("app/src/main/java/com/specttre404/lastxwave/MainActivity.kt").readText()

        assertTrue(themeText.contains("LocalGlassClarity provides"))
        assertTrue(themeText.contains("LocalGlassTintBalance provides"))
        assertTrue(themeText.contains("LocalAccentIntensity provides"))
        assertTrue(mainActivityText.contains("LocalPrismReflectionsEnabled provides"))
        assertTrue(engineText.contains("LocalTranslucentMaterialStyle.current"))
        assertTrue(engineText.contains("LocalPrismReflectionsEnabled.current"))
        assertTrue(canvasText.contains("LocalAccentIntensity.current"))

        val muted = Color(0.55f, 0.45f, 0.65f, 1f)
        val low = HarmoniousPrismMath.boostVividChroma(muted, 0.6f)
        val high = HarmoniousPrismMath.boostVividChroma(muted, 1.4f)
        assertNotEquals("boostVividChroma must vary meaningfully across intensity levels", low, high)
    }

    @Test
    fun testEmptyStartPageFeedRescueAndOrderResolver() {
        val defaults = listOf("hero", "quick_picks", "mixes", "albums")
        assertEquals(defaults, LibraryOrganizationHelpers.resolveEffectiveFeedSectionOrder(emptyList(), defaults))
        assertEquals(defaults, LibraryOrganizationHelpers.resolveEffectiveFeedSectionOrder(listOf("stale_x", " "), defaults))
        assertEquals(
            listOf("mixes", "hero", "quick_picks", "albums"),
            LibraryOrganizationHelpers.resolveEffectiveFeedSectionOrder(listOf("mixes", "stale_y", "hero", "mixes"), defaults),
        )

        val feedVm = projectFile("app/src/main/java/com/specttre404/lastxwave/ui/feed/FeedViewModel.kt").readText()
        val feedScreen = projectFile("app/src/main/java/com/specttre404/lastxwave/ui/feed/FeedScreen.kt").readText()
        assertTrue(feedVm.contains("buildOfflineFallbackFeed"))
        assertTrue(feedScreen.contains("Scan Device Vault"))
        assertTrue(feedScreen.contains("resolveEffectiveFeedSectionOrder"))
    }

    @Test
    fun testLyricCardCrashFixAndTrackShareCardStudio() {
        val lyricCard = projectFile("app/src/main/java/com/specttre404/lastxwave/ui/player/LyricCardSheet.kt").readText()
        val shareCard = projectFile("app/src/main/java/com/specttre404/lastxwave/ui/common/TrackShareCardSheet.kt").readText()
        val filePaths = projectFile("app/src/main/res/xml/file_paths.xml").readText()

        assertFalse("LyricCardSheet must not use raw Brush.verticalGradient", lyricCard.contains("Brush.verticalGradient"))
        assertFalse("LyricCardSheet must not use raw Brush.linearGradient", lyricCard.contains("Brush.linearGradient"))
        assertFalse("LyricCardSheet must not construct detached ComposeView", lyricCard.contains("ComposeView("))
        assertFalse("TrackShareCardSheet must not use raw Brush.linearGradient", shareCard.contains("Brush.linearGradient"))
        assertTrue(lyricCard.contains("allowHardware(false)"))
        assertTrue(lyricCard.contains("ARGB_8888"))
        assertTrue(shareCard.contains("allowHardware(false)"))
        assertTrue(shareCard.contains("ARGB_8888"))
        assertTrue(filePaths.contains("shared_cards/"))

        assertEquals(3, LyricCardAspectRatio.entries.size)
        val bars = generateDeterministicWaveformBars("Test Track|Artist", 36)
        assertEquals(36, bars.size)
        assertTrue(bars.all { it in 0.15f..1.0f })

        val meta = buildShareCardMetadata(
            track = ShareCardTarget(title = "Midnight", artist = "Aura", videoId = "abc123", codecBadge = "FLAC 24/96"),
            customNote = "Late night spin",
            vibeTag = "No Skips",
            includeCodecBadge = true,
            includeCleanLink = true,
        )
        assertTrue(meta.shareCaption.contains("No Skips"))
        assertTrue(meta.shareCaption.contains("FLAC 24/96"))
        assertFalse(meta.cleanUrl.orEmpty().contains("si="))
    }

    @Test
    fun testSystemOutputTilesShortcutsAndMediaRemapper() {
        assertEquals("USB DAC Rig", SystemMediaOutputSwitcher.resolveActiveOutputLabel(AudioDeviceInfo.TYPE_USB_DEVICE, null))
        assertEquals("BT Buds", SystemMediaOutputSwitcher.resolveActiveOutputLabel(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, null))
        assertEquals("Wired Cans", SystemMediaOutputSwitcher.resolveActiveOutputLabel(AudioDeviceInfo.TYPE_WIRED_HEADPHONES, null))
        assertEquals("Phone Rig", SystemMediaOutputSwitcher.resolveActiveOutputLabel(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, null))

        assertEquals(SleepTimerTilePreset.MIN_15, nextSleepTimerPreset(0))
        assertEquals(SleepTimerTilePreset.MIN_30, nextSleepTimerPreset(15))
        assertEquals(SleepTimerTilePreset.MIN_60, nextSleepTimerPreset(30))
        assertEquals(SleepTimerTilePreset.END_OF_TRACK, nextSleepTimerPreset(60))
        assertEquals(SleepTimerTilePreset.OFF, nextSleepTimerPreset(-1))

        val manifest = projectFile("app/src/main/AndroidManifest.xml").readText()
        assertTrue(manifest.contains("QuickSpinTileService"))
        assertTrue(manifest.contains("GhostModeTileService"))
        assertTrue(manifest.contains("SleepTimerTileService"))
        assertEquals(4, AppShortcutsManager.allShortcutRoutes().size)

        val counter = MediaButtonTapCounter(windowMs = 380L)
        assertEquals(1, counter.registerTap(1000L))
        assertEquals(2, counter.registerTap(1200L))
        assertEquals(3, counter.registerTap(1350L))
        assertEquals(1, counter.registerTap(2000L))
    }

    @Test
    fun testBookmarksQueuePersistenceRadioLrclibDualLrcAndStageShift() {
        assertEquals("01:02:03", TrackBookmarkStore.formatBookmarkTime(3_723_000L))
        assertEquals("04:05", TrackBookmarkStore.formatBookmarkTime(245_000L))

        val added = TrackBookmarkStore.addBookmark(
            TrackBookmarkStore.addBookmark(emptyList(), 90_000L, "Drop"),
            30_000L,
            "Intro",
        )
        assertEquals("Intro", added.first().label)
        assertEquals(1, TrackBookmarkStore.removeBookmark(added, added.first().id).size)

        val snap = QueuePersistenceSnapshot(
            tracks = listOf(PersistedQueueTrack(title = "T1", artist = "A1", videoId = "v1")),
            activeIndex = 0,
            positionMs = 42_000L,
            loopStartMs = 10_000L,
            loopEndMs = 30_000L,
            savedAtMs = 123456L,
        )
        val restored = QueuePersistenceStore.decodeSnapshot(QueuePersistenceStore.encodeSnapshot(snap))
        assertEquals(42_000L, restored?.positionMs)
        assertEquals(10_000L, restored?.loopStartMs)
        assertEquals(30_000L, restored?.loopEndMs)

        val radioList = listOf(
            RadioCandidate("a", "Hit", "Artist", familiarityScore = 0.95f, freshnessScore = 0.1f, baseAffinity = 0.8f),
            RadioCandidate("b", "Deep", "Artist", familiarityScore = 0.05f, freshnessScore = 0.2f, baseAffinity = 0.8f),
            RadioCandidate("c", "Fresh", "Artist", familiarityScore = 0.1f, freshnessScore = 0.98f, baseAffinity = 0.7f),
        )
        assertEquals("a", rankRadioCandidates(radioList, RadioDiscoveryBias.COMFORT_BOPS).first().id)
        assertEquals("b", rankRadioCandidates(radioList, RadioDiscoveryBias.DEEP_CUTS).first().id)
        assertEquals("c", rankRadioCandidates(radioList, RadioDiscoveryBias.FRESH_DROPS).first().id)

        val cands = listOf(
            LrclibCandidate(1, "S", "A", duration = 200.0, plainLyrics = "plain"),
            LrclibCandidate(2, "S", "A", duration = 250.0, syncedLyrics = "[00:01.00]far"),
            LrclibCandidate(3, "S", "A", duration = 199.0, syncedLyrics = "[00:01.00]close"),
        )
        assertEquals(3L, LrclibMatchSwapper.rankLrclibCandidates(cands, 200.0).first().id)

        val dual = LyricsEnhancements.parseDualLanguageLrc("[00:10.00]Hola\n[00:10.03]Hello\n[00:20.00]Solo")
        assertEquals(2, dual.size)
        assertEquals("Hello", dual[0].secondaryText)
        assertEquals(null, dual[1].secondaryText)

        for (tick in 0..20) {
            val (dx, dy) = computeOledBurnInShiftDp(tick, 6f)
            assertTrue(dx in -6f..6f)
            assertTrue(dy in -6f..6f)
        }
    }

    @Test
    fun testR8KeepsAndStrictAlgoSpeakPolicy() {
        val proguard = projectFile("app/proguard-rules.pro").readText()
        listOf(
            "TrackBookmark",
            "QueuePersistenceSnapshot",
            "LrclibCandidate",
            "MediaButtonAction",
            "RadioDiscoveryBias",
        ).forEach { sym ->
            assertTrue("Missing R8 keep for $sym", proguard.contains(sym))
        }

        val checkedPaths = listOf(
            "app/src/main/java/com/specttre404/lastxwave/ui/player/LyricCardSheet.kt",
            "app/src/main/java/com/specttre404/lastxwave/ui/common/TrackShareCardSheet.kt",
            "app/src/main/java/com/specttre404/lastxwave/ui/player/MixBookmarksSheet.kt",
            "app/src/main/java/com/specttre404/lastxwave/ui/player/StageVisualizerScreen.kt",
            "app/src/main/java/com/specttre404/lastxwave/ui/settings/ProAudioStudioCards.kt",
        )
        val forbidden = Regex("""AIGC|Generative AI|\bHDR\b""")
        val plainEnglishText = Regex("""Text\(\s*"(Cancel|Save|Reset|Delete|Share|Download|Playlist|History|Search|Loading\.\.\.|Retry|Close|Apply|Done|Enabled|Disabled|Settings|General|Appearance|Audio Quality)"\s*[,)]""")
        checkedPaths.forEach { path ->
            val content = projectFile(path).readText()
            assertFalse("Forbidden token found in $path", forbidden.containsMatchIn(content))
            assertFalse("Generic plain-English UI label found in $path", plainEnglishText.containsMatchIn(content))
        }
    }
}
