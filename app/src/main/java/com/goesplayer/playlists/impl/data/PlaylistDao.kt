package com.goesplayer.playlists.impl.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.goesplayer.core.database.library.MusicEntity
import com.goesplayer.core.database.playlists.PlaylistEntity
import com.goesplayer.core.database.playlists.PlaylistSongCrossRef
import com.goesplayer.core.database.playlists.PlaylistWithSongs

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlist")
    suspend fun getAll(): List<PlaylistEntity>

    @Query("SELECT * FROM playlist WHERE playlistId = :playlistId")
    suspend fun findById(playlistId: Int): PlaylistEntity

    @Transaction
    @Query("SELECT * FROM playlist WHERE playlistId = :playlistId")
    suspend fun getPlaylistWithSongs(playlistId: Long): PlaylistWithSongs

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(playlist: PlaylistEntity)

    @Transaction
    @Insert(onConflict = OnConflictStrategy.IGNORE) // TODO: Ask for the user before add repeated musics in a Playlist
    suspend fun insertMusic(ref: PlaylistSongCrossRef)

    @Query("DELETE FROM playlist WHERE playlistId = :id")
    suspend fun delete(id: Long)
}