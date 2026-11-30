package com.goesplayer.library.impl.ui.collection

import com.goesplayer.library.Song

sealed interface CollectionUiState {
    data object Loading : CollectionUiState

    data object Gone : CollectionUiState

    data class Loaded(
        val title: CollectionTitle,
        val songs: List<Song>,
    ) : CollectionUiState
}

sealed interface CollectionTitle {
    data class Named(val text: String) : CollectionTitle
    data object UnknownArtist : CollectionTitle
    data object UnknownAlbum : CollectionTitle
    data object UnknownGenre : CollectionTitle
}
