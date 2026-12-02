package com.goesplayer.library.impl.ui.genres

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goesplayer.library.impl.R
import com.goesplayer.core.designsystem.Spacing
import com.goesplayer.library.Genre
import com.goesplayer.library.SongCollection
import com.goesplayer.core.designsystem.component.CollectionIconAvatar
import com.goesplayer.core.designsystem.component.CollectionRow
import com.goesplayer.core.designsystem.component.EmptyScreen
import com.goesplayer.core.designsystem.component.LoadingScreen
import com.goesplayer.core.designsystem.component.MaxContentWidthBox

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
        GenresUiState.Empty -> EmptyScreen(text = stringResource(R.string.genre_tab_empty_state_message))
        is GenresUiState.Loaded -> GenreList(genres = uiState.genres, onGenreClick = onGenreClick)
    }
}

@Composable
private fun GenreList(
    genres: List<Genre>,
    onGenreClick: (String?) -> Unit,
) {
    val unknownGenre = stringResource(R.string.unknown_genre)
    MaxContentWidthBox { sidePadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = sidePadding, vertical = Spacing.small),
        ) {
            items(genres, key = { genre -> genre.name?.let { "name:$it" } ?: UNKNOWN_GENRE_KEY }) { genre ->
                CollectionRow(
                    title = genre.name ?: unknownGenre,
                    count = pluralStringResource(R.plurals.song_count, genre.songCount, genre.songCount),
                    onClick = { onGenreClick(genre.name) },
                ) {
                    CollectionIconAvatar(Icons.Filled.MusicNote)
                }
            }
        }
    }
}
