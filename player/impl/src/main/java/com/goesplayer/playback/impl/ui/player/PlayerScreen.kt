package com.goesplayer.playback.impl.ui.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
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
import com.goesplayer.core.designsystem.component.LoadingScreen
import com.goesplayer.core.designsystem.component.LocalUserMessageArea
import com.goesplayer.core.designsystem.component.SongOptionsSheet
import com.goesplayer.core.designsystem.component.isSideBySideWindow
import com.goesplayer.core.designsystem.component.userMessageArea

@Composable
fun PlayerRoute(
    onBack: () -> Unit,
    onOpenCollection: (SongCollection) -> Unit,
    onOpenAddToPlaylist: (SongId) -> Unit,
    viewModel: PlayerViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val position by viewModel.position.collectAsStateWithLifecycle()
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
    val sideBySide = uiState is PlayerUiState.Playing && isSideBySideWindow()
    val topBar = @Composable {
        PlayerTopBar(
            song = uiState as? PlayerUiState.Playing,
            onBack = onBack,
            onAlbumClick = onAlbumClick,
            onOptionsClick = onOptionsClick,
        )
    }
    val messageArea = LocalUserMessageArea.current
    Scaffold(topBar = { if (!sideBySide) topBar() }) { innerPadding ->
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
                    val songPosition = remember(songId, position) {
                        { position()?.takeIf { it.songId == songId } }
                    }
                    val song = @Composable {
                        Column {
                            PlayerSong(
                                song = uiState,
                                onArtistClick = onArtistClick,
                                onAddToPlaylistClick = onAddToPlaylistClick,
                            )
                            PlayerErrorMessage(error = uiState.error, onSkipClick = onNextClick)
                        }
                    }
                    val progress = @Composable {
                        PlayerProgress(
                            position = songPosition,
                            durationMs = uiState.durationMs,
                            onSeekChange = onSeekChange,
                            onSeekFinished = onSeekFinished,
                            onSeekCancelled = onSeekCancelled,
                        )
                    }
                    val controls: @Composable (Modifier) -> Unit = { modifier ->
                        PlayerControls(
                            song = uiState,
                            onShuffleClick = onShuffleClick,
                            onPreviousClick = onPreviousClick,
                            onPlayPauseClick = onPlayPauseClick,
                            onNextClick = onNextClick,
                            onRepeatClick = onRepeatClick,
                            modifier = modifier,
                        )
                    }
                    if (sideBySide) {
                        LandscapePlayer(
                            cover = { PlayerCover(uiState.artworkUri, Modifier.userMessageArea(messageArea)) },
                            details = {
                                topBar()
                                song()
                                progress()
                                controls(Modifier)
                            },
                        )
                    } else {
                        PortraitPlayer(
                            cover = { PlayerCover(uiState.artworkUri, Modifier.userMessageArea(messageArea)) },
                            details = {
                                song()
                                progress()
                                controls(Modifier.padding(top = Spacing.small))
                            },
                        )
                    }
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
