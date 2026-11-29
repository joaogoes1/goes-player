package com.goesplayer.presentation.home.tabs

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.goesplayer.R
import com.goesplayer.library.Song
import com.goesplayer.presentation.MusicListRouteConfig
import com.goesplayer.presentation.components.SingleTextList

@Composable
fun GenreTab(
    openGenreMusics: (MusicListRouteConfig) -> Unit,
    songList: List<Song>,
) {
    val genresList = songList.filterGenres()
    SingleTextList(
        title = stringResource(R.string.genre_fragment_title),
        items = genresList,
        emptyStateMessage = stringResource(R.string.genre_tab_empty_state_message),
        onClick = { position ->
            openGenreMusics(
                MusicListRouteConfig(
                    pageTitle = genresList[position],
                    genre = genresList[position],
                )
            )
        },
    )
}

private fun List<Song>.filterGenres() =
    this
        .mapNotNull { it.genre }
        .filter { it != "<unknown>" }
        .sortedBy { it }
        .distinct()
