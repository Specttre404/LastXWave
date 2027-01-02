package com.specttre404.lastxwave

import com.specttre404.lastxwave.data.download.CachedTrackEntry
import com.specttre404.lastxwave.data.download.SmartCacheVerdict
import com.specttre404.lastxwave.data.download.SmartDownloadCachePolicy
import com.specttre404.lastxwave.data.generate.TasteExclusionKind
import com.specttre404.lastxwave.data.generate.TasteMatrixMath
import com.specttre404.lastxwave.data.generate.TasteMatrixStore
import com.specttre404.lastxwave.data.stats.LedgerPlayEntry
import com.specttre404.lastxwave.data.stats.SignalLedgerStore
import com.specttre404.lastxwave.playback.resolveHardwareTruthBadge
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Wave2E2ERuntimeWiringTest {

    private fun projectFile(relative: String): File {
        val direct = File(relative)
        if (direct.exists()) return direct
        val parent = File("../$relative")
        if (parent.exists()) return parent
        return direct
    }

    @Test
    fun signalLedgerSurvivesProcessDeathAndIsolatesGhostSessions() {
        val tmpDir = Files.createTempDirectory("lxw_ledger_test").toFile()
        try {
            val file = File(tmpDir, "signal_ledger_v1.json")
            val store1 = SignalLedgerStore.forFile(file)
            assertTrue(
                store1.recordPlay(
                    LedgerPlayEntry("k1", "Pulse One", "Synthwave", "Night Drive", 1_000L, 45_000L, 180_000L, "FLAC", true),
                    isGhostSession = false,
                ),
            )
            // Ghost session must be strictly dropped
            assertFalse(
                store1.recordPlay(
                    LedgerPlayEntry("k2", "Ghost Track", "Hidden", "Vault", 2_000L, 120_000L, 180_000L, "FLAC", true),
                    isGhostSession = true,
                ),
            )
            // Rapid skip (<30s and <50%) must not pollute ledger
            assertFalse(
                store1.recordPlay(
                    LedgerPlayEntry("k3", "Quick Skip", "Artist", "", 3_000L, 8_000L, 200_000L, "OPUS", false),
                    isGhostSession = false,
                ),
            )

            // Simulate process death by reloading a brand-new instance from disk
            val reloaded = SignalLedgerStore.forFile(file)
            assertEquals(1, reloaded.entries.value.size)
            assertEquals("k1", reloaded.entries.value.first().trackKey)
        } finally {
            tmpDir.deleteRecursively()
        }
    }

    @Test
    fun tasteMatrixSurvivesProcessDeathAndAutoExpires30DaySnooze() {
        val tmpDir = Files.createTempDirectory("lxw_taste_test").toFile()
        try {
            val file = File(tmpDir, "taste_matrix_v1.json")
            val t0 = 1_700_000_000_000L
            val store1 = TasteMatrixStore.forFile(file)
            store1.addExclusion(TasteExclusionKind.ARTIST, "Spam Artist", "Spam Artist")
            store1.snooze30Days("track_snooze", "Track Snooze", nowMs = t0)
            store1.recordPlayOrSkip("track_skip", isSkip = true, isGhostSession = false, nowMs = t0)
            // Ghost play/skip must never mutate weights
            store1.recordPlayOrSkip("track_ghost", isSkip = false, isGhostSession = true, nowMs = t0)

            // Reload fresh instance simulating process death
            val reloaded = TasteMatrixStore.forFile(file)
            assertEquals(1, reloaded.snapshot.value.exclusions.size)
            assertEquals(1, reloaded.snapshot.value.weights["track_skip"]?.skipCount)
            assertFalse(reloaded.snapshot.value.weights.containsKey("track_ghost"))

            // 1 ms before 30d boundary -> still snoozed
            val beforeExpiry = t0 + TasteMatrixMath.SNOOZE_DURATION_MS - 1L
            reloaded.pruneExpiredSnoozes(nowMs = beforeExpiry)
            assertEquals(1, reloaded.snapshot.value.snoozes.size)

            // At 30d boundary -> auto-expired and pruned
            val afterExpiry = t0 + TasteMatrixMath.SNOOZE_DURATION_MS + 1L
            reloaded.pruneExpiredSnoozes(nowMs = afterExpiry)
            assertTrue(reloaded.snapshot.value.snoozes.isEmpty())
        } finally {
            tmpDir.deleteRecursively()
        }
    }

    @Test
    fun smartCacheLruBoundaryMeteredBlockAndCeilingClamp() {
        assertEquals(2, SmartDownloadCachePolicy.clampCeilingGb(0))
        assertEquals(32, SmartDownloadCachePolicy.clampCeilingGb(99))
        assertEquals(SmartCacheVerdict.BLOCKED_METERED, SmartDownloadCachePolicy.canPrefetchNow(isWifi = true, isMetered = true, allowMetered = false))
        assertEquals(SmartCacheVerdict.BLOCKED_OFFLINE, SmartDownloadCachePolicy.canPrefetchNow(isWifi = true, isMetered = false, isOfflineMode = true))
        assertEquals(SmartCacheVerdict.ALLOWED, SmartDownloadCachePolicy.canPrefetchNow(isWifi = true, isMetered = false, allowMetered = false))

        // Exact boundary: used + incoming == maxBytes -> zero evictions
        val entries = listOf(
            CachedTrackEntry("a", 500L, lastAccessedMs = 1L, isPinned = false),
            CachedTrackEntry("b", 500L, lastAccessedMs = 2L, isPinned = false),
        )
        assertTrue(SmartDownloadCachePolicy.planLruEvictions(entries, maxBytes = 1000L, incomingBytes = 0L).isEmpty())
        // Over by 1 byte -> evicts oldest only
        assertEquals(listOf("a"), SmartDownloadCachePolicy.planLruEvictions(entries, maxBytes = 1000L, incomingBytes = 1L))
        // Pinned entry exceeding ceiling must never be evicted
        val pinnedOnly = listOf(CachedTrackEntry("pin", 2000L, lastAccessedMs = 1L, isPinned = true))
        assertTrue(SmartDownloadCachePolicy.planLruEvictions(pinnedOnly, maxBytes = 1000L, incomingBytes = 500L).isEmpty())
    }

    @Test
    fun runtimeWiringContractsAreHookedAcrossPlaybackDownloadsAndUi() {
        val musicPlayer = projectFile("app/src/main/java/com/specttre404/lastxwave/playback/MusicPlayer.kt").readText()
        assertTrue("MusicPlayer must invoke Wave1PlaybackTelemetryHook on transition", musicPlayer.contains("Wave1PlaybackTelemetryHook.recordTransition("))
        val ledgerSrc = projectFile("app/src/main/java/com/specttre404/lastxwave/data/stats/SignalLedgerEngine.kt").readText()
        assertTrue("Hook must write verified plays into shared SignalLedgerStore", ledgerSrc.contains("SignalLedgerStore.shared(context)"))
        assertTrue("Hook must update shared TasteMatrixStore", ledgerSrc.contains("TasteMatrixStore.shared(context)"))
        assertTrue("Hook must prune expired 30d snoozes", ledgerSrc.contains("pruneExpiredSnoozes()"))

        val dlMgr = projectFile("app/src/main/java/com/specttre404/lastxwave/data/download/TrackDownloadManager.kt").readText()
        assertTrue("TrackDownloadManager must enforce SmartDownloadCachePolicy LRU ceiling", dlMgr.contains("SmartDownloadCachePolicy.planLruEvictions("))

        val playerHost = projectFile("app/src/main/java/com/specttre404/lastxwave/ui/player/PlayerHost.kt").readText()
        assertTrue("PlayerHost must bind live resolveHardwareTruthBadge", playerHost.contains("resolveHardwareTruthBadge("))

        val cardForge = projectFile("app/src/main/java/com/specttre404/lastxwave/ui/common/PrismCardForge.kt").readText()
        assertTrue("PrismCardForge must downscale artwork via Coil size(1024)", cardForge.contains(".size(1024)"))
        assertTrue("PrismCardForge must use sRGB ColorSpace", cardForge.contains("ColorSpace.Named.SRGB"))
        assertTrue("PrismCardForge must support FileProvider share", cardForge.contains("fileProviderAuthority(context.packageName)"))
        assertTrue("PrismCardForge must support MediaStore Pictures/LastXWave", cardForge.contains("Pictures/LastXWave"))
        assertTrue("PrismCardForge must support Clipboard PNG copy", cardForge.contains("copyCardPngToClipboard"))

        val bp = resolveHardwareTruthBadge("FLAC", 24, 96_000, -14.1f, isBluetoothLossy = false, appOutputRateHz = 96_000, platformMixerRateHz = 96_000)
        assertTrue(bp.isBitPerfect)
        assertEquals("BIT-PERFECT", bp.routeVerdict)
        val rs = resolveHardwareTruthBadge("OPUS", null, 48_000, null, isBluetoothLossy = true, appOutputRateHz = 48_000, platformMixerRateHz = 48_000)
        assertFalse(rs.isBitPerfect)
        assertEquals("RESAMPLED (BT)", rs.routeVerdict)
    }
}
