package com.goesplayer.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.goesplayer.library.SongId
import com.goesplayer.playback.PlaybackController
import com.goesplayer.presentation.PlayerViewState
import com.goesplayer.presentation.toPlayerViewState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val playbackController: PlaybackController,
) : ViewModel() {

    val playerViewState: StateFlow<PlayerViewState> = playbackController.state
        .map { it.toPlayerViewState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlayerViewState.Loading)

    fun playSongs(queue: List<SongId>, startIndex: Int) {
        if (playbackController.state.value.nowPlaying?.songId == queue[startIndex]) return
        playbackController.play(queue, startIndex)
    }

    fun togglePlayPause() = playbackController.togglePlayPause()

    fun skipToPrevious() = playbackController.skipToPrevious()

    fun skipToNext() = playbackController.skipToNext()
}
