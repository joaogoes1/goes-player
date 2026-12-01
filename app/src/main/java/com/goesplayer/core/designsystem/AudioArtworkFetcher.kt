package com.goesplayer.core.designsystem

import coil3.ImageLoader
import coil3.asImage
import coil3.decode.DataSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.ImageFetchResult
import coil3.key.Keyer
import coil3.request.Options
import java.io.IOException

internal class AudioArtworkUnavailableException(artwork: AudioArtwork) :
    IOException("No artwork available for ${artwork.uri}")

internal class AudioArtworkFetcher(
    private val artwork: AudioArtwork,
    private val options: Options,
    private val reader: AudioArtworkReader,
) : Fetcher {

    override suspend fun fetch(): FetchResult {
        val bitmap = reader.read(artwork.uri, options.size.toAudioArtworkSizePx())
            ?: throw AudioArtworkUnavailableException(artwork)
        return ImageFetchResult(
            image = bitmap.asImage(shareable = true),
            isSampled = false,
            dataSource = DataSource.DISK,
        )
    }

    class Factory(private val reader: AudioArtworkReader) : Fetcher.Factory<AudioArtwork> {
        override fun create(data: AudioArtwork, options: Options, imageLoader: ImageLoader): Fetcher =
            AudioArtworkFetcher(data, options, reader)
    }
}

internal class AudioArtworkKeyer : Keyer<AudioArtwork> {
    override fun key(data: AudioArtwork, options: Options): String =
        "audio_artwork:${options.size.toAudioArtworkSizePx()}:${data.uri}"
}
