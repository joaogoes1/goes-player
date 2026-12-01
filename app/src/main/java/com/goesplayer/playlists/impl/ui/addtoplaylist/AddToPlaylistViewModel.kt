package com.goesplayer.playlists.impl.ui.addtoplaylist

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.goesplayer.library.LibraryRepository
import com.goesplayer.library.SongId
import com.goesplayer.playlists.AddToPlaylistResult
import com.goesplayer.playlists.AddToPlaylistRoute
import com.goesplayer.playlists.CreatePlaylistResult
import com.goesplayer.playlists.PlaylistId
import com.goesplayer.playlists.PlaylistRepository
import com.goesplayer.playlists.impl.ui.PlaylistNameError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AddToPlaylistViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val playlistRepository: PlaylistRepository,
    private val libraryRepository: LibraryRepository,
) : ViewModel() {

    private val songIds = savedStateHandle.toRoute<AddToPlaylistRoute>().songIds.map(::SongId)
    private val dialog = MutableStateFlow<AddToPlaylistDialog>(
        if (savedStateHandle[CREATING] ?: false) AddToPlaylistDialog.Create() else AddToPlaylistDialog.None
    )
    private val finished = MutableStateFlow<Finished?>(null)

    private var submittedName: String? = null
    private var adding = false
    private var pending: PendingDuplicates? = null
    private var outcome: AddToPlaylistOutcome? = savedStateHandle[OUTCOME]

    val uiState: StateFlow<AddToPlaylistUiState> = combine(
        libraryRepository.observeSongs(songIds),
        playlistRepository.observePlaylists(),
        dialog,
        finished,
    ) { songs, playlists, dialog, finished ->
        AddToPlaylistUiState.Loaded(songs = songs, playlists = playlists, dialog = dialog, finished = finished)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AddToPlaylistUiState.Loading)

    private val busy: Boolean
        get() = adding || finished.value != null

    val canClose: Boolean
        get() = !busy

    init {
        val playlistId = savedStateHandle.get<Long>(DUPLICATES_PLAYLIST)
        val duplicates = savedStateHandle.get<LongArray>(DUPLICATES)
        if (playlistId != null && duplicates != null) {
            launchAdding { askAboutDuplicates(PlaylistId(playlistId), duplicates.map(::SongId)) }
        }
    }

    fun add(id: PlaylistId) {
        if (busy || dialog.value != AddToPlaylistDialog.None) return
        launchAdding { addSongs(id) }
    }

    fun openCreateDialog() {
        if (busy || dialog.value != AddToPlaylistDialog.None) return
        show(AddToPlaylistDialog.Create())
    }

    fun onNameChange(name: String) {
        if (busy || name == submittedName) return
        dialog.update { if (it is AddToPlaylistDialog.Create) it.copy(nameError = null) else it }
    }

    fun createPlaylist(name: String) {
        if (busy || dialog.value !is AddToPlaylistDialog.Create) return
        submittedName = name
        launchAdding {
            when (val result = playlistRepository.createPlaylist(name)) {
                is CreatePlaylistResult.Created -> {
                    savedStateHandle[CREATING] = false
                    addSongs(result.id)
                }
                CreatePlaylistResult.EmptyName -> showError(PlaylistNameError.Empty)
                CreatePlaylistResult.DuplicateName -> showError(PlaylistNameError.Duplicate)
            }
        }
    }

    fun confirmDuplicates() {
        val (playlistId, duplicates) = pending ?: return
        if (busy) return
        forgetSavedDuplicates()
        launchAdding {
            for (songId in duplicates) {
                if (record(playlistRepository.addSong(playlistId, songId, allowDuplicate = true)) ==
                    AddToPlaylistResult.PlaylistUnavailable
                ) break
            }
            finish()
        }
    }

    fun dismissDuplicates() {
        if (busy || pending == null) return
        forgetSavedDuplicates()
        finish()
    }

    fun dismissCreateDialog() {
        if (busy || dialog.value !is AddToPlaylistDialog.Create) return
        show(AddToPlaylistDialog.None)
    }

    private fun launchAdding(block: suspend () -> Unit) {
        adding = true
        viewModelScope.launch {
            try {
                block()
            } finally {
                adding = false
            }
        }
    }

    private suspend fun addSongs(playlistId: PlaylistId) {
        val duplicates = mutableListOf<SongId>()
        for (songId in songIds) {
            when (record(playlistRepository.addSong(playlistId, songId))) {
                AddToPlaylistResult.AlreadyInPlaylist -> duplicates += songId
                AddToPlaylistResult.PlaylistUnavailable -> return finish()
                AddToPlaylistResult.Added, AddToPlaylistResult.SongUnavailable -> Unit
            }
        }
        if (duplicates.isEmpty()) finish() else askAboutDuplicates(playlistId, duplicates)
    }

    private suspend fun askAboutDuplicates(playlistId: PlaylistId, duplicates: List<SongId>) {
        val playlist = playlistRepository.observePlaylist(playlistId).first() ?: return finish()
        val songs = libraryRepository.getSongs(duplicates)
        if (songs.size < duplicates.size) record(AddToPlaylistResult.SongUnavailable)
        if (songs.isEmpty()) return finish()
        savedStateHandle[OUTCOME] = outcome
        savedStateHandle[DUPLICATES_PLAYLIST] = playlistId.value
        savedStateHandle[DUPLICATES] = songs.map { it.id.value }.toLongArray()
        pending = PendingDuplicates(playlistId, songs.map { it.id })
        show(AddToPlaylistDialog.ConfirmDuplicates(songs.map { it.title }, playlist.name))
    }

    private fun forgetSavedDuplicates() {
        savedStateHandle.remove<LongArray>(DUPLICATES)
        savedStateHandle.remove<Long>(DUPLICATES_PLAYLIST)
        savedStateHandle.remove<AddToPlaylistOutcome>(OUTCOME)
    }

    private fun record(result: AddToPlaylistResult): AddToPlaylistResult {
        when (result) {
            AddToPlaylistResult.Added -> outcome = AddToPlaylistOutcome.Added
            AddToPlaylistResult.SongUnavailable -> outcome = outcome ?: AddToPlaylistOutcome.SongUnavailable
            AddToPlaylistResult.PlaylistUnavailable, AddToPlaylistResult.AlreadyInPlaylist -> Unit
        }
        return result
    }

    private fun finish() {
        finished.value = Finished(outcome)
    }

    private fun show(newDialog: AddToPlaylistDialog) {
        dialog.value = newDialog
        savedStateHandle[CREATING] = newDialog is AddToPlaylistDialog.Create
    }

    private fun showError(error: PlaylistNameError) {
        dialog.update {
            if (it is AddToPlaylistDialog.Create) AddToPlaylistDialog.Create(error, it.failedAttempts + 1) else it
        }
    }

    private data class PendingDuplicates(val playlistId: PlaylistId, val songIds: List<SongId>)

    private companion object {
        const val CREATING = "creating"
        const val OUTCOME = "outcome"
        const val DUPLICATES = "duplicates"
        const val DUPLICATES_PLAYLIST = "duplicates_playlist"
    }
}
