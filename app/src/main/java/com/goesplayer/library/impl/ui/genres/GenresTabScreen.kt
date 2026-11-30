package com.goesplayer.library.impl.ui.genres

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goesplayer.R
import com.goesplayer.library.SongCollection
import com.goesplayer.presentation.components.LoadingScreen
import com.goesplayer.presentation.components.SingleTextList

private const val UNKNOWN_GENRE_KEY = "unknown"

@Composable
fun GenresTabRoute(
    onOpenCollection: (SongCollection) -> Unit,
    viewModel: GenresViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    GenresTabScreen(
        uiState = uiState,
        onGenreClick = { name -> onOpenCollection(SongCollection.ByGenre(name)) },
    )
}

@Composable
fun GenresTabScreen(
    uiState: GenresUiState,
    onGenreClick: (String?) -> Unit,
) {
    when (uiState) {
        GenresUiState.Loading -> LoadingScreen()
        is GenresUiState.Loaded -> {
            val unknownGenre = stringResource(R.string.unknown_genre)
            SingleTextList(
                title = stringResource(R.string.genre_fragment_title),
                items = uiState.genres,
                key = { genre -> genre.name?.let { "name:$it" } ?: UNKNOWN_GENRE_KEY },
                text = { it.name ?: unknownGenre },
                emptyStateMessage = stringResource(R.string.genre_tab_empty_state_message),
                onClick = { onGenreClick(it.name) },
            )
        }
    }
}
