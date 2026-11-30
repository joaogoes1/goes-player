package com.goesplayer.presentation.home

import com.goesplayer.core.testing.MainDispatcherRule
import com.goesplayer.playback.FakePlaybackController
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val controller = FakePlaybackController()
    private val viewModel by lazy { HomeViewModel(controller) }

    @Test
    fun miniPlayerControls_reachTheController() {
        viewModel.skipToNext()
        viewModel.skipToPrevious()
        viewModel.togglePlayPause()

        assertEquals(1, controller.skipToNextCount)
        assertEquals(1, controller.skipToPreviousCount)
        assertEquals(true, controller.state.value.isPlaying)
    }
}
