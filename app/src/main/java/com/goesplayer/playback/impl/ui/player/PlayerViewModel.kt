package com.goesplayer.playback.impl.ui.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.goesplayer.library.SongId
import com.goesplayer.playback.PlaybackController
import com.goesplayer.playback.PlayerState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import kotlin.math.abs

@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val playbackController: PlaybackController,
) : ViewModel() {

    private val seek = MutableStateFlow<Seek?>(null)
    private var hasShownSong = false

    private val position = playbackController.position.onEach { position ->
        val songId = playbackController.state.value.nowPlaying?.songId
        seek.update { if (it is Seek.Sent && it.isReachedBy(position, songId)) null else it }
    }

    val uiState: StateFlow<PlayerUiState> = combine(playbackController.state, position, seek) { state, position, seek ->
        val uiState = state.toUiState(positionMs = seek?.positionMs ?: position)
        when {
            uiState is PlayerUiState.Playing -> uiState.also { hasShownSong = true }
            hasShownSong -> uiState
            else -> PlayerUiState.Loading
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlayerUiState.Loading)

    fun onSeekChange(positionMs: Long) {
        seek.value = Seek.Dragging(positionMs)
    }

    fun onSeekFinished() {
        val positionMs = (seek.value as? Seek.Dragging)?.positionMs ?: return
        seek.value = Seek.Sent(positionMs, playbackController.state.value.nowPlaying?.songId)
        playbackController.seekTo(positionMs)
    }

    fun onSeekCancelled() {
        seek.update { if (it is Seek.Dragging) null else it }
    }

    fun togglePlayPause() = playbackController.togglePlayPause()

    fun skipToPrevious() = playbackController.skipToPrevious()

    fun skipToNext() = playbackController.skipToNext()

    fun toggleShuffle() = playbackController.toggleShuffle()

    fun cycleRepeatMode() = playbackController.cycleRepeatMode()

    private sealed interface Seek {
        val positionMs: Long

        data class Dragging(override val positionMs: Long) : Seek

        data class Sent(override val positionMs: Long, val songId: SongId?) : Seek {
            fun isReachedBy(position: Long, currentSongId: SongId?): Boolean =
                currentSongId != songId || abs(position - positionMs) <= REACHED_TOLERANCE_MS
        }
    }

    private companion object {
        const val REACHED_TOLERANCE_MS = 1_000L
    }
}

private fun PlayerState.toUiState(positionMs: Long): PlayerUiState {
    val song = nowPlaying ?: return PlayerUiState.Empty
    return PlayerUiState.Playing(
        title = song.title,
        artist = song.artist,
        artworkUri = song.artworkUri,
        durationMs = durationMs,
        positionMs = positionMs.coerceIn(0, durationMs.coerceAtLeast(0)),
        isPlaying = isPlaying,
        shuffleEnabled = shuffleEnabled,
        repeatMode = repeatMode,
    )
}
