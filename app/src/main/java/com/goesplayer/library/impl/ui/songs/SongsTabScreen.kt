package com.goesplayer.library.impl.ui.songs

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goesplayer.R
import com.goesplayer.library.SongId
import com.goesplayer.library.impl.ui.toItemView
import com.goesplayer.presentation.components.DoubleTextWithAlbumArtList
import com.goesplayer.presentation.components.LoadingScreen

@Composable
fun SongsTabRoute(
    onOpenPlayer: () -> Unit,
    onOpenAddToPlaylist: (SongId) -> Unit,
    viewModel: SongsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SongsTabScreen(
        uiState = uiState,
        onSongClick = { songId ->
            viewModel.play(songId)
            onOpenPlayer()
        },
        onSongLongClick = viewModel::openOptions,
        onAddToPlaylistClick = { songId ->
            viewModel.dismissOptions()
            onOpenAddToPlaylist(songId)
        },
        onDismissOptions = viewModel::dismissOptions,
    )
}

@Composable
fun SongsTabScreen(
    uiState: SongsUiState,
    onSongClick: (SongId) -> Unit,
    onSongLongClick: (SongId) -> Unit,
    onAddToPlaylistClick: (SongId) -> Unit,
    onDismissOptions: () -> Unit,
) {
    when (uiState) {
        SongsUiState.Loading -> LoadingScreen()
        is SongsUiState.Loaded -> {
            val unknownArtist = stringResource(R.string.unknown_artist)
            val items = remember(uiState.songs, unknownArtist) {
                uiState.songs.map { it.toItemView(unknownArtist) }
            }
            uiState.optionsSong?.let { song ->
                SongOptionsDialog(
                    onAddToPlaylistClick = { onAddToPlaylistClick(song.id) },
                    onDismiss = onDismissOptions,
                )
            }
            DoubleTextWithAlbumArtList(
                title = stringResource(R.string.music_tab_title),
                items = items,
                onClick = { id -> onSongClick(SongId(id)) },
                onLongClick = { id -> onSongLongClick(SongId(id)) },
                emptyStateMessage = stringResource(R.string.music_tab_empty_state_message),
            )
        }
    }
}

@Composable
private fun SongOptionsDialog(
    onAddToPlaylistClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF151515),
        title = { Text(stringResource(R.string.music_options_dialog_title)) },
        text = {
            TextButton(
                onClick = onAddToPlaylistClick,
                shape = RectangleShape,
            ) {
                Text(
                    text = stringResource(R.string.music_tab_add_to_playlist_dialog_option),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {}
    )
}
