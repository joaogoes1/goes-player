package com.goesplayer.core.designsystem.component

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Person
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.goesplayer.core.designsystem.R

@Composable
fun SongOptionsSheet(
    title: String,
    artist: String?,
    album: String?,
    artworkUri: String?,
    canOpenAlbum: Boolean,
    canOpenArtist: Boolean,
    onAddToPlaylistClick: () -> Unit,
    onAlbumClick: () -> Unit,
    onArtistClick: () -> Unit,
    onDismiss: () -> Unit,
    moreActions: @Composable ColumnScope.() -> Unit = {},
) {
    val artistName = artist ?: stringResource(R.string.unknown_artist)
    SongActionsSheet(
        title = title,
        subtitle = album?.let { stringResource(R.string.song_subtitle, artistName, it) } ?: artistName,
        artworkUri = artworkUri,
        onDismiss = onDismiss,
    ) {
        SongAction(
            icon = Icons.AutoMirrored.Filled.PlaylistAdd,
            text = stringResource(R.string.add_to_playlist_title),
            onClick = onAddToPlaylistClick,
        )
        if (canOpenAlbum) {
            SongAction(
                icon = Icons.Filled.Album,
                text = stringResource(R.string.song_options_open_album),
                onClick = onAlbumClick,
            )
        }
        if (canOpenArtist) {
            SongAction(
                icon = Icons.Filled.Person,
                text = stringResource(R.string.song_options_open_artist),
                onClick = onArtistClick,
            )
        }
        moreActions()
    }
}
