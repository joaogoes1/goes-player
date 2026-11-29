package com.goesplayer.database

import android.content.Context
import androidx.room.Room
import com.goesplayer.library.impl.data.LibraryDatabase
import com.goesplayer.playback.impl.data.PlaybackDatabase
import com.goesplayer.playlists.impl.data.PlaylistsDatabase
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DatabaseModule {
    @Binds
    abstract fun bindsLibraryDatabase(database: AppDatabase): LibraryDatabase

    @Binds
    abstract fun bindsPlaylistsDatabase(database: AppDatabase): PlaylistsDatabase

    @Binds
    abstract fun bindsPlaybackDatabase(database: AppDatabase): PlaybackDatabase

    companion object {
        @Provides
        @Singleton
        fun providesDatabase(
            @ApplicationContext context: Context,
        ): AppDatabase = Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "goes-player-database",
        ).build()
    }
}
