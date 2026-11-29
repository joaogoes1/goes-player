package com.goesplayer.core.database.library

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "music")
data class MusicEntity(
    @PrimaryKey val musicId: Long,
    @ColumnInfo(name = "file_name") val fileName: String,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    @ColumnInfo(name = "song_uri") val songUri: String,
    @ColumnInfo(name = "folder_path") val folderPath: String?,
    @ColumnInfo(name = "folder_name") val folderName: String?,
    val durationInSeconds: Long
)
