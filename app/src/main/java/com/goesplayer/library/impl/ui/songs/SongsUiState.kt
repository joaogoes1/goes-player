package com.goesplayer.library.impl.ui.songs

import com.goesplayer.library.Song

sealed interface SongsUiState {
    data object Loading : SongsUiState

    data class Loaded(
        val songs: List<Song>,
        val optionsSong: Song? = null,
    ) : SongsUiState
}
