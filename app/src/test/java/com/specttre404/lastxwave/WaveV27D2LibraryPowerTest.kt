package com.specttre404.lastxwave

import com.specttre404.lastxwave.data.local.AutoBackupScheduler
import com.specttre404.lastxwave.data.local.LibraryOrganizationHelpers
import com.specttre404.lastxwave.data.local.LocalAudioTrack
import com.specttre404.lastxwave.data.local.LocalMediaScanner
import com.specttre404.lastxwave.navigation.DeepLinkRouter
import com.specttre404.lastxwave.navigation.DeepLinkTarget
import com.specttre404.lastxwave.ui.common.validateTagEdit
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveV27D2LibraryPowerTest {

    private fun projectFile(relativePath: String): File {
        val candidates = listOf(File(relativePath), File("app/$relativePath"))
        return candidates.firstOrNull { it.exists() } ?: File(relativePath)
    }

    @Test
    fun testLocalMediaScannerFiltersShortClipsWhitelistBlacklistAndGroupsFolders() {
        val sample = listOf(
            LocalAudioTrack(1L, "Short Ping", "Sys", "", 12_000L, "Music/HiRes", "content://1", "/m/1.flac", "audio/flac", 100L),
            LocalAudioTrack(2L, "Hi-Res Jam", "Artist A", "Alb", 185_000L, "Music/HiRes", "content://2", "/m/2.flac", "audio/flac", 2_000L),
            LocalAudioTrack(3L, "Voice Note", "Me", "", 95_000L, "Recordings/Calls", "content://3", "/m/3.m4a", "audio/mp4", 500L),
            LocalAudioTrack(4L, "WhatsApp Bop", "Friend", "", 60_000L, "WhatsApp Audio", "content://4", "/m/4.opus", "audio/opus", 400L),
            LocalAudioTrack(5L, "Night Drive", "Artist B", "EP", 210_000L, "Downloads/FLAC", "content://5", "/m/5.flac", "audio/flac", 3_000L),
        )

        val defaultFiltered = LocalMediaScanner.filterScannedTracks(
            tracks = sample,
            folderWhitelist = emptySet(),
            folderBlacklist = LocalMediaScanner.DEFAULT_BLACKLIST_FOLDERS,
            ignoreShortClipsSec = 30,
        )
        assertEquals(listOf(2L, 5L), defaultFiltered.map { it.id })

        val whitelisted = LocalMediaScanner.filterScannedTracks(
            tracks = sample,
            folderWhitelist = setOf("Music/HiRes"),
            folderBlacklist = emptySet(),
            ignoreShortClipsSec = 0,
        )
        assertEquals(listOf(1L, 2L), whitelisted.map { it.id })

        val grouped = LocalMediaScanner.groupTracksByFolder(defaultFiltered)
        assertEquals(setOf("Downloads/FLAC", "Music/HiRes"), grouped.keys)
        assertEquals(1, grouped["Music/HiRes"]?.size)
    }

    @Test
    fun testTagEditorValidationAcceptsCleanAndRejectsBadInputs() {
        assertTrue(validateTagEdit("Midnight Glass", "Synth Crew", "2026").isValid)
        assertEquals(2026, validateTagEdit("Midnight Glass", "Synth Crew", "2026").parsedYear)
        assertTrue(validateTagEdit("Midnight Glass", "Synth Crew", "").isValid)
        assertNull(validateTagEdit("Midnight Glass", "Synth Crew", "").parsedYear)

        assertFalse(validateTagEdit("   ", "Synth Crew", "2026").isValid)
        assertFalse(validateTagEdit("Midnight Glass", "", "2026").isValid)
        assertFalse(validateTagEdit("Midnight Glass", "Synth Crew", "20a6").isValid)
        assertFalse(validateTagEdit("Midnight Glass", "Synth Crew", "99").isValid)
    }

    @Test
    fun testDeepLinkRouterParsesAndStripsTrackingParams() {
        assertEquals(
            DeepLinkTarget.PlayVideo("dQw4w9WgXcQ"),
            DeepLinkRouter.parseIncomingUri("https://music.youtube.com/watch?v=dQw4w9WgXcQ&si=abc"),
        )
        assertEquals(
            DeepLinkTarget.PlayVideo("dQw4w9WgXcQ"),
            DeepLinkRouter.parseIncomingUri("https://youtu.be/dQw4w9WgXcQ?feature=shared"),
        )
        assertEquals(
            DeepLinkTarget.OpenPlaylist("PL123"),
            DeepLinkRouter.parseIncomingUri("https://music.youtube.com/playlist?list=PL123&utm_source=x"),
        )
        val spotify = DeepLinkRouter.parseIncomingUri("https://open.spotify.com/track/xyz?si=secret")
        assertTrue(spotify is DeepLinkTarget.ImportExternalUrl)
        assertFalse((spotify as DeepLinkTarget.ImportExternalUrl).url.contains("si="))

        assertTrue(DeepLinkRouter.parseIncomingUri("content://media/external/audio/1") is DeepLinkTarget.OpenLocalAudio)
        assertTrue(DeepLinkRouter.parseIncomingUri("file:///storage/emulated/0/Music/mix.m3u8") is DeepLinkTarget.ImportPlaylistFile)
        assertNull(DeepLinkRouter.parseIncomingUri(""))
        assertNull(DeepLinkRouter.parseIncomingUri("https://example.com/nope"))
    }

    @Test
    fun testPinnedCratesCapAndShelfReordering() {
        var pinned = emptyList<String>()
        listOf("c1", "c2", "c3", "c4").forEach { id ->
            pinned = LibraryOrganizationHelpers.togglePinnedCrate(pinned, id, maxPinned = 4)
        }
        assertEquals(listOf("c1", "c2", "c3", "c4"), pinned)

        // Adding a 5th crate drops oldest to maintain strict cap of 4
        pinned = LibraryOrganizationHelpers.togglePinnedCrate(pinned, "c5", maxPinned = 4)
        assertEquals(listOf("c2", "c3", "c4", "c5"), pinned)

        // Toggling existing unpins cleanly
        pinned = LibraryOrganizationHelpers.togglePinnedCrate(pinned, "c3", maxPinned = 4)
        assertEquals(listOf("c2", "c4", "c5"), pinned)

        // Shelf reordering + bounds safety
        val shelves = listOf("hero", "quick_picks", "albums", "friends")
        assertEquals(
            listOf("hero", "albums", "quick_picks", "friends"),
            LibraryOrganizationHelpers.reorderSections(shelves, 2, 1),
        )
        assertEquals(shelves, LibraryOrganizationHelpers.reorderSections(shelves, -1, 2))
        assertEquals(shelves, LibraryOrganizationHelpers.reorderSections(shelves, 0, 99))
    }

    @Test
    fun testAutoBackupSchedulerDueCheckAndPruneOldest() {
        val dayMs = 24L * 60L * 60L * 1_000L
        val now = 100L * dayMs
        assertTrue(AutoBackupScheduler.isBackupDue(nowMs = now, lastBackupMs = 0L))
        assertFalse(AutoBackupScheduler.isBackupDue(nowMs = now, lastBackupMs = now - 6L * dayMs))
        assertTrue(AutoBackupScheduler.isBackupDue(nowMs = now, lastBackupMs = now - 7L * dayMs))

        val files = listOf("b1.json", "b2.json", "b3.json", "b4.json", "b5.json", "b6.json", "b7.json")
        assertEquals(listOf("b1.json", "b2.json"), AutoBackupScheduler.selectBackupsToPrune(files, maxKeep = 5))
        assertTrue(AutoBackupScheduler.selectBackupsToPrune(files.take(5), maxKeep = 5).isEmpty())
    }

    @Test
    fun testWiringAndAlgoSpeakZeroForbiddenTokenPolicy() {
        val manifest = projectFile("src/main/AndroidManifest.xml").readText()
        assertTrue(manifest.contains("audio/x-mpegurl"))
        assertTrue(manifest.contains("android:mimeType=\"audio/*\""))

        val newFiles = listOf(
            "src/main/java/com/specttre404/lastxwave/data/local/LocalMediaScanner.kt",
            "src/main/java/com/specttre404/lastxwave/data/local/AutoBackupScheduler.kt",
            "src/main/java/com/specttre404/lastxwave/data/local/LibraryOrganizationHelpers.kt",
            "src/main/java/com/specttre404/lastxwave/navigation/DeepLinkRouter.kt",
            "src/main/java/com/specttre404/lastxwave/ui/common/TagEditorSheet.kt",
            "src/main/java/com/specttre404/lastxwave/ui/common/MultiSelectActionBar.kt",
        )
        val hdrRegex = Regex("""\bHDR\b""")
        newFiles.forEach { rel ->
            val content = projectFile(rel).readText()
            assertFalse("Forbidden AIGC token in $rel", content.contains("AIGC", ignoreCase = true))
            assertFalse("Forbidden Generative AI token in $rel", content.contains("Generative AI", ignoreCase = true))
            assertFalse("Standalone HDR token in $rel", hdrRegex.containsMatchIn(content))
            assertFalse("Standard English toggle leaked in $rel", content.contains("useAlgoSpeak"))
        }
    }
}
