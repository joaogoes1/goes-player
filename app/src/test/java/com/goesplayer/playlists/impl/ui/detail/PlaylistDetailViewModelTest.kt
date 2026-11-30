package com.goesplayer.playlists.impl.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.navigation.testing.invoke
import com.goesplayer.core.testing.MainDispatcherRule
import com.goesplayer.core.testing.collectInBackground
import com.goesplayer.library.FakeLibraryRepository
import com.goesplayer.library.SongId
import com.goesplayer.library.song
import com.goesplayer.library.songIds
import com.goesplayer.playback.FakePlaybackController
import com.goesplayer.playback.FakePlaybackController.PlayCall
import com.goesplayer.playlists.CreatePlaylistResult
import com.goesplayer.playlists.FakePlaylistRepository
import com.goesplayer.playlists.PlaylistDetailRoute
import com.goesplayer.playlists.PlaylistId
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PlaylistDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val library = FakeLibraryRepository().apply { songs.value = listOf(song(1), song(2), song(3)) }
    private val playlists = FakePlaylistRepository(library)
    private val controller = FakePlaybackController()
    private var playlistId = PlaylistId(0)

    private suspend fun TestScope.viewModel(): PlaylistDetailViewModel {
        playlistId = (playlists.createPlaylist("Rock") as CreatePlaylistResult.Created).id
        playlists.addSong(playlistId, SongId(2))
        playlists.addSong(playlistId, SongId(1))
        playlists.addSong(playlistId, SongId(2), allowDuplicate = true)
        val viewModel = PlaylistDetailViewModel(
            SavedStateHandle(route = PlaylistDetailRoute(playlistId.value)),
            playlists,
            controller,
        )
        collectInBackground(viewModel.uiState)
        return viewModel
    }

    private fun PlaylistDetailViewModel.loaded() = uiState.value as PlaylistDetailUiState.Loaded

    @Test
    fun showsTheNameAndTheSongsInOrder() = runTest {
        val viewModel = viewModel()

        assertEquals("Rock", viewModel.loaded().name)
        assertEquals(songIds(2, 1, 2), viewModel.loaded().entries.map { it.song.id })
    }

    @Test
    fun songsGoneFromTheLibrary_leaveThePlaylist() = runTest {
        val viewModel = viewModel()

        library.songs.value = listOf(song(1))

        assertEquals(songIds(1), viewModel.loaded().entries.map { it.song.id })
    }

    @Test
    fun deletedPlaylist_isGone() = runTest {
        val viewModel = viewModel()

        playlists.deletePlaylist(playlistId)

        assertEquals(PlaylistDetailUiState.Gone, viewModel.uiState.value)
    }

    @Test
    fun play_startsTheQueueAtTheClickedEntry() = runTest {
        val viewModel = viewModel()

        viewModel.play(position = 2)

        assertEquals(listOf(PlayCall(songIds(2, 1, 2), 2)), controller.playCalls)
    }

    @Test
    fun remove_confirmed_removesOnlyTheChosenCopy() = runTest {
        val viewModel = viewModel()

        viewModel.requestRemove(position = 2)
        assertEquals(2, viewModel.loaded().entryToRemove?.position)
        viewModel.confirmRemove()

        assertNull(viewModel.loaded().entryToRemove)
        assertEquals(songIds(2, 1), viewModel.loaded().entries.map { it.song.id })
    }

    @Test
    fun removeRequest_ofAnEntryThatDisappears_isForgotten() = runTest {
        val viewModel = viewModel()
        viewModel.requestRemove(position = 2)

        playlists.removeEntry(playlistId, 2)
        playlists.addSong(playlistId, SongId(3))

        assertEquals(songIds(2, 1, 3), viewModel.loaded().entries.map { it.song.id })
        assertNull(viewModel.loaded().entryToRemove)
    }

    @Test
    fun remove_dismissed_keepsTheSong() = runTest {
        val viewModel = viewModel()

        viewModel.requestRemove(position = 0)
        viewModel.dismissRemove()

        assertNull(viewModel.loaded().entryToRemove)
        assertEquals(songIds(2, 1, 2), viewModel.loaded().entries.map { it.song.id })
    }
}
