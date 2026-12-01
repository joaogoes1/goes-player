package com.goesplayer.library.impl.ui.albums

import com.goesplayer.library.Album

sealed interface AlbumsUiState {
    data object Loading : AlbumsUiState

    data object Empty : AlbumsUiState

    data class Loaded(
        val albums: List<Album>,
    ) : AlbumsUiState
}
