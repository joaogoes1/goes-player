package com.goesplayer.playlists.impl.ui.playlists

import com.goesplayer.core.testing.MainDispatcherRule
import com.goesplayer.core.testing.collectInBackground
import com.goesplayer.playlists.CreatePlaylistResult
import com.goesplayer.playlists.FakePlaylistRepository
import com.goesplayer.playlists.Playlist
import com.goesplayer.playlists.PlaylistId
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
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
        val message = state.userMessage
        assertEquals(PlaylistsMessage.PlaylistDeleted, message?.type)
        viewModel.onMessageShown(message!!.id)
        assertNull(state.userMessage)
    }

    @Test
    fun secondDelete_whileTheFirstMessageShows_isANewMessage() = runTest {
        collectInBackground(viewModel.uiState)
        val rock = createPlaylist("Rock")
        val pop = createPlaylist("Pop")
        viewModel.requestDelete(rock.id)
        viewModel.confirmDelete()
        val first = state.userMessage!!

        viewModel.requestDelete(pop.id)
        viewModel.confirmDelete()
        val second = state.userMessage!!
        viewModel.onMessageShown(first.id)

        assertNotEquals(first.id, second.id)
        assertEquals(second, state.userMessage)
    }

    @Test
    fun cancel_whileCreating_keepsTheDialogClosed() = runTest {
        collectInBackground(viewModel.uiState)
        playlists.writeGate = CompletableDeferred()
        viewModel.openCreateDialog()

        viewModel.createPlaylist("")
        viewModel.dismissDialog()
        playlists.writeGate!!.complete(Unit)

        assertEquals(PlaylistsDialog.None, state.dialog)
    }

    @Test
    fun reopen_whileAnOldCreateIsPending_keepsTheNewDialog() = runTest {
        collectInBackground(viewModel.uiState)
        playlists.writeGate = CompletableDeferred()
        viewModel.openCreateDialog()
        viewModel.createPlaylist("Rock")
        viewModel.dismissDialog()

        viewModel.openCreateDialog()
        playlists.writeGate!!.complete(Unit)

        assertEquals(PlaylistsDialog.Create(), state.dialog)
    }

    @Test
    fun editingTheName_whileCreateIsPending_ignoresTheOldResult() = runTest {
        collectInBackground(viewModel.uiState)
        createPlaylist("Rock")
        playlists.writeGate = CompletableDeferred()
        viewModel.openCreateDialog()
        viewModel.createPlaylist("Rock")

        viewModel.onNameChange()
        playlists.writeGate!!.complete(Unit)

        assertEquals(PlaylistsDialog.Create(), state.dialog)
    }

    @Test
    fun confirmTwice_createsOnceAndKeepsTheDialogClosed() = runTest {
        collectInBackground(viewModel.uiState)
        playlists.writeGate = CompletableDeferred()
        viewModel.openCreateDialog()

        viewModel.createPlaylist("Rock")
        viewModel.createPlaylist("Rock 2")
        playlists.writeGate!!.complete(Unit)

        assertEquals(PlaylistsDialog.None, state.dialog)
        assertEquals(listOf("Rock"), state.playlists.map { it.name })
    }

    @Test
    fun requestDelete_ofAnUnknownPlaylist_opensNothing() = runTest {
        collectInBackground(viewModel.uiState)

        viewModel.requestDelete(PlaylistId(99))

        assertEquals(PlaylistsDialog.None, state.dialog)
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
