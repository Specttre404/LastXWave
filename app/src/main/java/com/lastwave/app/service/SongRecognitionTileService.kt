package com.lastwave.app.service

import android.content.Intent
import android.service.quicksettings.TileService
import com.lastwave.app.MainActivity

class SongRecognitionTileService : TileService() {
    override fun onClick() {
        super.onClick()
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_LAUNCH_RECOGNITION", true)
        }
        startActivityAndCollapse(intent)
    }
}
