package com.goesplayer.playback.impl

import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.goesplayer.data.model.Music
import com.goesplayer.library.SongId

internal fun SongId.toMediaId(): String = value.toString()

internal fun String.toSongIdOrNull(): SongId? = toLongOrNull()?.let(::SongId)

/**
 * A capa é só a uri do arquivo: o `BitmapLoader` do serviço extrai a imagem embutida quando precisa.
 * Bytes de capa nunca vão no [MediaItem].
 */
internal fun Music.toMediaItem(): MediaItem =
    MediaItem.Builder()
        .setMediaId(SongId(id).toMediaId())
        .setUri(songUri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .setArtworkUri(songUri)
                .setIsBrowsable(false)
                .setIsPlayable(true)
                .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                .build()
        )
        .build()
