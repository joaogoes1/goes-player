package com.goesplayer.presentation.home

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.distinctUntilChanged
import androidx.lifecycle.viewModelScope
import com.goesplayer.core.common.Dispatcher
import com.goesplayer.core.common.GoesDispatchers
import com.goesplayer.data.model.Music
import com.goesplayer.data.model.Playlist
import com.goesplayer.data.repository.PlaylistRepository
import com.goesplayer.library.SongId
import com.goesplayer.playback.PlaybackController
import com.goesplayer.presentation.PlayerViewState
import com.goesplayer.presentation.toPlayerViewState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val playlistRepository: PlaylistRepository,
    private val playbackController: PlaybackController,
    @param:Dispatcher(GoesDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val _playlistTabViewState =
        MutableLiveData<PlaylistTabViewState>(PlaylistTabViewState.Loading)
    val playlistTabViewState: LiveData<PlaylistTabViewState> =
        _playlistTabViewState.distinctUntilChanged()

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

    fun deletePlaylist(playlistId: Long): Boolean {
        try {
            viewModelScope.launch {
                playlistRepository.deletePlaylist(playlistId)
                playlistRepository.loadPlaylists().apply {
                    _playlistTabViewState.postValue(PlaylistTabViewState.Success(this))
                }
            }
            return true
        } catch (e: Exception) {
            return false
        }
    }

    fun loadPlaylists() {
        viewModelScope.launch(ioDispatcher) {
            try {
                val results = playlistRepository.loadPlaylists()
                _playlistTabViewState.postValue(PlaylistTabViewState.Success(results))
            } catch (e: Exception) {
                _playlistTabViewState.postValue(PlaylistTabViewState.Error)
            }
        }
    }

    fun createPlaylist(playlistName: String) {
        viewModelScope.launch(ioDispatcher) {
            try {
                playlistRepository.createPlaylist(playlistName)
                loadPlaylists()
            } catch (_: Exception) {
            }
        }
    }

    fun addMusicToPlaylist(music: Music, playlist: Playlist): Boolean {
        try {
            viewModelScope.launch {
                playlistRepository.addToPlaylist(music, playlist)
            }
            return true
        } catch (e: Exception) {
            return false
        }
    }

    fun getPlaylist(): Flow<SearchPlaylistsState> = flow {
        emit(SearchPlaylistsState.Loading)
        try {
            emit(SearchPlaylistsState.Success(playlistRepository.loadPlaylists()))
        } catch (e: Exception) {
            emit(SearchPlaylistsState.Error)
        }
    }
}

sealed class SearchPlaylistsState {
    data object Error : SearchPlaylistsState()
    data object Loading : SearchPlaylistsState()
    data class Success(val list: List<Playlist>) : SearchPlaylistsState()
}
