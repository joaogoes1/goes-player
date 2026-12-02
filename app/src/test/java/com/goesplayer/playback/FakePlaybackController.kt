package com.goesplayer.playback

import com.goesplayer.library.SongId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update

/** Fake do [PlaybackController] para testes. Vai para os testFixtures do `:player:api` na fase 5. */
class FakePlaybackController(initialState: PlayerState = PlayerState()) : PlaybackController {

    data class PlayCall(val queue: List<SongId>, val startIndex: Int)

    private val mutableState = MutableStateFlow(initialState)
    override val state: StateFlow<PlayerState> = mutableState.asStateFlow()

    private val mutablePosition = MutableStateFlow(0L)
    override val position: Flow<Long> = mutablePosition.onStart { positionCollections++ }
    val currentPosition: Long get() = mutablePosition.value
    val positionCollectors: Int get() = mutablePosition.subscriptionCount.value
    var positionCollections = 0
        private set

    private val mutableSkippedSongs = MutableSharedFlow<SkippedSong>(extraBufferCapacity = 8)
    override val skippedSongs: Flow<SkippedSong> = mutableSkippedSongs
    val skippedSongCollectors: Int get() = mutableSkippedSongs.subscriptionCount.value

    fun skip(song: SkippedSong) {
        mutableSkippedSongs.tryEmit(song)
    }

    val playCalls = mutableListOf<PlayCall>()
    val playShuffledCalls = mutableListOf<List<SongId>>()
    var skipToNextCount = 0
        private set
    var skipToPreviousCount = 0
        private set

    fun setState(state: PlayerState) {
        mutableState.value = state
    }

    fun setPosition(positionMs: Long) {
        mutablePosition.value = positionMs
    }

    override fun play(queue: List<SongId>, startIndex: Int) {
        playCalls += PlayCall(queue, startIndex)
        mutableState.update { it.copy(isPlaying = true) }
    }

    override fun playShuffled(queue: List<SongId>) {
        if (queue.isEmpty()) return
        playShuffledCalls += queue
        mutableState.update { it.copy(isPlaying = true, shuffleEnabled = true) }
    }

    override fun togglePlayPause() {
        mutableState.update { it.copy(isPlaying = !it.isPlaying) }
    }

    override fun skipToNext() {
        skipToNextCount++
    }

    override fun skipToPrevious() {
        skipToPreviousCount++
    }

    var appliesSeeks = true
    val seekCalls = mutableListOf<Long>()

    override fun seekTo(positionMs: Long) {
        seekCalls += positionMs
        if (appliesSeeks) mutablePosition.value = positionMs
    }

    override fun toggleShuffle() {
        mutableState.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    override fun cycleRepeatMode() {
        mutableState.update {
            it.copy(
                repeatMode = when (it.repeatMode) {
                    RepeatMode.Off -> RepeatMode.One
                    RepeatMode.One -> RepeatMode.All
                    RepeatMode.All -> RepeatMode.Off
                }
            )
        }
    }
}
