package com.goesplayer.presentation.playlistdetails

import androidx.lifecycle.SavedStateHandle
import androidx.navigation.testing.invoke
import com.goesplayer.library.FakeLibraryRepository
import com.goesplayer.library.SongId
import com.goesplayer.library.song
import com.goesplayer.playback.FakePlaybackController
import com.goesplayer.playlists.CreatePlaylistResult
import com.goesplayer.playlists.FakePlaylistRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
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
class PlaylistDetailsViewModelTest {

    private val library = FakeLibraryRepository()
    private val playlists = FakePlaylistRepository(library)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private suspend fun viewModelFor(name: String): PlaylistDetailsViewModel {
        library.songs.value = listOf(song(1), song(2))
        val id = (playlists.createPlaylist(name) as CreatePlaylistResult.Created).id
        playlists.addSong(id, SongId(2))
        playlists.addSong(id, SongId(1))
        return PlaylistDetailsViewModel(
            SavedStateHandle(route = PlaylistDetailsRouteConfig(id.value, name)),
            playlists,
            FakePlaybackController(),
        )
    }

    @Test
    fun showsTheSongsOfThePlaylistInOrder() = runTest {
        val viewModel = viewModelFor("Rock")

        val state = viewModel.viewState.first { it !is PlaylistDetailsViewState.Loading }

        assertEquals(listOf(SongId(2), SongId(1)), (state as PlaylistDetailsViewState.Success).entries.map { it.song.id })
    }

    @Test
    fun songsGoneFromTheLibrary_leaveThePlaylistEmpty() = runTest {
        val viewModel = viewModelFor("Rock")
        library.songs.value = emptyList()

        assertEquals(PlaylistDetailsViewState.Empty, viewModel.viewState.first { it !is PlaylistDetailsViewState.Loading })
    }
}
