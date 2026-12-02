package com.goesplayer.core.designsystem

import android.graphics.Bitmap
import android.net.Uri
import androidx.core.graphics.createBitmap
import kotlinx.coroutines.CompletableDeferred

internal class FakeAudioArtworkReader : AudioArtworkReader {

    data class Read(val uri: Uri, val sizePx: Int)

    private val colors = mutableMapOf<Uri, Int>()

    val reads = mutableListOf<Read>()

    var gate: CompletableDeferred<Unit>? = null

    var failure: Exception? = null

    var cancelled = false
        private set

    fun addArtwork(uri: Uri, color: Int) {
        colors[uri] = color
    }

    override suspend fun read(uri: Uri, sizePx: Int): Bitmap? {
        reads += Read(uri, sizePx)
        var finished = false
        try {
            gate?.await()
            finished = true
        } finally {
            cancelled = !finished
        }
        failure?.let { throw it }
        return colors[uri]?.let { color -> createBitmap(90, 90).apply { eraseColor(color) } }
    }
}
