package com.goesplayer.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.goesplayer.library.Song
import com.goesplayer.library.SongId
import com.goesplayer.playback.PlaybackController
import com.goesplayer.playlists.AddToPlaylistResult
import com.goesplayer.playlists.CreatePlaylistResult
import com.goesplayer.playlists.Playlist
import com.goesplayer.playlists.PlaylistId
import com.goesplayer.playlists.PlaylistRepository
import com.goesplayer.presentation.PlayerViewState
import com.goesplayer.presentation.toPlayerViewState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val playlistRepository: PlaylistRepository,
    private val playbackController: PlaybackController,
) : ViewModel() {

    val playlistTabViewState: StateFlow<PlaylistTabViewState> = playlistRepository.observePlaylists()
        .map<List<Playlist>, PlaylistTabViewState> { PlaylistTabViewState.Success(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlaylistTabViewState.Loading)

    val playerViewState: StateFlow<PlayerViewState> = playbackController.state
        .map { it.toPlayerViewState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlayerViewState.Loading)

    private val _userMessage = MutableStateFlow<HomeMessage?>(null)
    val userMessage: StateFlow<HomeMessage?> = _userMessage.asStateFlow()

    private val _duplicateSongPrompt = MutableStateFlow<DuplicateSongPrompt?>(null)
    val duplicateSongPrompt: StateFlow<DuplicateSongPrompt?> = _duplicateSongPrompt.asStateFlow()

    fun playSongs(queue: List<SongId>, startIndex: Int) {
        if (playbackController.state.value.nowPlaying?.songId == queue[startIndex]) return
        playbackController.play(queue, startIndex)
    }

    fun togglePlayPause() = playbackController.togglePlayPause()

    fun skipToPrevious() = playbackController.skipToPrevious()

    fun skipToNext() = playbackController.skipToNext()

    fun deletePlaylist(playlistId: PlaylistId): Boolean {
        viewModelScope.launch { playlistRepository.deletePlaylist(playlistId) }
        return true
    }

    fun createPlaylist(playlistName: String) {
        viewModelScope.launch {
            _userMessage.value = when (playlistRepository.createPlaylist(playlistName)) {
                is CreatePlaylistResult.Created -> null
                CreatePlaylistResult.EmptyName -> HomeMessage.PlaylistNameEmpty
                CreatePlaylistResult.DuplicateName -> HomeMessage.PlaylistNameDuplicate
            }
        }
    }

    fun addSongToPlaylist(song: Song, playlist: Playlist) {
        viewModelScope.launch {
            when (playlistRepository.addSong(playlist.id, song.id)) {
                AddToPlaylistResult.Added -> _userMessage.value = HomeMessage.SongAddedToPlaylist
                AddToPlaylistResult.AlreadyInPlaylist -> _duplicateSongPrompt.value = DuplicateSongPrompt(song, playlist)
                AddToPlaylistResult.SongUnavailable -> _userMessage.value = HomeMessage.SongUnavailable
            }
        }
    }

    fun confirmDuplicateSong() {
        val prompt = _duplicateSongPrompt.value ?: return
        _duplicateSongPrompt.value = null
        viewModelScope.launch {
            _userMessage.value = when (playlistRepository.addSong(prompt.playlist.id, prompt.song.id, allowDuplicate = true)) {
                AddToPlaylistResult.SongUnavailable -> HomeMessage.SongUnavailable
                else -> HomeMessage.SongAddedToPlaylist
            }
        }
    }

    fun dismissDuplicateSong() {
        _duplicateSongPrompt.value = null
    }

    fun onMessageShown() {
        _userMessage.value = null
    }

    fun getPlaylist(): Flow<SearchPlaylistsState> = flow {
        emit(SearchPlaylistsState.Loading)
        emit(SearchPlaylistsState.Success(playlistRepository.observePlaylists().first()))
    }
}

sealed class SearchPlaylistsState {
    data object Loading : SearchPlaylistsState()
    data class Success(val list: List<Playlist>) : SearchPlaylistsState()
}
