package com.goesplayer.data.repository

import com.goesplayer.data.datasource.LocalDataSource
import com.goesplayer.data.mapper.toMusic
import com.goesplayer.data.model.Music
import com.goesplayer.library.impl.data.MediaStoreSongSource
import javax.inject.Inject

class MusicRepository @Inject constructor(
    private val mediaStoreSongSource: MediaStoreSongSource,
    private val localDataSource: LocalDataSource,
) {
    suspend fun loadSongs(): List<Music> = mediaStoreSongSource
        .loadSongs()
        .orEmpty()
        .map { it.toMusic() }
        .apply {
            localDataSource.saveMusics(this)
        }
}
