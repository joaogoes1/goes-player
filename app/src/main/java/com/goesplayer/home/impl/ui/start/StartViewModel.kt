package com.goesplayer.home.impl.ui.start

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.goesplayer.playback.PlaybackController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class StartViewModel @Inject constructor(
    playbackController: PlaybackController,
) : ViewModel() {

    val uiState: StateFlow<StartUiState> = playbackController.state
        .map { state ->
            val song = state.nowPlaying ?: return@map StartUiState.NoSong
            StartUiState.LastSong(title = song.title, artist = song.artist, artworkUri = song.artworkUri)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StartUiState.NoSong)
}
