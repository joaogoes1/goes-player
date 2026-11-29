package com.goesplayer.presentation.home

import com.goesplayer.library.Song
import com.goesplayer.playlists.Playlist

enum class HomeMessage {
    PlaylistNameEmpty,
    PlaylistNameDuplicate,
    SongAddedToPlaylist,
}

data class DuplicateSongPrompt(
    val song: Song,
    val playlist: Playlist,
)
