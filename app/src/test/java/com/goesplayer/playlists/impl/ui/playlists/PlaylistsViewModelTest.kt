package com.goesplayer.playlists.impl.ui.playlists

import androidx.lifecycle.SavedStateHandle
import com.goesplayer.core.testing.MainDispatcherRule
import com.goesplayer.core.testing.collectInBackground
import com.goesplayer.library.SongId
import com.goesplayer.playlists.CreatePlaylistResult
import com.goesplayer.playlists.FakePlaylistRepository
import com.goesplayer.playlists.Playlist
import com.goesplayer.playlists.PlaylistId
import com.goesplayer.playlists.impl.ui.PlaylistNameError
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
    private val savedStateHandle = SavedStateHandle()
    private val viewModel by lazy { PlaylistsViewModel(savedStateHandle, playlists) }

    private suspend fun createPlaylist(name: String): Playlist {
        val id = (playlists.createPlaylist(name) as CreatePlaylistResult.Created).id
        return Playlist(id, name, songCount = 0)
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
    fun playlists_followTheirSongCount() = runTest {
        collectInBackground(viewModel.uiState)
        val rock = createPlaylist("Rock")

        playlists.entries.value = mapOf(
            rock.id to listOf(
                FakePlaylistRepository.Entry(0, SongId(1)),
                FakePlaylistRepository.Entry(1, SongId(2)),
            )
        )

        assertEquals(listOf(rock.copy(songCount = 2)), state.playlists)
    }

    @Test
    fun theSubmittedName_comingBack_keepsTheError() = runTest {
        collectInBackground(viewModel.uiState)
        createPlaylist("Rock")
        viewModel.openCreateDialog()
        viewModel.createPlaylist("Rock")

        viewModel.onNameChange("Rock")

        assertEquals(PlaylistsDialog.Create(PlaylistNameError.Duplicate, failedAttempts = 1), state.dialog)
    }

    @Test
    fun theSubmittedName_comingBack_doesNotCancelTheCreation() = runTest {
        collectInBackground(viewModel.uiState)
        playlists.writeGate = CompletableDeferred()
        viewModel.openCreateDialog()
        viewModel.createPlaylist("Rock")

        viewModel.onNameChange("Rock")
        playlists.writeGate!!.complete(Unit)

        assertEquals(PlaylistsDialog.None, state.dialog)
        assertEquals(listOf("Rock"), state.playlists.map { it.name })
    }

    @Test
    fun confirm_afterThePlaylistIsCreated_doesNotReopenTheDialog() = runTest {
        collectInBackground(viewModel.uiState)
        viewModel.openCreateDialog()
        viewModel.createPlaylist("Rock")

        viewModel.createPlaylist("Rock")

        assertEquals(PlaylistsDialog.None, state.dialog)
        assertEquals(listOf("Rock"), state.playlists.map { it.name })
    }

    @Test
    fun reopen_afterAnError_startsWithoutIt() = runTest {
        collectInBackground(viewModel.uiState)
        viewModel.openCreateDialog()
        viewModel.createPlaylist("")
        viewModel.dismissDialog()

        viewModel.openCreateDialog()
        viewModel.onNameChange("")

        assertEquals(PlaylistsDialog.Create(), state.dialog)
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

        assertEquals(PlaylistsDialog.Create(PlaylistNameError.Empty, failedAttempts = 1), state.dialog)
    }

    @Test
    fun createPlaylist_withATakenName_keepsTheDialogOpenWithTheError() = runTest {
        collectInBackground(viewModel.uiState)
        createPlaylist("Rock")
        viewModel.openCreateDialog()

        viewModel.createPlaylist("rock")

        assertEquals(PlaylistsDialog.Create(PlaylistNameError.Duplicate, failedAttempts = 1), state.dialog)
        assertEquals(1, state.playlists.size)
    }

    @Test
    fun typingAfterAnError_clearsIt() = runTest {
        collectInBackground(viewModel.uiState)
        viewModel.openCreateDialog()
        viewModel.createPlaylist("")

        viewModel.onNameChange("a")

        assertEquals(PlaylistsDialog.Create(nameError = null, failedAttempts = 1), state.dialog)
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
    fun theSameError_again_isANewAttempt() = runTest {
        collectInBackground(viewModel.uiState)
        viewModel.openCreateDialog()
        viewModel.createPlaylist("")

        viewModel.createPlaylist("")

        assertEquals(PlaylistsDialog.Create(PlaylistNameError.Empty, failedAttempts = 2), state.dialog)
    }

    @Test
    fun afterTheProcessDies_theCreateDialogIsStillOpen() = runTest {
        viewModel.openCreateDialog()

        val restored = PlaylistsViewModel(savedStateHandle, playlists)
        collectInBackground(restored.uiState)

        assertEquals(PlaylistsDialog.Create(), (restored.uiState.value as PlaylistsUiState.Loaded).dialog)
    }

    @Test
    fun afterTheProcessDies_aClosedCreateDialogStaysClosed() = runTest {
        collectInBackground(viewModel.uiState)
        val closings = listOf<() -> Unit>(
            { viewModel.dismissDialog() },
            { viewModel.createPlaylist("Rock") },
        )

        closings.forEach { close ->
            viewModel.openCreateDialog()
            close()

            val restored = PlaylistsViewModel(savedStateHandle, playlists)
            collectInBackground(restored.uiState)
            assertEquals(PlaylistsDialog.None, (restored.uiState.value as PlaylistsUiState.Loaded).dialog)
        }
    }

    @Test
    fun confirmDelete_twice_deletesAndWarnsOnce() = runTest {
        collectInBackground(viewModel.uiState)
        val rock = createPlaylist("Rock")
        createPlaylist("Pop")
        viewModel.requestDelete(rock.id)

        viewModel.confirmDelete()
        viewModel.onMessageShown(state.userMessage!!.id)
        viewModel.confirmDelete()

        assertEquals(listOf("Pop"), state.playlists.map { it.name })
        assertEquals(listOf(rock.id), playlists.deleted)
        assertNull(state.userMessage)
    }

    @Test
    fun confirmDelete_twice_beforeTheFirstEnds_deletesOnce() = runTest {
        collectInBackground(viewModel.uiState)
        val rock = createPlaylist("Rock")
        viewModel.requestDelete(rock.id)
        playlists.deleteGate = CompletableDeferred()

        viewModel.confirmDelete()
        viewModel.confirmDelete()
        playlists.deleteGate!!.complete(Unit)

        assertEquals(listOf(rock.id), playlists.deleted)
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

        viewModel.onNameChange("Rock 2")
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
