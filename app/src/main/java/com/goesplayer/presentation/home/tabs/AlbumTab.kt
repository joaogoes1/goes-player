package com.goesplayer.presentation.home.tabs

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.goesplayer.R
import androidx.core.net.toUri
import com.goesplayer.library.Song
import com.goesplayer.presentation.MusicListRouteConfig
import com.goesplayer.presentation.components.DoubleTextWithAlbumArtList
import com.goesplayer.presentation.components.DoubleTextWithAlbumItemView

@Composable
fun AlbumTab(
    openAlbumMusics: (MusicListRouteConfig) -> Unit,
    songList: List<Song>,
) {
    val albumsList = songList.filterAlbums()
    DoubleTextWithAlbumArtList(
        title = stringResource(R.string.album_fragment_title),
        items = albumsList,
        emptyStateMessage = stringResource(R.string.album_tab_empty_state_message),
        onClick = { index ->
            val album = albumsList[index.toInt()]
            openAlbumMusics(
                MusicListRouteConfig(
                    pageTitle = album.name,
                    artist = album.artist,
                    album = album.name,
                )
            )
        },
    )
}

private fun List<Song>.filterAlbums(): List<DoubleTextWithAlbumItemView> =
    this
        .filter { it.artist != "<unknown>" || it.album == "<unknown>" }
        .groupBy { it.artist to it.album }
        .entries
        .mapIndexed { index, (key, songs) ->
            val (artist, album) = key
            DoubleTextWithAlbumItemView(
                index.toLong(),
                album,
                artist,
                songs.first().uri.toUri(),
                null,
            )
        }
