package com.goesplayer.playlists.impl.ui.addtoplaylist

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.goesplayer.playlists.impl.R
import com.goesplayer.core.designsystem.Spacing
import com.goesplayer.library.Song
import com.goesplayer.playlists.Playlist
import com.goesplayer.playlists.PlaylistId
import com.goesplayer.playlists.impl.ui.playlistSongCount
import com.goesplayer.core.designsystem.component.BottomPanel
import com.goesplayer.core.designsystem.component.CollectionTexts

@Composable
internal fun AddToPlaylistPanel(
    uiState: AddToPlaylistUiState,
    onPlaylistClick: (PlaylistId) -> Unit,
    onCreateClick: () -> Unit,
    onCancel: () -> Unit,
) {
    BottomPanel(title = stringResource(R.string.add_to_playlist_title), onDismissRequest = onCancel) {
        LazyColumn(
            modifier = Modifier.weight(1f, fill = false),
            contentPadding = PaddingValues(top = Spacing.large, bottom = Spacing.small),
        ) {
            item(key = HEADER, contentType = HEADER) {
                Header(songs = (uiState as? AddToPlaylistUiState.Loaded)?.songs.orEmpty())
            }
            when (uiState) {
                AddToPlaylistUiState.Loading -> item(key = LOADING, contentType = LOADING) { Loading() }
                is AddToPlaylistUiState.Loaded -> {
                    item(key = CREATE, contentType = CREATE) { NewPlaylistRow(onClick = onCreateClick) }
                    if (uiState.playlists.isEmpty()) {
                        item(key = EMPTY, contentType = EMPTY) { EmptyMessage() }
                    }
                    items(uiState.playlists, key = { it.id.value }, contentType = { PLAYLIST }) { playlist ->
                        PlaylistRow(playlist = playlist, onClick = { onPlaylistClick(playlist.id) })
                    }
                }
            }
        }
        TextButton(
            onClick = onCancel,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.large, end = Spacing.large, bottom = Spacing.small)
                .heightIn(min = 48.dp),
        ) {
            Text(
                text = stringResource(R.string.cancel),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
        }
    }
}

@Composable
private fun Header(songs: List<Song>) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall),
        modifier = Modifier.padding(start = Spacing.large, end = Spacing.large, bottom = Spacing.small),
    ) {
        Text(
            text = stringResource(R.string.add_to_playlist_title),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )
        if (songs.isNotEmpty()) {
            Text(
                text = songs.description(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun List<Song>.description(): String {
    val song = singleOrNull() ?: return pluralStringResource(R.plurals.song_count, size, size)
    return stringResource(
        R.string.song_subtitle,
        song.title,
        song.artist ?: stringResource(R.string.unknown_artist),
    )
}

@Composable
private fun NewPlaylistRow(onClick: () -> Unit) {
    PanelRow(
        icon = Icons.Filled.Add,
        iconColor = MaterialTheme.colorScheme.onPrimaryContainer,
        iconBackground = MaterialTheme.colorScheme.primaryContainer,
        onClick = onClick,
    ) {
        Text(
            text = stringResource(R.string.create_playlist_title),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        )
    }
}

@Composable
private fun PlaylistRow(playlist: Playlist, onClick: () -> Unit) {
    PanelRow(
        icon = Icons.AutoMirrored.Filled.QueueMusic,
        iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        iconBackground = MaterialTheme.colorScheme.surfaceContainerHighest,
        onClick = onClick,
        onClickLabel = stringResource(R.string.add_to_playlist_action, playlist.name),
    ) {
        CollectionTexts(
            title = playlist.name,
            details = emptyList(),
            count = playlistSongCount(playlist.songCount),
            titleStyle = MaterialTheme.typography.titleMedium,
            titleMaxLines = 2,
            largeFontTitleMaxLines = Int.MAX_VALUE,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun PanelRow(
    icon: ImageVector,
    iconColor: Color,
    iconBackground: Color,
    onClick: () -> Unit,
    onClickLabel: String? = null,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
            .heightIn(min = 64.dp)
            .padding(horizontal = Spacing.large, vertical = Spacing.small),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .background(iconBackground, MaterialTheme.shapes.medium),
        ) {
            Icon(icon, contentDescription = null, tint = iconColor)
        }
        content()
    }
}

@Composable
private fun Loading() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(Spacing.large),
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun EmptyMessage() {
    Text(
        text = stringResource(R.string.playlists_tab_empty_state_message),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(Spacing.large),
    )
}

private const val HEADER = "header"
private const val LOADING = "loading"
private const val CREATE = "create"
private const val EMPTY = "empty"
private const val PLAYLIST = "playlist"
