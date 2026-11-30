package com.goesplayer.presentation

import android.net.Uri
import androidx.core.net.toUri
import com.goesplayer.playback.PlayerState
import com.goesplayer.playback.RepeatMode

sealed class PlayerViewState {
    data object None : PlayerViewState()
    data object Loading : PlayerViewState()
    data class Success(
        val songName: String,
        val artist: String?,
        val album: Uri?,
        val durationInMs: Long,
        val isPlaying: Boolean,
        val isShuffleEnabled: Boolean,
        val repeatMode: RepeatMode,
    ) : PlayerViewState()
}

fun PlayerState.toPlayerViewState(): PlayerViewState {
    val song = nowPlaying ?: return PlayerViewState.None
    return PlayerViewState.Success(
        songName = song.title,
        artist = song.artist,
        album = song.artworkUri?.toUri(),
        durationInMs = durationMs,
        isPlaying = isPlaying,
        isShuffleEnabled = shuffleEnabled,
        repeatMode = repeatMode,
    )
}
