package com.goesplayer.core.database.library

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "song",
    indices = [Index(value = ["media_store_id"], unique = true)],
)
data class SongEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "media_store_id") val mediaStoreId: Long,
    val title: String,
    val artist: String,
    @ColumnInfo(name = "artist_id") val artistId: Long,
    val album: String,
    @ColumnInfo(name = "album_id") val albumId: Long,
    val genre: String?,
    @ColumnInfo(name = "duration_ms") val durationMs: Long,
    @ColumnInfo(name = "file_name") val fileName: String,
    @ColumnInfo(name = "folder_path") val folderPath: String?,
    @ColumnInfo(name = "folder_name") val folderName: String?,
)
