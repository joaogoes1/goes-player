package com.goesplayer.playback.impl.ui.player

import com.goesplayer.library.AlbumId
import com.goesplayer.library.ArtistId
import com.goesplayer.library.SongId
import com.goesplayer.playback.PlaybackError
import com.goesplayer.playback.RepeatMode

sealed interface PlayerUiState {
    data object Loading : PlayerUiState

    data object Empty : PlayerUiState

    data class Playing(
        val songId: SongId,
        val title: String,
        val artist: String?,
        val artistId: ArtistId?,
        val album: String?,
        val albumId: AlbumId?,
        val artworkUri: String?,
        val durationMs: Long,
        val isPlaying: Boolean,
        val shuffleEnabled: Boolean,
        val repeatMode: RepeatMode,
        val options: PlayerSongOptions? = null,
        val error: PlayerSongError? = null,
    ) : PlayerUiState
}

data class PlayerSongError(val error: PlaybackError, val canSkipToNext: Boolean)

data class PlayerSongOptions(
    val songId: SongId,
    val title: String,
    val artist: String?,
    val artistId: ArtistId?,
    val album: String?,
    val albumId: AlbumId?,
    val artworkUri: String?,
)

data class PlayerPosition(
    val songId: SongId,
    val positionMs: Long,
    val spokenPositionMs: Long,
)
