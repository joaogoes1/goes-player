package com.goesplayer.presentation.playlistdetails

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.distinctUntilChanged
import androidx.lifecycle.viewModelScope
import com.goesplayer.core.common.Dispatcher
import com.goesplayer.core.common.GoesDispatchers
import com.goesplayer.data.model.Music
import com.goesplayer.data.repository.PlaylistRepository
import com.goesplayer.library.SongId
import com.goesplayer.playback.PlaybackController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.launch
import javax.inject.Inject


sealed class PlaylistDetailsViewState {
    data object Error : PlaylistDetailsViewState()
    data object Empty : PlaylistDetailsViewState()
    data object Loading : PlaylistDetailsViewState()
    data class Success(val musicList: List<Music>) : PlaylistDetailsViewState()
}

@HiltViewModel
class PlaylistDetailsViewModel @Inject constructor(
    private val playlistRepository: PlaylistRepository,
    private val playbackController: PlaybackController,
    @param:Dispatcher(GoesDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val _viewState = MutableLiveData<PlaylistDetailsViewState>(
        PlaylistDetailsViewState.Loading,
    )
    val viewState: LiveData<PlaylistDetailsViewState>
        get() = _viewState.distinctUntilChanged()

    fun play(queue: List<SongId>, startIndex: Int) = playbackController.play(queue, startIndex)

    fun loadDetails(playlistId: Long) {
        viewModelScope.launch(ioDispatcher) {
            try {
                playlistRepository.loadPlaylistMusics(playlistId).apply {
                    val state = if (isEmpty())
                        PlaylistDetailsViewState.Empty
                    else
                        PlaylistDetailsViewState.Success(this)
                    _viewState.postValue(state)
                }
            } catch (_: Exception) {
                _viewState.postValue(PlaylistDetailsViewState.Error)
            }
        }
    }
}
