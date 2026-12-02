package com.goesplayer.library

data class Song(
    val id: SongId,
    val title: String,
    val artist: String?,
    val artistId: ArtistId,
    val album: String?,
    val albumId: AlbumId,
    val genre: String?,
    val durationMs: Long,
    val uri: String,
    val folderPath: String?,
    val folderName: String?,
)
