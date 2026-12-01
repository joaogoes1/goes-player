package com.goesplayer.core.designsystem.di

import android.content.Context
import coil3.ImageLoader
import com.goesplayer.core.common.Dispatcher
import com.goesplayer.core.common.GoesDispatchers
import com.goesplayer.core.designsystem.audioArtworkImageLoader
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
class ImageLoaderModule {
    @Provides
    @Singleton
    fun providesImageLoader(
        @ApplicationContext context: Context,
        @Dispatcher(GoesDispatchers.IO) ioDispatcher: CoroutineDispatcher,
    ): ImageLoader = audioArtworkImageLoader(context, ioDispatcher)
}
