package com.goesplayer.presentation.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.goesplayer.playback.PlaybackController
import com.goesplayer.presentation.PlayerViewState
import com.goesplayer.presentation.toPlayerViewState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val playbackController: PlaybackController,
) : ViewModel() {

    val uiState: StateFlow<PlayerViewState> = playbackController.state
        .map { it.toPlayerViewState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlayerViewState.Loading)

    val position: Flow<Long> = playbackController.position

    fun togglePlayPause() = playbackController.togglePlayPause()

    fun skipToPrevious() = playbackController.skipToPrevious()

    fun skipToNext() = playbackController.skipToNext()

    fun seekTo(positionMs: Long) = playbackController.seekTo(positionMs)

    fun toggleShuffle() = playbackController.toggleShuffle()

    fun cycleRepeatMode() = playbackController.cycleRepeatMode()
}
