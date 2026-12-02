package com.goesplayer.playlists.impl.ui.detail

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.withResumed
import com.goesplayer.playlists.impl.R
import com.goesplayer.core.designsystem.Spacing
import com.goesplayer.library.AlbumId
import com.goesplayer.library.ArtistId
import com.goesplayer.library.SongCollection
import com.goesplayer.library.SongId
import com.goesplayer.playlists.impl.ui.DeletePlaylistDialog
import com.goesplayer.playlists.impl.ui.PlaylistOptionsMenu
import com.goesplayer.core.designsystem.component.BackButton
import com.goesplayer.core.designsystem.component.LoadingScreen
import com.goesplayer.core.designsystem.component.MaxContentWidthBox
import com.goesplayer.core.designsystem.component.SongRow
import com.goesplayer.core.designsystem.component.UserMessageHostState
import com.goesplayer.core.designsystem.component.songRowPlayback

@Composable
fun PlaylistDetailRoute(
    userMessageHostState: UserMessageHostState,
    onBack: () -> Unit,
    onOpenCollection: (SongCollection) -> Unit,
    onOpenAddToPlaylist: (SongId) -> Unit,
    viewModel: PlaylistDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val deletedMessage = stringResource(R.string.delete_playlist_success_message)
    PlaylistDetailScreen(
        uiState = uiState,
        onBack = onBack,
        onGone = { deletedHere ->
            if (deletedHere) userMessageHostState.show(deletedMessage)
            onBack()
        },
        onPlayClick = viewModel::playAll,
        onShuffleClick = viewModel::playShuffled,
        onEntryClick = viewModel::play,
        onEntryOptionsClick = viewModel::openOptions,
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
        onRemoveClick = viewModel::requestRemove,
        onDismissOptions = viewModel::dismissOptions,
        onConfirmRemove = viewModel::confirmRemove,
        onDeleteClick = viewModel::requestDelete,
        onConfirmDelete = viewModel::confirmDelete,
        onDismiss = viewModel::dismiss,
    )
}

@Composable
fun PlaylistDetailScreen(
    uiState: PlaylistDetailUiState,
    onBack: () -> Unit,
    onGone: (deletedHere: Boolean) -> Unit,
    onPlayClick: () -> Unit,
    onShuffleClick: () -> Unit,
    onEntryClick: (Int) -> Unit,
    onEntryOptionsClick: (Int) -> Unit,
    onAddToPlaylistClick: (SongId) -> Unit,
    onAlbumClick: (AlbumId) -> Unit,
    onArtistClick: (ArtistId) -> Unit,
    onRemoveClick: (Int) -> Unit,
    onDismissOptions: () -> Unit,
    onConfirmRemove: () -> Unit,
    onDeleteClick: () -> Unit,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    Scaffold(
        topBar = {
            PlaylistTopBar(
                isLoaded = uiState is PlaylistDetailUiState.Loaded,
                onBack = onBack,
                onDeleteClick = onDeleteClick,
            )
        },
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (uiState) {
                PlaylistDetailUiState.Loading -> LoadingScreen()

                is PlaylistDetailUiState.Gone -> {
                    val lifecycle = LocalLifecycleOwner.current.lifecycle
                    LaunchedEffect(lifecycle) { lifecycle.withResumed { onGone(uiState.deletedHere) } }
                    LoadingScreen()
                }

                is PlaylistDetailUiState.Loaded -> {
                    EntryList(
                        uiState = uiState,
                        onPlayClick = onPlayClick,
                        onShuffleClick = onShuffleClick,
                        onEntryClick = onEntryClick,
                        onEntryOptionsClick = onEntryOptionsClick,
                    )
                    uiState.options?.let { options ->
                        EntryOptionsSheet(
                            options = options,
                            onAddToPlaylistClick = onAddToPlaylistClick,
                            onAlbumClick = onAlbumClick,
                            onArtistClick = onArtistClick,
                            onRemoveClick = onRemoveClick,
                            onDismiss = onDismissOptions,
                        )
                    }
                    uiState.entryToRemove?.let { entry ->
                        RemoveEntryDialog(
                            songTitle = entry.song.title,
                            playlistName = uiState.name,
                            onConfirm = onConfirmRemove,
                            onDismiss = onDismiss,
                        )
                    }
                    if (uiState.confirmingDelete) {
                        DeletePlaylistDialog(name = uiState.name, onConfirm = onConfirmDelete, onDismiss = onDismiss)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistTopBar(isLoaded: Boolean, onBack: () -> Unit, onDeleteClick: () -> Unit) {
    CenterAlignedTopAppBar(
        title = {
            Text(text = stringResource(R.string.playlist_details_title), style = MaterialTheme.typography.labelLarge)
        },
        navigationIcon = { BackButton(onBack) },
        actions = { if (isLoaded) PlaylistOptions(onDeleteClick) },
        colors = TopAppBarDefaults.topAppBarColors().copy(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    )
}

@Composable
private fun PlaylistOptions(onDeleteClick: () -> Unit) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    Box {
        IconButton(onClick = { isOpen = true }, modifier = Modifier.size(48.dp)) {
            Icon(
                Icons.Filled.MoreVert,
                contentDescription = stringResource(R.string.playlist_details_options_content_description),
            )
        }
        PlaylistOptionsMenu(
            isOpen = isOpen,
            onDismiss = { isOpen = false },
            onDeleteClick = {
                isOpen = false
                onDeleteClick()
            },
        )
    }
}

@Composable
private fun EntryList(
    uiState: PlaylistDetailUiState.Loaded,
    onPlayClick: () -> Unit,
    onShuffleClick: () -> Unit,
    onEntryClick: (Int) -> Unit,
    onEntryOptionsClick: (Int) -> Unit,
) {
    val unknownArtist = stringResource(R.string.unknown_artist)
    val currentSong = uiState.currentSong
    MaxContentWidthBox { sidePadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = sidePadding, end = sidePadding, bottom = Spacing.small),
        ) {
            item(key = HEADER, contentType = HEADER) {
                PlaylistHeaderItem(
                    name = uiState.name,
                    coverUris = uiState.coverUris,
                    songCount = uiState.entries.size,
                    totalDurationMs = uiState.totalDurationMs,
                    onPlayClick = onPlayClick,
                    onShuffleClick = onShuffleClick,
                )
            }
            if (uiState.entries.isEmpty()) {
                item(key = EMPTY, contentType = EMPTY) { EmptyMessage() }
            }
            items(uiState.entries, key = { it.position }, contentType = { ENTRY }) { entry ->
                SongRow(
                    title = entry.song.title,
                    artist = entry.song.artist ?: unknownArtist,
                    durationMs = entry.song.durationMs,
                    artworkUri = entry.song.uri,
                    playback = songRowPlayback(
                        isCurrent = entry.song.id == currentSong?.id,
                        isPlaying = currentSong?.isPlaying == true,
                    ),
                    onClick = { onEntryClick(entry.position) },
                    onOptionsClick = { onEntryOptionsClick(entry.position) },
                )
            }
        }
    }
}

@Composable
private fun EmptyMessage() {
    Text(
        text = stringResource(R.string.playlist_details_screen_empty_state_message),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(Spacing.large),
    )
}

private const val HEADER = "header"
private const val EMPTY = "empty"
private const val ENTRY = "entry"
