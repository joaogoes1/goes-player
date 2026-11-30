package com.goesplayer.presentation.home.tabs

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import com.goesplayer.R
import com.goesplayer.library.Song
import com.goesplayer.library.SongId
import com.goesplayer.presentation.components.DoubleTextWithAlbumArtList
import com.goesplayer.presentation.components.DoubleTextWithAlbumItemView

@Composable
fun MusicTab(
    playSongs: (List<SongId>, Int) -> Unit,
    openAddToPlaylist: (SongId) -> Unit,
    songList: List<Song>,
) {
    val optionsSong = remember { mutableStateOf<Song?>(null) }

    optionsSong.value?.let { song ->
        MusicOptionsDialog(
            showAddToPlaylistDialog = {
                optionsSong.value = null
                openAddToPlaylist(song.id)
            },
            onDismissRequest = { optionsSong.value = null },
        )
    }
    DoubleTextWithAlbumArtList(
        title = stringResource(R.string.music_tab_title),
        items = mapMusics(songList),
        onClick = { id ->
            val queue = songList.map { it.id }
            playSongs(queue, queue.indexOf(SongId(id)))
        },
        emptyStateMessage = stringResource(R.string.music_tab_empty_state_message),
        onLongClick = { id ->
            optionsSong.value = songList.first { it.id == SongId(id) }
        }
    )
}

private fun mapMusics(songList: List<Song>) =
    songList
        .map {
            DoubleTextWithAlbumItemView(
                it.id.value,
                it.title,
                it.artist,
                it.uri.toUri(),
                null
            )
        }

@Composable
private fun MusicOptionsDialog(
    showAddToPlaylistDialog: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        containerColor = Color(0xFF151515),
        title = { Text(stringResource(R.string.music_options_dialog_title)) },
        text = {
            TextButton(
                onClick = showAddToPlaylistDialog,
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
