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

class CompactPlayerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CompactPlayerGlanceWidget()
}
