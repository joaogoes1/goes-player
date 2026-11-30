package com.goesplayer.playlists.impl.ui.detail

import com.goesplayer.playlists.PlaylistEntry

sealed interface PlaylistDetailUiState {
    data object Loading : PlaylistDetailUiState

    data object Gone : PlaylistDetailUiState

    data class Loaded(
        val name: String,
        val entries: List<PlaylistEntry>,
        val entryToRemove: PlaylistEntry? = null,
    ) : PlaylistDetailUiState
}
