package com.specttre404.lastxwave.service.tiles

import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.specttre404.lastxwave.MainActivity
import com.specttre404.lastxwave.security.GhostSessionPolicy

enum class SleepTimerTilePreset(val minutes: Int, val label: String) {
    OFF(0, "Sleep Cut: Off"),
    MIN_15(15, "Sleep Cut: 15m"),
    MIN_30(30, "Sleep Cut: 30m"),
    MIN_60(60, "Sleep Cut: 60m"),
    END_OF_TRACK(-1, "Sleep Cut: Track End"),
}

/**
 * Pure sleep-timer cycle helper shared by [SleepTimerTileService] and unit tests.
 */
fun nextSleepTimerPreset(currentMinutes: Int): SleepTimerTilePreset = when (currentMinutes) {
    0 -> SleepTimerTilePreset.MIN_15
    15 -> SleepTimerTilePreset.MIN_30
    30 -> SleepTimerTilePreset.MIN_60
    60 -> SleepTimerTilePreset.END_OF_TRACK
    else -> SleepTimerTilePreset.OFF
}

private const val TILE_PREFS = "lw_qs_tiles"
private const val KEY_SLEEP_PRESET_MIN = "sleep_preset_minutes"

/**
 * Quick Spin QS Tile — toggles playback / launches LastXWave instantly.
 */
class QuickSpinTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        qsTile?.let { tile ->
            tile.state = Tile.STATE_ACTIVE
            tile.label = "Quick Spin"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.subtitle = "LastXWave"
            }
            tile.updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, MainActivity::class.java).apply {
            action = "com.specttre404.lastxwave.ACTION_QUICK_SPIN"
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        runCatching {
            val pendingIntent = android.app.PendingIntent.getActivity(
                this,
                0,
                intent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
            )
            startActivityAndCollapse(pendingIntent)
        }.onFailure {
            // Ignored when system rejects tile collapse launch.
        }
    }
}

/**
 * Ghost Mode QS Tile — flips incognito / zero-log listening session instantaneously.
 */
class GhostModeTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        renderTile(GhostSessionPolicy.isGhostModeActive.value)
    }

    override fun onClick() {
        super.onClick()
        val next = !GhostSessionPolicy.isGhostModeActive.value
        GhostSessionPolicy.setActive(next)
        getSharedPreferences(TILE_PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean("ghost_mode_tile", next).apply()
        renderTile(next)
    }

    private fun renderTile(active: Boolean) {
        qsTile?.let { tile ->
            tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            tile.label = "Ghost Mode"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.subtitle = if (active) "No Logs" else "Logging On"
            }
            tile.updateTile()
        }
    }
}

/**
 * Sleep Cut QS Tile — cycles `0 -> 15 -> 30 -> 60 -> END_OF_TRACK -> 0`.
 */
class SleepTimerTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        val current = getSharedPreferences(TILE_PREFS, Context.MODE_PRIVATE).getInt(KEY_SLEEP_PRESET_MIN, 0)
        renderTile(SleepTimerTilePreset.entries.firstOrNull { it.minutes == current } ?: SleepTimerTilePreset.OFF)
    }

    override fun onClick() {
        super.onClick()
        val prefs = getSharedPreferences(TILE_PREFS, Context.MODE_PRIVATE)
        val current = prefs.getInt(KEY_SLEEP_PRESET_MIN, 0)
        val next = nextSleepTimerPreset(current)
        prefs.edit().putInt(KEY_SLEEP_PRESET_MIN, next.minutes).apply()
        sendBroadcast(
            Intent("com.specttre404.lastxwave.ACTION_SLEEP_TIMER_PRESET").apply {
                setPackage(packageName)
                putExtra(KEY_SLEEP_PRESET_MIN, next.minutes)
            },
        )
        renderTile(next)
    }

    private fun renderTile(preset: SleepTimerTilePreset) {
        qsTile?.let { tile ->
            tile.state = if (preset == SleepTimerTilePreset.OFF) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE
            tile.label = "Sleep Cut"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.subtitle = when (preset) {
                    SleepTimerTilePreset.OFF -> "Off"
                    SleepTimerTilePreset.MIN_15 -> "15m"
                    SleepTimerTilePreset.MIN_30 -> "30m"
                    SleepTimerTilePreset.MIN_60 -> "60m"
                    SleepTimerTilePreset.END_OF_TRACK -> "Track End"
                }
            }
            tile.updateTile()
        }
    }
}
