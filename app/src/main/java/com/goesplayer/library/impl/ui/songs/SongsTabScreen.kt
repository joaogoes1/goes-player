package com.goesplayer.library.impl.ui.songs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goesplayer.R
import com.goesplayer.core.designsystem.Spacing
import com.goesplayer.library.AlbumId
import com.goesplayer.library.ArtistId
import com.goesplayer.library.Song
import com.goesplayer.library.SongCollection
import com.goesplayer.library.SongId
import com.goesplayer.playback.CurrentSong
import com.goesplayer.presentation.components.LoadingScreen
import com.goesplayer.presentation.components.SongAction
import com.goesplayer.presentation.components.SongActionsSheet
import com.goesplayer.presentation.components.SongRow
import com.goesplayer.presentation.components.SongRowPlayback

@Composable
fun SongsTabRoute(
    onOpenAddToPlaylist: (SongId) -> Unit,
    onOpenCollection: (SongCollection) -> Unit,
    viewModel: SongsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SongsTabScreen(
        uiState = uiState,
        onSongClick = viewModel::play,
        onShuffleClick = viewModel::playShuffled,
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
        onSyncClick = viewModel::requestSync,
    )
}

@Composable
fun SongsTabScreen(
    uiState: SongsUiState,
    onSongClick: (SongId) -> Unit,
    onShuffleClick: () -> Unit,
    onSongOptionsClick: (SongId) -> Unit,
    onAddToPlaylistClick: (SongId) -> Unit,
    onAlbumClick: (AlbumId) -> Unit,
    onArtistClick: (ArtistId) -> Unit,
    onDismissOptions: () -> Unit,
    onSyncClick: () -> Unit,
) {
    when (uiState) {
        SongsUiState.Loading -> LoadingScreen()

        is SongsUiState.Empty -> EmptyLibrary(
            isSyncing = uiState.isSyncing,
            onSyncClick = onSyncClick,
        )

        is SongsUiState.Loaded -> {
            SongList(
                songs = uiState.songs,
                currentSong = uiState.currentSong,
                onSongClick = onSongClick,
                onShuffleClick = onShuffleClick,
                onSongOptionsClick = onSongOptionsClick,
            )
            uiState.optionsSong?.let { song ->
                SongOptions(
                    song = song,
                    onAddToPlaylistClick = { onAddToPlaylistClick(song.id) },
                    onAlbumClick = { onAlbumClick(song.albumId) },
                    onArtistClick = { onArtistClick(song.artistId) },
                    onDismiss = onDismissOptions,
                )
            }
        }
    }
}

@Composable
private fun SongList(
    songs: List<Song>,
    currentSong: CurrentSong?,
    onSongClick: (SongId) -> Unit,
    onShuffleClick: () -> Unit,
    onSongOptionsClick: (SongId) -> Unit,
) {
    val unknownArtist = stringResource(R.string.unknown_artist)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = Spacing.small),
    ) {
        item(key = HEADER, contentType = HEADER) {
            SongListHeader(songCount = songs.size, onShuffleClick = onShuffleClick)
        }
        items(songs, key = { it.id.value }, contentType = { SONG }) { song ->
            SongRow(
                title = song.title,
                artist = song.artist ?: unknownArtist,
                durationMs = song.durationMs,
                artworkUri = song.uri,
                playback = currentSong.playbackOf(song.id),
                onClick = { onSongClick(song.id) },
                onOptionsClick = { onSongOptionsClick(song.id) },
            )
        }
    }
}

@Composable
private fun SongListHeader(songCount: Int, onShuffleClick: () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Spacing.medium, end = Spacing.small)
            .padding(vertical = Spacing.extraSmall),
    ) {
        Text(
            text = pluralStringResource(R.plurals.song_count, songCount, songCount),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = Spacing.medium),
        )
        FilledTonalButton(
            onClick = onShuffleClick,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Icon(
                Icons.Filled.Shuffle,
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.IconSize),
            )
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
            Text(stringResource(R.string.play_shuffled_button))
        }
    }
}

@Composable
private fun SongOptions(
    song: Song,
    onAddToPlaylistClick: () -> Unit,
    onAlbumClick: () -> Unit,
    onArtistClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    val artist = song.artist ?: stringResource(R.string.unknown_artist)
    SongActionsSheet(
        title = song.title,
        subtitle = song.album?.let { stringResource(R.string.song_subtitle, artist, it) } ?: artist,
        artworkUri = song.uri,
        onDismiss = onDismiss,
    ) {
        SongAction(
            icon = Icons.AutoMirrored.Filled.PlaylistAdd,
            text = stringResource(R.string.music_tab_add_to_playlist_dialog_option),
            onClick = onAddToPlaylistClick,
        )
        if (song.album != null) {
            SongAction(
                icon = Icons.Filled.Album,
                text = stringResource(R.string.song_options_open_album),
                onClick = onAlbumClick,
            )
        }
        if (song.artist != null) {
            SongAction(
                icon = Icons.Filled.Person,
                text = stringResource(R.string.song_options_open_artist),
                onClick = onArtistClick,
            )
        }
    }
}

private fun CurrentSong?.playbackOf(songId: SongId): SongRowPlayback = when {
    this?.id != songId -> SongRowPlayback.None
    isPlaying -> SongRowPlayback.Playing
    else -> SongRowPlayback.Paused
}

private const val HEADER = "header"
private const val SONG = "song"
