package com.goesplayer.library.impl.ui.folders

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goesplayer.library.impl.R
import com.goesplayer.core.designsystem.Spacing
import com.goesplayer.library.SongCollection
import com.goesplayer.core.designsystem.component.CollectionIconAvatar
import com.goesplayer.core.designsystem.component.CollectionRow
import com.goesplayer.core.designsystem.component.EmptyScreen
import com.goesplayer.core.designsystem.component.LoadingScreen
import com.goesplayer.core.designsystem.component.MaxContentWidthBox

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
        FoldersUiState.Empty -> EmptyScreen(text = stringResource(R.string.folder_tab_empty_state_message))
        is FoldersUiState.Loaded -> FolderList(folders = uiState.folders, onFolderClick = onFolderClick)
    }
}

@Composable
private fun FolderList(
    folders: List<FolderItem>,
    onFolderClick: (String) -> Unit,
) {
    MaxContentWidthBox { sidePadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = sidePadding, vertical = Spacing.small),
        ) {
            items(folders, key = { it.path }) { folder ->
                CollectionRow(
                    title = folder.label,
                    count = pluralStringResource(R.plurals.song_count, folder.songCount, folder.songCount),
                    onClick = { onFolderClick(folder.path) },
                ) {
                    CollectionIconAvatar(Icons.Filled.Folder)
                }
            }
        }
    }
}
