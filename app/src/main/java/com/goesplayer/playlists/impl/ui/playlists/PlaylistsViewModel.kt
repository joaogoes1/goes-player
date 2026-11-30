package com.goesplayer.playlists.impl.ui.playlists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.goesplayer.playlists.CreatePlaylistResult
import com.goesplayer.playlists.PlaylistId
import com.goesplayer.playlists.PlaylistRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PlaylistsViewModel @Inject constructor(
    private val playlistRepository: PlaylistRepository,
) : ViewModel() {

    private val dialog = MutableStateFlow<PlaylistsDialog>(PlaylistsDialog.None)
    private val userMessage = MutableStateFlow<PlaylistsMessage?>(null)

    val uiState: StateFlow<PlaylistsUiState> = combine(
        playlistRepository.observePlaylists(),
        dialog,
        userMessage,
    ) { playlists, dialog, userMessage ->
        PlaylistsUiState.Loaded(playlists = playlists, dialog = dialog, userMessage = userMessage)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlaylistsUiState.Loading)

    fun openCreateDialog() {
        dialog.value = PlaylistsDialog.Create()
    }

    fun onNameChange() {
        dialog.update { if (it is PlaylistsDialog.Create) PlaylistsDialog.Create() else it }
    }

    fun createPlaylist(name: String) {
        viewModelScope.launch {
            dialog.value = when (playlistRepository.createPlaylist(name)) {
                is CreatePlaylistResult.Created -> PlaylistsDialog.None
                CreatePlaylistResult.EmptyName -> PlaylistsDialog.Create(PlaylistNameError.Empty)
                CreatePlaylistResult.DuplicateName -> PlaylistsDialog.Create(PlaylistNameError.Duplicate)
            }
        }
    }

    fun requestDelete(id: PlaylistId) {
        val loaded = uiState.value as? PlaylistsUiState.Loaded ?: return
        val playlist = loaded.playlists.firstOrNull { it.id == id } ?: return
        dialog.value = PlaylistsDialog.ConfirmDelete(playlist)
    }

    fun confirmDelete() {
        val playlist = (dialog.value as? PlaylistsDialog.ConfirmDelete)?.playlist ?: return
        dialog.value = PlaylistsDialog.None
        viewModelScope.launch {
            playlistRepository.deletePlaylist(playlist.id)
            userMessage.value = PlaylistsMessage.PlaylistDeleted
        }
    }

    fun dismissDialog() {
        dialog.value = PlaylistsDialog.None
    }

    fun onMessageShown() {
        userMessage.value = null
    }
}
