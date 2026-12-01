package com.goesplayer.library.impl.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Person
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.goesplayer.R
import com.goesplayer.library.AlbumId
import com.goesplayer.library.ArtistId
import com.goesplayer.library.Song
import com.goesplayer.library.SongId
import com.goesplayer.presentation.components.SongAction
import com.goesplayer.presentation.components.SongActionsSheet

@Composable
internal fun SongOptions(
    song: Song,
    canOpenAlbum: Boolean,
    canOpenArtist: Boolean,
    onAddToPlaylistClick: (SongId) -> Unit,
    onAlbumClick: (AlbumId) -> Unit,
    onArtistClick: (ArtistId) -> Unit,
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
            onClick = { onAddToPlaylistClick(song.id) },
        )
        if (canOpenAlbum) {
            SongAction(
                icon = Icons.Filled.Album,
                text = stringResource(R.string.song_options_open_album),
                onClick = { onAlbumClick(song.albumId) },
            )
        }
        if (canOpenArtist) {
            SongAction(
                icon = Icons.Filled.Person,
                text = stringResource(R.string.song_options_open_artist),
                onClick = { onArtistClick(song.artistId) },
            )
        }
    }
}
