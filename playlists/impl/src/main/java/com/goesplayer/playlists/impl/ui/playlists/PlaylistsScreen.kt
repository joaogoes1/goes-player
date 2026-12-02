package com.goesplayer.playlists.impl.ui.playlists

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goesplayer.playlists.impl.R
import com.goesplayer.core.designsystem.Spacing
import com.goesplayer.playlists.Playlist
import com.goesplayer.playlists.PlaylistId
import com.goesplayer.playlists.impl.ui.CreatePlaylistDialog
import com.goesplayer.playlists.impl.ui.DeletePlaylistDialog
import com.goesplayer.core.designsystem.component.DestinationHeader
import com.goesplayer.core.designsystem.component.LoadingScreen
import com.goesplayer.core.designsystem.component.MaxContentWidthBox
import com.goesplayer.core.designsystem.component.UserMessageEffect
import com.goesplayer.core.designsystem.component.UserMessageHostState

@Composable
fun PlaylistsRoute(
    userMessageHostState: UserMessageHostState,
    onOpenPlaylist: (PlaylistId) -> Unit,
    viewModel: PlaylistsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val userMessage = (uiState as? PlaylistsUiState.Loaded)?.userMessage
    UserMessageEffect(
        message = userMessage,
        text = userMessage?.let { stringResource(it.type.textRes()) },
        hostState = userMessageHostState,
        onMessageShown = viewModel::onMessageShown,
    )
    PlaylistsScreen(
        uiState = uiState,
        onPlaylistClick = onOpenPlaylist,
        onDeleteClick = viewModel::requestDelete,
        onCreateClick = viewModel::openCreateDialog,
        onNameChange = viewModel::onNameChange,
        onCreatePlaylist = viewModel::createPlaylist,
        onConfirmDelete = viewModel::confirmDelete,
        onDismissDialog = viewModel::dismissDialog,
    )
}

@Composable
fun PlaylistsScreen(
    uiState: PlaylistsUiState,
    onPlaylistClick: (PlaylistId) -> Unit,
    onDeleteClick: (PlaylistId) -> Unit,
    onCreateClick: () -> Unit,
    onNameChange: (String) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onConfirmDelete: () -> Unit,
    onDismissDialog: () -> Unit,
) {
    when (val dialog = (uiState as? PlaylistsUiState.Loaded)?.dialog) {
        null, PlaylistsDialog.None -> Unit
        is PlaylistsDialog.Create -> CreatePlaylistDialog(
            nameError = dialog.nameError,
            failedAttempts = dialog.failedAttempts,
            onNameChange = onNameChange,
            onConfirm = onCreatePlaylist,
            onDismiss = onDismissDialog,
        )
        is PlaylistsDialog.ConfirmDelete -> DeletePlaylistDialog(
            name = dialog.playlist.name,
            onConfirm = onConfirmDelete,
            onDismiss = onDismissDialog,
        )
    }

    Scaffold(
        topBar = { DestinationHeader(stringResource(R.string.playlists_title)) },
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (uiState) {
                PlaylistsUiState.Loading -> LoadingScreen()
                is PlaylistsUiState.Loaded -> PlaylistList(
                    playlists = uiState.playlists,
                    onPlaylistClick = onPlaylistClick,
                    onDeleteClick = onDeleteClick,
                    onCreateClick = onCreateClick,
                )
            }
        }
    }
}

@Composable
private fun PlaylistList(
    playlists: List<Playlist>,
    onPlaylistClick: (PlaylistId) -> Unit,
    onDeleteClick: (PlaylistId) -> Unit,
    onCreateClick: () -> Unit,
) {
    MaxContentWidthBox { sidePadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = sidePadding, vertical = Spacing.small),
        ) {
            item(key = CREATE, contentType = CREATE) { NewPlaylistRow(onClick = onCreateClick) }
            if (playlists.isEmpty()) {
                item(key = EMPTY, contentType = EMPTY) { EmptyMessage() }
            }
            items(playlists, key = { it.id.value }, contentType = { PLAYLIST }) { playlist ->
                PlaylistRow(
                    name = playlist.name,
                    songCount = playlist.songCount,
                    onClick = { onPlaylistClick(playlist.id) },
                    onDeleteClick = { onDeleteClick(playlist.id) },
                )
            }
        }
    }
}

@Composable
private fun EmptyMessage() {
    Text(
        text = stringResource(R.string.playlists_tab_empty_state_message),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(Spacing.large),
    )
}

private fun PlaylistsMessage.textRes(): Int = when (this) {
    PlaylistsMessage.PlaylistDeleted -> R.string.delete_playlist_success_message
}

private const val CREATE = "create"
private const val EMPTY = "empty"
private const val PLAYLIST = "playlist"
