package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val sourceUrl: String,
    val isLocalFile: Boolean = false,
    val userAgent: String = "",
    val referer: String = "",
    val channelCount: Int = 0,
    val lastUpdatedMillis: Long = System.currentTimeMillis()
)
