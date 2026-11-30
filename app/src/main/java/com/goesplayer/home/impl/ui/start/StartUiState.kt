package com.goesplayer.home.impl.ui.start

sealed interface StartUiState {
    data object NoSong : StartUiState

    data class LastSong(
        val title: String,
        val artist: String?,
        val artworkUri: String?,
    ) : StartUiState
}
