package com.goesplayer.playlists.impl.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.goesplayer.library.SongId
import com.goesplayer.playback.PlaybackController
import com.goesplayer.playlists.PlaylistDetailRoute
import com.goesplayer.playlists.PlaylistEntry
import com.goesplayer.playlists.PlaylistId
import com.goesplayer.playlists.PlaylistRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PlaylistDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val playlistRepository: PlaylistRepository,
    private val playbackController: PlaybackController,
) : ViewModel() {

    private val playlistId = PlaylistId(savedStateHandle.toRoute<PlaylistDetailRoute>().playlistId)
    private val removeRequest = MutableStateFlow<RemoveRequest?>(null)

    val uiState: StateFlow<PlaylistDetailUiState> = combine(
        playlistRepository.observePlaylist(playlistId),
        playlistRepository.observeEntries(playlistId),
        removeRequest,
    ) { playlist, entries, request ->
        if (playlist == null) {
            PlaylistDetailUiState.Gone
        } else {
            PlaylistDetailUiState.Loaded(
                name = playlist.name,
                entries = entries,
                entryToRemove = entries.firstOrNull {
                    it.position == request?.position && it.song.id == request.songId
                },
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlaylistDetailUiState.Loading)

    private val loadedEntries: List<PlaylistEntry>
        get() = (uiState.value as? PlaylistDetailUiState.Loaded)?.entries.orEmpty()

    fun play(position: Int) {
        val entries = loadedEntries
        val startIndex = entries.indexOfFirst { it.position == position }
        if (startIndex < 0) return
        playbackController.play(entries.map { it.song.id }, startIndex)
    }

    fun requestRemove(position: Int) {
        val entry = loadedEntries.firstOrNull { it.position == position } ?: return
        removeRequest.value = RemoveRequest(entry.position, entry.song.id)
    }

    fun dismissRemove() {
        removeRequest.value = null
    }

    fun confirmRemove() {
        val entry = (uiState.value as? PlaylistDetailUiState.Loaded)?.entryToRemove ?: return
        removeRequest.value = null
        viewModelScope.launch { playlistRepository.removeEntry(playlistId, entry.position) }
    }

    private data class RemoveRequest(val position: Int, val songId: SongId)
}
