package com.goesplayer.playback.impl.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.goesplayer.core.database.playback.SavedPlaybackEntity
import com.goesplayer.core.database.playback.SavedQueueItemEntity
import com.goesplayer.library.SongId

@Dao
interface SavedQueueDao {

    @Transaction
    suspend fun getSavedQueue(): SavedQueue? {
        val playback = getPlayback() ?: return null
        val songIds = getSongIds()
        if (songIds.isEmpty()) return null
        return SavedQueue(songIds.map(::SongId), playback.currentIndex, playback.positionMs)
    }

    @Transaction
    suspend fun replaceQueue(songIds: List<Long>, currentIndex: Int, positionMs: Long) {
        clearQueue()
        insertQueue(songIds.mapIndexed { position, songId -> SavedQueueItemEntity(position, songId) })
        upsertPlayback(SavedPlaybackEntity(currentIndex = currentIndex, positionMs = positionMs))
    }

    @Query("UPDATE saved_playback SET currentIndex = :currentIndex, positionMs = :positionMs")
    suspend fun updatePosition(currentIndex: Int, positionMs: Long)

    @Query("SELECT songId FROM saved_queue_item ORDER BY position")
    suspend fun getSongIds(): List<Long>

    @Query("SELECT * FROM saved_playback LIMIT 1")
    suspend fun getPlayback(): SavedPlaybackEntity?

    @Query("DELETE FROM saved_queue_item")
    suspend fun clearQueue()

    @Insert
    suspend fun insertQueue(items: List<SavedQueueItemEntity>)

    @Upsert
    suspend fun upsertPlayback(playback: SavedPlaybackEntity)
}
