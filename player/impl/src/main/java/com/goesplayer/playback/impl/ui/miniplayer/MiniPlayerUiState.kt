package com.goesplayer.playback.impl.ui.miniplayer

import com.goesplayer.playback.PlaybackError

sealed interface MiniPlayerUiState {
    data object Hidden : MiniPlayerUiState

    data class Showing(
        val title: String,
        val artist: String?,
        val artworkUri: String?,
        val isPlaying: Boolean,
        val error: PlaybackError? = null,
    ) : MiniPlayerUiState
}
