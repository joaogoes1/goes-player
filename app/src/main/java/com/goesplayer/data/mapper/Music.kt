package com.goesplayer.data.mapper

import android.content.ContentUris
import android.provider.MediaStore
import androidx.core.net.toUri
import com.goesplayer.core.database.library.MusicEntity
import com.goesplayer.data.model.Music
import com.goesplayer.library.impl.data.MediaStoreSong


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

fun MediaStoreSong.toMusic(): Music =
    Music(
        id = mediaStoreId,
        fileName = fileName,
        title = title,
        artist = artist,
        album = album,
        genre = genre ?: MediaStore.UNKNOWN_STRING,
        songUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, mediaStoreId),
        folderPath = folderPath,
        folderName = folderName,
        durationInSeconds = durationMs / 1_000,
    )
