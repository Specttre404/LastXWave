package com.lastwave.app.ui.widget

import android.content.Context
import android.graphics.Bitmap
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

object WidgetStateBridge {

    fun updateState(
        context: Context,
        scope: CoroutineScope,
        title: String?,
        artist: String?,
        isPlaying: Boolean,
        qualityBadge: String? = null,
        artworkBitmap: Bitmap? = null,
        queueNext: String? = null,
    ) {
        scope.launch(Dispatchers.IO) {
            try {
                if (artworkBitmap != null) {
                    runCatching {
                        val artFile = File(context.cacheDir, "widget_art.jpg")
                        FileOutputStream(artFile).use { out ->
                            val scaled = Bitmap.createScaledBitmap(artworkBitmap, 256, 256, true)
                            scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
                        }
                    }
                } else {
                    runCatching {
                        File(context.cacheDir, "widget_art.jpg").delete()
                    }
                }

                val statusText = when {
                    !qualityBadge.isNullOrBlank() -> qualityBadge
                    isPlaying -> "PLAYING"
                    else -> "PAUSED"
                }

                context.getSharedPreferences("lastwave_widget_state", Context.MODE_PRIVATE)
                    .edit()
                    .putString("title", title ?: "LastXWave Player")
                    .putString("artist", artist ?: "Hi-Res Lossless Audio")
                    .putBoolean("isPlaying", isPlaying)
                    .putString("status", statusText)
                    .putString("queueNext", queueNext ?: "")
                    .apply()

                CompactPlayerGlanceWidget().updateAll(context)
            } catch (c: CancellationException) {
                throw c
            } catch (_: Exception) {
            }
        }
    }
}
