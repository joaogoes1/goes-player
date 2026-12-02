package com.goesplayer.playlists.impl.ui.addtoplaylist

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goesplayer.playlists.impl.R
import com.goesplayer.playlists.PlaylistId
import com.goesplayer.playlists.impl.ui.CreatePlaylistDialog
import com.goesplayer.core.designsystem.component.UserMessageHostState

@Composable
fun AddToPlaylistRoute(
    userMessageHostState: UserMessageHostState,
    onClose: () -> Unit,
    viewModel: AddToPlaylistViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    (uiState as? AddToPlaylistUiState.Loaded)?.finished?.let { finished ->
        val message = finished.outcome?.let { stringResource(it.textRes()) }
        LaunchedEffect(finished) {
            message?.let(userMessageHostState::show)
            onClose()
        }
    }
    AddToPlaylistScreen(
        uiState = uiState,
        onPlaylistClick = viewModel::add,
        onCreateClick = viewModel::openCreateDialog,
        onNameChange = viewModel::onNameChange,
        onCreatePlaylist = viewModel::createPlaylist,
        onDismissCreateDialog = viewModel::dismissCreateDialog,
        onConfirmDuplicates = viewModel::confirmDuplicates,
        onDismissDuplicates = viewModel::dismissDuplicates,
        onCancel = { if (viewModel.canClose) onClose() },
    )
}

@Composable
fun AddToPlaylistScreen(
    uiState: AddToPlaylistUiState,
    onPlaylistClick: (PlaylistId) -> Unit,
    onCreateClick: () -> Unit,
    onNameChange: (String) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDismissCreateDialog: () -> Unit,
    onConfirmDuplicates: () -> Unit,
    onDismissDuplicates: () -> Unit,
    onCancel: () -> Unit,
) {
    AddToPlaylistPanel(
        uiState = uiState,
        onPlaylistClick = onPlaylistClick,
        onCreateClick = onCreateClick,
        onCancel = onCancel,
    )
    when (val dialog = (uiState as? AddToPlaylistUiState.Loaded)?.dialog) {
        null, AddToPlaylistDialog.None -> Unit
        is AddToPlaylistDialog.Create -> CreatePlaylistDialog(
            nameError = dialog.nameError,
            failedAttempts = dialog.failedAttempts,
            onNameChange = onNameChange,
            onConfirm = onCreatePlaylist,
            onDismiss = onDismissCreateDialog,
        )
        is AddToPlaylistDialog.ConfirmDuplicates -> DuplicateSongsDialog(
            songTitles = dialog.songTitles,
            playlistName = dialog.playlistName,
            onConfirm = onConfirmDuplicates,
            onDismiss = onDismissDuplicates,
        )
    }
}

private fun AddToPlaylistOutcome.textRes(): Int = when (this) {
    AddToPlaylistOutcome.Added -> R.string.add_music_to_playlist_success_message
    AddToPlaylistOutcome.SongUnavailable -> R.string.song_unavailable_message
}
