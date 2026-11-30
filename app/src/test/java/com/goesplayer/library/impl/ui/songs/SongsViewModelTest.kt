package com.goesplayer.library.impl.ui.songs

import com.goesplayer.core.testing.MainDispatcherRule
import com.goesplayer.core.testing.collectInBackground
import com.goesplayer.library.FakeLibraryRepository
import com.goesplayer.library.SongId
import com.goesplayer.library.song
import com.goesplayer.library.songIds
import com.goesplayer.playback.FakePlaybackController
import com.goesplayer.playback.FakePlaybackController.PlayCall
import com.goesplayer.playback.NowPlaying
import com.goesplayer.playback.PlayerState
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class SongsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val library = FakeLibraryRepository().apply { songs.value = listOf(song(3), song(1), song(2)) }
    private val controller = FakePlaybackController()
    private fun SongsViewModel.loaded() = uiState.value as SongsUiState.Loaded

    private val viewModel by lazy { SongsViewModel(library, controller) }

    @Test
    fun followsTheLibrary() = runTest {
        assertEquals(SongsUiState.Loading, viewModel.uiState.value)
        collectInBackground(viewModel.uiState)

        library.songs.value = listOf(song(1))
        assertEquals(songIds(1), viewModel.loaded().songs.map { it.id })
    }

    @Test
    fun play_startsTheListAtTheClickedSong() = runTest {
        collectInBackground(viewModel.uiState)

        viewModel.play(SongId(1))

        assertEquals(listOf(PlayCall(songIds(3, 1, 2), 1)), controller.playCalls)
    }

    @Test
    fun play_theSongAlreadyPlaying_keepsTheQueue() = runTest {
        collectInBackground(viewModel.uiState)
        controller.setState(PlayerState(nowPlaying = NowPlaying(SongId(1), "Song", "Artist", null)))

        viewModel.play(SongId(1))

        assertEquals(emptyList<PlayCall>(), controller.playCalls)
    }

    @Test
    fun play_aSongNotInTheList_doesNothing() = runTest {
        collectInBackground(viewModel.uiState)

        viewModel.play(SongId(9))

        assertEquals(emptyList<PlayCall>(), controller.playCalls)
    }

    @Test
    fun options_openForTheSongAndClose() = runTest {
        collectInBackground(viewModel.uiState)

        viewModel.openOptions(SongId(2))
        assertEquals(SongId(2), viewModel.loaded().optionsSong?.id)
        viewModel.dismissOptions()

        assertNull(viewModel.loaded().optionsSong)
    }

    @Test
    fun options_closeWhenTheSongLeavesTheLibrary() = runTest {
        collectInBackground(viewModel.uiState)
        viewModel.openOptions(SongId(2))

        library.songs.value = listOf(song(1))

        assertNull(viewModel.loaded().optionsSong)
    }
}
