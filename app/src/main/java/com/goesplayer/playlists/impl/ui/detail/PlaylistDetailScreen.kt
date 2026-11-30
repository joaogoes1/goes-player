package com.goesplayer.playlists.impl.ui.detail

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goesplayer.R
import com.goesplayer.playlists.PlaylistEntry
import com.goesplayer.presentation.components.BackButton
import com.goesplayer.presentation.components.DoubleTextWithAlbumArtList
import com.goesplayer.presentation.components.DoubleTextWithAlbumItemView
import com.goesplayer.presentation.components.EmptyScreen
import com.goesplayer.presentation.components.LoadingScreen

@Composable
fun PlaylistDetailRoute(
    onBack: () -> Unit,
    onOpenPlayer: () -> Unit,
    viewModel: PlaylistDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    PlaylistDetailScreen(
        uiState = uiState,
        onBack = onBack,
        onEntryClick = { position ->
            viewModel.play(position)
            onOpenPlayer()
        },
        onEntryLongClick = viewModel::requestRemove,
        onConfirmRemove = viewModel::confirmRemove,
        onDismissRemove = viewModel::dismissRemove,
    )
}

@Composable
fun PlaylistDetailScreen(
    uiState: PlaylistDetailUiState,
    onBack: () -> Unit,
    onEntryClick: (Int) -> Unit,
    onEntryLongClick: (Int) -> Unit,
    onConfirmRemove: () -> Unit,
    onDismissRemove: () -> Unit,
) {
    when (uiState) {
        PlaylistDetailUiState.Loading -> LoadingScreen()

        PlaylistDetailUiState.Gone -> {
            LaunchedEffect(Unit) { onBack() }
            LoadingScreen()
        }

        is PlaylistDetailUiState.Loaded -> {
            val unknownArtist = stringResource(R.string.unknown_artist)
            val items = remember(uiState.entries, unknownArtist) {
                uiState.entries.map { it.toItemView(unknownArtist) }
            }
            uiState.entryToRemove?.let {
                RemoveEntryDialog(it, uiState.name, onConfirmRemove, onDismissRemove)
            }
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text(uiState.name) },
                        colors = TopAppBarDefaults.topAppBarColors().copy(
                            containerColor = MaterialTheme.colorScheme.background,
                        ),
                        navigationIcon = { BackButton(onBack) },
                    )
                }
            ) { innerPadding ->
                if (uiState.entries.isEmpty()) {
                    EmptyScreen(
                        modifier = Modifier
                            .padding(innerPadding)
                            .padding(24.dp),
                        text = stringResource(R.string.playlist_details_screen_empty_state_message),
                    )
                } else {
                    DoubleTextWithAlbumArtList(
                        modifier = Modifier.padding(innerPadding),
                        onClick = { position -> onEntryClick(position.toInt()) },
                        onLongClick = { position -> onEntryLongClick(position.toInt()) },
                        title = stringResource(R.string.songs_list_title),
                        emptyStateMessage = "",
                        items = items,
                    )
                }
            }
        }
    }
}

private fun PlaylistEntry.toItemView(unknownArtist: String) =
    DoubleTextWithAlbumItemView(
        id = position.toLong(),
        name = song.title,
        artist = song.artist ?: unknownArtist,
        uri = song.uri.toUri(),
        thumb = null,
    )

@Composable
private fun RemoveEntryDialog(
    entry: PlaylistEntry,
    playlistName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF151515),
        title = { Text(stringResource(R.string.remove_from_playlist_dialog_title)) },
        text = { Text(stringResource(R.string.remove_from_playlist_dialog_text, entry.song.title, playlistName)) },
        dismissButton = {
            Button(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = MaterialTheme.colorScheme.onPrimary)
            }
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text(stringResource(R.string.confirm), color = MaterialTheme.colorScheme.onPrimary)
            }
        },
    )
}
