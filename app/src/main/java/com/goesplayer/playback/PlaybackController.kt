package com.goesplayer.playback

import com.goesplayer.library.SongId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface PlaybackController {
    val state: StateFlow<PlayerState>

    /** Posição da música atual em ms, emitida periodicamente enquanto alguém coleta. */
    val position: Flow<Long>

    val skippedSongs: Flow<SkippedSong>

    fun play(queue: List<SongId>, startIndex: Int)
    fun playShuffled(queue: List<SongId>)
    fun togglePlayPause()
    fun skipToNext()
    fun skipToPrevious()
    fun seekTo(positionMs: Long)
    fun toggleShuffle()
    fun cycleRepeatMode()
}
