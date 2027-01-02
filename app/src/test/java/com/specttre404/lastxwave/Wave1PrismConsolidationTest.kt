package com.specttre404.lastxwave

import com.specttre404.lastxwave.data.download.CachedTrackEntry
import com.specttre404.lastxwave.data.download.SmartCacheVerdict
import com.specttre404.lastxwave.data.download.SmartDownloadCachePolicy
import com.specttre404.lastxwave.data.generate.FlowMoodEngine
import com.specttre404.lastxwave.data.generate.FlowTrackCandidate
import com.specttre404.lastxwave.data.generate.FlowTunerState
import com.specttre404.lastxwave.data.generate.MoodActivityPill
import com.specttre404.lastxwave.data.generate.QueueTuningChip
import com.specttre404.lastxwave.data.generate.TasteExclusion
import com.specttre404.lastxwave.data.generate.TasteExclusionKind
import com.specttre404.lastxwave.data.generate.TasteMatrixMath
import com.specttre404.lastxwave.data.generate.TasteMatrixSnapshot
import com.specttre404.lastxwave.data.generate.TasteSignalRecord
import com.specttre404.lastxwave.data.local.CatalogVariant
import com.specttre404.lastxwave.data.local.SmartCrateRuleEngine
import com.specttre404.lastxwave.data.local.SmartCrateTrackCandidate
import com.specttre404.lastxwave.data.local.SmartPlaylistRuleSet
import com.specttre404.lastxwave.data.local.ThemeMode
import com.specttre404.lastxwave.data.local.UnofficialCatalogClassifier
import com.specttre404.lastxwave.data.lyrics.OfflineRomanizer
import com.specttre404.lastxwave.data.stats.LedgerPlayEntry
import com.specttre404.lastxwave.data.stats.LedgerWindow
import com.specttre404.lastxwave.data.stats.SignalLedgerMath
import com.specttre404.lastxwave.playback.resolveHardwareTruthBadge
import com.specttre404.lastxwave.ui.common.CardPolarity
import com.specttre404.lastxwave.ui.common.PrismCardForgeMath
import com.specttre404.lastxwave.ui.player.LyricCardAspectRatio
import com.specttre404.lastxwave.ui.theme.ContrastUtils
import com.specttre404.lastxwave.ui.theme.VenomFlipMath
import com.specttre404.lastxwave.ui.theme.fusion.PrismSurfaceTone
import java.io.File
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Wave1PrismConsolidationTest {

    private fun projectFile(relative: String): File {
        val direct = File(relative)
        if (direct.exists()) return direct
        val parent = File("../$relative")
        if (parent.exists()) return parent
        return direct
    }

    @Test
    fun twoThemePrismConsolidationAndLegacyMigration() {
        assertEquals(listOf(ThemeMode.PRISM_LIGHT, ThemeMode.PRISM_DARK), ThemeMode.entries)
        assertEquals(listOf(PrismSurfaceTone.PRISM_LIGHT, PrismSurfaceTone.PRISM_DARK), PrismSurfaceTone.entries)

        listOf("light", "LIGHT", "tinted_light", "prism_light", "day", "paper").forEach { raw ->
            assertEquals("Light legacy value '$raw' must map to PRISM_LIGHT", ThemeMode.PRISM_LIGHT, ThemeMode.fromStorage(raw))
        }
        listOf("system", "solar", "solar_schedule", "dark", "charcoal", "tinted_charcoal", "oled", "obsidian_oled", "theme_park", "unknown", null).forEach { raw ->
            assertEquals("Legacy value '$raw' must map to PRISM_DARK", ThemeMode.PRISM_DARK, ThemeMode.fromStorage(raw))
        }

        assertFalse("PrismThemeParkSheet.kt must be purged", projectFile("app/src/main/java/com/specttre404/lastxwave/ui/settings/PrismThemeParkSheet.kt").exists())
        val settings = projectFile("app/src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt").readText()
        assertTrue(settings.contains("Prism Light") && settings.contains("Prism Dark"))
        assertFalse(settings.contains("PrismThemeParkSheet("))
        assertTrue("Venom binary flip must be bound to ThemeModeSelectorCard", settings.contains("venomController.captureAndFlip("))
        assertTrue("Venom timing <= 480ms", VenomFlipMath.FLIP_DURATION_MS <= 480)
    }

    @Test
    fun prismCardForgeContrastDynamicFitAndFileProvider() {
        val seeds = listOf(0xFFFFFF, 0xFFFF00, 0xFFE5EC, 0x00FF88, 0x050608)
        for (polarity in CardPolarity.entries) {
            for (seed in seeds) {
                val pal = PrismCardForgeMath.resolveCardPalette(polarity, seed, eyeComfortWarm = true)
                val inkRatio = ContrastUtils.contrastRatio(pal.ink, pal.bgStart)
                val mutedRatio = ContrastUtils.contrastRatio(pal.inkMuted, pal.bgEnd)
                val accentRatio = ContrastUtils.contrastRatio(pal.onAccent, pal.accentFill)
                assertTrue("Ink contrast failed ($inkRatio) polarity=$polarity seed=${seed.toString(16)}", inkRatio >= 4.5f)
                assertTrue("Muted contrast failed ($mutedRatio) polarity=$polarity seed=${seed.toString(16)}", mutedRatio >= 4.5f)
                assertTrue("onAccent contrast failed ($accentRatio) polarity=$polarity seed=${seed.toString(16)}", accentRatio >= 4.5f)
            }
        }
        val fit1 = PrismCardForgeMath.computeFittedLyricFontSp(listOf("One short bar"), LyricCardAspectRatio.STORY_9_16)
        val fit6 = PrismCardForgeMath.computeFittedLyricFontSp(List(6) { "A longer poetic lyric line here with multiple words" }, LyricCardAspectRatio.SQUARE_1_1)
        assertTrue("1 line should scale larger than 6 long lines ($fit1 vs $fit6)", fit1 > fit6 && fit6 >= 13f)
        assertEquals("com.specttre404.lastxwave.fileprovider", PrismCardForgeMath.fileProviderAuthority("com.specttre404.lastxwave"))
        assertEquals("[01:42 – 01:58]", PrismCardForgeMath.formatLyricTimestampSpan(102_000L, 118_000L))
        assertEquals("farq", OfflineRomanizer.precomputeBatch(listOf("फ़र्क़"))["फ़र्क़"])
    }

    @Test
    fun signalLedgerThresholdsGhostModeWindowsAndJsonRoundTrip() {
        assertFalse(SignalLedgerMath.shouldCountVerifiedPlay(10_000L, 180_000L, isGhostSession = false))
        assertTrue(SignalLedgerMath.shouldCountVerifiedPlay(30_000L, 240_000L, isGhostSession = false))
        assertTrue(SignalLedgerMath.shouldCountVerifiedPlay(20_000L, 38_000L, isGhostSession = false))
        assertFalse(SignalLedgerMath.shouldCountVerifiedPlay(60_000L, 180_000L, isGhostSession = true))

        val now = LocalDate.of(2027, 2, 15).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() + 14 * 3_600_000L
        val entries = listOf(
            LedgerPlayEntry("k1", "Track A", "Artist 1", "Album X", now, 180_000L, 180_000L, "FLAC", true),
            LedgerPlayEntry("k2", "Track B", "Artist 2", "Album Y", now - 40L * 86_400_000L, 120_000L, 120_000L, "OPUS", false),
            LedgerPlayEntry("k1", "Track A", "Artist 1", "Album X", now - 400L * 86_400_000L, 180_000L, 180_000L, "FLAC", true),
        )
        assertEquals(3, SignalLedgerMath.aggregate(entries, LedgerWindow.ALL_TIME, now, ZoneOffset.UTC).totalPlays)
        assertEquals(1, SignalLedgerMath.aggregate(entries, LedgerWindow.MONTHLY, now, ZoneOffset.UTC).totalPlays)
        assertEquals(2, SignalLedgerMath.aggregate(entries, LedgerWindow.ANNUAL, now, ZoneOffset.UTC).totalPlays)
        assertEquals(2, SignalLedgerMath.aggregate(entries, LedgerWindow.SEASONAL, now, ZoneOffset.UTC).totalPlays)
        val roundTrip = SignalLedgerMath.importJson(SignalLedgerMath.exportJson(entries))
        assertEquals(entries, roundTrip)
    }

    @Test
    fun tasteMatrixExclusionsSnoozeExpirationAndScoreBreakdown() {
        val now = 1_000_000_000_000L
        val snap = TasteMatrixSnapshot(
            exclusions = listOf(TasteExclusion(TasteExclusionKind.ARTIST, "blocked artist", "Blocked Artist", now)),
            snoozes = listOf(TasteMatrixMath.createSnooze("snoozed_key", "Snoozed", now)),
            weights = mapOf("fav_key" to TasteSignalRecord("fav_key", playCount = 10, skipCount = 1, lastPlayedMs = now - 86_400_000L)),
        )
        val blocked = TasteMatrixMath.evaluateTrack("t1", "Blocked Artist", "", "", "", snap, now)
        assertTrue(blocked.suppressedReason?.contains("Excluded") == true)

        val snoozedNow = TasteMatrixMath.evaluateTrack("snoozed_key", "Other", "", "", "", snap, now + 1000L)
        assertTrue(snoozedNow.suppressedReason?.contains("snooze") == true)

        val after31d = TasteMatrixMath.evaluateTrack("snoozed_key", "Other", "", "", "", snap, now + 31L * 86_400_000L)
        assertEquals(null, after31d.suppressedReason)

        val fav = TasteMatrixMath.evaluateTrack("fav_key", "Good", "", "", "", snap, now)
        assertTrue(fav.affinity > 0.0 && fav.recency > 0.0 && fav.skipPenalty > 0.0)
        assertEquals(fav.affinity + fav.recency - fav.skipPenalty, fav.totalScore, 0.0001)
    }

    @Test
    fun flowTunerMoodPillsAndQueueTuningPreserveCurrentTrack() {
        val list = listOf(
            FlowTrackCandidate("A", "k1", genre = "Electronic", bpm = 140, playCount = 5, energy = 0.9f, isUnofficial = false),
            FlowTrackCandidate("B", "k2", genre = "Ambient", bpm = 75, playCount = 30, energy = 0.2f, isUnofficial = false),
            FlowTrackCandidate("C", "k3", genre = "Electronic", bpm = 135, playCount = 1, energy = 0.8f, isUnofficial = true),
        )
        val workout = FlowMoodEngine.rankForFlow(list, FlowTunerState(includeUnofficial = false), MoodActivityPill.WORKOUT)
        assertEquals(listOf("A", "B"), workout)

        val tuned = FlowMoodEngine.tuneUpcomingQueue(list, currentIndex = 0, chip = QueueTuningChip.FAMILIAR)
        assertEquals("A", tuned.first())
        assertEquals("B", tuned[1])
    }

    @Test
    fun smartPlaylistsSmartCacheLruAndUnofficialClassifier() {
        assertEquals(CatalogVariant.OFFICIAL, UnofficialCatalogClassifier.classify("Midnight City", "Hurry Up, We're Dreaming"))
        assertEquals(CatalogVariant.LIVE_SET, UnofficialCatalogClassifier.classify("Echoes (Live at Pompeii)"))
        assertEquals(CatalogVariant.REMIX, UnofficialCatalogClassifier.classify("Blinding Lights (Club Mix)"))
        assertEquals(CatalogVariant.COVER, UnofficialCatalogClassifier.classify("Creep - Acoustic Cover"))
        assertEquals(CatalogVariant.BOOTLEG, UnofficialCatalogClassifier.classify("Unreleased Demo Tape"))

        val rules = SmartPlaylistRuleSet(name = "Studio Hi-Res", codecs = setOf("FLAC"), minBitDepth = 24, maxSkipCount = 1, allowedVariants = setOf(CatalogVariant.OFFICIAL))
        val cands = listOf(
            SmartCrateTrackCandidate("1", "Clean Studio", "Art", formatBadge = "FLAC", bitDepth = 24, skipCount = 0),
            SmartCrateTrackCandidate("2", "Track (Live at Club)", "Art", formatBadge = "FLAC", bitDepth = 24, skipCount = 0),
            SmartCrateTrackCandidate("3", "High Skip", "Art", formatBadge = "FLAC", bitDepth = 24, skipCount = 5),
        )
        assertEquals(listOf("1"), SmartCrateRuleEngine.evaluateCustomRuleSet(rules, cands).map { it.key })

        assertEquals(SmartCacheVerdict.BLOCKED_METERED, SmartDownloadCachePolicy.canPrefetchNow(isWifi = false, isMetered = true))
        assertEquals(SmartCacheVerdict.ALLOWED, SmartDownloadCachePolicy.canPrefetchNow(isWifi = true, isMetered = false))
        val victims = SmartDownloadCachePolicy.planLruEvictions(
            entries = listOf(
                CachedTrackEntry("pinned_old", 600L, lastAccessedMs = 1L, isPinned = true),
                CachedTrackEntry("old", 500L, lastAccessedMs = 10L, isPinned = false),
                CachedTrackEntry("new", 500L, lastAccessedMs = 99L, isPinned = false),
            ),
            maxBytes = 1200L,
            incomingBytes = 100L,
        )
        assertEquals(listOf("old"), victims)
    }

    @Test
    fun hardwareTruthBadgeHonestyAndMotionCoverDefaultOff() {
        val bp = resolveHardwareTruthBadge("FLAC", 24, 96_000, -14.1f, isBluetoothLossy = false, appOutputRateHz = 96_000, platformMixerRateHz = 96_000)
        assertTrue(bp.isBitPerfect)
        assertEquals("BIT-PERFECT", bp.routeVerdict)
        assertTrue(bp.formatLine.contains("FLAC • 24-bit • 96kHz • -14.1 LUFS"))

        val bt = resolveHardwareTruthBadge("FLAC", 24, 96_000, -14.1f, isBluetoothLossy = true, appOutputRateHz = 96_000, platformMixerRateHz = 48_000)
        assertFalse(bt.isBitPerfect)
        assertEquals("RESAMPLED (BT)", bt.routeVerdict)

        val rs = resolveHardwareTruthBadge("FLAC", 24, 96_000, null, isBluetoothLossy = false, appOutputRateHz = 48_000, platformMixerRateHz = 48_000)
        assertFalse(rs.isBitPerfect)
        assertEquals("RESAMPLED (48kHz)", rs.routeVerdict)

        val prefs = projectFile("app/src/main/java/com/specttre404/lastxwave/data/local/SettingsPreferences.kt").readText()
        assertTrue("Motion Cover must default to false", prefs.contains("val motionCoverEnabled: Boolean = false"))
    }
}
