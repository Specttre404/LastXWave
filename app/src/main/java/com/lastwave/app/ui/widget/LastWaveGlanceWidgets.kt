package com.lastwave.app.ui.widget

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider

private fun getWidgetState(context: Context): Map<String, String> {
    val prefs = context.getSharedPreferences("lastwave_widget_state", Context.MODE_PRIVATE)
    return mapOf(
        "title" to (prefs.getString("title", "LastXWave Player") ?: "LastXWave Player"),
        "artist" to (prefs.getString("artist", "Hi-Res Lossless Audio") ?: "Hi-Res Lossless Audio"),
        "queueNext" to (prefs.getString("queueNext", "Queue is empty") ?: "Queue is empty"),
        "activeLyric" to (prefs.getString("activeLyric", "Synced Lyric Line") ?: "Synced Lyric Line"),
    )
}

class CompactPlayerGlanceWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = getWidgetState(context)
        provideContent {
            GlanceTheme {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(ColorProvider(Color(0xFF0E1320)))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        state["title"] ?: "LastXWave",
                        style = TextStyle(color = ColorProvider(Color.White), fontWeight = FontWeight.Bold, fontSize = 16.sp),
                    )
                    Spacer(GlanceModifier.height(4.dp))
                    Text(
                        state["artist"] ?: "Audio Engine",
                        style = TextStyle(color = ColorProvider(Color(0xFF00E5FF)), fontSize = 12.sp),
                    )
                }
            }
        }
    }
}

class QueuePreviewGlanceWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = getWidgetState(context)
        provideContent {
            GlanceTheme {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(ColorProvider(Color(0xFF0E1320)))
                        .padding(16.dp),
                ) {
                    Text(
                        "Up Next Queue",
                        style = TextStyle(color = ColorProvider(Color.White), fontWeight = FontWeight.Bold, fontSize = 16.sp),
                    )
                    Spacer(GlanceModifier.height(6.dp))
                    Text(
                        state["queueNext"] ?: "",
                        style = TextStyle(color = ColorProvider(Color(0xFF7F52FF)), fontSize = 13.sp),
                    )
                }
            }
        }
    }
}

class LiveLyricsGlanceWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = getWidgetState(context)
        provideContent {
            GlanceTheme {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(ColorProvider(Color(0xFF0E1320)))
                        .padding(16.dp),
                ) {
                    Text(
                        state["title"] ?: "Synced Lyrics",
                        style = TextStyle(color = ColorProvider(Color.White), fontWeight = FontWeight.Bold, fontSize = 14.sp),
                    )
                    Spacer(GlanceModifier.height(6.dp))
                    Text(
                        state["activeLyric"] ?: "",
                        style = TextStyle(color = ColorProvider(Color(0xFF00E5FF)), fontSize = 13.sp),
                    )
                }
            }
        }
    }
}

class DarkDefocusGlanceWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = getWidgetState(context)
        provideContent {
            GlanceTheme {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(ColorProvider(Color(0xFF06080E)))
                        .padding(16.dp),
                ) {
                    Text(
                        state["title"] ?: "Dark Defocus",
                        style = TextStyle(color = ColorProvider(Color.White), fontWeight = FontWeight.Bold, fontSize = 16.sp),
                    )
                    Spacer(GlanceModifier.height(4.dp))
                    Text(
                        state["artist"] ?: "",
                        style = TextStyle(color = ColorProvider(Color(0xFF8E99B0)), fontSize = 12.sp),
                    )
                }
            }
        }
    }
}

class CompactPlayerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CompactPlayerGlanceWidget()
}

class QueuePreviewWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QueuePreviewGlanceWidget()
}

class LiveLyricsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LiveLyricsGlanceWidget()
}

class DarkDefocusWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DarkDefocusGlanceWidget()
}
