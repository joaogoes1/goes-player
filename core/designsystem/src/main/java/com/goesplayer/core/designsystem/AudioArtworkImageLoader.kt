package com.goesplayer.core.designsystem

import android.content.Context
import coil3.ImageLoader
import kotlinx.coroutines.CoroutineDispatcher

internal fun audioArtworkImageLoader(
    context: Context,
    ioDispatcher: CoroutineDispatcher,
    reader: AudioArtworkReader = audioArtworkReader(context, ioDispatcher),
): ImageLoader =
    ImageLoader.Builder(context)
        .components {
            add(AudioArtworkKeyer())
            add(AudioArtworkFetcher.Factory(reader))
        }
        .fetcherCoroutineContext(ioDispatcher)
        .decoderCoroutineContext(ioDispatcher)
        .diskCache(null)
        .build()
