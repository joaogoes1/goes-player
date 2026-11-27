package com.goesplayer.playback.impl.di

import android.content.Context
import com.goesplayer.core.common.ApplicationScope
import com.goesplayer.core.common.Dispatcher
import com.goesplayer.core.common.GoesDispatchers
import com.goesplayer.playback.PlaybackController
import com.goesplayer.playback.impl.MediaPlaybackController
import com.goesplayer.playback.impl.mediaControllerConnection
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object PlaybackModule {
    @Provides
    @Singleton
    fun providesPlaybackController(
        @ApplicationContext context: Context,
        @ApplicationScope applicationScope: CoroutineScope,
        @Dispatcher(GoesDispatchers.Main) mainDispatcher: CoroutineDispatcher,
    ): PlaybackController = MediaPlaybackController(
        mediaControllerConnection(context),
        applicationScope,
        mainDispatcher,
    )
}
