package com.goesplayer.presentation.home

import com.goesplayer.core.testing.MainDispatcherRule
import com.goesplayer.library.SongId
import com.goesplayer.library.songIds
import com.goesplayer.playback.FakePlaybackController
import com.goesplayer.playback.FakePlaybackController.PlayCall
import com.goesplayer.playback.NowPlaying
import com.goesplayer.playback.PlayerState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val controller = FakePlaybackController()
    private val viewModel by lazy { HomeViewModel(controller) }

    @Test
    fun playSongs_playsTheListFromTheClickedSong() {
        viewModel.playSongs(songIds(3, 1, 2), startIndex = 1)

        assertEquals(listOf(PlayCall(songIds(3, 1, 2), 1)), controller.playCalls)
    }

    @Test
    fun playSongs_onTheSongAlreadyPlaying_keepsTheQueue() {
        controller.setState(PlayerState(nowPlaying = NowPlaying(SongId(1), "Song", "Artist", null)))

        viewModel.playSongs(songIds(3, 1, 2), startIndex = 1)

        assertEquals(emptyList<PlayCall>(), controller.playCalls)
    }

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
