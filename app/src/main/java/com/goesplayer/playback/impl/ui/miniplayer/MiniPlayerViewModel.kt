package com.goesplayer.playback.impl.ui.miniplayer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.goesplayer.playback.PlaybackController
import com.goesplayer.playback.PlayerState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class MiniPlayerViewModel @Inject constructor(
    private val playbackController: PlaybackController,
) : ViewModel() {

    val uiState: StateFlow<MiniPlayerUiState> = playbackController.state
        .map { it.toUiState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MiniPlayerUiState.Hidden)

    fun togglePlayPause() = playbackController.togglePlayPause()

    fun skipToPrevious() = playbackController.skipToPrevious()

    fun skipToNext() = playbackController.skipToNext()
}

private fun PlayerState.toUiState(): MiniPlayerUiState {
    val song = nowPlaying ?: return MiniPlayerUiState.Hidden
    return MiniPlayerUiState.Showing(
        title = song.title,
        artist = song.artist,
        artworkUri = song.artworkUri,
        isPlaying = isPlaying,
    )
}
