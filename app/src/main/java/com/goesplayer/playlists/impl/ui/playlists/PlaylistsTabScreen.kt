package com.goesplayer.playlists.impl.ui.playlists

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goesplayer.R
import com.goesplayer.playlists.Playlist
import com.goesplayer.playlists.PlaylistId
import com.goesplayer.presentation.components.FormDialog
import com.goesplayer.presentation.components.LoadingScreen
import com.goesplayer.presentation.components.SingleTextList
import com.goesplayer.presentation.components.UserMessageEffect

@Composable
fun PlaylistsTabRoute(
    onOpenPlaylist: (PlaylistId) -> Unit,
    viewModel: PlaylistsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val userMessage = (uiState as? PlaylistsUiState.Loaded)?.userMessage
    val snackbarHostState = remember { SnackbarHostState() }
    UserMessageEffect(
        message = userMessage,
        text = userMessage?.let { stringResource(it.type.textRes()) },
        snackbarHostState = snackbarHostState,
        onMessageShown = viewModel::onMessageShown,
    )
    PlaylistsTabScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onPlaylistClick = onOpenPlaylist,
        onPlaylistLongClick = viewModel::requestDelete,
        onCreateClick = viewModel::openCreateDialog,
        onNameChange = viewModel::onNameChange,
        onCreatePlaylist = viewModel::createPlaylist,
        onConfirmDelete = viewModel::confirmDelete,
        onDismissDialog = viewModel::dismissDialog,
    )
}

@Composable
fun PlaylistsTabScreen(
    uiState: PlaylistsUiState,
    snackbarHostState: SnackbarHostState,
    onPlaylistClick: (PlaylistId) -> Unit,
    onPlaylistLongClick: (PlaylistId) -> Unit,
    onCreateClick: () -> Unit,
    onNameChange: () -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onConfirmDelete: () -> Unit,
    onDismissDialog: () -> Unit,
) {
    when (val dialog = (uiState as? PlaylistsUiState.Loaded)?.dialog) {
        null, PlaylistsDialog.None -> Unit
        is PlaylistsDialog.Create -> CreatePlaylistDialog(
            nameError = dialog.nameError,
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
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreateClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape,
            ) {
                Icon(
                    Icons.Filled.Add,
                    contentDescription = stringResource(
                        R.string.home_screen_create_new_playlist_fab_content_description
                    ),
                )
            }
        },
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (uiState) {
                PlaylistsUiState.Loading -> LoadingScreen()
                is PlaylistsUiState.Loaded -> SingleTextList(
                    title = stringResource(R.string.playlists_tab_title),
                    items = uiState.playlists,
                    key = { it.id.value },
                    text = Playlist::name,
                    emptyStateMessage = stringResource(R.string.playlists_tab_empty_state_message),
                    onClick = { onPlaylistClick(it.id) },
                    onLongClick = { onPlaylistLongClick(it.id) },
                )
            }
        }
    }
}

private fun PlaylistsMessage.textRes(): Int = when (this) {
    PlaylistsMessage.PlaylistDeleted -> R.string.delete_playlist_success_message
}

private fun PlaylistNameError.textRes(): Int = when (this) {
    PlaylistNameError.Empty -> R.string.playlist_name_empty_message
    PlaylistNameError.Duplicate -> R.string.playlist_name_duplicate_message
}

@Composable
private fun CreatePlaylistDialog(
    nameError: PlaylistNameError?,
    onNameChange: () -> Unit,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    FormDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(R.string.playlist_tab_create_playlist_dialog_title),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            )
        },
        text = {
            TextField(
                value = name,
                onValueChange = {
                    name = it
                    onNameChange()
                },
                isError = nameError != null,
                supportingText = nameError?.let { { Text(stringResource(it.textRes())) } },
                modifier = Modifier.padding(horizontal = 16.dp),
                colors = TextFieldDefaults.colors().copy(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    errorContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
            )
        },
        dismissButton = {
            Button(onClick = onDismiss) {
                Text(
                    stringResource(R.string.cancel),
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(name) }) {
                Text(
                    stringResource(R.string.confirm),
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
    )
}

@Composable
private fun DeletePlaylistDialog(
    name: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(stringResource(R.string.delete_playlist_dialog_title)) },
        text = { Text(stringResource(R.string.delete_playlist_dialog_text, name)) },
        dismissButton = {
            Button(onClick = onDismiss) {
                Text(
                    stringResource(R.string.cancel),
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text(
                    stringResource(R.string.confirm),
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
    )
}
