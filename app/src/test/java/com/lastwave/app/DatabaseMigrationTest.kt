package com.lastwave.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.sql.DriverManager

class DatabaseMigrationTest {

    @Test
    fun testDatabaseSchemaMigrationV10ToV14() {
        val dbFile = File.createTempFile("test_migration_", ".db")
        dbFile.deleteOnExit()

        Class.forName("org.sqlite.JDBC")
        DriverManager.getConnection("jdbc:sqlite:${dbFile.path}").use { conn ->
            conn.createStatement().use { stmt ->
                // Seed v10 Schema
                stmt.execute("""
                    CREATE TABLE IF NOT EXISTS recommendation_exclusions (
                        trackKey TEXT NOT NULL,
                        excludedAtMillis INTEGER NOT NULL,
                        trackName TEXT NOT NULL DEFAULT '',
                        artistName TEXT NOT NULL DEFAULT '',
                        PRIMARY KEY(trackKey)
                    )
                """.trimIndent())

                stmt.execute("""
                    CREATE TABLE IF NOT EXISTS downloaded_tracks (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        artist TEXT NOT NULL,
                        album TEXT NOT NULL,
                        artworkUrl TEXT,
                        filePath TEXT NOT NULL,
                        mediaStoreUri TEXT,
                        fileSizeBytes INTEGER NOT NULL,
                        formatBadge TEXT NOT NULL,
                        durationMs INTEGER NOT NULL,
                        bitrateKbps INTEGER,
                        isLossless INTEGER NOT NULL,
                        hasLyrics INTEGER NOT NULL,
                        syncedLyrics TEXT,
                        plainLyrics TEXT,
                        lrcFilePath TEXT,
                        downloadedAtMillis INTEGER NOT NULL
                    )
                """.trimIndent())

                stmt.execute("""
                    INSERT INTO downloaded_tracks (
                        id, title, artist, album, filePath, fileSizeBytes, formatBadge,
                        durationMs, isLossless, hasLyrics, downloadedAtMillis
                    ) VALUES (
                        1, 'Test Song', 'Test Artist', 'Test Album', '/storage/test.flac',
                        1024576, 'FLAC', 210000, 1, 0, 1700000000000
                    )
                """.trimIndent())

                // Migrations 10 -> 14
                stmt.execute("""
                    CREATE TABLE IF NOT EXISTS downloaded_tracks_v12 (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        trackKey TEXT NOT NULL DEFAULT '',
                        title TEXT NOT NULL,
                        artist TEXT NOT NULL,
                        album TEXT NOT NULL DEFAULT '',
                        artworkUrl TEXT,
                        filePath TEXT NOT NULL,
                        mediaStoreUri TEXT,
                        fileSizeBytes INTEGER NOT NULL DEFAULT 0,
                        formatBadge TEXT NOT NULL DEFAULT 'AUDIO',
                        durationMs INTEGER NOT NULL DEFAULT 0,
                        bitrateKbps INTEGER,
                        isLossless INTEGER NOT NULL DEFAULT 0,
                        hasLyrics INTEGER NOT NULL DEFAULT 0,
                        syncedLyrics TEXT,
                        plainLyrics TEXT,
                        lrcFilePath TEXT,
                        downloadedAtMillis INTEGER NOT NULL DEFAULT 0
                    )
                """.trimIndent())

                stmt.execute("""
                    INSERT OR REPLACE INTO downloaded_tracks_v12 (
                        id, trackKey, title, artist, album, artworkUrl, filePath, mediaStoreUri,
                        fileSizeBytes, formatBadge, durationMs, bitrateKbps, isLossless,
                        hasLyrics, syncedLyrics, plainLyrics, lrcFilePath, downloadedAtMillis
                    ) SELECT
                        id, LOWER(TRIM(artist)) || '_' || LOWER(TRIM(title)), title, artist, album, artworkUrl, filePath, mediaStoreUri,
                        fileSizeBytes, formatBadge, durationMs, bitrateKbps, isLossless,
                        hasLyrics, syncedLyrics, plainLyrics, lrcFilePath, downloadedAtMillis
                    FROM downloaded_tracks
                """.trimIndent())

                stmt.execute("DROP TABLE downloaded_tracks")
                stmt.execute("ALTER TABLE downloaded_tracks_v12 RENAME TO downloaded_tracks")
                stmt.execute("CREATE UNIQUE INDEX IF NOT EXISTS index_downloaded_tracks_trackKey ON downloaded_tracks(trackKey)")

                // 12 -> 13: song_play_stats
                stmt.execute("""
                    CREATE TABLE IF NOT EXISTS `song_play_stats` (
                        `trackKey` TEXT NOT NULL PRIMARY KEY,
                        `title` TEXT NOT NULL DEFAULT '',
                        `artist` TEXT NOT NULL DEFAULT '',
                        `videoId` TEXT,
                        `artworkUrl` TEXT,
                        `totalPlayTimeMs` INTEGER NOT NULL DEFAULT 0,
                        `playCount` INTEGER NOT NULL DEFAULT 0,
                        `skipCount` INTEGER NOT NULL DEFAULT 0,
                        `lastPlayedAtMillis` INTEGER NOT NULL DEFAULT 0
                    )
                """.trimIndent())

                // 13 -> 14: track_audio_presets
                stmt.execute("""
                    CREATE TABLE IF NOT EXISTS `track_audio_presets` (
                        `trackKey` TEXT NOT NULL PRIMARY KEY,
                        `speed` REAL NOT NULL DEFAULT 1.0,
                        `pitchSemitones` REAL NOT NULL DEFAULT 0.0,
                        `volumeTrim` REAL NOT NULL DEFAULT 1.0,
                        `eqPresetId` TEXT,
                        `mbcPresetId` TEXT,
                        `updatedAtMillis` INTEGER NOT NULL DEFAULT 0
                    )
                """.trimIndent())
            }

            // Verify Seed Row Survived Migration
            conn.prepareStatement("SELECT title, artist, trackKey, isLossless FROM downloaded_tracks WHERE id = 1").use { pstmt ->
                val rs = pstmt.executeQuery()
                assertTrue("Migrated track row should exist", rs.next())
                assertEquals("Test Song", rs.getString(1))
                assertEquals("Test Artist", rs.getString(2))
                assertEquals("test artist_test song", rs.getString(3))
                assertEquals(1L, rs.getLong(4))
            }

            // Verify New Tables Exist
            conn.prepareStatement("PRAGMA table_info(song_play_stats)").use { pstmt ->
                val rs = pstmt.executeQuery()
                assertTrue("song_play_stats table must exist", rs.next())
            }

            conn.prepareStatement("PRAGMA table_info(track_audio_presets)").use { pstmt ->
                val rs = pstmt.executeQuery()
                assertTrue("track_audio_presets table must exist", rs.next())
            }
        }
    }
}
