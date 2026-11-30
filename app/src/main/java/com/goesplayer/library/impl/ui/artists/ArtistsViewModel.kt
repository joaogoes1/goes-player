package com.goesplayer.library.impl.ui.artists

import android.provider.MediaStore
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
class ArtistsViewModel @Inject constructor(
    libraryRepository: LibraryRepository,
) : ViewModel() {

    val uiState: StateFlow<ArtistsUiState> = libraryRepository.observeArtists()
        .map { artists ->
            ArtistsUiState.Loaded(artists = artists.filter { it.name != MediaStore.UNKNOWN_STRING })
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ArtistsUiState.Loading)
}
