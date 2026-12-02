package com.goesplayer.playlists.impl.ui.addtoplaylist

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.goesplayer.playlists.impl.R
import com.goesplayer.core.designsystem.Spacing
import com.goesplayer.core.designsystem.component.AppDialog
import com.goesplayer.core.designsystem.component.DialogSurface

@Composable
internal fun DuplicateSongsDialog(
    songTitles: List<String>,
    playlistName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val songCount = songTitles.size
    val title: String
    val text: String
    if (songCount == 1) {
        title = stringResource(R.string.duplicate_song_dialog_title)
        text = stringResource(R.string.duplicate_song_dialog_text, songTitles.single(), playlistName)
    } else {
        title = pluralStringResource(R.plurals.duplicate_songs_dialog_title, songCount)
        text = pluralStringResource(R.plurals.duplicate_songs_dialog_text, songCount, songCount, playlistName)
    }
    AppDialog(onDismissRequest = onDismiss) {
        DialogSurface(
            title = { Text(text = title, modifier = Modifier.semantics { heading() }) },
            text = { Text(text) },
            dismissButton = {
                TextButton(
                    onClick = onDismiss,
                    contentPadding = PaddingValues(horizontal = Spacing.medium, vertical = Spacing.small),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.cancel))
                }
            },
            confirmButton = {
                Button(onClick = onConfirm, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.duplicate_song_dialog_confirm))
                }
            },
            scrollable = true,
        )
    }
}
