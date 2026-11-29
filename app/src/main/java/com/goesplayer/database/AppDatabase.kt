package com.goesplayer.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.goesplayer.core.database.library.MusicEntity
import com.goesplayer.core.database.playback.SavedPlaybackEntity
import com.goesplayer.core.database.playback.SavedQueueItemEntity
import com.goesplayer.core.database.playlists.PlaylistEntity
import com.goesplayer.core.database.playlists.PlaylistSongCrossRef
import com.goesplayer.library.impl.data.LibraryDatabase
import com.goesplayer.playback.impl.data.PlaybackDatabase
import com.goesplayer.playlists.impl.data.PlaylistsDatabase

@Database(
    entities = [
        MusicEntity::class,
        PlaylistEntity::class,
        PlaylistSongCrossRef::class,
        SavedQueueItemEntity::class,
        SavedPlaybackEntity::class,
    ],
    version = 1
)
abstract class AppDatabase : RoomDatabase(), LibraryDatabase, PlaylistsDatabase, PlaybackDatabase
