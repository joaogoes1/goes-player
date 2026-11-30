package com.goesplayer.library.impl.ui.folders

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goesplayer.R
import com.goesplayer.library.SongCollection
import com.goesplayer.presentation.components.LoadingScreen
import com.goesplayer.presentation.components.SingleTextList

@Composable
fun FoldersTabRoute(
    onOpenCollection: (SongCollection) -> Unit,
    viewModel: FoldersViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    FoldersTabScreen(
        uiState = uiState,
        onFolderClick = { path -> onOpenCollection(SongCollection.ByFolder(path)) },
    )
}

@Composable
fun FoldersTabScreen(
    uiState: FoldersUiState,
    onFolderClick: (String) -> Unit,
) {
    when (uiState) {
        FoldersUiState.Loading -> LoadingScreen()
        is FoldersUiState.Loaded -> {
            SingleTextList(
                title = stringResource(R.string.folder_fragment_title),
                items = uiState.folders,
                key = FolderItem::path,
                text = FolderItem::label,
                emptyStateMessage = stringResource(R.string.folder_tab_empty_state_message),
                onClick = { onFolderClick(it.path) },
            )
        }
    }
}
