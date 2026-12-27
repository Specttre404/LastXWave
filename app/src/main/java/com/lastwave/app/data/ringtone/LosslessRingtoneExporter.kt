package com.lastwave.app.data.ringtone

import android.content.ContentValues
import android.content.Context
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import androidx.compose.runtime.Immutable

@Immutable
enum class RingtoneExportFormat(
    val id: String,
    val label: String,
    val extension: String,
    val mimeType: String,
) {
    LOSSLESS_FLAC("flac", "Lossless FLAC (16-bit / 48 kHz)", "flac", "audio/flac"),
    UNIVERSAL_M4A("m4a", "Universal AAC (320 kbps M4A)", "m4a", "audio/mp4"),
}

object LosslessRingtoneExporter {

    fun setAsDefaultRingtone(context: Context, ringtoneUri: Uri): Boolean {
        if (!Settings.System.canWrite(context)) {
            val intent = android.content.Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            return false
        }

        return try {
            RingtoneManager.setActualDefaultRingtoneUri(
                context,
                RingtoneManager.TYPE_RINGTONE,
                ringtoneUri,
            )
            true
        } catch (_: Exception) {
            false
        }
    }

    fun createRingtoneContentValues(title: String, format: RingtoneExportFormat): ContentValues {
        val safeTitle = title.trim().ifBlank { "LastXWave Ringtone" }
        val filename = "LastXWave_${safeTitle.replace(Regex("[^a-zA-Z0-9_]"), "_")}.${format.extension}"

        return ContentValues().apply {
            put(MediaStore.Audio.Media.TITLE, safeTitle)
            put(MediaStore.Audio.Media.DISPLAY_NAME, filename)
            put(MediaStore.Audio.Media.MIME_TYPE, format.mimeType)
            put(MediaStore.Audio.Media.IS_RINGTONE, 1)
            put(MediaStore.Audio.Media.IS_NOTIFICATION, 0)
            put(MediaStore.Audio.Media.IS_ALARM, 0)
            put(MediaStore.Audio.Media.IS_MUSIC, 0)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Audio.Media.RELATIVE_PATH, Environment.DIRECTORY_RINGTONES + "/LastXWave")
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
        }
    }
}
