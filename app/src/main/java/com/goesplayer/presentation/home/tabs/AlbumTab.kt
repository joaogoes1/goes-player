package com.goesplayer.presentation.home.tabs

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import com.goesplayer.R
import com.goesplayer.library.AlbumId
import com.goesplayer.library.Song
import com.goesplayer.library.SongCollection
import com.goesplayer.presentation.components.DoubleTextWithAlbumArtList
import com.goesplayer.presentation.components.DoubleTextWithAlbumItemView

@Composable
fun AlbumTab(
    openCollection: (SongCollection) -> Unit,
    songList: List<Song>,
) {
    DoubleTextWithAlbumArtList(
        title = stringResource(R.string.album_fragment_title),
        items = songList.filterAlbums(),
        emptyStateMessage = stringResource(R.string.album_tab_empty_state_message),
        onClick = { id -> openCollection(SongCollection.ByAlbum(AlbumId(id))) },
    )
}

private fun List<Song>.filterAlbums(): List<DoubleTextWithAlbumItemView> =
    this
        .filter { it.artist != "<unknown>" || it.album == "<unknown>" }
        .distinctBy { it.albumId }
        .map { song ->
            DoubleTextWithAlbumItemView(
                song.albumId.value,
                song.album,
                song.artist,
                song.uri.toUri(),
                null,
            )
        }
