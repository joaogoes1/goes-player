package com.goesplayer.library.impl.ui.folders

sealed interface FoldersUiState {
    data object Loading : FoldersUiState

    data object Empty : FoldersUiState

    data class Loaded(
        val folders: List<FolderItem>,
    ) : FoldersUiState
}

data class FolderItem(
    val path: String,
    val label: String,
    val songCount: Int,
)
