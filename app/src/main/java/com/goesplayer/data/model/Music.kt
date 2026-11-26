package com.goesplayer.data.model

import android.net.Uri

data class Music(
    var id: Long,
    val fileName: String,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val songUri: Uri,
    val folderPath: String?,
    val folderName: String?,
    val durationInSeconds: Long
)
