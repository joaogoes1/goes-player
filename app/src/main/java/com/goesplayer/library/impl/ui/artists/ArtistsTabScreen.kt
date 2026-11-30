package com.goesplayer.library.impl.ui.artists

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goesplayer.R
import com.goesplayer.library.ArtistId
import com.goesplayer.library.SongCollection
import com.goesplayer.presentation.components.LoadingScreen
import com.goesplayer.presentation.components.SingleTextList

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
        is ArtistsUiState.Loaded -> {
            val unknownArtist = stringResource(R.string.unknown_artist)
            SingleTextList(
                title = stringResource(R.string.artist_fragment_title),
                items = uiState.artists,
                key = { it.id.value },
                text = { it.name ?: unknownArtist },
                emptyStateMessage = stringResource(R.string.artist_tab_empty_state_message),
                onClick = { onArtistClick(it.id) },
            )
        }
    }
}
