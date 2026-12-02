package com.goesplayer.library.impl.data

import androidx.room.Database
import androidx.room.RoomDatabase
import com.goesplayer.core.database.library.LibrarySyncStateEntity
import com.goesplayer.core.database.library.SongEntity

@Database(
    entities = [SongEntity::class, LibrarySyncStateEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class LibraryTestDatabase : RoomDatabase(), LibraryDatabase
