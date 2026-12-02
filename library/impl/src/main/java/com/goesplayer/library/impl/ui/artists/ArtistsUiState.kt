package com.goesplayer.library.impl.ui.artists

import com.goesplayer.library.Artist

sealed interface ArtistsUiState {
    data object Loading : ArtistsUiState

    data object Empty : ArtistsUiState

    data class Loaded(
        val artists: List<Artist>,
    ) : ArtistsUiState
}
