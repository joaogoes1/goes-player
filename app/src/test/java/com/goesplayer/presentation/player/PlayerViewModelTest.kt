package com.goesplayer.presentation.player

import android.net.Uri
import com.goesplayer.library.SongId
import com.goesplayer.playback.FakePlaybackController
import com.goesplayer.playback.NowPlaying
import com.goesplayer.playback.PlayerState
import com.goesplayer.playback.RepeatMode
import com.goesplayer.presentation.PlayerViewState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class PlayerViewModelTest {

    private val controller = FakePlaybackController()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun nothingPlaying_isNone() = runTest {
        val viewModel = PlayerViewModel(controller)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        assertEquals(PlayerViewState.None, viewModel.uiState.value)
    }

    @Test
    fun currentSong_isMappedToSuccess() = runTest {
        val viewModel = PlayerViewModel(controller)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        controller.setState(
            PlayerState(
                nowPlaying = NowPlaying(SongId(7), "Song", "Artist", "content://media/7"),
                isPlaying = true,
                durationMs = 30_000,
                shuffleEnabled = true,
                repeatMode = RepeatMode.All,
            )
        )

        assertEquals(
            PlayerViewState.Success(
                songName = "Song",
                artist = "Artist",
                album = Uri.parse("content://media/7"),
                durationInMs = 30_000,
                isPlaying = true,
                isShuffleEnabled = true,
                repeatMode = RepeatMode.All,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun controls_reachTheController() = runTest {
        controller.setState(PlayerState(nowPlaying = NowPlaying(SongId(7), "Song", "Artist", null)))
        val viewModel = PlayerViewModel(controller)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        viewModel.togglePlayPause()
        viewModel.toggleShuffle()
        viewModel.cycleRepeatMode()
        viewModel.skipToNext()
        viewModel.skipToPrevious()
        viewModel.seekTo(12_000)

        val state = viewModel.uiState.value as PlayerViewState.Success
        assertEquals(true, state.isPlaying)
        assertEquals(true, state.isShuffleEnabled)
        assertEquals(RepeatMode.One, state.repeatMode)
        assertEquals(1, controller.skipToNextCount)
        assertEquals(1, controller.skipToPreviousCount)
        assertEquals(12_000, viewModel.position.first())
    }
}
