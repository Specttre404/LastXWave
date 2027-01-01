package com.specttre404.lastxwave

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import com.specttre404.lastxwave.di.DatabaseModule
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.sql.DriverManager
import java.sql.PreparedStatement

class DatabaseMigrationTest {

    @Test
    fun testDatabaseModuleActualMigrationsV10ToV14() = runBlocking {
        val dbFile = File.createTempFile("test_real_migration_", ".db")
        dbFile.deleteOnExit()

        Class.forName("org.sqlite.JDBC")
        val jdbcConn = DriverManager.getConnection("jdbc:sqlite:${dbFile.path}")

        try {
            // Seed v10 Schema with legacy isQobuz and duplicate rows
            jdbcConn.createStatement().use { stmt ->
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
                        isQobuz INTEGER NOT NULL,
                        hasLyrics INTEGER NOT NULL,
                        syncedLyrics TEXT,
                        plainLyrics TEXT,
                        lrcFilePath TEXT,
                        downloadedAtMillis INTEGER NOT NULL
                    )
                """.trimIndent())

                // Insert duplicate rows to test deduplication
                stmt.execute("""
                    INSERT INTO downloaded_tracks (
                        id, title, artist, album, filePath, fileSizeBytes, formatBadge,
                        durationMs, isQobuz, hasLyrics, downloadedAtMillis
                    ) VALUES (
                        1, 'Test Track', 'Test Artist', 'Album 1', '/storage/test1.flac',
                        1000, 'FLAC', 200000, 1, 0, 1700000000000
                    )
                """.trimIndent())

                stmt.execute("""
                    INSERT INTO downloaded_tracks (
                        id, title, artist, album, filePath, fileSizeBytes, formatBadge,
                        durationMs, isQobuz, hasLyrics, downloadedAtMillis
                    ) VALUES (
                        2, 'Test Track', 'Test Artist', 'Album 2', '/storage/test2.flac',
                        2000, 'FLAC', 200000, 1, 0, 1700000001000
                    )
                """.trimIndent())

                stmt.execute("""
                    CREATE TABLE IF NOT EXISTS saved_playlists (
                        id INTEGER NOT NULL,
                        title TEXT NOT NULL,
                        subtitle TEXT NOT NULL,
                        mode TEXT NOT NULL,
                        tracksJson TEXT NOT NULL,
                        createdAtMillis INTEGER NOT NULL,
                        PRIMARY KEY(id)
                    )
                """.trimIndent())

                stmt.execute("""
                    INSERT INTO saved_playlists (id, title, subtitle, mode, tracksJson, createdAtMillis)
                    VALUES (1, 'Favorites', 'My Tracks', 'MANUAL', '[]', 1700000000000)
                """.trimIndent())
            }

            val adapterConnection = JdbcSQLiteAdapterConnection(jdbcConn)

            // Execute DatabaseModule's actual Migration objects sequentially
            DatabaseModule.migration10To11.migrate(adapterConnection)
            DatabaseModule.migration11To12.migrate(adapterConnection)
            DatabaseModule.migration12To13.migrate(adapterConnection)
            DatabaseModule.migration13To14.migrate(adapterConnection)

            // Assert deduplicated downloaded_tracks (kept MAX(id) = 2) and isQobuz -> isLossless mapping
            jdbcConn.prepareStatement("SELECT id, title, artist, trackKey, isLossless FROM downloaded_tracks").use { pstmt ->
                val rs = pstmt.executeQuery()
                assertTrue("Deduplicated track row should exist", rs.next())
                assertEquals(2, rs.getInt("id"))
                assertEquals("Test Track", rs.getString("title"))
                assertEquals("test artist_test track", rs.getString("trackKey"))
                assertEquals(1, rs.getInt("isLossless"))
                assertFalse("Only one deduplicated row should remain", rs.next())
            }

            // Assert saved_playlists repaired with customCoverUri, isPinned, discoverSignature columns
            jdbcConn.prepareStatement("SELECT id, title, customCoverUri, isPinned FROM saved_playlists WHERE id = 1").use { pstmt ->
                val rs = pstmt.executeQuery()
                assertTrue("Saved playlist row should survive migration", rs.next())
                assertEquals("Favorites", rs.getString("title"))
                assertEquals(0, rs.getInt("isPinned"))
            }

            // Assert new tables created
            jdbcConn.prepareStatement("PRAGMA table_info(song_play_stats)").use { pstmt ->
                assertTrue("song_play_stats table must exist", pstmt.executeQuery().next())
            }

            jdbcConn.prepareStatement("PRAGMA table_info(track_audio_presets)").use { pstmt ->
                assertTrue("track_audio_presets table must exist", pstmt.executeQuery().next())
            }

        } finally {
            jdbcConn.close()
        }
    }

    private class JdbcSQLiteAdapterConnection(private val conn: java.sql.Connection) : SQLiteConnection {
        override fun prepare(sql: String): SQLiteStatement {
            val stmt = conn.prepareStatement(sql)
            return JdbcSQLiteAdapterStatement(stmt)
        }

        override fun close() {
            // Managed by test
        }
    }

    private class JdbcSQLiteAdapterStatement(private val stmt: PreparedStatement) : SQLiteStatement {
        private var resultSet: java.sql.ResultSet? = null

        override fun step(): Boolean {
            if (resultSet == null) {
                resultSet = if (stmt.execute()) stmt.resultSet else null
            }
            return resultSet?.next() ?: false
        }

        override fun getText(index: Int): String {
            return resultSet?.getString(index + 1).orEmpty()
        }

        override fun getLong(index: Int): Long {
            return resultSet?.getLong(index + 1) ?: 0L
        }

        override fun getColumnCount(): Int {
            return resultSet?.metaData?.columnCount ?: 0
        }

        override fun getColumnType(index: Int): Int {
            return resultSet?.metaData?.getColumnType(index + 1) ?: 0
        }

        override fun close() {
            val _ = runCatching { resultSet?.close() }
            val _ = runCatching { stmt.close() }
        }

        override fun bindText(index: Int, value: String) {
            stmt.setString(index, value)
        }

        override fun bindLong(index: Int, value: Long) {
            stmt.setLong(index, value)
        }

        override fun bindDouble(index: Int, value: Double) {
            stmt.setDouble(index, value)
        }

        override fun bindBlob(index: Int, value: ByteArray) {
            stmt.setBytes(index, value)
        }

        override fun bindNull(index: Int) {
            stmt.setNull(index, java.sql.Types.NULL)
        }

        override fun clearBindings() {
            stmt.clearParameters()
        }

        override fun getBlob(index: Int): ByteArray {
            return resultSet?.getBytes(index + 1) ?: ByteArray(0)
        }

        override fun getDouble(index: Int): Double {
            return resultSet?.getDouble(index + 1) ?: 0.0
        }

        override fun isNull(index: Int): Boolean {
            return resultSet?.getObject(index + 1) == null
        }

        override fun reset() {
            resultSet?.close()
            resultSet = null
        }

        override fun getColumnName(index: Int): String {
            return resultSet?.metaData?.getColumnName(index + 1).orEmpty()
        }
    }
}
