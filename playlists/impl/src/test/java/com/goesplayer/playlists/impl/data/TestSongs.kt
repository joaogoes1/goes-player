package com.goesplayer.playlists.impl.data

import com.goesplayer.core.database.library.SongEntity

fun songEntity(id: Long) = SongEntity(
    id = id,
    mediaStoreId = id,
    title = "Song $id",
    artist = "Artist",
    artistId = 1,
    album = "Album",
    albumId = 1,
    genre = "Rock",
    durationMs = 180_000,
    fileName = "song_$id.mp3",
    folderPath = "Music",
    folderName = "Music",
)
