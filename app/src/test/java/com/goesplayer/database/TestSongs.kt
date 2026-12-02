package com.goesplayer.database

import com.goesplayer.library.impl.data.MediaStoreSong

fun mediaStoreSong(
    mediaStoreId: Long,
    title: String = "Song $mediaStoreId",
    artist: String = "Artist",
    artistId: Long = 1,
    album: String = "Album",
    albumId: Long = 1,
    genre: String? = "Rock",
    fileName: String = "song_$mediaStoreId.mp3",
    folderPath: String? = "Music",
) = MediaStoreSong(
    mediaStoreId = mediaStoreId,
    title = title,
    artist = artist,
    artistId = artistId,
    album = album,
    albumId = albumId,
    genre = genre,
    durationMs = 180_000,
    fileName = fileName,
    folderPath = folderPath,
    folderName = folderPath?.substringAfterLast('/'),
)
