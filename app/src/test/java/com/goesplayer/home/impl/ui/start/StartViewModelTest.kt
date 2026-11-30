package com.goesplayer.home.impl.ui.start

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

class StartViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val controller = FakePlaybackController()
    private val viewModel by lazy { StartViewModel(controller) }

    @Test
    fun noQueue_hasNoSong() = runTest {
        collectInBackground(viewModel.uiState)

        assertEquals(StartUiState.NoSong, viewModel.uiState.value)
    }

    @Test
    fun currentOrRestoredSong_isTheLastSong() = runTest {
        collectInBackground(viewModel.uiState)

        controller.setState(PlayerState(nowPlaying = NowPlaying(SongId(7), "Máscara", "Pitty", "content://media/7")))

        assertEquals(StartUiState.LastSong("Máscara", "Pitty", "content://media/7"), viewModel.uiState.value)
    }

    @Test
    fun queueCleared_hasNoSongAgain() = runTest {
        collectInBackground(viewModel.uiState)
        controller.setState(PlayerState(nowPlaying = NowPlaying(SongId(7), "Máscara", "Pitty", null)))

        controller.setState(PlayerState())

        assertEquals(StartUiState.NoSong, viewModel.uiState.value)
    }
}
