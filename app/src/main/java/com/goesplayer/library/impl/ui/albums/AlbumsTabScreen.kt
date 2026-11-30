package com.goesplayer.library.impl.ui.albums

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goesplayer.R
import com.goesplayer.library.Album
import com.goesplayer.library.AlbumId
import com.goesplayer.library.SongCollection
import com.goesplayer.presentation.components.DoubleTextWithAlbumArtList
import com.goesplayer.presentation.components.DoubleTextWithAlbumItemView
import com.goesplayer.presentation.components.LoadingScreen

@Composable
fun AlbumsTabRoute(
    onOpenCollection: (SongCollection) -> Unit,
    viewModel: AlbumsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    AlbumsTabScreen(
        uiState = uiState,
        onAlbumClick = { id -> onOpenCollection(SongCollection.ByAlbum(id)) },
    )
}

@Composable
fun AlbumsTabScreen(
    uiState: AlbumsUiState,
    onAlbumClick: (AlbumId) -> Unit,
) {
    when (uiState) {
        AlbumsUiState.Loading -> LoadingScreen()
        is AlbumsUiState.Loaded -> {
            val unknownAlbum = stringResource(R.string.unknown_album)
            val unknownArtist = stringResource(R.string.unknown_artist)
            val items = remember(uiState.albums, unknownAlbum, unknownArtist) {
                uiState.albums.map { it.toItemView(unknownAlbum, unknownArtist) }
            }
            DoubleTextWithAlbumArtList(
                title = stringResource(R.string.album_fragment_title),
                items = items,
                emptyStateMessage = stringResource(R.string.album_tab_empty_state_message),
                onClick = { id -> onAlbumClick(AlbumId(id)) },
            )
        }
    }
}

private fun Album.toItemView(unknownAlbum: String, unknownArtist: String) =
    DoubleTextWithAlbumItemView(
        id = id.value,
        name = title ?: unknownAlbum,
        artist = artist ?: unknownArtist,
        uri = artworkUri.toUri(),
        thumb = null,
    )
