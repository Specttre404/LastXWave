package com.lastwave.app.ui.widget

import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.lastwave.app.MainActivity

class WidgetMediaActionCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val action = parameters[actionKey] ?: return
        val intent = Intent(context, com.lastwave.app.playback.MusicPlaybackService::class.java).apply {
            this.action = action
        }
        runCatching {
            context.startForegroundService(intent)
        }
    }

    companion object {
        val actionKey = ActionParameters.Key<String>("widget_action")
    }
}

private fun getWidgetState(context: Context): Map<String, Any> {
    val prefs = context.getSharedPreferences("lastwave_widget_state", Context.MODE_PRIVATE)
    val isPlaying = prefs.getBoolean("isPlaying", false)
    val title = prefs.getString("title", "LastXWave Player") ?: "LastXWave Player"
    val artist = prefs.getString("artist", "Hi-Res Lossless Audio") ?: "Hi-Res Lossless Audio"
    val status = if (isPlaying) "PLAYING" else "PAUSED"
    return mapOf(
        "title" to title,
        "artist" to artist,
        "status" to status,
        "isPlaying" to isPlaying,
    )
}

class CompactPlayerGlanceWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(
            DpSize(110.dp, 110.dp),
            DpSize(220.dp, 110.dp),
            DpSize(220.dp, 180.dp),
        ),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = getWidgetState(context)
        val title = state["title"] as String
        val artist = state["artist"] as String
        val status = state["status"] as String
        val isPlaying = state["isPlaying"] as Boolean

        provideContent {
            val size = LocalSize.current
            GlanceTheme {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(24.dp)
                        .background(ColorProvider(day = Color(0xEB0F1424), night = Color(0xEB0B1020)))
                        .padding(14.dp)
                        .clickable(actionStartActivity<MainActivity>()),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (size.width >= 200.dp) {
                        // Wide / Expanded Layout
                        Row(
                            modifier = GlanceModifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = GlanceModifier.defaultWeight()) {
                                Text(
                                    text = title,
                                    style = TextStyle(
                                        color = ColorProvider(day = Color.White, night = Color.White),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                    ),
                                    maxLines = 1,
                                )
                                Spacer(GlanceModifier.height(2.dp))
                                Text(
                                    text = artist,
                                    style = TextStyle(
                                        color = ColorProvider(day = Color(0xFFB8C4D8), night = Color(0xFF94A3B8)),
                                        fontSize = 12.sp,
                                    ),
                                    maxLines = 1,
                                )
                                Spacer(GlanceModifier.height(6.dp))
                                Text(
                                    text = status,
                                    style = TextStyle(
                                        color = ColorProvider(
                                            day = if (isPlaying) Color(0xFF00E5FF) else Color(0xFF94A3B8),
                                            night = if (isPlaying) Color(0xFF00E5FF) else Color(0xFF94A3B8),
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                    ),
                                )
                            }
                            Spacer(GlanceModifier.width(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (isPlaying) "PAUSE" else "PLAY",
                                    style = TextStyle(
                                        color = ColorProvider(day = Color(0xFF00E5FF), night = Color(0xFF00E5FF)),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                    ),
                                    modifier = GlanceModifier.clickable(
                                        actionRunCallback<WidgetMediaActionCallback>(
                                            actionParametersOf(
                                                WidgetMediaActionCallback.actionKey to "com.lastwave.app.ACTION_TOGGLE_PLAYBACK",
                                            ),
                                        ),
                                    ),
                                )
                            }
                        }
                    } else {
                        // Compact 2x2 Layout
                        Text(
                            text = title,
                            style = TextStyle(
                                color = ColorProvider(day = Color.White, night = Color.White),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                            ),
                            maxLines = 1,
                        )
                        Spacer(GlanceModifier.height(2.dp))
                        Text(
                            text = artist,
                            style = TextStyle(
                                color = ColorProvider(day = Color(0xFFB8C4D8), night = Color(0xFF94A3B8)),
                                fontSize = 11.sp,
                            ),
                            maxLines = 1,
                        )
                        Spacer(GlanceModifier.height(8.dp))
                        Text(
                            text = status,
                            style = TextStyle(
                                color = ColorProvider(day = Color(0xFF00E5FF), night = Color(0xFF00E5FF)),
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                            ),
                        )
                    }
                }
            }
        }
    }
}

class CompactPlayerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CompactPlayerGlanceWidget()
}
