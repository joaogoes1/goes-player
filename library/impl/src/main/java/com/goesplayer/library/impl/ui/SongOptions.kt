package com.goesplayer.library.impl.ui

import androidx.compose.runtime.Composable
import com.goesplayer.library.AlbumId
import com.goesplayer.library.ArtistId
import com.goesplayer.library.Song
import com.goesplayer.library.SongId
import com.goesplayer.core.designsystem.component.SongOptionsSheet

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
    SongOptionsSheet(
        title = song.title,
        artist = song.artist,
        album = song.album,
        artworkUri = song.uri,
        canOpenAlbum = canOpenAlbum,
        canOpenArtist = canOpenArtist,
        onAddToPlaylistClick = { onAddToPlaylistClick(song.id) },
        onAlbumClick = { onAlbumClick(song.albumId) },
        onArtistClick = { onArtistClick(song.artistId) },
        onDismiss = onDismiss,
    )
}
