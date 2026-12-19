package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface IptvDao {

    @Query("SELECT * FROM playlists ORDER BY updatedAt DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists WHERE id = :playlistId LIMIT 1")
    suspend fun getPlaylistById(playlistId: Long): PlaylistEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :newName, updatedAt = :updatedAt WHERE id = :playlistId")
    suspend fun renamePlaylist(playlistId: Long, newName: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE playlists SET channelCount = :count, updatedAt = :updatedAt WHERE id = :playlistId")
    suspend fun updatePlaylistCount(playlistId: Long, count: Int, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylistById(playlistId: Long)

    @Query("DELETE FROM playlists")
    suspend fun deleteAllPlaylists()

    @Query("SELECT * FROM channels ORDER BY orderIndex ASC, id ASC")
    fun observeAllChannels(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE isFavorite = 1 ORDER BY name ASC")
    fun observeFavoriteChannels(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE lastPlayedAt IS NOT NULL ORDER BY lastPlayedAt DESC LIMIT 1")
    fun observeLastPlayedChannel(): Flow<ChannelEntity?>

    @Query("SELECT * FROM channels WHERE playlistId = :playlistId ORDER BY orderIndex ASC, id ASC")
    suspend fun getChannelsByPlaylist(playlistId: Long): List<ChannelEntity>

    @Query("SELECT * FROM channels WHERE isFavorite = 1 ORDER BY name ASC")
    suspend fun getFavoriteChannelsOnce(): List<ChannelEntity>

    @Query("SELECT * FROM channels WHERE id = :channelId LIMIT 1")
    suspend fun getChannelById(channelId: Long): ChannelEntity?

    @Query("SELECT streamUrl FROM channels WHERE isFavorite = 1")
    suspend fun getFavoriteStreamUrls(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChannels(channels: List<ChannelEntity>)

    @Query("DELETE FROM channels WHERE playlistId = :playlistId")
    suspend fun deleteChannelsByPlaylist(playlistId: Long)

    @Query("UPDATE channels SET isFavorite = :isFavorite WHERE id = :channelId")
    suspend fun setFavorite(channelId: Long, isFavorite: Boolean)

    @Query("UPDATE channels SET lastPlayedAt = :timestamp WHERE id = :channelId")
    suspend fun updateLastPlayed(channelId: Long, timestamp: Long = System.currentTimeMillis())

    @Transaction
    suspend fun replacePlaylistChannels(playlistId: Long, channels: List<ChannelEntity>) {
        val existingFavs = getFavoriteStreamUrls().toSet()
        deleteChannelsByPlaylist(playlistId)
        val merged = channels.map { channel ->
            channel.copy(
                playlistId = playlistId,
                isFavorite = channel.isFavorite || existingFavs.contains(channel.streamUrl)
            )
        }
        merged.chunked(500).forEach { chunk ->
            insertChannels(chunk)
        }
        updatePlaylistCount(playlistId, merged.size)
    }

    @Transaction
    suspend fun insertPlaylistWithChannels(
        playlist: PlaylistEntity,
        channels: List<ChannelEntity>,
        replaceExisting: Boolean
    ): Long {
        val existingFavs = if (replaceExisting) getFavoriteStreamUrls().toSet() else emptySet()
        if (replaceExisting) {
            deleteAllPlaylists()
        }
        val playlistId = insertPlaylist(playlist.copy(channelCount = channels.size))
        val mapped = channels.map { ch ->
            ch.copy(
                playlistId = playlistId,
                isFavorite = ch.isFavorite || existingFavs.contains(ch.streamUrl)
            )
        }
        mapped.chunked(500).forEach { chunk ->
            insertChannels(chunk)
        }
        return playlistId
    }
}
