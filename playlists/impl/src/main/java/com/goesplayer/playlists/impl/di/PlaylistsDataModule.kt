package com.goesplayer.playlists.impl.di

import com.goesplayer.playlists.PlaylistRepository
import com.goesplayer.playlists.impl.data.PlaylistDao
import com.goesplayer.playlists.impl.data.PlaylistsDatabase
import com.goesplayer.playlists.impl.data.RoomPlaylistRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class PlaylistsDataModule {
    @Binds
    abstract fun bindsPlaylistRepository(repository: RoomPlaylistRepository): PlaylistRepository

    companion object {
        @Provides
        fun providesPlaylistDao(database: PlaylistsDatabase): PlaylistDao = database.playlistDao()
    }
}
