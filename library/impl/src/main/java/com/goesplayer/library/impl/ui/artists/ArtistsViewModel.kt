package com.goesplayer.library.impl.ui.artists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.goesplayer.library.LibraryRepository
import com.goesplayer.library.LibrarySynchronizer
import com.goesplayer.library.impl.ui.LibraryContent
import com.goesplayer.library.impl.ui.toLibraryContent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class ArtistsViewModel @Inject constructor(
    libraryRepository: LibraryRepository,
    librarySynchronizer: LibrarySynchronizer,
) : ViewModel() {

    val uiState: StateFlow<ArtistsUiState> = libraryRepository.observeArtists()
        .toLibraryContent(librarySynchronizer.status)
        .map { content ->
            when (content) {
                LibraryContent.Loading -> ArtistsUiState.Loading
                is LibraryContent.Empty -> ArtistsUiState.Empty
                is LibraryContent.Loaded -> ArtistsUiState.Loaded(artists = content.items)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ArtistsUiState.Loading)
}
