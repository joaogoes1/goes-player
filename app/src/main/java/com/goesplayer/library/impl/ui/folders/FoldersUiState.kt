package com.goesplayer.library.impl.ui.folders

sealed interface FoldersUiState {
    data object Loading : FoldersUiState

    data class Loaded(
        val folders: List<FolderItem>,
    ) : FoldersUiState
}

data class FolderItem(
    val path: String,
    val label: String,
)
