package com.goesplayer.playlists.impl.ui.playlists

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.goesplayer.R
import com.goesplayer.core.designsystem.Spacing
import com.goesplayer.presentation.components.CollectionTexts

@Composable
internal fun PlaylistRow(
    name: String,
    songCount: Int,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var optionsOpen by rememberSaveable { mutableStateOf(false) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.padding(end = Spacing.extraSmall),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
            modifier = Modifier
                .weight(1f)
                .combinedClickable(
                    onLongClickLabel = stringResource(R.string.playlist_options_action),
                    role = Role.Button,
                    onLongClick = { optionsOpen = true },
                    onClick = onClick,
                )
                .heightIn(min = 80.dp)
                .padding(start = Spacing.medium, top = Spacing.small, bottom = Spacing.small),
        ) {
            RowIcon(
                icon = Icons.AutoMirrored.Filled.QueueMusic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                background = MaterialTheme.colorScheme.surfaceContainerHigh,
            )
            CollectionTexts(
                title = name,
                details = emptyList(),
                count = songCountText(songCount),
                titleStyle = MaterialTheme.typography.titleMedium,
                titleMaxLines = 2,
                largeFontTitleMaxLines = Int.MAX_VALUE,
                modifier = Modifier.weight(1f),
            )
        }
        Box {
            IconButton(onClick = { optionsOpen = true }, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.Filled.MoreVert,
                    contentDescription = stringResource(R.string.playlist_options_button_content_description, name),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OptionsMenu(
                isOpen = optionsOpen,
                onDismiss = { optionsOpen = false },
                onDeleteClick = {
                    optionsOpen = false
                    onDeleteClick()
                },
            )
        }
    }
}

@Composable
internal fun NewPlaylistRow(onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 72.dp)
            .padding(horizontal = Spacing.medium, vertical = Spacing.small),
    ) {
        RowIcon(
            icon = Icons.Filled.Add,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            background = MaterialTheme.colorScheme.primaryContainer,
        )
        Text(
            text = stringResource(R.string.create_playlist_title),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        )
    }
}

@Composable
private fun songCountText(songCount: Int): String =
    if (songCount == 0) {
        stringResource(R.string.playlist_without_songs)
    } else {
        pluralStringResource(R.plurals.song_count, songCount, songCount)
    }

@Composable
private fun RowIcon(icon: ImageVector, color: Color, background: Color) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(56.dp)
            .background(background, MaterialTheme.shapes.medium),
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(28.dp))
    }
}

@Composable
private fun OptionsMenu(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    val danger = MaterialTheme.colorScheme.error
    DropdownMenu(
        expanded = isOpen,
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.delete_playlist_button)) },
            leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
            onClick = onDeleteClick,
            colors = MenuDefaults.itemColors(textColor = danger, leadingIconColor = danger),
        )
    }
}
