package com.specttre404.lastxwave.data.local.db

import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity(tableName = "track_audio_presets")
data class TrackAudioPresetEntity(
    @PrimaryKey val trackKey: String,
    val speed: Float = 1.0f,
    val pitchSemitones: Float = 0.0f,
    val volumeTrim: Float = 1.0f,
    val eqPresetId: String? = null,
    val mbcPresetId: String? = null,
    val updatedAtMillis: Long = System.currentTimeMillis(),
)
