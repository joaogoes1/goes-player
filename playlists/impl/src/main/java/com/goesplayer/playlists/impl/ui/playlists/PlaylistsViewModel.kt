package com.goesplayer.playlists.impl.ui.playlists

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.goesplayer.playlists.CreatePlaylistResult
import com.goesplayer.playlists.PlaylistId
import com.goesplayer.playlists.PlaylistRepository
import com.goesplayer.playlists.impl.ui.PlaylistNameError
import com.goesplayer.core.designsystem.component.UserMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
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
    private val savedStateHandle: SavedStateHandle,
    private val playlistRepository: PlaylistRepository,
) : ViewModel() {

    private val dialog = MutableStateFlow<PlaylistsDialog>(
        if (savedStateHandle[CREATING] ?: false) PlaylistsDialog.Create() else PlaylistsDialog.None
    )
    private val userMessage = MutableStateFlow<UserMessage<PlaylistsMessage>?>(null)
    private var createJob: Job? = null
    private var submittedName: String? = null

    val uiState: StateFlow<PlaylistsUiState> = combine(
        playlistRepository.observePlaylists(),
        dialog,
        userMessage,
    ) { playlists, dialog, userMessage ->
        PlaylistsUiState.Loaded(playlists = playlists, dialog = dialog, userMessage = userMessage)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlaylistsUiState.Loading)

    fun openCreateDialog() {
        createJob?.cancel()
        show(PlaylistsDialog.Create())
    }

    fun onNameChange(name: String) {
        if (name == submittedName) return
        createJob?.cancel()
        dialog.update { if (it is PlaylistsDialog.Create) it.copy(nameError = null) else it }
    }

    fun createPlaylist(name: String) {
        if (dialog.value !is PlaylistsDialog.Create || createJob?.isActive == true) return
        submittedName = name
        createJob = viewModelScope.launch {
            when (playlistRepository.createPlaylist(name)) {
                is CreatePlaylistResult.Created -> show(PlaylistsDialog.None)
                CreatePlaylistResult.EmptyName -> showError(PlaylistNameError.Empty)
                CreatePlaylistResult.DuplicateName -> showError(PlaylistNameError.Duplicate)
            }
        }
    }

    fun requestDelete(id: PlaylistId) {
        val loaded = uiState.value as? PlaylistsUiState.Loaded ?: return
        val playlist = loaded.playlists.firstOrNull { it.id == id } ?: return
        show(PlaylistsDialog.ConfirmDelete(playlist))
    }

    fun confirmDelete() {
        val playlist = (dialog.value as? PlaylistsDialog.ConfirmDelete)?.playlist ?: return
        show(PlaylistsDialog.None)
        viewModelScope.launch {
            playlistRepository.deletePlaylist(playlist.id)
            userMessage.value = UserMessage(PlaylistsMessage.PlaylistDeleted)
        }
    }

    fun dismissDialog() {
        createJob?.cancel()
        show(PlaylistsDialog.None)
    }

    fun onMessageShown(id: Long) {
        userMessage.update { if (it?.id == id) null else it }
    }

    private fun show(newDialog: PlaylistsDialog) {
        dialog.value = newDialog
        savedStateHandle[CREATING] = newDialog is PlaylistsDialog.Create
    }

    private fun showError(error: PlaylistNameError) {
        dialog.update {
            if (it is PlaylistsDialog.Create) PlaylistsDialog.Create(error, it.failedAttempts + 1) else it
        }
    }

    private companion object {
        const val CREATING = "creating"
    }
}
