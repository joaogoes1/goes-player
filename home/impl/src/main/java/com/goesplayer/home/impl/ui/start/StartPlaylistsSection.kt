package com.goesplayer.home.impl.ui.start

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.goesplayer.home.impl.R
import com.goesplayer.core.designsystem.Spacing
import com.goesplayer.playlists.Playlist
import com.goesplayer.playlists.PlaylistId
import com.goesplayer.core.designsystem.component.CollectionTexts

@Composable
internal fun StartPlaylistsSection(
    playlists: List<Playlist>,
    onPlaylistClick: (PlaylistId) -> Unit,
    onSeeAllClick: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.small),
            modifier = Modifier.padding(start = Spacing.medium, end = Spacing.extraSmall),
        ) {
            StartSectionTitle(stringResource(R.string.start_playlists_title), modifier = Modifier.weight(1f))
            SeeAllButton(
                description = stringResource(R.string.start_see_all_playlists_content_description),
                onClick = onSeeAllClick,
            )
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = Spacing.medium),
            horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        ) {
            items(playlists, key = { it.id.value }) { playlist ->
                PlaylistCard(
                    name = playlist.name,
                    songCount = playlist.songCount,
                    onClick = { onPlaylistClick(playlist.id) },
                )
            }
        }
    }
}

@Composable
private fun SeeAllButton(description: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .semantics { contentDescription = description },
    ) {
        Text(
            text = stringResource(R.string.start_see_all),
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
private fun PlaylistCard(
    name: String,
    songCount: Int,
    onClick: () -> Unit,
) {
    val width = CardWidth * LocalDensity.current.fontScale.coerceIn(1f, MAX_CARD_SCALE)
    Column(
        modifier = Modifier
            .width(width)
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(bottom = Spacing.small),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            Icon(
                Icons.AutoMirrored.Filled.QueueMusic,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(48.dp),
            )
        }
        CollectionTexts(
            title = name,
            details = emptyList(),
            count = playlistSongCount(songCount),
            titleStyle = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            titleMaxLines = 1,
            modifier = Modifier.padding(top = Spacing.small),
        )
    }
}

@Composable
private fun playlistSongCount(songCount: Int): String =
    if (songCount == 0) {
        stringResource(R.string.playlist_without_songs)
    } else {
        pluralStringResource(R.plurals.song_count, songCount, songCount)
    }

private val CardWidth = 140.dp
private const val MAX_CARD_SCALE = 1.5f
