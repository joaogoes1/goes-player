package com.goesplayer.core.designsystem

import android.content.ContentResolver
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.os.OperationCanceledException
import android.util.Size
import androidx.annotation.RequiresApi
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.IOException
import kotlin.coroutines.resume

@RequiresApi(Build.VERSION_CODES.Q)
internal class ThumbnailAudioArtworkReader(
    private val contentResolver: ContentResolver,
    private val readDispatcher: CoroutineDispatcher,
) : AudioArtworkReader {

    override suspend fun read(uri: Uri, sizePx: Int): Bitmap? =
        withContext(readDispatcher) {
            try {
                loadThumbnail(uri, sizePx)
            } catch (e: IOException) {
                ensureActive()
                throw e
            } catch (_: OperationCanceledException) {
                ensureActive()
                null
            }
        }

    private suspend fun loadThumbnail(uri: Uri, sizePx: Int): Bitmap =
        suspendCancellableCoroutine { continuation ->
            val signal = CancellationSignal()
            continuation.invokeOnCancellation { signal.cancel() }
            continuation.resume(contentResolver.loadThumbnail(uri, Size(sizePx, sizePx), signal))
        }
}
