package com.goesplayer.playback.impl.ui.player

import com.goesplayer.playback.RepeatMode

sealed interface PlayerUiState {
    data object Loading : PlayerUiState

    data object Empty : PlayerUiState

    data class Playing(
        val title: String,
        val artist: String?,
        val artworkUri: String?,
        val durationMs: Long,
        val positionMs: Long,
        val isPlaying: Boolean,
        val shuffleEnabled: Boolean,
        val repeatMode: RepeatMode,
    ) : PlayerUiState
}
