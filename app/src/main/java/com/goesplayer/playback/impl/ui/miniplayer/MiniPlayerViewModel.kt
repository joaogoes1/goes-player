package com.goesplayer.playback.impl.ui.miniplayer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.goesplayer.playback.PlaybackController
import com.goesplayer.playback.PlayerState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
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

    @OptIn(ExperimentalCoroutinesApi::class)
    val progress: StateFlow<Float> = playbackController.state
        .map { it.nowPlaying?.songId to it.durationMs }
        .distinctUntilChanged()
        .flatMapLatest { (songId, durationMs) ->
            if (songId == null || durationMs <= 0) {
                flowOf(0f)
            } else {
                playbackController.position.map { (it.toFloat() / durationMs).coerceIn(0f, 1f) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), 0f)

    fun togglePlayPause() = playbackController.togglePlayPause()

    fun skipToNext() = playbackController.skipToNext()
}

private fun PlayerState.toUiState(): MiniPlayerUiState {
    val song = nowPlaying ?: return MiniPlayerUiState.Hidden
    return MiniPlayerUiState.Showing(
        title = song.title,
        artist = song.artist,
        artworkUri = song.artworkUri,
        isPlaying = isPlaying,
        error = error,
    )
}
