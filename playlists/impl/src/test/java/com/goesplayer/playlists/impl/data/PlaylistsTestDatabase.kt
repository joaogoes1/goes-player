package com.goesplayer.playlists.impl.data

import androidx.room.Database
import androidx.room.RoomDatabase
import com.goesplayer.core.database.library.SongEntity
import com.goesplayer.core.database.playlists.PlaylistEntity
import com.goesplayer.core.database.playlists.PlaylistEntryEntity

@Database(
    entities = [SongEntity::class, PlaylistEntity::class, PlaylistEntryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class PlaylistsTestDatabase : RoomDatabase(), PlaylistsDatabase {
    abstract fun testSongDao(): TestSongDao
}
