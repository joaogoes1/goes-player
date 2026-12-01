package com.goesplayer.playlists.impl.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.goesplayer.core.database.playlists.PlaylistEntity
import com.goesplayer.core.database.playlists.PlaylistEntryEntity
import kotlinx.coroutines.flow.Flow

data class PlaylistWithCount(val id: Long, val name: String, val songCount: Int)

@Dao
interface PlaylistDao {
    @Query("$SELECT_PLAYLIST_WITH_COUNT ORDER BY name COLLATE NOCASE, id")
    fun observeAll(): Flow<List<PlaylistWithCount>>

    @Query("$SELECT_PLAYLIST_WITH_COUNT WHERE id = :id")
    fun observeById(id: Long): Flow<PlaylistWithCount?>

    @Query("SELECT * FROM playlist_entry WHERE playlist_id = :playlistId ORDER BY position")
    fun observeEntries(playlistId: Long): Flow<List<PlaylistEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(playlist: PlaylistEntity): Long

    @Query("DELETE FROM playlist WHERE id = :id")
    suspend fun delete(id: Long)

    @Transaction
    suspend fun addSong(playlistId: Long, songId: Long, allowDuplicate: Boolean): Boolean {
        if (!allowDuplicate && contains(playlistId, songId)) return false
        insertEntry(PlaylistEntryEntity(playlistId, nextPosition(playlistId), songId))
        return true
    }

    @Query("SELECT EXISTS(SELECT 1 FROM playlist WHERE id = :id)")
    suspend fun exists(id: Long): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM playlist_entry WHERE playlist_id = :playlistId AND song_id = :songId)")
    suspend fun contains(playlistId: Long, songId: Long): Boolean

    @Query("SELECT COALESCE(MAX(position) + 1, 0) FROM playlist_entry WHERE playlist_id = :playlistId")
    suspend fun nextPosition(playlistId: Long): Int

    @Insert
    suspend fun insertEntry(entry: PlaylistEntryEntity)

    @Query("DELETE FROM playlist_entry WHERE playlist_id = :playlistId AND position = :position")
    suspend fun deleteEntry(playlistId: Long, position: Int)

    companion object {
        private const val SELECT_PLAYLIST_WITH_COUNT = "SELECT id, name, " +
            "(SELECT COUNT(*) FROM playlist_entry WHERE playlist_id = playlist.id) AS songCount FROM playlist"
    }
}
