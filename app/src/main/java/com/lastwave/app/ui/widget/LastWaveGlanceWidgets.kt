package com.lastwave.app.ui.widget

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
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
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.lastwave.app.MainActivity
import com.lastwave.app.R
import java.io.File

class WidgetMediaActionCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val action = parameters[actionKey] ?: return
        if (com.lastwave.app.playback.MusicPlaybackService.handleWidgetCommand(action)) return

        val keyCode = when (action) {
            com.lastwave.app.playback.MusicPlaybackService.ACTION_PREVIOUS,
            com.lastwave.app.playback.MusicPlaybackService.ACTION_SKIP_PREVIOUS -> android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS
            com.lastwave.app.playback.MusicPlaybackService.ACTION_NEXT,
            com.lastwave.app.playback.MusicPlaybackService.ACTION_SKIP_NEXT -> android.view.KeyEvent.KEYCODE_MEDIA_NEXT
            else -> android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
        }

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
        if (audioManager != null) {
            val now = android.os.SystemClock.uptimeMillis()
            audioManager.dispatchMediaKeyEvent(android.view.KeyEvent(now, now, android.view.KeyEvent.ACTION_DOWN, keyCode, 0))
            audioManager.dispatchMediaKeyEvent(android.view.KeyEvent(now, now, android.view.KeyEvent.ACTION_UP, keyCode, 0))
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
    val status = prefs.getString("status", if (isPlaying) "PLAYING" else "PAUSED") ?: "PAUSED"
    return mapOf(
        "title" to title,
        "artist" to artist,
        "status" to status,
        "isPlaying" to isPlaying,
    )
}

private fun getArtworkImageProvider(context: Context): ImageProvider {
    val artFile = File(context.cacheDir, "widget_art.jpg")
    if (artFile.exists() && artFile.length() > 0) {
        val bitmap = runCatching { BitmapFactory.decodeFile(artFile.absolutePath) }.getOrNull()
        if (bitmap != null) return ImageProvider(bitmap)
    }
    return ImageProvider(R.drawable.ic_launcher_foreground)
}

class CompactPlayerGlanceWidget : GlanceAppWidget() {

    override val stateDefinition: androidx.glance.state.GlanceStateDefinition<*> = androidx.glance.state.PreferencesGlanceStateDefinition

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(
            DpSize(110.dp, 110.dp),
            DpSize(220.dp, 110.dp),
            DpSize(220.dp, 180.dp),
        ),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val fallbackState = getWidgetState(context)

