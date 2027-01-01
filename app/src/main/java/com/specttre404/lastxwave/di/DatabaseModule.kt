package com.specttre404.lastxwave.di

import android.content.Context
import androidx.room3.Room
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import com.specttre404.lastxwave.data.local.db.AppDatabase
import com.specttre404.lastxwave.data.local.db.ArtworkCacheDao
import com.specttre404.lastxwave.data.local.db.DownloadedTrackDao
import com.specttre404.lastxwave.data.local.db.RecommendationExclusionDao
import com.specttre404.lastxwave.data.local.db.SavedPlaylistDao
import com.specttre404.lastxwave.data.local.db.SongPlayStatsDao
import com.specttre404.lastxwave.data.local.db.TrackAudioPresetDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    private val migration4To5 = object : Migration(4, 5) {
        override suspend fun migrate(connection: SQLiteConnection) {
            connection.execSQL("ALTER TABLE saved_playlists ADD COLUMN customCoverUri TEXT")
        }
    }

    private val migration5To6 = object : Migration(5, 6) {
        override suspend fun migrate(connection: SQLiteConnection) = Unit
    }

    private val migration6To7 = object : Migration(6, 7) {
        override suspend fun migrate(connection: SQLiteConnection) {
            connection.execSQL(
                "ALTER TABLE saved_playlists ADD COLUMN isPinned INTEGER NOT NULL DEFAULT 0",
            )
        }
    }

    private val migration7To8 = object : Migration(7, 8) {
        override suspend fun migrate(connection: SQLiteConnection) {
            connection.execSQL(
                """CREATE TABLE IF NOT EXISTS downloaded_tracks (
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
                )""".trimIndent(),
            )
        }
    }

    /** Removes the old automatic Discovery history and starts a clean,
     * explicit-only "Don't recommend again" exclusion list. */
    private val migration8To9 = object : Migration(8, 9) {
        override suspend fun migrate(connection: SQLiteConnection) {
            connection.execSQL("DROP TABLE IF EXISTS seen_tracks")
            connection.execSQL(
                """CREATE TABLE saved_playlists_without_completion (
                    id INTEGER NOT NULL,
                    title TEXT NOT NULL,
                    subtitle TEXT NOT NULL,
                    mode TEXT NOT NULL,
                    tracksJson TEXT NOT NULL,
                    createdAtMillis INTEGER NOT NULL,
                    discoverSignature TEXT,
                    customCoverUri TEXT,
                    isPinned INTEGER NOT NULL,
                    PRIMARY KEY(id)
                )""".trimIndent(),
            )
            connection.execSQL(
                """INSERT INTO saved_playlists_without_completion
                    (id, title, subtitle, mode, tracksJson, createdAtMillis,
                     discoverSignature, customCoverUri, isPinned)
                    SELECT id, title, subtitle, mode, tracksJson, createdAtMillis,
                           discoverSignature, customCoverUri, isPinned
                    FROM saved_playlists""".trimIndent(),
            )
            connection.execSQL("DROP TABLE saved_playlists")
            connection.execSQL(
                "ALTER TABLE saved_playlists_without_completion RENAME TO saved_playlists",
            )
            connection.execSQL(
                """CREATE TABLE IF NOT EXISTS recommendation_exclusions (
                    trackKey TEXT NOT NULL,
                    excludedAtMillis INTEGER NOT NULL,
                    PRIMARY KEY(trackKey)
                )""".trimIndent(),
            )
        }
    }

    /** Adds display metadata so exclusions can be managed individually. */
    private val migration9To10 = object : Migration(9, 10) {
        override suspend fun migrate(connection: SQLiteConnection) {
            connection.execSQL(
                "ALTER TABLE recommendation_exclusions ADD COLUMN trackName TEXT NOT NULL DEFAULT ''",
            )
            connection.execSQL(
                "ALTER TABLE recommendation_exclusions ADD COLUMN artistName TEXT NOT NULL DEFAULT ''",
            )
        }
    }

    private fun queryPRAGMATableInfoColumns(connection: SQLiteConnection, tableName: String): Set<String> {
        val columns = mutableSetOf<String>()
        connection.prepare("PRAGMA table_info($tableName)").use { stmt ->
            while (stmt.step()) {
                columns.add(stmt.getText(1))
            }
        }
        return columns
    }

    private suspend fun migrateDownloadedTracksToLosslessAndUniqueKey(connection: SQLiteConnection) {
        val existingColumns = queryPRAGMATableInfoColumns(connection, "downloaded_tracks")
        if (existingColumns.isEmpty()) return

        connection.execSQL(
            """CREATE TABLE IF NOT EXISTS downloaded_tracks_v12 (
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
            )""".trimIndent(),
        )

        val hasLossless = existingColumns.contains("isLossless")
        val hasQobuz = existingColumns.contains("isQobuz")
        val hasTrackKey = existingColumns.contains("trackKey")

        val losslessExpr = when {
            hasLossless -> "isLossless"
            hasQobuz -> "isQobuz"
            else -> "0"
        }
        val trackKeyExpr = when {
            hasTrackKey -> "COALESCE(NULLIF(trackKey, ''), LOWER(TRIM(artist)) || '_' || LOWER(TRIM(title)))"
            else -> "LOWER(TRIM(artist)) || '_' || LOWER(TRIM(title))"
        }

        connection.execSQL(
            """INSERT OR REPLACE INTO downloaded_tracks_v12 (
                id, trackKey, title, artist, album, artworkUrl, filePath, mediaStoreUri,
                fileSizeBytes, formatBadge, durationMs, bitrateKbps, isLossless,
                hasLyrics, syncedLyrics, plainLyrics, lrcFilePath, downloadedAtMillis
            ) SELECT
                id, $trackKeyExpr, title, artist, album, artworkUrl, filePath, mediaStoreUri,
                fileSizeBytes, formatBadge, durationMs, bitrateKbps, $losslessExpr,
                hasLyrics, syncedLyrics, plainLyrics, lrcFilePath, downloadedAtMillis
            FROM downloaded_tracks""".trimIndent(),
        )

        connection.execSQL(
            """DELETE FROM downloaded_tracks_v12
                WHERE id NOT IN (
                    SELECT MAX(id) FROM downloaded_tracks_v12 GROUP BY trackKey
                )""".trimIndent(),
        )

        connection.execSQL("DROP TABLE downloaded_tracks")
        connection.execSQL("ALTER TABLE downloaded_tracks_v12 RENAME TO downloaded_tracks")
        connection.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_downloaded_tracks_trackKey ON downloaded_tracks(trackKey)")
    }

    private suspend fun verifyAndRepairSavedPlaylists(connection: SQLiteConnection) {
        val columns = queryPRAGMATableInfoColumns(connection, "saved_playlists")
        if (columns.isEmpty()) {
            connection.execSQL(
                """CREATE TABLE IF NOT EXISTS saved_playlists (
                    id INTEGER NOT NULL,
                    title TEXT NOT NULL,
                    subtitle TEXT NOT NULL,
                    mode TEXT NOT NULL,
                    tracksJson TEXT NOT NULL,
                    createdAtMillis INTEGER NOT NULL,
                    discoverSignature TEXT,
                    customCoverUri TEXT,
                    isPinned INTEGER NOT NULL DEFAULT 0,
                    PRIMARY KEY(id)
                )""".trimIndent(),
            )
            return
        }
        if (!columns.contains("customCoverUri")) {
            connection.execSQL("ALTER TABLE saved_playlists ADD COLUMN customCoverUri TEXT")
        }
        if (!columns.contains("isPinned")) {
            connection.execSQL("ALTER TABLE saved_playlists ADD COLUMN isPinned INTEGER NOT NULL DEFAULT 0")
        }
        if (!columns.contains("discoverSignature")) {
            connection.execSQL("ALTER TABLE saved_playlists ADD COLUMN discoverSignature TEXT")
        }
    }

    internal val migration10To11 = object : Migration(10, 11) {
        override suspend fun migrate(connection: SQLiteConnection) {
            migrateDownloadedTracksToLosslessAndUniqueKey(connection)
            verifyAndRepairSavedPlaylists(connection)
        }
    }

    internal val migration11To12 = object : Migration(11, 12) {
        override suspend fun migrate(connection: SQLiteConnection) {
            migrateDownloadedTracksToLosslessAndUniqueKey(connection)
            verifyAndRepairSavedPlaylists(connection)
        }
    }

    internal val migration12To13 = object : Migration(12, 13) {
        override suspend fun migrate(connection: SQLiteConnection) {
            connection.execSQL(
                """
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
                """.trimIndent(),
            )
        }
    }

    internal val migration13To14 = object : Migration(13, 14) {
        override suspend fun migrate(connection: SQLiteConnection) {
            connection.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `track_audio_presets` (
                    `trackKey` TEXT NOT NULL PRIMARY KEY,
                    `speed` REAL NOT NULL DEFAULT 1.0,
                    `pitchSemitones` REAL NOT NULL DEFAULT 0.0,
                    `volumeTrim` REAL NOT NULL DEFAULT 1.0,
                    `eqPresetId` TEXT,
                    `mbcPresetId` TEXT,
                    `updatedAtMillis` INTEGER NOT NULL DEFAULT 0
                )
                """.trimIndent(),
            )
        }
    }

    /**
     * Post-update self-heal: inspects the SQLite magic header on an existing database file
     * and quarantines any truncated/corrupt binary to `*.corrupt.bak` so Room cleanly
     * recreates instead of entering a permanent startup crash loop.
     */
    internal fun quarantineIfCorruptDb(context: Context, dbName: String): Boolean {
        val dbFile = context.getDatabasePath(dbName)
        if (!dbFile.exists() || dbFile.length() < 16L) return false
        val header = ByteArray(16)
        val read = runCatching {
            dbFile.inputStream().use { it.read(header) }
        }.getOrDefault(0)
        val magic = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)
        val valid = read == 16 && header.contentEquals(magic)
        if (valid) return false
        return runCatching {
            val backup = java.io.File(dbFile.parentFile, "$dbName.corrupt.bak")
            if (backup.exists()) backup.delete()
            val moved = dbFile.renameTo(backup)
            val wal = java.io.File(dbFile.parentFile, "$dbName-wal")
            val shm = java.io.File(dbFile.parentFile, "$dbName-shm")
            if (wal.exists()) wal.delete()
            if (shm.exists()) shm.delete()
            moved
        }.getOrDefault(false)
    }

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        quarantineIfCorruptDb(context, "lastwave.db")
        return Room.databaseBuilder(context, AppDatabase::class.java, "lastwave.db")
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(kotlinx.coroutines.Dispatchers.IO)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
            .addMigrations(
                migration4To5,
                migration5To6,
                migration6To7,
                migration7To8,
                migration8To9,
                migration9To10,
                migration10To11,
                migration11To12,
                migration12To13,
                migration13To14,
            )
            .build()
    }

    @Provides
    @Singleton
    fun provideArtworkCacheDao(database: AppDatabase): ArtworkCacheDao = database.artworkCacheDao()

    @Provides
    @Singleton
    fun provideRecommendationExclusionDao(database: AppDatabase): RecommendationExclusionDao =
        database.recommendationExclusionDao()

    @Provides
    @Singleton
    fun provideSavedPlaylistDao(database: AppDatabase): SavedPlaylistDao = database.savedPlaylistDao()

    @Provides
    @Singleton
    fun provideDownloadedTrackDao(database: AppDatabase): DownloadedTrackDao =
        database.downloadedTrackDao()

    @Provides
    @Singleton
    fun provideSongPlayStatsDao(database: AppDatabase): SongPlayStatsDao =
        database.songPlayStatsDao()

    @Provides
    @Singleton
    fun provideTrackAudioPresetDao(database: AppDatabase): TrackAudioPresetDao =
        database.trackAudioPresetDao()
}
