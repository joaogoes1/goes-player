package com.goesplayer.playlists.impl.ui.addtoplaylist

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goesplayer.R
import com.goesplayer.playlists.PlaylistId
import com.goesplayer.presentation.components.DialogSurface
import com.goesplayer.presentation.components.UserMessageHostState

@Composable
fun AddToPlaylistRoute(
    userMessageHostState: UserMessageHostState,
    onFinish: () -> Unit,
    viewModel: AddToPlaylistViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    (uiState as? AddToPlaylistUiState.Loaded)?.finished?.let { finished ->
        val message = finished.outcome?.let { stringResource(it.textRes()) }
        LaunchedEffect(finished) {
            message?.let(userMessageHostState::show)
            onFinish()
        }
    }
    AddToPlaylistScreen(
        uiState = uiState,
        onPlaylistClick = viewModel::select,
        onConfirm = viewModel::confirm,
        onConfirmDuplicates = viewModel::confirmDuplicates,
        onDismissDuplicates = viewModel::dismissDuplicates,
    )
}

@Composable
fun AddToPlaylistScreen(
    uiState: AddToPlaylistUiState,
    onPlaylistClick: (PlaylistId) -> Unit,
    onConfirm: () -> Unit,
    onConfirmDuplicates: () -> Unit,
    onDismissDuplicates: () -> Unit,
) {
    val prompt = (uiState as? AddToPlaylistUiState.Loaded)?.duplicatePrompt
    if (prompt != null) {
        DuplicateSongsDialog(prompt, onConfirmDuplicates, onDismissDuplicates)
    } else {
        ChoosePlaylistDialog(uiState, onPlaylistClick, onConfirm)
    }
}

@Composable
private fun ChoosePlaylistDialog(
    uiState: AddToPlaylistUiState,
    onPlaylistClick: (PlaylistId) -> Unit,
    onConfirm: () -> Unit,
) {
    DialogSurface(
        title = { Text(stringResource(R.string.music_tab_add_to_playlist_dialog_title)) },
        text = {
            when {
                uiState !is AddToPlaylistUiState.Loaded -> CircularProgressIndicator()
                uiState.playlists.isEmpty() -> Column(Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.music_tab_add_to_playlist_dialog_empty_state_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.music_tab_add_to_playlist_dialog_empty_state_description),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        textAlign = TextAlign.Center
                    )
                }
                else -> LazyColumn(modifier = Modifier.fillMaxHeight(0.5f)) {
                    items(uiState.playlists, key = { it.id.value }) { playlist ->
                        Box(
                            modifier = Modifier
                                .clickable { onPlaylistClick(playlist.id) }
                                .background(
                                    if (playlist.id == uiState.selectedId) MaterialTheme.colorScheme.secondaryContainer
                                    else Color.Transparent
                                )
                                .padding(vertical = 8.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                        ) {
                            Text(
                                playlist.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (playlist.id == uiState.selectedId) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (uiState is AddToPlaylistUiState.Loaded && uiState.playlists.isNotEmpty()) {
                Button(onClick = onConfirm) {
                    Text(
                        stringResource(R.string.confirm),
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        },
    )
}

@Composable
private fun DuplicateSongsDialog(
    prompt: DuplicatePrompt,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val songCount = prompt.songTitles.size
    val text = if (songCount == 1) {
        stringResource(R.string.duplicate_song_dialog_text, prompt.songTitles.single(), prompt.playlistName)
    } else {
        pluralStringResource(R.plurals.duplicate_songs_dialog_text, songCount, songCount, prompt.playlistName)
    }
    DialogSurface(
        title = { Text(pluralStringResource(R.plurals.duplicate_song_dialog_title, songCount)) },
        text = { Text(text) },
        dismissButton = {
            Button(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = MaterialTheme.colorScheme.onPrimary)
            }
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text(
                    stringResource(R.string.duplicate_song_dialog_confirm),
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
    )
}

private fun AddToPlaylistOutcome.textRes(): Int = when (this) {
    AddToPlaylistOutcome.Added -> R.string.add_music_to_playlist_success_message
    AddToPlaylistOutcome.SongUnavailable -> R.string.song_unavailable_message
}
