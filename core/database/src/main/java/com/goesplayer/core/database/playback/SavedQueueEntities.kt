package com.goesplayer.core.database.playback

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_queue_item")
data class SavedQueueItemEntity(
    @PrimaryKey val position: Int,
    val songId: Long,
)

@Entity(tableName = "saved_playback")
data class SavedPlaybackEntity(
    @PrimaryKey val id: Int = SINGLE_ROW_ID,
    val currentIndex: Int,
    val positionMs: Long,
) {
    companion object {
        const val SINGLE_ROW_ID = 0
    }
}
