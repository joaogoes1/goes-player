package com.goesplayer.playback

import com.goesplayer.library.SongId

data class PlayerState(
    val nowPlaying: NowPlaying? = null,
    val isPlaying: Boolean = false,
    val durationMs: Long = 0,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.Off,
)

data class NowPlaying(
    val songId: SongId,
    val title: String,
    val artist: String?,
    val artworkUri: String?,
)

enum class RepeatMode { Off, One, All }
