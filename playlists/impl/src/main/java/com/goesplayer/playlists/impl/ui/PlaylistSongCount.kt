package com.goesplayer.playlists.impl.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.goesplayer.playlists.impl.R

@Composable
internal fun playlistSongCount(songCount: Int): String =
    if (songCount == 0) {
        stringResource(R.string.playlist_without_songs)
    } else {
        pluralStringResource(R.plurals.song_count, songCount, songCount)
    }
