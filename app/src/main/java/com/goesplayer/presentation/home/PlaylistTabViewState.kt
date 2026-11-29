package com.goesplayer.presentation.home

import com.goesplayer.playlists.Playlist

sealed class PlaylistTabViewState {
    data object Loading : PlaylistTabViewState()
    data class Success(
        val playlists: List<Playlist>
    ) : PlaylistTabViewState()
}
