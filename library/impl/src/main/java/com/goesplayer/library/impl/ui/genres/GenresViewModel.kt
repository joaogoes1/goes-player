package com.goesplayer.library.impl.ui.genres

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
class GenresViewModel @Inject constructor(
    libraryRepository: LibraryRepository,
    librarySynchronizer: LibrarySynchronizer,
) : ViewModel() {

    val uiState: StateFlow<GenresUiState> = libraryRepository.observeGenres()
        .toLibraryContent(librarySynchronizer.status)
        .map { content ->
            when (content) {
                LibraryContent.Loading -> GenresUiState.Loading
                is LibraryContent.Empty -> GenresUiState.Empty
                is LibraryContent.Loaded -> GenresUiState.Loaded(genres = content.items)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GenresUiState.Loading)
}
