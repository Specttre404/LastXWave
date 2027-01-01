package com.specttre404.lastxwave.playback.lyrics

import android.content.Context
import android.content.Intent
import com.specttre404.lastxwave.playback.PlayableTrack
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StatusBarLyricsBridge @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun broadcastLyricLine(track: PlayableTrack?, lineText: String, enabled: Boolean) {
        if (!enabled || track == null || lineText.isBlank()) return

        // 1. Lyric Getter API (cn.lyric.getter.api)
        runCatching {
            val intent = Intent("cn.lyric.getter.api.ACTION_UPDATE_LYRIC").apply {
                putExtra("lyric", lineText)
                putExtra("title", track.title)
                putExtra("artist", track.artist)
                putExtra("extra_packagename", context.packageName)
            }
            context.sendBroadcast(intent)
        }

        // 2. Super Lyric API (com.hchen.superlyric)
        runCatching {
            val intent = Intent("com.hchen.superlyric.ACTION_UPDATE").apply {
                putExtra("lyric", lineText)
                putExtra("title", track.title)
                putExtra("artist", track.artist)
                putExtra("package", context.packageName)
            }
            context.sendBroadcast(intent)
        }
    }
}
