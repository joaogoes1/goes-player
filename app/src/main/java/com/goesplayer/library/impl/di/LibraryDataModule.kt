package com.goesplayer.library.impl.di

import com.goesplayer.library.impl.data.LibraryDatabase
import com.goesplayer.library.impl.data.MusicDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object LibraryDataModule {
    @Provides
    fun providesMusicDao(database: LibraryDatabase): MusicDao = database.musicDao()
}