        provideContent {
            val prefs = androidx.glance.currentState<androidx.datastore.preferences.core.Preferences>()
            val title = prefs[WidgetStateBridge.KEY_TITLE] ?: (fallbackState["title"] as String)
            val artist = prefs[WidgetStateBridge.KEY_ARTIST] ?: (fallbackState["artist"] as String)
            val status = prefs[WidgetStateBridge.KEY_STATUS] ?: (fallbackState["status"] as String)
            val isPlaying = prefs[WidgetStateBridge.KEY_IS_PLAYING] ?: (fallbackState["isPlaying"] as Boolean)
            val artVersion = prefs[WidgetStateBridge.KEY_ART_VERSION] ?: 0L
            val artworkProvider = getArtworkImageProvider(context)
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
                    when {
                        size.width >= 200.dp && size.height >= 165.dp -> {
                            // Expanded 4x3 / 4x4 Layout
                            Row(
                                modifier = GlanceModifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = GlanceModifier
                                        .size(72.dp)
                                        .cornerRadius(16.dp)
                                        .background(ColorProvider(day = Color(0xFF1E2640), night = Color(0xFF161E36))),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Image(
                                        provider = artworkProvider,
                                        contentDescription = "Artwork",
                                        modifier = GlanceModifier.fillMaxSize(),
                                    )
                                }
                                Spacer(GlanceModifier.width(12.dp))
                                Column(modifier = GlanceModifier.defaultWeight()) {
                                    Text(
                                        text = title,
                                        style = TextStyle(
                                            color = ColorProvider(day = Color.White, night = Color.White),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                        ),
                                        maxLines = 1,
                                    )
                                    Spacer(GlanceModifier.height(2.dp))
                                    Text(
                                        text = artist,
                                        style = TextStyle(
                                            color = ColorProvider(day = Color(0xFFB8C4D8), night = Color(0xFF94A3B8)),
                                            fontSize = 13.sp,
                                        ),
                                        maxLines = 1,
                                    )
                                    Spacer(GlanceModifier.height(6.dp))
                                    Text(
                                        text = status,
                                        style = TextStyle(
                                            color = ColorProvider(day = Color(0xFF818CF8), night = Color(0xFF818CF8)),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                        ),
                                    )
                                }
                            }
                            Spacer(GlanceModifier.height(14.dp))
                            Row(
                                modifier = GlanceModifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Image(
                                    provider = ImageProvider(android.R.drawable.ic_media_previous),
                                    contentDescription = "Previous",
                                    modifier = GlanceModifier.size(32.dp).clickable(
                                        actionRunCallback<WidgetMediaActionCallback>(
                                            actionParametersOf(
                                                WidgetMediaActionCallback.actionKey to "com.lastwave.app.playback.action.SKIP_PREVIOUS",
                                            ),
                                        ),
                                    ),
                                )
                                Spacer(GlanceModifier.width(24.dp))
                                Image(
                                    provider = ImageProvider(if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play),
                                    contentDescription = "Play/Pause",
                                    modifier = GlanceModifier.size(40.dp).clickable(
                                        actionRunCallback<WidgetMediaActionCallback>(
                                            actionParametersOf(
                                                WidgetMediaActionCallback.actionKey to "com.lastwave.app.playback.action.TOGGLE_PLAYBACK",
                                            ),
                                        ),
                                    ),
                                )
                                Spacer(GlanceModifier.width(24.dp))
                                Image(
                                    provider = ImageProvider(android.R.drawable.ic_media_next),
                                    contentDescription = "Next",
                                    modifier = GlanceModifier.size(32.dp).clickable(
                                        actionRunCallback<WidgetMediaActionCallback>(
                                            actionParametersOf(
                                                WidgetMediaActionCallback.actionKey to "com.lastwave.app.playback.action.SKIP_NEXT",
                                            ),
                                        ),
                                    ),
                                )
                            }
                        }

                        size.width >= 200.dp -> {
                            // Wide 4x1 / 4x2 Layout
                            Row(
                                modifier = GlanceModifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = GlanceModifier
                                        .size(56.dp)
                                        .cornerRadius(14.dp)
                                        .background(ColorProvider(day = Color(0xFF1E2640), night = Color(0xFF161E36))),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Image(
                                        provider = artworkProvider,
                                        contentDescription = "Artwork",
                                        modifier = GlanceModifier.fillMaxSize(),
                                    )
                                }
                                Spacer(GlanceModifier.width(10.dp))
                                Column(modifier = GlanceModifier.defaultWeight()) {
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
                                            fontSize = 12.sp,
                                        ),
                                        maxLines = 1,
                                    )
                                    Spacer(GlanceModifier.height(4.dp))
                                    Text(
                                        text = status,
                                        style = TextStyle(
                                            color = ColorProvider(day = Color(0xFF818CF8), night = Color(0xFF818CF8)),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                        ),
                                    )
                                }
                                Spacer(GlanceModifier.width(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Image(
                                        provider = ImageProvider(android.R.drawable.ic_media_previous),
                                        contentDescription = "Previous",
                                        modifier = GlanceModifier.size(26.dp).clickable(
                                            actionRunCallback<WidgetMediaActionCallback>(
                                                actionParametersOf(
                                                    WidgetMediaActionCallback.actionKey to "com.lastwave.app.playback.action.SKIP_PREVIOUS",
                                                ),
                                            ),
                                        ),
                                    )
                                    Spacer(GlanceModifier.width(12.dp))
                                    Image(
                                        provider = ImageProvider(if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play),
                                        contentDescription = "Play/Pause",
                                        modifier = GlanceModifier.size(34.dp).clickable(
                                            actionRunCallback<WidgetMediaActionCallback>(
                                                actionParametersOf(
                                                    WidgetMediaActionCallback.actionKey to "com.lastwave.app.playback.action.TOGGLE_PLAYBACK",
                                                ),
                                            ),
                                        ),
                                    )
                                    Spacer(GlanceModifier.width(12.dp))
                                    Image(
                                        provider = ImageProvider(android.R.drawable.ic_media_next),
                                        contentDescription = "Next",
                                        modifier = GlanceModifier.size(26.dp).clickable(
                                            actionRunCallback<WidgetMediaActionCallback>(
                                                actionParametersOf(
                                                    WidgetMediaActionCallback.actionKey to "com.lastwave.app.playback.action.SKIP_NEXT",
                                                ),
                                            ),
                                        ),
                                    )
                                }
                            }
                        }

                        else -> {
                            // Compact 2x2 Layout
                            Row(
                                modifier = GlanceModifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = GlanceModifier
                                        .size(44.dp)
                                        .cornerRadius(12.dp)
                                        .background(ColorProvider(day = Color(0xFF1E2640), night = Color(0xFF161E36))),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Image(
                                        provider = artworkProvider,
                                        contentDescription = "Artwork",
                                        modifier = GlanceModifier.fillMaxSize(),
                                    )
                                }
                                Spacer(GlanceModifier.defaultWeight())
                                Image(
                                    provider = ImageProvider(if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play),
                                    contentDescription = "Play/Pause",
                                    modifier = GlanceModifier.size(32.dp).clickable(
                                        actionRunCallback<WidgetMediaActionCallback>(
                                            actionParametersOf(
                                                WidgetMediaActionCallback.actionKey to "com.lastwave.app.playback.action.TOGGLE_PLAYBACK",
                                            ),
                                        ),
                                    ),
                                )
                            }
                            Spacer(GlanceModifier.height(8.dp))
                            Text(
                                text = title,
                                style = TextStyle(
                                    color = ColorProvider(day = Color.White, night = Color.White),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                ),
                                maxLines = 1,
                            )
                            Spacer(GlanceModifier.height(1.dp))
                            Text(
                                text = artist,
                                style = TextStyle(
                                    color = ColorProvider(day = Color(0xFFB8C4D8), night = Color(0xFF94A3B8)),
                                    fontSize = 11.sp,
                                ),
                                maxLines = 1,
                            )
                            Spacer(GlanceModifier.height(4.dp))
                            Text(
                                text = status,
                                style = TextStyle(
                                    color = ColorProvider(day = Color(0xFF818CF8), night = Color(0xFF818CF8)),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

class CompactPlayerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CompactPlayerGlanceWidget()
}
