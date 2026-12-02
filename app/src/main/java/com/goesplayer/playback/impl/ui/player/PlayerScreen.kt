package com.goesplayer.playback.impl.ui.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.withResumed
import com.goesplayer.core.designsystem.Spacing
import com.goesplayer.library.AlbumId
import com.goesplayer.library.ArtistId
import com.goesplayer.library.SongCollection
import com.goesplayer.library.SongId
import com.goesplayer.presentation.components.LoadingScreen
import com.goesplayer.presentation.components.SongOptionsSheet

@Composable
fun PlayerRoute(
    onBack: () -> Unit,
    onOpenCollection: (SongCollection) -> Unit,
    onOpenAddToPlaylist: (SongId) -> Unit,
    viewModel: PlayerViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val position by viewModel.position.collectAsStateWithLifecycle()
    DisposableEffect(viewModel) {
        onDispose { viewModel.onSeekCancelled() }
    }
    if (uiState is PlayerUiState.Empty) {
        val lifecycle = LocalLifecycleOwner.current.lifecycle
        LaunchedEffect(lifecycle) { lifecycle.withResumed(onBack) }
    }
    PlayerScreen(
        uiState = uiState,
        position = { position },
        onBack = onBack,
        onSeekChange = viewModel::onSeekChange,
        onSeekFinished = viewModel::onSeekFinished,
        onSeekCancelled = viewModel::onSeekCancelled,
        onShuffleClick = viewModel::toggleShuffle,
        onPreviousClick = viewModel::skipToPrevious,
        onPlayPauseClick = viewModel::togglePlayPause,
        onNextClick = viewModel::skipToNext,
        onRepeatClick = viewModel::cycleRepeatMode,
        onOptionsClick = viewModel::openOptions,
        onDismissOptions = viewModel::dismissOptions,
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
    )
}

@Composable
fun PlayerScreen(
    uiState: PlayerUiState,
    position: () -> PlayerPosition?,
    onBack: () -> Unit,
    onSeekChange: (Long) -> Unit,
    onSeekFinished: () -> Unit,
    onSeekCancelled: () -> Unit,
    onShuffleClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onRepeatClick: () -> Unit,
    onOptionsClick: () -> Unit,
    onDismissOptions: () -> Unit,
    onAddToPlaylistClick: (SongId) -> Unit,
    onAlbumClick: (AlbumId) -> Unit,
    onArtistClick: (ArtistId) -> Unit,
) {
    Scaffold(
        topBar = {
            PlayerTopBar(
                song = uiState as? PlayerUiState.Playing,
                onBack = onBack,
                onAlbumClick = onAlbumClick,
                onOptionsClick = onOptionsClick,
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        ) {
            when (uiState) {
                PlayerUiState.Loading -> LoadingScreen()

                PlayerUiState.Empty -> Unit

                is PlayerUiState.Playing -> {
                    val songId = uiState.songId
                    val songPosition = remember(songId, position) { { position()?.takeIf { it.songId == songId } } }
                    PortraitPlayer(
                        cover = { PlayerCover(uiState.artworkUri) },
                        details = {
                            Column {
                                PlayerSong(
                                    song = uiState,
                                    onArtistClick = onArtistClick,
                                    onAddToPlaylistClick = onAddToPlaylistClick,
                                )
                                PlayerErrorMessage(error = uiState.error, onSkipClick = onNextClick)
                            }
                            PlayerProgress(
                                position = songPosition,
                                durationMs = uiState.durationMs,
                                onSeekChange = onSeekChange,
                                onSeekFinished = onSeekFinished,
                                onSeekCancelled = onSeekCancelled,
                            )
                            PlayerControls(
                                song = uiState,
                                onShuffleClick = onShuffleClick,
                                onPreviousClick = onPreviousClick,
                                onPlayPauseClick = onPlayPauseClick,
                                onNextClick = onNextClick,
                                onRepeatClick = onRepeatClick,
                                modifier = Modifier.padding(top = Spacing.small),
                            )
                        },
                    )
                    uiState.options?.let { options ->
                        PlayerOptions(
                            options = options,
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
private fun PlayerOptions(
    options: PlayerSongOptions,
    onAddToPlaylistClick: (SongId) -> Unit,
    onAlbumClick: (AlbumId) -> Unit,
    onArtistClick: (ArtistId) -> Unit,
    onDismiss: () -> Unit,
) {
    SongOptionsSheet(
        title = options.title,
        artist = options.artist,
        album = options.album,
        artworkUri = options.artworkUri,
        canOpenAlbum = options.albumId != null,
        canOpenArtist = options.artistId != null,
        onAddToPlaylistClick = { onAddToPlaylistClick(options.songId) },
        onAlbumClick = { options.albumId?.let(onAlbumClick) },
        onArtistClick = { options.artistId?.let(onArtistClick) },
        onDismiss = onDismiss,
    )
}
