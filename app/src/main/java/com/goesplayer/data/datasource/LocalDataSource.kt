package com.goesplayer.data.datasource

import com.goesplayer.core.database.playlists.PlaylistEntity
import com.goesplayer.core.database.playlists.PlaylistSongCrossRef
import com.goesplayer.data.mapper.toEntity
import com.goesplayer.data.mapper.toModel
import com.goesplayer.data.model.Music
import com.goesplayer.data.model.Playlist
import com.goesplayer.library.impl.data.MusicDao
import com.goesplayer.playlists.impl.data.PlaylistDao
import javax.inject.Inject

class LocalDataSource @Inject constructor(
    private val musicDao: MusicDao,
    private val playlistDao: PlaylistDao,
) {
    suspend fun createPlaylist(name: String) {
        playlistDao.insert(PlaylistEntity(name = name))
    }

    suspend fun addToPlaylist(playlist: Long, music: Long) {
        playlistDao.insertMusic(PlaylistSongCrossRef(playlist, music))
    }

    suspend fun loadPlaylists(): List<Playlist> =
        playlistDao.getAll()
            .toModel()

    suspend fun deletePlaylist(id: Long) =
        playlistDao.delete(id)

    suspend fun loadPlaylistMusics(playlistId: Long) =
        playlistDao.getPlaylistWithSongs(playlistId)
            .musics
            .toModel()

    suspend fun saveMusics(musics: List<Music>) =
        musicDao.insertAll(musics.toEntity())
}
