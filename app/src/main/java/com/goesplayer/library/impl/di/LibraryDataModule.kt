package com.goesplayer.library.impl.di

import com.goesplayer.library.LibraryRepository
import com.goesplayer.library.LibrarySynchronizer
import com.goesplayer.library.impl.data.LibraryDatabase
import com.goesplayer.library.impl.data.LibrarySync
import com.goesplayer.library.impl.data.RoomLibraryRepository
import com.goesplayer.library.impl.data.SongDao
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class LibraryDataModule {
    @Binds
    abstract fun bindsLibraryRepository(repository: RoomLibraryRepository): LibraryRepository

    @Binds
    abstract fun bindsLibrarySynchronizer(sync: LibrarySync): LibrarySynchronizer

    companion object {
        @Provides
        fun providesSongDao(database: LibraryDatabase): SongDao = database.songDao()
    }
}
