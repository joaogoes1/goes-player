package com.goesplayer.library.impl.ui

import com.goesplayer.library.SongId
import com.goesplayer.playback.CurrentSong
import com.goesplayer.presentation.components.SongRowPlayback

internal fun CurrentSong?.playbackOf(songId: SongId): SongRowPlayback = when {
    this?.id != songId -> SongRowPlayback.None
    isPlaying -> SongRowPlayback.Playing
    else -> SongRowPlayback.Paused
}
