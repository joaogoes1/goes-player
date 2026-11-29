package com.goesplayer.presentation.playlistdetails

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.navigation.NavController
import com.goesplayer.R
import com.goesplayer.library.SongId
import com.goesplayer.presentation.components.BackButton
import com.goesplayer.presentation.components.DoubleTextWithAlbumArtList
import com.goesplayer.presentation.components.DoubleTextWithAlbumItemView
import com.goesplayer.presentation.components.EmptyScreen
import com.goesplayer.presentation.components.LoadingScreen

@Composable
fun PlaylistDetailsScreen(
    onClickAction: (List<SongId>, Int) -> Unit,
    title: String,
    state: State<PlaylistDetailsViewState>,
    navController: NavController,
) {
    when (val currentState = state.value) {
        is PlaylistDetailsViewState.Empty -> {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text(title) },
                        colors = TopAppBarDefaults.topAppBarColors().copy(
                            containerColor = MaterialTheme.colorScheme.background,
                        ),
                        navigationIcon = { BackButton(navController) }
                    )
                }
            ) {
                EmptyScreen(
                    modifier = Modifier
                        .padding(it)
                        .padding(24.dp),
                    text = stringResource(R.string.playlist_details_screen_empty_state_message)
                )
            }
        }

        is PlaylistDetailsViewState.Loading -> {
            LoadingScreen()
        }

        is PlaylistDetailsViewState.Success -> {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text(title) },
                        colors = TopAppBarDefaults.topAppBarColors().copy(
                            containerColor = MaterialTheme.colorScheme.background,
                        ),
                        navigationIcon = { BackButton(navController) }
                    )
                }
            ) { innerPadding ->
                DoubleTextWithAlbumArtList(
                    modifier = Modifier.padding(innerPadding),
                    onClick = { index -> onClickAction(currentState.entries.map { it.song.id }, index) },
                    onLongClick = {},
                    title = "Músicas",
                    emptyStateMessage = "",
                    items = currentState.entries.map { it.song }.map {
                        DoubleTextWithAlbumItemView(
                            it.id.value,
                            it.title,
                            it.artist,
                            it.uri.toUri(),
                            thumb = null,
                        )
                    },
                )
            }
        }
    }
}