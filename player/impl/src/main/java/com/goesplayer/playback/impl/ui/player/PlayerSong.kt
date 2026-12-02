package com.goesplayer.playback.impl.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.goesplayer.playback.impl.R
import com.goesplayer.core.designsystem.Spacing
import com.goesplayer.library.ArtistId
import com.goesplayer.library.SongId
import com.goesplayer.core.designsystem.component.AlbumImage

@Composable
internal fun PlayerCover(artworkUri: String?, modifier: Modifier = Modifier) {
    val artwork = remember(artworkUri) { artworkUri?.toUri() }
    AlbumImage(
        modifier = modifier.clip(MaterialTheme.shapes.large),
        albumUri = artwork,
        placeholderSize = 120.dp,
    )
}

@Composable
internal fun PlayerSong(
    song: PlayerUiState.Playing,
    onArtistClick: (ArtistId) -> Unit,
    onAddToPlaylistClick: (SongId) -> Unit,
    modifier: Modifier = Modifier,
) {
    val maxLines = if (LocalDensity.current.fontScale > 1f) Int.MAX_VALUE else MAX_LINES
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.headlineSmall,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            PlayerArtist(song.artist, song.artistId, maxLines, onArtistClick)
        }
        IconButton(onClick = { onAddToPlaylistClick(song.songId) }, modifier = Modifier.size(48.dp)) {
            Icon(
                Icons.AutoMirrored.Filled.PlaylistAdd,
                contentDescription = stringResource(R.string.player_add_to_playlist_content_description, song.title),
            )
        }
    }
}

@Composable
private fun PlayerArtist(artist: String?, artistId: ArtistId?, maxLines: Int, onArtistClick: (ArtistId) -> Unit) {
    val click = if (artistId == null) {
        Modifier
    } else {
        Modifier.clickable(
            onClickLabel = stringResource(R.string.song_options_open_artist),
            role = Role.Button,
            onClick = { onArtistClick(artistId) },
        )
    }
    Text(
        text = artist ?: stringResource(R.string.unknown_artist),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .then(click)
            .heightIn(min = 48.dp)
            .wrapContentHeight()
            .widthIn(min = 48.dp),
    )
}

private const val MAX_LINES = 2
