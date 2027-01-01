package com.specttre404.lastxwave.data.local

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class LocalAudioTrack(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val folderPath: String,
    val contentUri: String,
    val filePath: String,
    val mimeType: String,
    val sizeBytes: Long,
)

/**
 * Offline MediaStore audio scanner with pure whitelist/blacklist folder &
 * short-clip duration filtering plus folder grouping for the Device Vault browser.
 */
object LocalMediaScanner {

    val SUPPORTED_EXTENSIONS = setOf("flac", "mp3", "opus", "m4a", "ogg", "wav")
    val DEFAULT_BLACKLIST_FOLDERS = setOf("Recordings", "WhatsApp Audio", "Ringtones", "Alarms", "Notifications")

    fun filterScannedTracks(
        tracks: List<LocalAudioTrack>,
        folderWhitelist: Set<String> = emptySet(),
        folderBlacklist: Set<String> = emptySet(),
        ignoreShortClipsSec: Int = 30,
    ): List<LocalAudioTrack> {
        val minDurationMs = (ignoreShortClipsSec.coerceAtLeast(0)) * 1_000L
        val normWhite = folderWhitelist.map { it.trim().trim('/').lowercase() }.filter { it.isNotEmpty() }.toSet()
        val normBlack = folderBlacklist.map { it.trim().trim('/').lowercase() }.filter { it.isNotEmpty() }.toSet()

        return tracks.filter { track ->
            if (minDurationMs > 0L && track.durationMs < minDurationMs) return@filter false
            val folderNorm = track.folderPath.trim().trim('/').lowercase()
            if (normBlack.any { blocked -> folderNorm == blocked || folderNorm.contains(blocked) }) {
                return@filter false
            }
            if (normWhite.isNotEmpty() && normWhite.none { allowed -> folderNorm == allowed || folderNorm.startsWith("$allowed/") || folderNorm.contains(allowed) }) {
                return@filter false
            }
            true
        }
    }

    fun groupTracksByFolder(tracks: List<LocalAudioTrack>): Map<String, List<LocalAudioTrack>> =
        tracks
            .groupBy { it.folderPath.ifBlank { "Device Music" } }
            .toSortedMap(String.CASE_INSENSITIVE_ORDER)

    suspend fun scanDeviceAudio(
        context: Context,
        folderWhitelist: Set<String> = emptySet(),
        folderBlacklist: Set<String> = DEFAULT_BLACKLIST_FOLDERS,
        ignoreShortClipsSec: Int = 30,
    ): List<LocalAudioTrack> = withContext(Dispatchers.IO) {
        val results = ArrayList<LocalAudioTrack>()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.RELATIVE_PATH,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.SIZE,
        )
        runCatching {
            context.contentResolver.query(
                collection,
                projection,
                "${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.DURATION} > 0",
                null,
                "${MediaStore.Audio.Media.DATE_ADDED} DESC",
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val relCol = cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                val mimeCol = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
                val sizeCol = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val path = if (dataCol >= 0) cursor.getString(dataCol).orEmpty() else ""
                    val relFolder = if (relCol >= 0) cursor.getString(relCol).orEmpty().trimEnd('/') else ""
                    val folder = relFolder.ifBlank {
                        path.substringBeforeLast('/', "").substringAfterLast('/', "Device Music")
                    }
                    val ext = path.substringAfterLast('.', "").lowercase()
                    val mime = if (mimeCol >= 0) cursor.getString(mimeCol).orEmpty() else ""
                    if (ext.isNotEmpty() && ext !in SUPPORTED_EXTENSIONS && !mime.startsWith("audio/")) continue
                    val uri = ContentUris.withAppendedId(collection, id).toString()
                    results.add(
                        LocalAudioTrack(
                            id = id,
                            title = cursor.getString(titleCol).orEmpty().ifBlank { "Untitled Track" },
                            artist = cursor.getString(artistCol).orEmpty().ifBlank { "Unknown Artist" },
                            album = cursor.getString(albumCol).orEmpty(),
                            durationMs = cursor.getLong(durCol).coerceAtLeast(0L),
                            folderPath = folder,
                            contentUri = uri,
                            filePath = path,
                            mimeType = mime,
                            sizeBytes = if (sizeCol >= 0) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L,
                        ),
                    )
                }
            }
        }
        filterScannedTracks(results, folderWhitelist, folderBlacklist, ignoreShortClipsSec)
    }
}
