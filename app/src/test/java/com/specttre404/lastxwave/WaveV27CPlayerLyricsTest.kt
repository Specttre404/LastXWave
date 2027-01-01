package com.specttre404.lastxwave

import androidx.compose.ui.text.style.TextDirection
import com.specttre404.lastxwave.data.lyrics.LocalLyricsParserAndEditor
import com.specttre404.lastxwave.data.lyrics.LyricsEnhancements
import com.specttre404.lastxwave.data.lyrics.ParsedLyricLine
import com.specttre404.lastxwave.playback.AbLoopController
import com.specttre404.lastxwave.playback.AbLoopState
import com.specttre404.lastxwave.playback.MusicPlayerQueueOps
import com.specttre404.lastxwave.playback.PlayableTrack
import com.specttre404.lastxwave.playback.SleepTimerSensorController
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveV27CPlayerLyricsTest {

    private fun projectFile(relativePath: String): File {
        val candidates = listOf(File(relativePath), File("app/$relativePath"))
        return candidates.firstOrNull { it.exists() } ?: File(relativePath)
    }

    @Test
    fun testAbLoopStateMachineAndWrapping() {
        val idle = AbLoopState()
        assertFalse(idle.isActive)
        assertEquals("A–B", AbLoopController.formatBadge(idle))

        // Tap 1 sets A
        val stepA = AbLoopController.resolveNextTap(currentPosMs = 72_000L, durationMs = 200_000L, state = idle)
        assertEquals(72_000L, stepA.pointAMs)
        assertNull(stepA.pointBMs)
        assertTrue(stepA.isSettingB)
        assertTrue(AbLoopController.formatBadge(stepA).contains("A 1:12"))
        assertFalse(AbLoopController.shouldWrapToA(75_000L, stepA))

        // Tap 2 clamps B >= A + 1000ms
        val stepBShort = AbLoopController.resolveNextTap(currentPosMs = 72_200L, durationMs = 200_000L, state = stepA)
        assertEquals(73_000L, stepBShort.pointBMs)
        assertTrue(stepBShort.isActive)
        assertFalse(AbLoopController.shouldWrapToA(72_999L, stepBShort))
        assertTrue(AbLoopController.shouldWrapToA(73_000L, stepBShort))

        // Tap 2 normal forward window
        val stepB = AbLoopController.resolveNextTap(currentPosMs = 104_000L, durationMs = 200_000L, state = stepA)
        assertEquals(104_000L, stepB.pointBMs)
        assertEquals("A 1:12 ⇄ B 1:44", AbLoopController.formatBadge(stepB))
        assertTrue(AbLoopController.shouldWrapToA(104_500L, stepB))

        // Tap 3 clears loop cleanly
        val cleared = AbLoopController.resolveNextTap(currentPosMs = 90_000L, durationMs = 200_000L, state = stepB)
        assertNull(cleared.pointAMs)
        assertNull(cleared.pointBMs)
        assertFalse(cleared.isActive)
    }

    @Test
    fun testQueueHistoryUndoClearAndSmartDedupe() {
        val t0 = PlayableTrack(title = "Current", artist = "Artist", videoId = "v0")
        val t1 = PlayableTrack(title = "Next One", artist = "Artist", videoId = "v1")
        val t1Dup = PlayableTrack(title = "Next One", artist = "Artist", videoId = "v1")
        val t2 = PlayableTrack(title = "Second", artist = "Artist", videoId = "v2")
        val t0DupUpcoming = PlayableTrack(title = "Current", artist = "Artist", videoId = "v0")

        // Smart dedupe keeps current + first unique upcoming order
        val (deduped, removed) = MusicPlayerQueueOps.deduplicateUpcoming(
            queue = listOf(t0, t1, t1Dup, t2, t0DupUpcoming),
            currentIndex = 0,
        )
        assertEquals(2, removed)
        assertEquals(listOf("v0", "v1", "v2"), deduped.map { it.videoId })

        // Session history prepends, deduplicates consecutive repeats, and caps at maxSize
        val h1 = MusicPlayerQueueOps.appendSessionHistory(emptyList(), t0, maxSize = 2)
        val h1Repeat = MusicPlayerQueueOps.appendSessionHistory(h1, t0, maxSize = 2)
        assertEquals(1, h1Repeat.size)
        val h2 = MusicPlayerQueueOps.appendSessionHistory(h1Repeat, t1, maxSize = 2)
        val h3 = MusicPlayerQueueOps.appendSessionHistory(h2, t2, maxSize = 2)
        assertEquals(listOf("v2", "v1"), h3.map { it.videoId })

        // Restore cleared upcoming tracks directly after active index
        val restored = MusicPlayerQueueOps.restoreClearedUpcoming(
            currentQueue = listOf(t0),
            currentIndex = 0,
            restored = listOf(t1, t2),
        )
        assertEquals(listOf("v0", "v1", "v2"), restored.map { it.videoId })
    }

    @Test
    fun testSleepTimerSensorThresholdsAndDebounce() {
        assertFalse(SleepTimerSensorController.isShakeTriggered(accelG = 1.5f, nowMs = 5_000L, lastTriggerMs = 0L))
        assertFalse(SleepTimerSensorController.isShakeTriggered(accelG = Float.NaN, nowMs = 5_000L, lastTriggerMs = 0L))
        assertTrue(SleepTimerSensorController.isShakeTriggered(accelG = 2.6f, nowMs = 5_000L, lastTriggerMs = 0L))
        // Debounce blocks double trigger within 2,500 ms
        assertFalse(SleepTimerSensorController.isShakeTriggered(accelG = 3.0f, nowMs = 6_500L, lastTriggerMs = 5_000L))
        assertTrue(SleepTimerSensorController.isShakeTriggered(accelG = 3.0f, nowMs = 8_000L, lastTriggerMs = 5_000L))

        assertTrue(SleepTimerSensorController.isFaceDownPocket(zAccel = -9.4f, isNearProximity = false))
        assertTrue(SleepTimerSensorController.isFaceDownPocket(zAccel = 0f, isNearProximity = true))
        assertFalse(SleepTimerSensorController.isFaceDownPocket(zAccel = -2.0f, isNearProximity = false))
    }

    @Test
    fun testLocalLyricsParserLrcTtmlRoundTripAndMalformedInput() {
        // Multi-timestamp LRC expansion
        val lrcSample = """
            [ti:Neon Echoes]
            [00:12.50][01:02.25]Running through the glass night
            [00:16.000]Wait for the drop
            garbage line without tags
        """.trimIndent()
        val parsedLrc = LocalLyricsParserAndEditor.parseLrc(lrcSample)
        assertEquals(3, parsedLrc.size)
        assertEquals(12_500L, parsedLrc[0].timestampMs)
        assertEquals(16_000L, parsedLrc[1].timestampMs)
        assertEquals(62_250L, parsedLrc[2].timestampMs)
        assertEquals("Running through the glass night", parsedLrc[0].text)

        // Round-trip serialization preserves sorted lines & timestamps
        val serialized = LocalLyricsParserAndEditor.serializeToLrc(parsedLrc)
        val roundTripped = LocalLyricsParserAndEditor.parseLrc(serialized)
        assertEquals(parsedLrc.map { it.timestampMs to it.text }, roundTripped.map { it.timestampMs to it.text })

        // TTML XML begin/end parsing with nested tags & entities
        val ttmlSample = """
            <tt><body><div>
              <p begin="00:00:05.500" end="00:00:09.000">Hello <span>World &amp; Stars</span></p>
              <p begin="12.5s" end="15s">Second line<br/>continues</p>
            </div></body></tt>
        """.trimIndent()
        val parsedTtml = LocalLyricsParserAndEditor.parseAny(ttmlSample, "track.ttml")
        assertEquals(2, parsedTtml.size)
        assertEquals(5_500L, parsedTtml[0].timestampMs)
        assertEquals(9_000L, parsedTtml[0].endMs)
        assertEquals("Hello World & Stars", parsedTtml[0].text)
        assertEquals(12_500L, parsedTtml[1].timestampMs)
        assertEquals("Second line continues", parsedTtml[1].text)

        // Malformed / empty input safely yields empty list
        assertTrue(LocalLyricsParserAndEditor.parseAny("", "broken.lrc").isEmpty())
        assertTrue(LocalLyricsParserAndEditor.parseTtml("<tt><p>no begin</p></tt>").isEmpty())
        assertEquals(listOf(ParsedLyricLine(0L, "Start")), LocalLyricsParserAndEditor.parseLrc("[00:00]Start"))
    }

    @Test
    fun testLyricsEnhancementsInstrumentalRtlAndLruOffsets() {
        assertFalse(LyricsEnhancements.isInstrumentalBreak(10_000L, 14_999L))
        assertTrue(LyricsEnhancements.isInstrumentalBreak(10_000L, 15_000L))
        assertFalse(LyricsEnhancements.isInstrumentalBreak(20_000L, 15_000L))

        assertEquals(TextDirection.Ltr, LyricsEnhancements.detectLineDirection("Pure English chorus"))
        assertEquals(TextDirection.Rtl, LyricsEnhancements.detectLineDirection("مرحبا بالعالم"))
        assertEquals(TextDirection.Rtl, LyricsEnhancements.detectLineDirection("دل کی بات سنو"))
        assertEquals(TextDirection.Content, LyricsEnhancements.detectLineDirection("مرحبا World 2026"))

        // LRU-500 offset map persistence & eviction
        var map = emptyMap<String, Long>()
        for (i in 0 until 505) {
            map = LyricsEnhancements.putSyncOffset(map, "track_$i", 200L)
        }
        assertEquals(LyricsEnhancements.MAX_SYNC_OFFSET_ENTRIES, map.size)
        assertFalse(map.containsKey("track_0"))
        assertTrue(map.containsKey("track_504"))

        // Clamp + round-trip JSON + 0ms removal
        val clamped = LyricsEnhancements.putSyncOffset(map, "clamp_me", 99_999L)
        val encoded = LyricsEnhancements.encodeSyncOffsets(clamped)
        val decoded = LyricsEnhancements.decodeSyncOffsets(encoded)
        assertEquals(LyricsEnhancements.MAX_OFFSET_MS, decoded["clamp_me"])
        val zeroed = LyricsEnhancements.putSyncOffset(decoded, "clamp_me", 0L)
        assertFalse(zeroed.containsKey("clamp_me"))
    }

    @Test
    fun testWaveV27CWiringMonolithLineCeilingAndAlgoSpeakPolicy() {
        val musicPlayerLines = projectFile("src/main/java/com/specttre404/lastxwave/playback/MusicPlayer.kt").readLines().size
        assertTrue("MusicPlayer.kt must stay < 3200 lines (got $musicPlayerLines)", musicPlayerLines < 3200)

        val playerHost = projectFile("src/main/java/com/specttre404/lastxwave/ui/player/PlayerHost.kt").readText()
        assertTrue(playerHost.contains("FLAG_KEEP_SCREEN_ON"))
        assertTrue(playerHost.contains("LocalTrackSwipePrefs"))
        assertTrue(playerHost.contains("doubleTapSeekSeconds"))
        assertTrue(playerHost.contains("showRealtimeAudioMeters"))

        val artStage = projectFile("src/main/java/com/specttre404/lastxwave/ui/player/FullPlayerTopAndArtworkStage.kt").readText()
        assertTrue(artStage.contains("RealtimeAudioMetersOverlay"))
        assertTrue(artStage.contains("doubleTapSeekSeconds"))

        val queueSheet = projectFile("src/main/java/com/specttre404/lastxwave/ui/player/PlayerQueueSheet.kt").readText()
        assertTrue(queueSheet.contains("Spun History"))
        assertTrue(queueSheet.contains("undoClearUpcoming"))
        assertTrue(queueSheet.contains("deduplicateUpcomingQueue"))

        val lyricsView = projectFile("src/main/java/com/specttre404/lastxwave/ui/player/LyricsView.kt").readText()
        assertTrue(lyricsView.contains("LocalLyricsParserAndEditor"))
        assertTrue(lyricsView.contains("LyricsEnhancements"))
        assertTrue(lyricsView.contains("ScopedStorageTagWriter"))
        assertTrue(lyricsView.contains("Cook Card"))

        val forbiddenTokens = listOf("AIGC", "Generative AI")
        val touchedFiles = listOf(
            "src/main/java/com/specttre404/lastxwave/playback/AbLoopController.kt",
            "src/main/java/com/specttre404/lastxwave/playback/SleepTimerSensorController.kt",
            "src/main/java/com/specttre404/lastxwave/data/lyrics/LyricsEnhancements.kt",
            "src/main/java/com/specttre404/lastxwave/data/lyrics/LocalLyricsParserAndEditor.kt",
            "src/main/java/com/specttre404/lastxwave/ui/common/SwipeableTrackRow.kt",
            "src/main/java/com/specttre404/lastxwave/ui/player/LyricsView.kt",
            "src/main/java/com/specttre404/lastxwave/ui/player/PlayerQueueSheet.kt",
        )
        val hdrRegex = Regex("""\bHDR\b""")
        touchedFiles.forEach { path ->
            val text = projectFile(path).readText()
            forbiddenTokens.forEach { bad ->
                assertFalse("Forbidden token '$bad' in $path", text.contains(bad, ignoreCase = true))
            }
            assertFalse("Standalone HDR token found in $path", hdrRegex.containsMatchIn(text))
        }
    }
}
