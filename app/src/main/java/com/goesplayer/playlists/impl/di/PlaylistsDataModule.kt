package com.goesplayer.playlists.impl.di

import com.goesplayer.playlists.impl.data.PlaylistDao
import com.goesplayer.playlists.impl.data.PlaylistsDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object PlaylistsDataModule {
    @Provides
    fun providesPlaylistDao(database: PlaylistsDatabase): PlaylistDao = database.playlistDao()
}
