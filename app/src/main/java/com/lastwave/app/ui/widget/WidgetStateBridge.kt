package com.lastwave.app.ui.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object WidgetStateBridge {

    fun updateState(
        context: Context,
        scope: CoroutineScope,
        title: String?,
        artist: String?,
        isPlaying: Boolean,
        queueNext: String? = null,
    ) {
        scope.launch(Dispatchers.IO) {
            try {
                context.getSharedPreferences("lastwave_widget_state", Context.MODE_PRIVATE)
                    .edit()
                    .putString("title", title ?: "LastXWave Player")
                    .putString("artist", artist ?: "Hi-Res Lossless Audio")
                    .putBoolean("isPlaying", isPlaying)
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
