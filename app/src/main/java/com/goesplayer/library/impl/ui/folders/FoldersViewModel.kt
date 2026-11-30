package com.goesplayer.library.impl.ui.folders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.goesplayer.library.LibraryRepository
import com.goesplayer.library.impl.ui.withDisplayNames
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class FoldersViewModel @Inject constructor(
    libraryRepository: LibraryRepository,
) : ViewModel() {

    val uiState: StateFlow<FoldersUiState> = libraryRepository.observeFolders()
        .map { folders ->
            FoldersUiState.Loaded(
                folders = folders.withDisplayNames().map { (folder, label) -> FolderItem(folder.path, label) },
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FoldersUiState.Loading)
}
