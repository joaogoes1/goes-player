package com.goesplayer.library.impl.ui.genres

import com.goesplayer.library.Genre

sealed interface GenresUiState {
    data object Loading : GenresUiState

    data object Empty : GenresUiState

    data class Loaded(
        val genres: List<Genre>,
    ) : GenresUiState
}
