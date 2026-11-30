package com.goesplayer.library.impl.ui.collection

import com.goesplayer.library.Song

sealed interface CollectionUiState {
    data object Loading : CollectionUiState

    data object Gone : CollectionUiState

    data class Loaded(
        val title: String,
        val songs: List<Song>,
    ) : CollectionUiState
}
