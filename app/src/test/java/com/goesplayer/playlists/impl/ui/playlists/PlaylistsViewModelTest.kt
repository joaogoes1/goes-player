package com.goesplayer.playlists.impl.ui.playlists

import com.goesplayer.core.testing.MainDispatcherRule
import com.goesplayer.core.testing.collectInBackground
import com.goesplayer.playlists.CreatePlaylistResult
import com.goesplayer.playlists.FakePlaylistRepository
import com.goesplayer.playlists.Playlist
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class PlaylistsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val playlists = FakePlaylistRepository()
    private val viewModel by lazy { PlaylistsViewModel(playlists) }

    private suspend fun createPlaylist(name: String): Playlist {
        val id = (playlists.createPlaylist(name) as CreatePlaylistResult.Created).id
        return Playlist(id, name)
    }

    private val state get() = viewModel.uiState.value as PlaylistsUiState.Loaded

    @Test
    fun startsLoading_thenFollowsThePlaylists() = runTest {
        assertEquals(PlaylistsUiState.Loading, viewModel.uiState.value)
        collectInBackground(viewModel.uiState)

        val rock = createPlaylist("Rock")

        assertEquals(listOf(rock), state.playlists)
    }

    @Test
    fun createPlaylist_closesTheDialog() = runTest {
        collectInBackground(viewModel.uiState)
        viewModel.openCreateDialog()

        viewModel.createPlaylist("Rock")

        assertEquals(PlaylistsDialog.None, state.dialog)
        assertEquals(listOf("Rock"), state.playlists.map { it.name })
    }

    @Test
    fun createPlaylist_withBlankName_keepsTheDialogOpenWithTheError() = runTest {
        collectInBackground(viewModel.uiState)
        viewModel.openCreateDialog()

        viewModel.createPlaylist("  ")

        assertEquals(PlaylistsDialog.Create(PlaylistNameError.Empty), state.dialog)
    }

    @Test
    fun createPlaylist_withATakenName_keepsTheDialogOpenWithTheError() = runTest {
        collectInBackground(viewModel.uiState)
        createPlaylist("Rock")
        viewModel.openCreateDialog()

        viewModel.createPlaylist("rock")

        assertEquals(PlaylistsDialog.Create(PlaylistNameError.Duplicate), state.dialog)
        assertEquals(1, state.playlists.size)
    }

    @Test
    fun typingAfterAnError_clearsIt() = runTest {
        collectInBackground(viewModel.uiState)
        viewModel.openCreateDialog()
        viewModel.createPlaylist("")

        viewModel.onNameChange()

        assertEquals(PlaylistsDialog.Create(), state.dialog)
    }

    @Test
    fun delete_confirmed_removesThePlaylistAndShowsAMessage() = runTest {
        collectInBackground(viewModel.uiState)
        val rock = createPlaylist("Rock")

        viewModel.requestDelete(rock.id)
        assertEquals(PlaylistsDialog.ConfirmDelete(rock), state.dialog)
        viewModel.confirmDelete()

        assertEquals(PlaylistsDialog.None, state.dialog)
        assertEquals(emptyList<Playlist>(), state.playlists)
        assertEquals(PlaylistsMessage.PlaylistDeleted, state.userMessage)
        viewModel.onMessageShown()
        assertNull(state.userMessage)
    }

    @Test
    fun delete_dismissed_keepsThePlaylist() = runTest {
        collectInBackground(viewModel.uiState)
        val rock = createPlaylist("Rock")

        viewModel.requestDelete(rock.id)
        viewModel.dismissDialog()

        assertEquals(PlaylistsDialog.None, state.dialog)
        assertEquals(listOf(rock), state.playlists)
    }
}
