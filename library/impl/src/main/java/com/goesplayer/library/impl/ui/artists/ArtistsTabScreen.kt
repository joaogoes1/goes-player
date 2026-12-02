package com.goesplayer.library.impl.ui.artists

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goesplayer.library.impl.R
import com.goesplayer.core.designsystem.Spacing
import com.goesplayer.library.Artist
import com.goesplayer.library.ArtistId
import com.goesplayer.library.SongCollection
import com.goesplayer.core.designsystem.component.CollectionRow
import com.goesplayer.core.designsystem.component.EmptyScreen
import com.goesplayer.core.designsystem.component.LoadingScreen
import com.goesplayer.core.designsystem.component.MaxContentWidthBox

@Composable
fun ArtistsTabRoute(
    onOpenCollection: (SongCollection) -> Unit,
    viewModel: ArtistsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ArtistsTabScreen(
        uiState = uiState,
        onArtistClick = { id -> onOpenCollection(SongCollection.ByArtist(id)) },
    )
}

@Composable
fun ArtistsTabScreen(
    uiState: ArtistsUiState,
    onArtistClick: (ArtistId) -> Unit,
) {
    when (uiState) {
        ArtistsUiState.Loading -> LoadingScreen()
        ArtistsUiState.Empty -> EmptyScreen(text = stringResource(R.string.artist_tab_empty_state_message))
        is ArtistsUiState.Loaded -> ArtistList(artists = uiState.artists, onArtistClick = onArtistClick)
    }
}

@Composable
private fun ArtistList(
    artists: List<Artist>,
    onArtistClick: (ArtistId) -> Unit,
) {
    val unknownArtist = stringResource(R.string.unknown_artist)
    MaxContentWidthBox { sidePadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = sidePadding, vertical = Spacing.small),
        ) {
            items(artists, key = { it.id.value }) { artist ->
                CollectionRow(
                    title = artist.name ?: unknownArtist,
                    count = pluralStringResource(R.plurals.song_count, artist.songCount, artist.songCount),
                    details = artist.details(),
                    onClick = { onArtistClick(artist.id) },
                ) {
                    ArtistAvatar(artist.name)
                }
            }
        }
    }
}

@Composable
private fun Artist.details(): List<String> =
    if (albumCount > 0) {
        listOf(pluralStringResource(R.plurals.album_count, albumCount, albumCount))
    } else {
        emptyList()
    }
