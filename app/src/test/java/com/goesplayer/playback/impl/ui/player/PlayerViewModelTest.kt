package com.goesplayer.playback.impl.ui.player

import com.goesplayer.core.testing.MainDispatcherRule
import com.goesplayer.core.testing.collectInBackground
import com.goesplayer.library.SongId
import com.goesplayer.playback.FakePlaybackController
import com.goesplayer.playback.NowPlaying
import com.goesplayer.playback.PlayerState
import com.goesplayer.playback.RepeatMode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PlayerViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val controller = FakePlaybackController()
    private val viewModel by lazy { PlayerViewModel(controller) }

    private val song = NowPlaying(SongId(7), "Song", "Artist", "content://media/7")

    private fun play(isPlaying: Boolean = true) {
        controller.setState(
            PlayerState(
                nowPlaying = song,
                isPlaying = isPlaying,
                durationMs = 30_000,
                shuffleEnabled = true,
                repeatMode = RepeatMode.All,
            )
        )
    }

    private fun playing() = viewModel.uiState.value as PlayerUiState.Playing

    @Test
    fun nothingPlaying_staysLoading() = runTest {
        collectInBackground(viewModel.uiState)

        assertEquals(PlayerUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun currentSong_isPlayingWithItsPosition() = runTest {
        collectInBackground(viewModel.uiState)

        play()
        controller.setPosition(4_000)

        assertEquals(
            PlayerUiState.Playing(
                title = "Song",
                artist = "Artist",
                artworkUri = "content://media/7",
                durationMs = 30_000,
                positionMs = 4_000,
                isPlaying = true,
                shuffleEnabled = true,
                repeatMode = RepeatMode.All,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun queueCleared_whilePlaying_isEmpty() = runTest {
        collectInBackground(viewModel.uiState)
        play()

        controller.setState(PlayerState())

        assertEquals(PlayerUiState.Empty, viewModel.uiState.value)
    }

    @Test
    fun dragging_keepsTheFingerPositionWhileThePlayerMoves() = runTest {
        collectInBackground(viewModel.uiState)
        play()
        controller.setPosition(4_000)

        viewModel.onSeekChange(20_000)
        controller.setPosition(4_200)

        assertEquals(20_000, playing().positionMs)
        assertEquals(4_200, controller.currentPosition)
    }

    @Test
    fun releasing_seeksAndFollowsThePlayerAgain() = runTest {
        collectInBackground(viewModel.uiState)
        play()
        viewModel.onSeekChange(20_000)

        viewModel.onSeekFinished()

        assertEquals(20_000, controller.currentPosition)
        assertEquals(20_000, playing().positionMs)
        controller.setPosition(20_200)
        assertEquals(20_200, playing().positionMs)
    }

    @Test
    fun afterReleasing_aStalePosition_doesNotMoveTheThumbBack() = runTest {
        collectInBackground(viewModel.uiState)
        play()
        controller.setPosition(4_000)
        controller.appliesSeeks = false
        viewModel.onSeekChange(20_000)

        viewModel.onSeekFinished()
        controller.setPosition(4_200)

        assertEquals(listOf(20_000L), controller.seekCalls)
        assertEquals(20_000, playing().positionMs)
        controller.setPosition(20_100)
        controller.setPosition(20_300)
        assertEquals(20_300, playing().positionMs)
    }

    @Test
    fun afterReleasing_anotherSong_followsThePlayer() = runTest {
        collectInBackground(viewModel.uiState)
        play()
        controller.appliesSeeks = false
        viewModel.onSeekChange(29_900)
        viewModel.onSeekFinished()

        controller.setState(controller.state.value.copy(nowPlaying = song.copy(songId = SongId(8))))
        controller.setPosition(100)

        assertEquals(100, playing().positionMs)
    }

    @Test
    fun cancelledDrag_followsThePlayerAgain() = runTest {
        collectInBackground(viewModel.uiState)
        play()
        viewModel.onSeekChange(20_000)

        viewModel.onSeekCancelled()
        controller.setPosition(4_000)

        assertEquals(4_000, playing().positionMs)
        assertEquals(emptyList<Long>(), controller.seekCalls)
    }

    @Test
    fun releasing_withoutDragging_doesNotSeek() = runTest {
        collectInBackground(viewModel.uiState)
        play()
        controller.setPosition(4_000)

        viewModel.onSeekFinished()

        assertEquals(4_000, controller.currentPosition)
    }

    @Test
    fun controls_reachTheController() = runTest {
        collectInBackground(viewModel.uiState)
        play(isPlaying = false)

        viewModel.togglePlayPause()
        viewModel.toggleShuffle()
        viewModel.cycleRepeatMode()
        viewModel.skipToNext()
        viewModel.skipToPrevious()

        assertEquals(true, playing().isPlaying)
        assertEquals(false, playing().shuffleEnabled)
        assertEquals(RepeatMode.Off, playing().repeatMode)
        assertEquals(1, controller.skipToNextCount)
        assertEquals(1, controller.skipToPreviousCount)
    }
}
