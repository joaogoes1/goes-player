package com.goesplayer.playback.impl.ui.miniplayer

import com.goesplayer.core.testing.MainDispatcherRule
import com.goesplayer.core.testing.collectInBackground
import com.goesplayer.library.SongId
import com.goesplayer.playback.FakePlaybackController
import com.goesplayer.playback.NowPlaying
import com.goesplayer.playback.PlaybackError
import com.goesplayer.playback.PlayerState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MiniPlayerViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val controller = FakePlaybackController()
    private val viewModel by lazy { MiniPlayerViewModel(controller) }

    private fun play(durationMs: Long, songId: Long = 7, isPlaying: Boolean = true) {
        controller.setState(
            PlayerState(
                nowPlaying = NowPlaying(SongId(songId), "Song", null, null),
                isPlaying = isPlaying,
                durationMs = durationMs,
            )
        )
    }

    @Test
    fun nothingPlaying_isHidden() = runTest {
        collectInBackground(viewModel.uiState)

        assertEquals(MiniPlayerUiState.Hidden, viewModel.uiState.value)
    }

    @Test
    fun currentSong_isShowing() = runTest {
        collectInBackground(viewModel.uiState)

        controller.setState(
            PlayerState(nowPlaying = NowPlaying(SongId(7), "Song", null, "content://media/7"), isPlaying = true)
        )

        assertEquals(
            MiniPlayerUiState.Showing("Song", null, "content://media/7", isPlaying = true),
            viewModel.uiState.value,
        )
    }

    @Test
    fun playbackError_isShownWithTheSong_andGoesAwayWhenItPlays() = runTest {
        collectInBackground(viewModel.uiState)
        play(durationMs = 0, isPlaying = false)

        controller.setState(controller.state.value.copy(error = PlaybackError.FileUnavailable))
        assertEquals(
            MiniPlayerUiState.Showing("Song", null, null, isPlaying = false, error = PlaybackError.FileUnavailable),
            viewModel.uiState.value,
        )

        controller.setState(controller.state.value.copy(error = null, isPlaying = true))
        assertEquals(MiniPlayerUiState.Showing("Song", null, null, isPlaying = true), viewModel.uiState.value)
    }

    @Test
    fun songCleared_isHiddenAgain() = runTest {
        collectInBackground(viewModel.uiState)
        play(durationMs = 30_000)

        controller.setState(PlayerState())

        assertEquals(MiniPlayerUiState.Hidden, viewModel.uiState.value)
    }

    @Test
    fun progress_followsThePosition() = runTest {
        collectInBackground(viewModel.progress)
        play(durationMs = 40_000)

        controller.setPosition(10_000)
        assertEquals(0.25f, viewModel.progress.value)

        controller.setPosition(30_000)
        assertEquals(0.75f, viewModel.progress.value)
    }

    @Test
    fun progress_usesTheDurationOfTheCurrentSong() = runTest {
        collectInBackground(viewModel.progress)
        play(durationMs = 40_000)
        controller.setPosition(10_000)

        play(durationMs = 20_000, songId = 8)

        assertEquals(0.5f, viewModel.progress.value)
    }

    @Test
    fun progress_restartsThePositionForEachSong() = runTest {
        collectInBackground(viewModel.progress)
        play(durationMs = 40_000)
        controller.setPosition(10_000)
        val collections = controller.positionCollections

        play(durationMs = 40_000, isPlaying = false)
        assertEquals(collections, controller.positionCollections)

        play(durationMs = 40_000, songId = 8)
        assertEquals(collections + 1, controller.positionCollections)
    }

    @Test
    fun progress_staysBetweenZeroAndOne() = runTest {
        collectInBackground(viewModel.progress)
        play(durationMs = 30_000)

        controller.setPosition(31_000)
        assertEquals(1f, viewModel.progress.value)

        controller.setPosition(-1)
        assertEquals(0f, viewModel.progress.value)
    }

    @Test
    fun progress_withoutADuration_isZero() = runTest {
        collectInBackground(viewModel.progress)
        controller.setPosition(10_000)

        play(durationMs = 0)

        assertEquals(0f, viewModel.progress.value)
    }

    @Test
    fun progress_withoutASong_isZeroAndLeavesThePositionAlone() = runTest {
        collectInBackground(viewModel.progress)
        assertEquals(0, controller.positionCollectors)
        play(durationMs = 30_000)
        controller.setPosition(15_000)
        assertEquals(1, controller.positionCollectors)

        controller.setState(PlayerState(durationMs = 30_000))

        assertEquals(0f, viewModel.progress.value)
        assertEquals(0, controller.positionCollectors)
    }

    @Test
    fun progress_withoutObservers_stopsReadingThePosition() = runTest {
        play(durationMs = 30_000)
        assertEquals(0, controller.positionCollectors)
        val observer = launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.progress.collect() }
        assertEquals(1, controller.positionCollectors)

        observer.cancelAndJoin()

        assertEquals(0, controller.positionCollectors)
    }

    @Test
    fun progress_keepsItsValueWithoutObservers_andFollowsThePositionAgain() = runTest {
        play(durationMs = 40_000)
        controller.setPosition(10_000)
        launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.progress.collect() }.cancelAndJoin()

        controller.setPosition(20_000)
        assertEquals(0.25f, viewModel.progress.value)

        collectInBackground(viewModel.progress)
        assertEquals(0.5f, viewModel.progress.value)
        controller.setPosition(30_000)
        assertEquals(0.75f, viewModel.progress.value)
    }

    @Test
    fun uiState_doesNotReadThePosition() = runTest {
        collectInBackground(viewModel.uiState)

        play(durationMs = 30_000)

        assertEquals(0, controller.positionCollectors)
    }

    @Test
    fun controls_reachTheController() = runTest {
        collectInBackground(viewModel.uiState)

        viewModel.skipToNext()
        viewModel.togglePlayPause()

        assertEquals(1, controller.skipToNextCount)
        assertEquals(true, controller.state.value.isPlaying)
    }
}
