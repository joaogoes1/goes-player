package com.goesplayer.library.impl.ui.folders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.goesplayer.library.Folder
import com.goesplayer.library.LibraryRepository
import com.goesplayer.library.LibrarySynchronizer
import com.goesplayer.library.impl.ui.LibraryContent
import com.goesplayer.library.impl.ui.stayingEmptyWhileLoading
import com.goesplayer.library.impl.ui.toLibraryContent
import com.goesplayer.library.impl.ui.withDisplayNames
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class FoldersViewModel @Inject constructor(
    libraryRepository: LibraryRepository,
    librarySynchronizer: LibrarySynchronizer,
) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<FoldersUiState> = libraryRepository.observeHasSongs()
        .flatMapLatest { hasSongs ->
            libraryRepository.observeFolders()
                .map { folders -> folders.toFolderItems() }
                .toLibraryContent(librarySynchronizer.status)
                .map { content -> if (hasSongs) content.emptyInsteadOfLoading() else content }
        }
        .stayingEmptyWhileLoading()
        .map { content ->
            when (content) {
                LibraryContent.Loading -> FoldersUiState.Loading
                is LibraryContent.Empty -> FoldersUiState.Empty
                is LibraryContent.Loaded -> FoldersUiState.Loaded(folders = content.items)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FoldersUiState.Loading)
}

private fun LibraryContent<FolderItem>.emptyInsteadOfLoading(): LibraryContent<FolderItem> = when (this) {
    LibraryContent.Loading -> LibraryContent.Empty(isSyncing = false)
    else -> this
}

private fun List<Folder>.toFolderItems(): List<FolderItem> =
    withDisplayNames().map { (folder, label) -> FolderItem(folder.path, label, folder.songCount) }
