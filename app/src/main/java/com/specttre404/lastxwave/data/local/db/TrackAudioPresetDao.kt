package com.specttre404.lastxwave.data.local.db

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query

@Dao
interface TrackAudioPresetDao {
    @Query("SELECT * FROM track_audio_presets WHERE trackKey = :trackKey LIMIT 1")
    suspend fun findByTrackKey(trackKey: String): TrackAudioPresetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(preset: TrackAudioPresetEntity)

    @Query("DELETE FROM track_audio_presets WHERE trackKey = :trackKey")
    suspend fun deleteByTrackKey(trackKey: String)

    @Query("SELECT COUNT(*) FROM track_audio_presets")
    suspend fun count(): Int
}
