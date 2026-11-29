package com.goesplayer.data.mapper

import androidx.core.net.toUri
import com.goesplayer.core.database.library.MusicEntity
import com.goesplayer.data.model.Music


fun Music.toEntity(): MusicEntity =
    MusicEntity(
        musicId = id,
        fileName = fileName,
        title = title,
        artist = artist,
        album = album,
        genre = genre,
        songUri = songUri.toString(),
        folderPath = folderPath,
        folderName = folderName,
        durationInSeconds = durationInSeconds,
    )

fun List<Music>.toEntity(): List<MusicEntity> =
    map { it.toEntity() }

fun MusicEntity.toModel(): Music =
    Music(
        id = musicId,
        fileName = fileName,
        title = title,
        artist = artist,
        album = album,
        genre = genre,
        songUri = songUri.toUri(),
        folderPath = folderPath,
        folderName = folderName,
        durationInSeconds = durationInSeconds,
    )

fun List<MusicEntity>.toModel(): List<Music> =
    map { it.toModel() }
