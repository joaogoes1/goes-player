package com.goesplayer.playlists.impl.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.goesplayer.core.database.library.SongEntity

@Dao
interface TestSongDao {
    @Insert
    suspend fun insert(songs: List<SongEntity>)

    @Query("DELETE FROM song WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)
}
