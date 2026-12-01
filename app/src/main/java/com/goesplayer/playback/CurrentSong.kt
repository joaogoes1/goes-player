package com.goesplayer.playback

import com.goesplayer.library.SongId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

data class CurrentSong(val id: SongId, val isPlaying: Boolean)

val PlaybackController.currentSong: Flow<CurrentSong?>
    get() = state
        .map { state -> state.nowPlaying?.let { CurrentSong(it.songId, state.isPlaying) } }
        .distinctUntilChanged()
