package com.lastwave.app.ui.widget

import android.content.Context
import android.graphics.Bitmap
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

object WidgetStateBridge {

    val KEY_TITLE = stringPreferencesKey("title")
    val KEY_ARTIST = stringPreferencesKey("artist")
    val KEY_STATUS = stringPreferencesKey("status")
    val KEY_IS_PLAYING = booleanPreferencesKey("isPlaying")
    val KEY_ART_VERSION = longPreferencesKey("art_version")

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

                val safeTitle = title ?: "LastXWave Player"
                val safeArtist = artist ?: "Hi-Res Lossless Audio"
                val artVersion = System.currentTimeMillis()

                context.getSharedPreferences("lastwave_widget_state", Context.MODE_PRIVATE)
                    .edit()
                    .putString("title", safeTitle)
                    .putString("artist", safeArtist)
                    .putBoolean("isPlaying", isPlaying)
                    .putString("status", statusText)
                    .putString("queueNext", queueNext ?: "")
                    .apply()

                val glanceManager = GlanceAppWidgetManager(context)
                val glanceIds = glanceManager.getGlanceIds(CompactPlayerGlanceWidget::class.java)
                val widget = CompactPlayerGlanceWidget()

                for (glanceId in glanceIds) {
                    updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                        prefs.toMutablePreferences().apply {
                            this[KEY_TITLE] = safeTitle
                            this[KEY_ARTIST] = safeArtist
                            this[KEY_STATUS] = statusText
                            this[KEY_IS_PLAYING] = isPlaying
                            this[KEY_ART_VERSION] = artVersion
                        }
                    }
                    widget.update(context, glanceId)
                }
            } catch (c: CancellationException) {
                throw c
            } catch (_: Exception) {
            }
        }
    }
}
