package com.goesplayer.playlists.impl.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.goesplayer.playlists.impl.R

@Composable
internal fun PlaylistOptionsMenu(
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
