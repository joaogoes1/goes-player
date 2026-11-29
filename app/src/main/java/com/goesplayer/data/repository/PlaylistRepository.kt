package com.goesplayer.data.repository

import com.goesplayer.data.mapper.toMusic
import com.goesplayer.data.model.Music
import com.goesplayer.data.model.Playlist
import com.goesplayer.library.SongId
import com.goesplayer.playlists.PlaylistId
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import com.goesplayer.playlists.PlaylistRepository as PlaylistStore

class PlaylistRepository @Inject constructor(
    private val playlists: PlaylistStore,
) {
    suspend fun deletePlaylist(playlistId: Long) =
        playlists.deletePlaylist(PlaylistId(playlistId))

    suspend fun loadPlaylists(): List<Playlist> =
        playlists.observePlaylists().first().map { Playlist(it.id.value, it.name) }

    suspend fun createPlaylist(playlistName: String) =
        playlists.createPlaylist(playlistName)

    suspend fun addToPlaylist(music: Music, playlist: Playlist) =
        playlists.addSong(PlaylistId(playlist.id), SongId(music.id))

    suspend fun loadPlaylistMusics(playlistId: Long): List<Music> =
        playlists.observeEntries(PlaylistId(playlistId)).first().map { it.song.toMusic() }
}
