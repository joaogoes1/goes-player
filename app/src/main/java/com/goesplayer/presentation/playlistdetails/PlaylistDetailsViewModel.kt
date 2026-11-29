package com.goesplayer.presentation.playlistdetails

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.goesplayer.library.SongId
import com.goesplayer.playback.PlaybackController
import com.goesplayer.playlists.PlaylistEntry
import com.goesplayer.playlists.PlaylistId
import com.goesplayer.playlists.PlaylistRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed class PlaylistDetailsViewState {
    data object Empty : PlaylistDetailsViewState()
    data object Loading : PlaylistDetailsViewState()
    data class Success(val entries: List<PlaylistEntry>) : PlaylistDetailsViewState()
}

@HiltViewModel
class PlaylistDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    playlistRepository: PlaylistRepository,
    private val playbackController: PlaybackController,
) : ViewModel() {

    private val playlistId = PlaylistId(savedStateHandle.toRoute<PlaylistDetailsRouteConfig>().playlistId)

    val viewState: StateFlow<PlaylistDetailsViewState> = playlistRepository.observeEntries(playlistId)
        .map { entries ->
            if (entries.isEmpty()) PlaylistDetailsViewState.Empty else PlaylistDetailsViewState.Success(entries)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlaylistDetailsViewState.Loading)

    fun play(queue: List<SongId>, startIndex: Int) = playbackController.play(queue, startIndex)
}
