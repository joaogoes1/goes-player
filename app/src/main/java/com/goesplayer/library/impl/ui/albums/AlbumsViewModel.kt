package com.goesplayer.library.impl.ui.albums

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.goesplayer.library.LibraryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class AlbumsViewModel @Inject constructor(
    libraryRepository: LibraryRepository,
) : ViewModel() {

    val uiState: StateFlow<AlbumsUiState> = libraryRepository.observeAlbums()
        .map { albums -> AlbumsUiState.Loaded(albums = albums) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AlbumsUiState.Loading)
}
