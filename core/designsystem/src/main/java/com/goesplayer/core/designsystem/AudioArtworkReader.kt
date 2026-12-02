package com.goesplayer.core.designsystem

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.CoroutineDispatcher

private const val MAX_PARALLEL_READS = 4

internal interface AudioArtworkReader {
    suspend fun read(uri: Uri, sizePx: Int): Bitmap?
}

internal fun audioArtworkReader(context: Context, ioDispatcher: CoroutineDispatcher): AudioArtworkReader {
    val readDispatcher = ioDispatcher.limitedParallelism(MAX_PARALLEL_READS)
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        ThumbnailAudioArtworkReader(context.contentResolver, readDispatcher)
    } else {
        EmbeddedAudioArtworkReader(context, readDispatcher)
    }
}
