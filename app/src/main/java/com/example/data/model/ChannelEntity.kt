package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "channels",
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["playlistId"]),
        Index(value = ["groupTitle"]),
        Index(value = ["isFavorite"]),
        Index(value = ["lastPlayedAt"])
    ]
)
data class ChannelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val playlistId: Long,
    val name: String,
    val streamUrl: String,
    val logoUrl: String = "",
    val groupTitle: String = "Uncategorized",
    val tvgId: String = "",
    val userAgent: String = "",
    val referer: String = "",
    val protocolTag: String = "AUTO",
    val isFavorite: Boolean = false,
    val lastPlayedAt: Long = 0L
)
