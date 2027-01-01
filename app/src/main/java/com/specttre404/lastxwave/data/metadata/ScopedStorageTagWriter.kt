package com.specttre404.lastxwave.data.metadata

import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object ScopedStorageTagWriter {

    fun writeTagsToFile(
        file: File,
        title: String? = null,
        artist: String? = null,
        album: String? = null,
        syncedLyrics: String? = null,
        extension: String? = null,
    ): Boolean {
        if (!file.exists() || file.length() <= 0L) return false
        return try {
            val ext = extension?.removePrefix(".")?.takeIf { it.isNotBlank() }
            val currentExt = file.extension.lowercase()
            val targetFile = if (ext != null && currentExt != ext) {
                val tempWorkFile = File(file.parentFile, "${file.nameWithoutExtension}_tag_work.$ext")
                runCatching { file.copyTo(tempWorkFile, overwrite = true) }.getOrNull() ?: file
            } else {
                file
            }

            val success = runCatching {
                TagLibNativeBridge.nativeWriteMetadataAndLyrics(
                    filePath = targetFile.absolutePath,
                    title = title,
                    artist = artist,
                    album = album,
                    syncedLyrics = syncedLyrics,
                )
            }.getOrDefault(false)

            if (targetFile !== file) {
                if (success && targetFile.exists() && targetFile.length() > 0L) {
                    runCatching { targetFile.copyTo(file, overwrite = true) }
                }
                runCatching { targetFile.delete() }
            }
            success
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            false
        }
    }

    suspend fun writeTagsAtomically(
        context: Context,
        mediaUri: Uri,
        extension: String,
        title: String? = null,
        artist: String? = null,
        album: String? = null,
        syncedLyrics: String? = null,
    ): Boolean = withContext(Dispatchers.IO) {
        val stagingDir = File(context.cacheDir, "tag_staging").apply { if (!exists()) mkdirs() }
        val tempFile = File(stagingDir, "tag_work_${System.currentTimeMillis()}.${extension.removePrefix(".")}")

        try {
            // 1. Copy content:// input stream -> staging temp file
            context.contentResolver.openInputStream(mediaUri)?.use { input ->
                tempFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext false

            if (!tempFile.exists() || tempFile.length() <= 0L) {
                return@withContext false
            }

            // 2. Run TagLib native metadata and lyrics write
            val success = TagLibNativeBridge.nativeWriteMetadataAndLyrics(
                filePath = tempFile.absolutePath,
                title = title,
                artist = artist,
                album = album,
                syncedLyrics = syncedLyrics,
            )

            // 3. Verify non-empty valid staged output
            if (!success || !tempFile.exists() || tempFile.length() <= 0L) {
                return@withContext false
            }

            // 4. Atomically write back to SAF content:// target
            context.contentResolver.openOutputStream(mediaUri, "wt")?.use { targetStream ->
                tempFile.inputStream().use { sourceStream ->
                    sourceStream.copyTo(targetStream)
                }
            } ?: return@withContext false

            // 5. Trigger MediaScanner
            runCatching {
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(mediaUri.path ?: tempFile.absolutePath),
                    null,
                    null,
                )
            }

            true
        } catch (e: Exception) {
            false
        } finally {
            runCatching { if (tempFile.exists()) tempFile.delete() }
        }
    }
}
