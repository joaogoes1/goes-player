package com.goesplayer.playback.impl

import android.net.Uri
import androidx.core.graphics.createBitmap
import coil3.ImageLoader
import coil3.asImage
import coil3.decode.DataSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.ImageFetchResult
import coil3.request.Options
import coil3.size.Size
import com.goesplayer.core.designsystem.AudioArtwork
import kotlinx.coroutines.CompletableDeferred
import java.io.IOException

class FakeArtworkFetcherFactory : Fetcher.Factory<AudioArtwork> {

    data class Fetch(val uri: Uri, val size: Size)

    val colors = mutableMapOf<Uri, Int>()

    val fetches = mutableListOf<Fetch>()

    val started = CompletableDeferred<Unit>()

    var gate: CompletableDeferred<Unit>? = null

    var interrupted = false
        private set

    override fun create(data: AudioArtwork, options: Options, imageLoader: ImageLoader) =
        object : Fetcher {
            override suspend fun fetch(): FetchResult {
                fetches += Fetch(data.uri, options.size)
                started.complete(Unit)
                interrupted = true
                gate?.await()
                interrupted = false
                val color = colors[data.uri] ?: throw IOException("No artwork")
                val bitmap = createBitmap(90, 90).apply { eraseColor(color) }
                return ImageFetchResult(bitmap.asImage(shareable = true), isSampled = false, DataSource.DISK)
            }
        }
}
