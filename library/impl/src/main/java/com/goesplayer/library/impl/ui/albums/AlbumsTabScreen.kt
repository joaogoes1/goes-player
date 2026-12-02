package com.goesplayer.library.impl.ui.albums

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goesplayer.library.impl.R
import com.goesplayer.core.designsystem.Spacing
import com.goesplayer.library.Album
import com.goesplayer.library.AlbumId
import com.goesplayer.library.SongCollection
import com.goesplayer.core.designsystem.component.EmptyScreen
import com.goesplayer.core.designsystem.component.LoadingScreen
import com.goesplayer.core.designsystem.component.MaxContentWidthBox
import com.goesplayer.core.designsystem.component.isLargeWindow
import com.goesplayer.core.designsystem.component.windowSize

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
        AlbumsUiState.Empty -> EmptyScreen(text = stringResource(R.string.album_tab_empty_state_message))
        is AlbumsUiState.Loaded -> AlbumGrid(albums = uiState.albums, onAlbumClick = onAlbumClick)
    }
}

@Composable
private fun AlbumGrid(
    albums: List<Album>,
    onAlbumClick: (AlbumId) -> Unit,
) {
    val unknownAlbum = stringResource(R.string.unknown_album)
    val unknownArtist = stringResource(R.string.unknown_artist)
    MaxContentWidthBox { sidePadding ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = albumMinCellSize()),
            horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(
                start = sidePadding + Spacing.medium,
                top = Spacing.medium,
                end = sidePadding + Spacing.medium,
                bottom = Spacing.small,
            ),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(albums, key = { it.id.value }) { album ->
                AlbumCard(
                    title = album.title ?: unknownAlbum,
                    artist = album.artist ?: unknownArtist,
                    songCount = pluralStringResource(R.plurals.song_count, album.songCount, album.songCount),
                    artworkUri = album.artworkUri,
                    onClick = { onAlbumClick(album.id) },
                )
            }
        }
    }
}

@Composable
private fun albumMinCellSize(): Dp {
    val titleSize = with(LocalDensity.current) { MaterialTheme.typography.titleMedium.fontSize.toDp() }
    return albumMinCellSize(windowSize(), titleSize)
}

internal fun albumMinCellSize(window: DpSize, titleSize: Dp): Dp {
    val minSize = if (isLargeWindow(window)) LARGE_MIN_CELL_SIZE else MIN_CELL_SIZE
    return maxOf(minSize, titleSize * TITLE_SIZES_PER_CELL)
}

private val MIN_CELL_SIZE = 136.dp
private val LARGE_MIN_CELL_SIZE = 168.dp
private const val TITLE_SIZES_PER_CELL = 7.5f
