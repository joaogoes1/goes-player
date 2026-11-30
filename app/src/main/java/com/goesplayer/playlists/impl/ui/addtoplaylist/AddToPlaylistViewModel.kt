package com.goesplayer.playlists.impl.ui.addtoplaylist

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.goesplayer.library.LibraryRepository
import com.goesplayer.library.SongId
import com.goesplayer.playlists.AddToPlaylistOutcome
import com.goesplayer.playlists.AddToPlaylistResult
import com.goesplayer.playlists.AddToPlaylistRoute
import com.goesplayer.playlists.Playlist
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
class AddToPlaylistViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val playlistRepository: PlaylistRepository,
    private val libraryRepository: LibraryRepository,
) : ViewModel() {

    private val songIds = savedStateHandle.toRoute<AddToPlaylistRoute>().songIds.map(::SongId)
    private val selectedId = MutableStateFlow<PlaylistId?>(null)
    private val duplicatePrompt = MutableStateFlow<DuplicatePrompt?>(null)
    private val finished = MutableStateFlow<Finished?>(null)

    private var targetPlaylist: Playlist? = null
    private var pendingDuplicates = emptyList<SongId>()
    private var addedAny = false
    private var unavailableAny = false
    private var playlistGone = false

    val uiState: StateFlow<AddToPlaylistUiState> = combine(
        playlistRepository.observePlaylists(),
        selectedId,
        duplicatePrompt,
        finished,
    ) { playlists, selectedId, duplicatePrompt, finished ->
        AddToPlaylistUiState.Loaded(
            playlists = playlists,
            selectedId = selectedId?.takeIf { id -> playlists.any { it.id == id } },
            duplicatePrompt = duplicatePrompt,
            finished = finished,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AddToPlaylistUiState.Loading)

    fun select(id: PlaylistId) {
        selectedId.value = id
    }

    fun confirm() {
        val state = uiState.value as? AddToPlaylistUiState.Loaded ?: return
        val playlist = state.playlists.firstOrNull { it.id == state.selectedId } ?: return
        if (targetPlaylist != null) return
        targetPlaylist = playlist
        viewModelScope.launch {
            val duplicates = mutableListOf<SongId>()
            for (songId in songIds) {
                when (record(playlistRepository.addSong(playlist.id, songId))) {
                    AddToPlaylistResult.AlreadyInPlaylist -> duplicates += songId
                    AddToPlaylistResult.PlaylistUnavailable -> break
                    AddToPlaylistResult.Added, AddToPlaylistResult.SongUnavailable -> Unit
                }
            }
            if (duplicates.isEmpty() || playlistGone) {
                finish()
            } else {
                pendingDuplicates = duplicates
                val titles = libraryRepository.getSongs(duplicates).map { it.title }
                duplicatePrompt.value = DuplicatePrompt(titles, playlist.name)
            }
        }
    }

    fun confirmDuplicates() {
        val playlist = targetPlaylist ?: return
        val duplicates = pendingDuplicates.ifEmpty { return }
        pendingDuplicates = emptyList()
        viewModelScope.launch {
            for (songId in duplicates) {
                if (record(playlistRepository.addSong(playlist.id, songId, allowDuplicate = true)) ==
                    AddToPlaylistResult.PlaylistUnavailable
                ) break
            }
            finish()
        }
    }

    fun dismissDuplicates() {
        if (pendingDuplicates.isEmpty()) return
        pendingDuplicates = emptyList()
        finish()
    }

    private fun record(result: AddToPlaylistResult): AddToPlaylistResult {
        when (result) {
            AddToPlaylistResult.Added -> addedAny = true
            AddToPlaylistResult.SongUnavailable -> unavailableAny = true
            AddToPlaylistResult.PlaylistUnavailable -> playlistGone = true
            AddToPlaylistResult.AlreadyInPlaylist -> Unit
        }
        return result
    }

    private fun finish() {
        finished.value = Finished(
            when {
                addedAny -> AddToPlaylistOutcome.Added
                unavailableAny -> AddToPlaylistOutcome.SongUnavailable
                else -> null
            }
        )
    }
}
