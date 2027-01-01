package com.specttre404.lastxwave

import com.specttre404.lastxwave.data.download.DownloadGateVerdict
import com.specttre404.lastxwave.data.download.DownloadQueuePolicy
import com.specttre404.lastxwave.data.local.CueSheetParser
import com.specttre404.lastxwave.data.local.ExportableTrack
import com.specttre404.lastxwave.data.local.HygieneCrateEntry
import com.specttre404.lastxwave.data.local.HygieneDirFile
import com.specttre404.lastxwave.data.local.HygieneLocalFileCheck
import com.specttre404.lastxwave.data.local.LibraryHygieneCleaner
import com.specttre404.lastxwave.data.local.SmartCratePreset
import com.specttre404.lastxwave.data.local.SmartCrateRuleEngine
import com.specttre404.lastxwave.data.local.SmartCrateTrackCandidate
import com.specttre404.lastxwave.data.local.UniversalPlaylistExporter
import com.specttre404.lastxwave.data.metadata.CoverArtFetcher
import com.specttre404.lastxwave.data.stats.PlayEventSample
import com.specttre404.lastxwave.data.stats.PulseRecapAnalytics
import com.specttre404.lastxwave.data.stats.RecapWindow
import com.specttre404.lastxwave.network.SovereignOfflineBlockedException
import com.specttre404.lastxwave.network.SovereignOfflineInterceptor
import com.specttre404.lastxwave.network.SovereignOfflineSwitch
import com.specttre404.lastxwave.security.EncryptedBackupVault
import com.specttre404.lastxwave.ui.common.AdaptiveLayoutSpec
import com.specttre404.lastxwave.ui.common.AdaptiveWidthClass
import com.specttre404.lastxwave.ui.theme.AppFontFamily
import java.io.File
import java.time.LocalDateTime
import java.time.ZoneOffset
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class WaveV28DOfflineSovereignAdaptiveTest {

    private fun projectFile(relative: String): File {
        val direct = File(relative)
        if (direct.exists()) return direct
        val fromRoot = File("../$relative")
        if (fromRoot.exists()) return fromRoot
        return File(relative.removePrefix("app/"))
    }

    @Test
    fun testSmartCrateRuleEngineAllFivePresets() {
        val now = 1_760_000_000_000L
        val dayMs = 86_400_000L
        val list = listOf(
            SmartCrateTrackCandidate("1", "Fresh Flac", "A", formatBadge = "FLAC", isLocalOrDownloaded = true, playCount = 0, addedAtMs = now - dayMs, durationMs = 240_000L),
            SmartCrateTrackCandidate("2", "Burner", "B", formatBadge = "FLAC", isLocalOrDownloaded = true, playCount = 40, playCountLast30d = 25, addedAtMs = now - 20 * dayMs, durationMs = 210_000L),
            SmartCrateTrackCandidate("3", "HiRes Master", "C", formatBadge = "FLAC", isLocalOrDownloaded = true, bitDepth = 24, sampleRateHz = 96_000, playCount = 2, addedAtMs = now - 10 * dayMs, durationMs = 300_000L),
            SmartCrateTrackCandidate("4", "Quick Hit", "D", formatBadge = "OPUS", isLocalOrDownloaded = false, playCount = 1, addedAtMs = now - 3 * dayMs, durationMs = 150_000L),
        )
        assertEquals(listOf("1"), SmartCrateRuleEngine.evaluateSmartCrate(SmartCratePreset.UNSPUN_OFFLINE_FLACS, list, now).map { it.key })
        assertEquals(listOf("2"), SmartCrateRuleEngine.evaluateSmartCrate(SmartCratePreset.HEAVY_ROTATION_MONTH, list, now).map { it.key })
        assertEquals(listOf("1", "4"), SmartCrateRuleEngine.evaluateSmartCrate(SmartCratePreset.ADDED_LAST_7_DAYS, list, now).map { it.key })
        assertEquals(listOf("3"), SmartCrateRuleEngine.evaluateSmartCrate(SmartCratePreset.HI_RES_24_BIT, list, now).map { it.key })
        assertEquals(listOf("4"), SmartCrateRuleEngine.evaluateSmartCrate(SmartCratePreset.SHORT_BOPS_UNDER_3M, list, now).map { it.key })
    }

    @Test
    fun testCueSheetParserRedBookMathAndBoundaries() {
        assertEquals((3 * 60 + 45) * 1000L + (37 * 1000L) / 75L, CueSheetParser.parseRedBookTimestampMs(3, 45, 37))
        val cue = """
            PERFORMER "Midnight Trio"
            TITLE "Analog Drift"
            FILE "Analog Drift.flac" WAVE
              TRACK 01 AUDIO
                TITLE "Opening"
                INDEX 01 00:00:00
              TRACK 02 AUDIO
                TITLE "Pulse"
                PERFORMER "Guest"
                INDEX 01 03:45:37
              TRACK 03 AUDIO
                TITLE "Finale"
                INDEX 01 07:10:00
        """.trimIndent()
        val parsed = CueSheetParser.parseCueSheet(cue, totalAudioDurationMs = 600_000L)
        assertEquals(3, parsed.size)
        assertEquals("Midnight Trio", parsed[0].performer)
        assertEquals("Guest", parsed[1].performer)
        assertEquals(0L, parsed[0].startMs)
        assertEquals(CueSheetParser.parseRedBookTimestampMs(3, 45, 37), parsed[0].endMs)
        assertEquals(600_000L, parsed[2].endMs)
    }

    @Test
    fun testCoverArtFetcherAndUniversalPlaylistExporterAndHygiene() {
        assertEquals(
            "https://is1-ssl.mzstatic.com/image/thumb/1200x1200bb.jpg",
            CoverArtFetcher.upgradeItunesArtworkUrl("https://is1-ssl.mzstatic.com/image/thumb/100x100bb.jpg", 1200),
        )
        val rawJson = """{"results":[{"collectionName":"Waves","artistName":"Aura","artworkUrl100":"https://x/100x100bb.jpg"}]}"""
        val covers = CoverArtFetcher.parseItunesCoverCandidates(rawJson)
        assertEquals(1, covers.size)
        assertEquals("https://x/1200x1200bb.jpg", covers[0].highResUrl)

        val tracks = listOf(ExportableTrack("A & B, \"Live\"", "Tom <DJ>", "Set", 200, "/music/a.flac"))
        val m3u = UniversalPlaylistExporter.exportToM3u8("My Crate", tracks)
        assertTrue(m3u.startsWith("#EXTM3U"))
        assertTrue(m3u.contains("#EXTINF:200,"))
        val xspf = UniversalPlaylistExporter.exportToXspf("Rock & Roll", tracks)
        assertTrue(xspf.contains("Rock &amp; Roll"))
        assertTrue(xspf.contains("Tom &lt;DJ&gt;"))
        val csv = UniversalPlaylistExporter.exportToCsv(tracks)
        assertTrue(csv.contains("\"A & B, \"\"Live\"\"\""))

        val report = LibraryHygieneCleaner.scanLibraryHygiene(
            crateEntries = listOf(
                HygieneCrateEntry("c1", "k1", "Song", "Art", "v1"),
                HygieneCrateEntry("c1", "k2", "Song", "Art", "v1"),
            ),
            localFileChecks = listOf(HygieneLocalFileCheck("k3", "/missing.flac", exists = false)),
            downloadDirFiles = listOf(
                HygieneDirFile("/dl/a.part", "a.part", 512L),
                HygieneDirFile("/dl/b.flac", "b.flac", 0L),
                HygieneDirFile("/dl/ok.flac", "ok.flac", 10_000L),
            ),
        )
        assertEquals(1, report.duplicateEntries.size)
        assertEquals(1, report.deadLocalLinks.size)
        assertEquals(2, report.orphanedTempFiles.size)
    }

    @Test
    fun testDownloadQueuePolicyAndPulseRecapAnalytics() {
        assertEquals(
            DownloadGateVerdict.BLOCKED_SOVEREIGN_OFFLINE,
            DownloadQueuePolicy.canStartDownloadNow(wifiOnly = false, isWifi = true, pauseLowBattery = false, batteryPct = 90, isCharging = true, isSovereignOffline = true),
        )
        assertEquals(
            DownloadGateVerdict.BLOCKED_CELLULAR,
            DownloadQueuePolicy.canStartDownloadNow(wifiOnly = true, isWifi = false, pauseLowBattery = false, batteryPct = 90, isCharging = false, isSovereignOffline = false),
        )
        assertEquals(
            DownloadGateVerdict.BLOCKED_LOW_BATTERY,
            DownloadQueuePolicy.canStartDownloadNow(wifiOnly = false, isWifi = true, pauseLowBattery = true, batteryPct = 10, isCharging = false, isSovereignOffline = false),
        )
        assertEquals(
            DownloadGateVerdict.ALLOWED,
            DownloadQueuePolicy.canStartDownloadNow(wifiOnly = true, isWifi = true, pauseLowBattery = true, batteryPct = 10, isCharging = true, isSovereignOffline = false),
        )
        assertEquals("LOSSLESS_MAX", DownloadQueuePolicy.resolveActiveStreamQuality(true, "LOSSLESS_MAX", "OPUS_128K"))
        assertEquals("OPUS_128K", DownloadQueuePolicy.resolveActiveStreamQuality(false, "LOSSLESS_MAX", "OPUS_128K"))
        assertEquals(listOf("b", "a", "c"), DownloadQueuePolicy.moveQueueItem(listOf("a", "b", "c"), 1, 0))

        val zone = ZoneOffset.UTC
        val day3 = LocalDateTime.of(2026, 12, 30, 23, 15).toInstant(zone).toEpochMilli()
        val day2 = LocalDateTime.of(2026, 12, 29, 23, 5).toInstant(zone).toEpochMilli()
        val day1 = LocalDateTime.of(2026, 12, 28, 12, 0).toInstant(zone).toEpochMilli()
        val events = listOf(
            PlayEventSample("Hit", "Artist A", day3, 240_000L, isLossless = true),
            PlayEventSample("Hit", "Artist A", day2, 240_000L, isLossless = false),
            PlayEventSample("Deep", "Artist B", day1, 180_000L, isLossless = true),
        )
        val snap = PulseRecapAnalytics.computePulseRecap(events, RecapWindow.WEEK_7D, nowMs = day3 + 60_000L, zoneId = zone)
        assertEquals(3, snap.totalSpins)
        assertEquals(23, snap.peakHour)
        assertEquals(66, snap.losslessPercent)
        assertEquals(3, snap.currentStreakDays)
        assertEquals(3, snap.longestStreakDays)
        assertEquals("Artist A", snap.topArtists.first().name)
    }

    @Test
    fun testEncryptedBackupVaultAndSovereignOfflineInterceptor() {
        val secretJson = """{"crates":["Midnight Heat"],"count":42}"""
        val pass = "CorrectHorse99!".toCharArray()
        val encrypted = EncryptedBackupVault.encryptPayload(secretJson, pass)
        assertEquals("LXW1", String(encrypted.copyOfRange(0, 4), Charsets.US_ASCII))
        assertEquals(secretJson, EncryptedBackupVault.decryptPayload(encrypted, pass).getOrThrow())
        assertTrue(EncryptedBackupVault.decryptPayload(encrypted, "WrongPass123!".toCharArray()).isFailure)
        val tampered = encrypted.copyOf()
        tampered[tampered.lastIndex] = (tampered[tampered.lastIndex].toInt() xor 0xFF).toByte()
        assertTrue(EncryptedBackupVault.decryptPayload(tampered, pass).isFailure)

        val testClient = okhttp3.OkHttpClient.Builder()
            .addInterceptor(SovereignOfflineInterceptor)
            .addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("ok".toResponseBody("text/plain".toMediaType()))
                    .build()
            }
            .build()
        try {
            SovereignOfflineSwitch.setOfflineLocked(true)
            try {
                testClient.newCall(Request.Builder().url("https://example.com/ping").build()).execute()
                fail("Expected SovereignOfflineBlockedException when kill-switch is locked")
            } catch (_: SovereignOfflineBlockedException) {
                // expected
            }
            SovereignOfflineSwitch.setOfflineLocked(false)
            testClient.newCall(Request.Builder().url("https://example.com/ping").build()).execute().use { resp ->
                assertEquals(200, resp.code)
            }
        } finally {
            SovereignOfflineSwitch.setOfflineLocked(false)
        }
    }

    @Test
    fun testAdaptiveLayoutFontFamilyR8AndAlgoSpeakGuardrails() {
        assertEquals(AdaptiveWidthClass.COMPACT, AdaptiveLayoutSpec.resolveAdaptiveWidthClass(360))
        assertEquals(AdaptiveWidthClass.MEDIUM, AdaptiveLayoutSpec.resolveAdaptiveWidthClass(640))
        assertEquals(AdaptiveWidthClass.EXPANDED, AdaptiveLayoutSpec.resolveAdaptiveWidthClass(900))
        assertFalse(AdaptiveLayoutSpec.shouldUseNavigationRail(360))
        assertTrue(AdaptiveLayoutSpec.shouldUseNavigationRail(640))
        assertTrue(AdaptiveLayoutSpec.shouldUseTwoPanePlayer(900))
        assertEquals(4, AppFontFamily.entries.size)

        val proguard = projectFile("app/proguard-rules.pro").readText()
        listOf("SmartCrateRule", "CueTrackEntry", "CoverArtCandidate", "PulseRecapSnapshot", "AppFontFamily").forEach {
            assertTrue("Missing R8 keep for $it", proguard.contains(it))
        }

        val checked = listOf(
            "app/src/main/java/com/specttre404/lastxwave/ui/common/PulseRecapCardSheet.kt",
            "app/src/main/java/com/specttre404/lastxwave/ui/common/PrismWheelPicker.kt",
        )
        val forbidden = Regex("""AIGC|Generative AI|\bHDR\b""")
        checked.forEach { p ->
            val txt = projectFile(p).readText()
            assertFalse("Forbidden token in $p", forbidden.containsMatchIn(txt))
            assertFalse("Raw Brush gradient in $p", txt.contains("Brush.linearGradient") || txt.contains("Brush.verticalGradient"))
        }
        val recapText = projectFile("app/src/main/java/com/specttre404/lastxwave/ui/common/PulseRecapCardSheet.kt").readText()
        assertTrue(recapText.contains("ARGB_8888"))
        assertFalse(recapText.contains("ComposeView("))
    }
}
