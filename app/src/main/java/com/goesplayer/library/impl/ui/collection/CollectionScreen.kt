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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goesplayer.R
import com.goesplayer.library.Song
import com.goesplayer.library.SongId
import com.goesplayer.presentation.components.BackButton
import com.goesplayer.presentation.components.DoubleTextWithAlbumArtList
import com.goesplayer.presentation.components.DoubleTextWithAlbumItemView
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

        is CollectionUiState.Loaded -> Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(uiState.title) },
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
                items = uiState.songs.map { it.toItemView() },
            )
        }
    }
}

private fun Song.toItemView() =
    DoubleTextWithAlbumItemView(
        id = id.value,
        name = title,
        artist = artist,
        uri = uri.toUri(),
        thumb = null,
    )
