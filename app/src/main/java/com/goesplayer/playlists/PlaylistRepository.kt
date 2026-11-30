package com.goesplayer.playlists

import com.goesplayer.library.SongId
import kotlinx.coroutines.flow.Flow

interface PlaylistRepository {
    fun observePlaylists(): Flow<List<Playlist>>

    fun observePlaylist(id: PlaylistId): Flow<Playlist?>

    fun observeEntries(id: PlaylistId): Flow<List<PlaylistEntry>>

    suspend fun createPlaylist(name: String): CreatePlaylistResult

    suspend fun deletePlaylist(id: PlaylistId)

    suspend fun addSong(id: PlaylistId, songId: SongId, allowDuplicate: Boolean = false): AddToPlaylistResult

    suspend fun removeEntry(id: PlaylistId, position: Int)
}
