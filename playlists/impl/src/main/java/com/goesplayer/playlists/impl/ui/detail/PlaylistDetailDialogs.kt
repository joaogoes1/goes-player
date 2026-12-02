package com.goesplayer.playlists.impl.ui.detail

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlaylistRemove
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.goesplayer.playlists.impl.R
import com.goesplayer.library.AlbumId
import com.goesplayer.library.ArtistId
import com.goesplayer.library.SongId
import com.goesplayer.playlists.impl.ui.DangerDialog
import com.goesplayer.core.designsystem.component.SongAction
import com.goesplayer.core.designsystem.component.SongOptionsSheet

@Composable
internal fun EntryOptionsSheet(
    options: PlaylistEntryOptions,
    onAddToPlaylistClick: (SongId) -> Unit,
    onAlbumClick: (AlbumId) -> Unit,
    onArtistClick: (ArtistId) -> Unit,
    onRemoveClick: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val song = options.entry.song
    SongOptionsSheet(
        title = song.title,
        artist = song.artist,
        album = song.album,
        artworkUri = song.uri,
        canOpenAlbum = options.canOpenAlbum,
        canOpenArtist = options.canOpenArtist,
        onAddToPlaylistClick = { onAddToPlaylistClick(song.id) },
        onAlbumClick = { onAlbumClick(song.albumId) },
        onArtistClick = { onArtistClick(song.artistId) },
        onDismiss = onDismiss,
    ) {
        SongAction(
            icon = Icons.Filled.PlaylistRemove,
            text = stringResource(R.string.remove_from_playlist_button),
            onClick = { onRemoveClick(options.entry.position) },
            color = MaterialTheme.colorScheme.error,
        )
    }
}

@Composable
internal fun RemoveEntryDialog(
    songTitle: String,
    playlistName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    DangerDialog(
        icon = Icons.Filled.PlaylistRemove,
        title = stringResource(R.string.remove_from_playlist_dialog_title, songTitle),
        text = stringResource(R.string.remove_from_playlist_dialog_text, playlistName),
        confirmText = stringResource(R.string.remove_from_playlist_button),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}
