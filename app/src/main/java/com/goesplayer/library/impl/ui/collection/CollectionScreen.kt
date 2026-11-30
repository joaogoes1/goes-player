package com.goesplayer.library.impl.ui.collection

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goesplayer.R
import com.goesplayer.library.SongId
import com.goesplayer.library.impl.ui.toItemView
import com.goesplayer.presentation.components.BackButton
import com.goesplayer.presentation.components.DoubleTextWithAlbumArtList
import com.goesplayer.presentation.components.LoadingScreen

@Composable
fun CollectionRoute(
    onBack: () -> Unit,
    onOpenPlayer: () -> Unit,
    viewModel: CollectionViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    CollectionScreen(
        uiState = uiState,
        onBack = onBack,
        onSongClick = { songId ->
            viewModel.play(songId)
            onOpenPlayer()
        },
    )
}

@Composable
fun CollectionScreen(
    uiState: CollectionUiState,
    onBack: () -> Unit,
    onSongClick: (SongId) -> Unit,
) {
    when (uiState) {
        CollectionUiState.Loading -> LoadingScreen()

        CollectionUiState.Gone -> {
            LaunchedEffect(Unit) { onBack() }
            LoadingScreen()
        }

        is CollectionUiState.Loaded -> {
            val unknownArtist = stringResource(R.string.unknown_artist)
            val items = remember(uiState.songs, unknownArtist) { uiState.songs.map { it.toItemView(unknownArtist) } }
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text(uiState.title.text()) },
                        colors = TopAppBarDefaults.topAppBarColors().copy(
                            containerColor = MaterialTheme.colorScheme.background,
                        ),
                        navigationIcon = { BackButton(onBack) },
                    )
                }
            ) { innerPadding ->
                DoubleTextWithAlbumArtList(
                    modifier = Modifier.padding(innerPadding),
                    onClick = { id -> onSongClick(SongId(id)) },
                    title = stringResource(R.string.songs_list_title),
                    emptyStateMessage = "",
                    items = items,
                )
            }
        }
    }
}

@Composable
private fun CollectionTitle.text(): String = when (this) {
    is CollectionTitle.Named -> text
    CollectionTitle.UnknownArtist -> stringResource(R.string.unknown_artist)
    CollectionTitle.UnknownAlbum -> stringResource(R.string.unknown_album)
    CollectionTitle.UnknownGenre -> stringResource(R.string.unknown_genre)
}
