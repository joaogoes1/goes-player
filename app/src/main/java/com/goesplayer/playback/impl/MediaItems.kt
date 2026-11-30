package com.goesplayer.playback.impl

import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.core.net.toUri
import com.goesplayer.library.Song
import com.goesplayer.library.SongId

internal fun SongId.toMediaId(): String = value.toString()

internal fun String.toSongIdOrNull(): SongId? = toLongOrNull()?.let(::SongId)

/**
 * A capa é só a uri do arquivo: o `BitmapLoader` do serviço extrai a imagem embutida quando precisa.
 * Bytes de capa nunca vão no [MediaItem].
 */
internal fun Song.toMediaItem(unknownArtist: String): MediaItem =
    MediaItem.Builder()
        .setMediaId(id.toMediaId())
        .setUri(uri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist ?: unknownArtist)
                .setAlbumTitle(album)
                .setArtworkUri(uri.toUri())
                .setIsBrowsable(false)
                .setIsPlayable(true)
                .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                .build()
        )
        .build()
