package com.goesplayer.library.impl.ui.collection

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.withResumed
import com.goesplayer.library.impl.R
import com.goesplayer.core.designsystem.Spacing
import com.goesplayer.library.AlbumId
import com.goesplayer.library.ArtistId
import com.goesplayer.library.SongCollection
import com.goesplayer.library.SongId
import com.goesplayer.library.impl.ui.SongOptions
import com.goesplayer.core.designsystem.component.BackButton
import com.goesplayer.core.designsystem.component.LoadingScreen
import com.goesplayer.core.designsystem.component.MaxContentWidthBox
import com.goesplayer.core.designsystem.component.SongRow
import com.goesplayer.core.designsystem.component.songRowPlayback

@Composable
fun CollectionRoute(
    onBack: () -> Unit,
    onOpenCollection: (SongCollection) -> Unit,
    onOpenAddToPlaylist: (SongId) -> Unit,
    viewModel: CollectionViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    CollectionScreen(
        uiState = uiState,
        onBack = onBack,
        onPlayClick = viewModel::playAll,
        onShuffleClick = viewModel::playShuffled,
        onSongClick = viewModel::play,
        onSongOptionsClick = viewModel::openOptions,
        onAddToPlaylistClick = { songId ->
            viewModel.dismissOptions()
            onOpenAddToPlaylist(songId)
        },
        onAlbumClick = { albumId ->
            viewModel.dismissOptions()
            onOpenCollection(SongCollection.ByAlbum(albumId))
        },
        onArtistClick = { artistId ->
            viewModel.dismissOptions()
            onOpenCollection(SongCollection.ByArtist(artistId))
        },
        onDismissOptions = viewModel::dismissOptions,
    )
}

@Composable
fun CollectionScreen(
    uiState: CollectionUiState,
    onBack: () -> Unit,
    onPlayClick: () -> Unit,
    onShuffleClick: () -> Unit,
    onSongClick: (SongId) -> Unit,
    onSongOptionsClick: (SongId) -> Unit,
    onAddToPlaylistClick: (SongId) -> Unit,
    onAlbumClick: (AlbumId) -> Unit,
    onArtistClick: (ArtistId) -> Unit,
    onDismissOptions: () -> Unit,
) {
    Scaffold(
        topBar = {
            CollectionTopBar(header = (uiState as? CollectionUiState.Loaded)?.header, onBack = onBack)
        },
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (uiState) {
                CollectionUiState.Loading -> LoadingScreen()

                CollectionUiState.Gone -> {
                    val lifecycle = LocalLifecycleOwner.current.lifecycle
                    LaunchedEffect(lifecycle) { lifecycle.withResumed(onBack) }
                    LoadingScreen()
                }

                is CollectionUiState.Loaded -> {
                    SongList(
                        uiState = uiState,
                        onPlayClick = onPlayClick,
                        onShuffleClick = onShuffleClick,
                        onSongClick = onSongClick,
                        onSongOptionsClick = onSongOptionsClick,
                        onArtistClick = onArtistClick,
                    )
                    uiState.options?.let { options ->
                        SongOptions(
                            song = options.song,
                            canOpenAlbum = options.canOpenAlbum,
                            canOpenArtist = options.canOpenArtist,
                            onAddToPlaylistClick = onAddToPlaylistClick,
                            onAlbumClick = onAlbumClick,
                            onArtistClick = onArtistClick,
                            onDismiss = onDismissOptions,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectionTopBar(header: CollectionHeader?, onBack: () -> Unit) {
    CenterAlignedTopAppBar(
        title = {
            if (header != null) {
                Text(text = header.kindText(), style = MaterialTheme.typography.labelLarge)
            }
        },
        navigationIcon = { BackButton(onBack) },
        colors = TopAppBarDefaults.topAppBarColors().copy(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    )
}

@Composable
private fun CollectionHeader.kindText(): String = when (this) {
    is CollectionHeader.Artist -> stringResource(R.string.collection_kind_artist)
    is CollectionHeader.Album -> stringResource(R.string.collection_kind_album)
    is CollectionHeader.Genre -> stringResource(R.string.collection_kind_genre)
    is CollectionHeader.Folder -> stringResource(R.string.collection_kind_folder)
}

@Composable
private fun SongList(
    uiState: CollectionUiState.Loaded,
    onPlayClick: () -> Unit,
    onShuffleClick: () -> Unit,
    onSongClick: (SongId) -> Unit,
    onSongOptionsClick: (SongId) -> Unit,
    onArtistClick: (ArtistId) -> Unit,
) {
    val unknownArtist = stringResource(R.string.unknown_artist)
    val currentSong = uiState.currentSong
    MaxContentWidthBox { sidePadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = sidePadding, end = sidePadding, bottom = Spacing.small),
        ) {
            item(key = HEADER, contentType = HEADER) {
                CollectionHeaderItem(
                    header = uiState.header,
                    songCount = uiState.songs.size,
                    totalDurationMs = uiState.totalDurationMs,
                    onPlayClick = onPlayClick,
                    onShuffleClick = onShuffleClick,
                    onArtistClick = onArtistClick,
                )
            }
            items(uiState.songs, key = { it.id.value }, contentType = { SONG }) { song ->
                SongRow(
                    title = song.title,
                    artist = song.artist ?: unknownArtist,
                    durationMs = song.durationMs,
                    artworkUri = song.uri,
                    playback = songRowPlayback(
                        isCurrent = song.id == currentSong?.id,
                        isPlaying = currentSong?.isPlaying == true,
                    ),
                    onClick = { onSongClick(song.id) },
                    onOptionsClick = { onSongOptionsClick(song.id) },
                )
            }
        }
    }
}

private const val HEADER = "header"
private const val SONG = "song"
