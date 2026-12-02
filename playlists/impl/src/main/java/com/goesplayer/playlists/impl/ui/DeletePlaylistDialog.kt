package com.goesplayer.playlists.impl.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.goesplayer.playlists.impl.R

@Composable
internal fun DeletePlaylistDialog(
    name: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    DangerDialog(
        icon = Icons.Outlined.Delete,
        title = stringResource(R.string.delete_playlist_dialog_title, name),
        text = stringResource(R.string.delete_playlist_dialog_text),
        confirmText = stringResource(R.string.delete_playlist_button),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}
