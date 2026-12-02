package com.goesplayer.home.impl.ui.start

import com.goesplayer.playlists.Playlist

sealed interface StartUiState {
    data object Loading : StartUiState

    data object EmptyLibrary : StartUiState

    data class Loaded(
        val continueListening: ContinueListening?,
        val playlists: List<Playlist>,
    ) : StartUiState
}

data class ContinueListening(
    val title: String,
    val artist: String?,
    val album: String?,
    val artworkUri: String?,
    val status: ListeningStatus,
)

sealed interface ListeningStatus {
    data object Playing : ListeningStatus

    data class Paused(val positionMs: Long, val durationMs: Long) : ListeningStatus
}
