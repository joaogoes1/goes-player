package com.goesplayer.playback.impl

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import coil3.ImageLoader
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Precision
import coil3.toBitmap
import com.goesplayer.core.designsystem.AudioArtwork
import com.goesplayer.core.designsystem.MAX_AUDIO_ARTWORK_SIZE_PX
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.guava.future

@OptIn(UnstableApi::class)
class ImageLoaderBitmapLoader(
    private val context: Context,
    private val imageLoader: ImageLoader,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher,
) : BitmapLoader {

    override fun supportsMimeType(mimeType: String): Boolean =
        Util.isBitmapFactorySupportedMimeType(mimeType)

    override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> =
        scope.future(ioDispatcher) { load(data) }

    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> =
        scope.future(ioDispatcher) { load(AudioArtwork(uri)) }

    private suspend fun load(data: Any): Bitmap {
        val request = ImageRequest.Builder(context)
            .data(data)
            .size(MAX_AUDIO_ARTWORK_SIZE_PX)
            .precision(Precision.INEXACT)
            .allowHardware(false)
            .build()
        return when (val result = imageLoader.execute(request)) {
            is SuccessResult -> result.image.toBitmap()
            is ErrorResult -> throw result.throwable
        }
    }
}
