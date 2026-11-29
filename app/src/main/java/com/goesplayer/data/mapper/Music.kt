package com.goesplayer.data.mapper

import androidx.core.net.toUri
import com.goesplayer.data.model.Music
import com.goesplayer.library.Song

private const val UNKNOWN_GENRE = "<unknown>"

fun Song.toMusic(): Music =
    Music(
        id = id.value,
        title = title,
        artist = artist,
        album = album,
        genre = genre ?: UNKNOWN_GENRE,
        songUri = uri.toUri(),
        folderPath = folderPath,
        folderName = folderName,
        durationInSeconds = durationMs / 1_000,
    )
