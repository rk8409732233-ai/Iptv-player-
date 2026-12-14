package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.model.ChannelEntity
import com.example.data.model.PlaylistEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface IptvDao {

    @Query("SELECT * FROM playlists ORDER BY lastUpdatedMillis DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists WHERE id = :playlistId LIMIT 1")
    suspend fun getPlaylistById(playlistId: Long): PlaylistEntity?

    @Query("SELECT * FROM playlists WHERE sourceUrl = :sourceUrl LIMIT 1")
    suspend fun getPlaylistBySourceUrl(sourceUrl: String): PlaylistEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Update
    suspend fun updatePlaylist(playlist: PlaylistEntity)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylistById(playlistId: Long)

    @Query("SELECT * FROM channels ORDER BY isFavorite DESC, name ASC")
    fun observeAllChannels(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE playlistId = :playlistId ORDER BY id ASC")
    fun observeChannelsForPlaylist(playlistId: Long): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE isFavorite = 1 ORDER BY name ASC")
    fun observeFavoriteChannels(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE lastPlayedAt > 0 ORDER BY lastPlayedAt DESC LIMIT 30")
    fun observeRecentChannels(): Flow<List<ChannelEntity>>

    @Query("SELECT streamUrl FROM channels WHERE playlistId = :playlistId AND isFavorite = 1")
    suspend fun getFavoriteUrlsForPlaylist(playlistId: Long): List<String>

    @Query("SELECT * FROM channels WHERE streamUrl = :streamUrl LIMIT 1")
    suspend fun findChannelByUrl(streamUrl: String): ChannelEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChannels(channels: List<ChannelEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChannel(channel: ChannelEntity): Long

    @Query("DELETE FROM channels WHERE playlistId = :playlistId")
    suspend fun deleteChannelsForPlaylist(playlistId: Long)

    @Query("UPDATE channels SET isFavorite = :isFavorite WHERE id = :channelId")
    suspend fun setFavorite(channelId: Long, isFavorite: Boolean)

    @Query("UPDATE channels SET lastPlayedAt = :timestamp WHERE id = :channelId")
    suspend fun markPlayed(channelId: Long, timestamp: Long)

    @Transaction
    suspend fun replacePlaylistChannels(
        playlistId: Long,
        newChannels: List<ChannelEntity>,
        updatedTimestamp: Long
    ) {
        val favoriteUrls = getFavoriteUrlsForPlaylist(playlistId).toSet()
        deleteChannelsForPlaylist(playlistId)
        val merged = newChannels.map { ch ->
            ch.copy(
                playlistId = playlistId,
                isFavorite = ch.isFavorite || favoriteUrls.contains(ch.streamUrl)
            )
        }
        insertChannels(merged)
        val existing = getPlaylistById(playlistId)
        if (existing != null) {
            updatePlaylist(
                existing.copy(
                    channelCount = merged.size,
                    lastUpdatedMillis = updatedTimestamp
                )
            )
        }
    }
}
