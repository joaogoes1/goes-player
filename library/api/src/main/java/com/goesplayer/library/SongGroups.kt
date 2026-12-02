package com.goesplayer.library

@JvmInline
value class ArtistId(val value: Long)

@JvmInline
value class AlbumId(val value: Long)

data class Artist(
    val id: ArtistId,
    val name: String?,
    val albumCount: Int,
    val songCount: Int,
)

data class Album(
    val id: AlbumId,
    val title: String?,
    val artist: String?,
    val songCount: Int,
    val artworkUri: String,
)

data class Genre(
    val name: String?,
    val songCount: Int,
)

data class Folder(
    val path: String,
    val name: String,
    val songCount: Int,
)

sealed interface SongCollection {
    data class ByArtist(val id: ArtistId) : SongCollection
    data class ByAlbum(val id: AlbumId) : SongCollection
    data class ByGenre(val name: String?) : SongCollection
    data class ByFolder(val path: String) : SongCollection
}
