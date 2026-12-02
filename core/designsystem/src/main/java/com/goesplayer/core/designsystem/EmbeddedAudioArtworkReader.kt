package com.goesplayer.core.designsystem

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

internal class EmbeddedAudioArtworkReader(
    private val context: Context,
    private val readDispatcher: CoroutineDispatcher,
) : AudioArtworkReader {

    override suspend fun read(uri: Uri, sizePx: Int): Bitmap? =
        withContext(readDispatcher) {
            val picture = readEmbeddedPicture(uri)
            ensureActive()
            picture?.let { decodeSampled(it, sizePx) }
        }

    private fun readEmbeddedPicture(uri: Uri): ByteArray? {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            return retriever.embeddedPicture
        } finally {
            retriever.release()
        }
    }

    private fun decodeSampled(data: ByteArray, sizePx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(data, 0, data.size, bounds)
        var sampleSize = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sampleSize * 2) >= sizePx) {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return BitmapFactory.decodeByteArray(data, 0, data.size, options)
    }
}
