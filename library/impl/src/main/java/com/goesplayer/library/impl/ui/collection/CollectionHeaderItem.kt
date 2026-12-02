package com.goesplayer.library.impl.ui.collection

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.goesplayer.library.impl.R
import com.goesplayer.core.designsystem.Spacing
import com.goesplayer.library.ArtistId
import com.goesplayer.library.impl.ui.artists.ArtistAvatar
import com.goesplayer.core.designsystem.component.AlbumImage
import com.goesplayer.core.designsystem.component.CollectionIconAvatar
import com.goesplayer.core.designsystem.component.PlayButtons
import com.goesplayer.core.designsystem.component.SongTotalsText
import com.goesplayer.core.designsystem.component.isLowWindow

@Composable
internal fun CollectionHeaderItem(
    header: CollectionHeader,
    songCount: Int,
    totalDurationMs: Long,
    onPlayClick: () -> Unit,
    onShuffleClick: () -> Unit,
    onArtistClick: (ArtistId) -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.medium),
            modifier = Modifier
                .padding(horizontal = Spacing.large)
                .padding(top = Spacing.small, bottom = 20.dp),
        ) {
            CollectionImage(header)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall),
            ) {
                Text(
                    text = header.titleText(),
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                if (header is CollectionHeader.Album) {
                    AlbumArtistText(artist = header.artist, onArtistClick = onArtistClick)
                }
                SongTotalsText(
                    count = pluralStringResource(R.plurals.song_count, songCount, songCount),
                    totalDurationMs = totalDurationMs,
                    textAlign = TextAlign.Center,
                )
            }
            PlayButtons(
                onPlayClick = onPlayClick,
                onShuffleClick = onShuffleClick,
                modifier = Modifier.widthIn(max = 480.dp),
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
    }
}

@Composable
private fun CollectionImage(header: CollectionHeader) {
    val isLowWindow = isLowWindow()
    val coverSize = if (isLowWindow) 72.dp else 208.dp
    val avatarSize = if (isLowWindow) 72.dp else 128.dp
    when (header) {
        is CollectionHeader.Album -> AlbumCover(header.artworkUri, coverSize)
        is CollectionHeader.Artist -> ArtistAvatar(header.name, avatarSize)
        is CollectionHeader.Genre -> CollectionIconAvatar(Icons.Filled.MusicNote, avatarSize)
        is CollectionHeader.Folder -> CollectionIconAvatar(Icons.Filled.Folder, avatarSize)
    }
}

@Composable
private fun AlbumCover(artworkUri: String, size: Dp) {
    val artwork = remember(artworkUri) { artworkUri.toUri() }
    AlbumImage(
        modifier = Modifier
            .size(size)
            .clip(MaterialTheme.shapes.large),
        albumUri = artwork,
        placeholderSize = 64.dp,
    )
}

@Composable
private fun AlbumArtistText(artist: AlbumArtist?, onArtistClick: (ArtistId) -> Unit) {
    if (artist == null) {
        Text(
            text = stringResource(R.string.unknown_artist),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    } else {
        Text(
            text = artist.name,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.SemiBold,
                textDecoration = TextDecoration.Underline,
            ),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .clip(MaterialTheme.shapes.small)
                .clickable(
                    onClickLabel = stringResource(R.string.song_options_open_artist),
                    role = Role.Button,
                    onClick = { onArtistClick(artist.id) },
                )
                .heightIn(min = 48.dp)
                .wrapContentHeight()
                .widthIn(min = 48.dp)
                .padding(horizontal = Spacing.small),
        )
    }
}

@Composable
private fun CollectionHeader.titleText(): String = when (this) {
    is CollectionHeader.Artist -> name ?: stringResource(R.string.unknown_artist)
    is CollectionHeader.Album -> title ?: stringResource(R.string.unknown_album)
    is CollectionHeader.Genre -> name ?: stringResource(R.string.unknown_genre)
    is CollectionHeader.Folder -> name
}
