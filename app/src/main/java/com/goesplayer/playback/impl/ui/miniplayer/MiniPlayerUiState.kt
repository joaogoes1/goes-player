package com.goesplayer.playback.impl.ui.miniplayer

sealed interface MiniPlayerUiState {
    data object Hidden : MiniPlayerUiState

    data class Showing(
        val title: String,
        val artist: String?,
        val artworkUri: String?,
        val isPlaying: Boolean,
    ) : MiniPlayerUiState
}
