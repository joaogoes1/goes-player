package com.goesplayer.playback.impl.data

import androidx.room.Database
import androidx.room.RoomDatabase
import com.goesplayer.core.database.playback.SavedPlaybackEntity
import com.goesplayer.core.database.playback.SavedQueueItemEntity

@Database(
    entities = [SavedQueueItemEntity::class, SavedPlaybackEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class PlaybackTestDatabase : RoomDatabase(), PlaybackDatabase
