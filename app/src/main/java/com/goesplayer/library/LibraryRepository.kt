package com.goesplayer.library

import kotlinx.coroutines.flow.Flow

interface LibraryRepository {
    fun observeHasSongs(): Flow<Boolean>

    fun observeSongs(): Flow<List<Song>>

    fun observeSongs(ids: List<SongId>): Flow<List<Song>>

    fun observeSongs(collection: SongCollection): Flow<List<Song>>

    suspend fun getSongs(ids: List<SongId>): List<Song>

    fun observeArtists(): Flow<List<Artist>>

    fun observeAlbums(): Flow<List<Album>>

    fun observeGenres(): Flow<List<Genre>>

    fun observeFolders(): Flow<List<Folder>>
}
