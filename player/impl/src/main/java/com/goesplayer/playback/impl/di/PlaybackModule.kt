package com.goesplayer.playback.impl.di

import android.content.Context
import com.goesplayer.core.common.ApplicationScope
import com.goesplayer.core.common.Dispatcher
import com.goesplayer.core.common.GoesDispatchers
import com.goesplayer.playback.PlaybackController
import com.goesplayer.playback.SkippedSong
import com.goesplayer.playback.impl.MediaPlaybackController
import com.goesplayer.playback.impl.data.PlaybackDatabase
import com.goesplayer.playback.impl.data.SavedQueueDao
import com.goesplayer.playback.impl.mediaControllerConnection
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow

@Module
@InstallIn(SingletonComponent::class)
object PlaybackModule {
    @Provides
    @Singleton
    fun providesPlaybackController(
        @ApplicationContext context: Context,
        @ApplicationScope applicationScope: CoroutineScope,
        @Dispatcher(GoesDispatchers.Main) mainDispatcher: CoroutineDispatcher,
    ): PlaybackController {
        val skippedSongs = MutableSharedFlow<SkippedSong>(extraBufferCapacity = SKIPPED_SONGS_BUFFER)
        return MediaPlaybackController(
            mediaControllerConnection(context, onSkippedSong = { skippedSongs.tryEmit(it) }),
            applicationScope,
            mainDispatcher,
            skippedSongs,
        )
    }

    @Provides
    fun providesSavedQueueDao(database: PlaybackDatabase): SavedQueueDao = database.savedQueueDao()
}

private const val SKIPPED_SONGS_BUFFER = 8
