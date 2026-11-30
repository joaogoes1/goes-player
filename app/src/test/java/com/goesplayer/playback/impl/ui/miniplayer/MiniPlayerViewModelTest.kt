package com.goesplayer.playback.impl.ui.miniplayer

import com.goesplayer.core.testing.MainDispatcherRule
import com.goesplayer.core.testing.collectInBackground
import com.goesplayer.library.SongId
import com.goesplayer.playback.FakePlaybackController
import com.goesplayer.playback.NowPlaying
import com.goesplayer.playback.PlayerState
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class MiniPlayerViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val controller = FakePlaybackController()
    private val viewModel by lazy { MiniPlayerViewModel(controller) }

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
    fun controls_reachTheController() = runTest {
        collectInBackground(viewModel.uiState)

        viewModel.skipToNext()
        viewModel.skipToPrevious()
        viewModel.togglePlayPause()

        assertEquals(1, controller.skipToNextCount)
        assertEquals(1, controller.skipToPreviousCount)
        assertEquals(true, controller.state.value.isPlaying)
    }
}
