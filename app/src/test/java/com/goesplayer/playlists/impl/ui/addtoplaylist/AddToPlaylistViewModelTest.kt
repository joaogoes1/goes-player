package com.goesplayer.playlists.impl.ui.addtoplaylist

import androidx.lifecycle.SavedStateHandle
import androidx.navigation.testing.invoke
import com.goesplayer.core.testing.MainDispatcherRule
import com.goesplayer.core.testing.collectInBackground
import com.goesplayer.library.FakeLibraryRepository
import com.goesplayer.library.SongId
import com.goesplayer.library.song
import com.goesplayer.library.songIds
import com.goesplayer.playlists.AddToPlaylistOutcome
import com.goesplayer.playlists.AddToPlaylistRoute
import com.goesplayer.playlists.CreatePlaylistResult
import com.goesplayer.playlists.FakePlaylistRepository
import com.goesplayer.playlists.Playlist
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AddToPlaylistViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val library = FakeLibraryRepository().apply {
        songs.value = listOf(song(1, title = "Máscara"), song(2, title = "Equalize"))
    }
    private val playlists = FakePlaylistRepository(library)

    private suspend fun createPlaylist(name: String): Playlist {
        val id = (playlists.createPlaylist(name) as CreatePlaylistResult.Created).id
        return Playlist(id, name)
    }

    private fun TestScope.viewModel(vararg songIds: Long): AddToPlaylistViewModel {
        val viewModel = AddToPlaylistViewModel(
            SavedStateHandle(route = AddToPlaylistRoute(songIds.toList())),
            playlists,
            library,
        )
        collectInBackground(viewModel.uiState)
        return viewModel
    }

    private val AddToPlaylistViewModel.state get() = uiState.value as AddToPlaylistUiState.Loaded

    @Test
    fun listsThePlaylists_withNothingSelected() = runTest {
        val rock = createPlaylist("Rock")
        val viewModel = viewModel(1)

        assertEquals(listOf(rock), viewModel.state.playlists)
        assertNull(viewModel.state.selectedId)
    }

    @Test
    fun confirm_withoutASelection_doesNothing() = runTest {
        createPlaylist("Rock")
        val viewModel = viewModel(1)

        viewModel.confirm()

        assertNull(viewModel.state.finished)
    }

    @Test
    fun newSong_isAddedAndFinishesWithAdded() = runTest {
        val rock = createPlaylist("Rock")
        val viewModel = viewModel(1)

        viewModel.select(rock.id)
        viewModel.confirm()

        assertEquals(songIds(1), playlists.songsIn(rock.id))
        assertEquals(Finished(AddToPlaylistOutcome.Added), viewModel.state.finished)
    }

    @Test
    fun songAlreadyInThePlaylist_asksWithItsTitle() = runTest {
        val rock = createPlaylist("Rock")
        playlists.addSong(rock.id, SongId(1))
        val viewModel = viewModel(1)

        viewModel.select(rock.id)
        viewModel.confirm()

        assertEquals(DuplicatePrompt(listOf("Máscara"), "Rock"), viewModel.state.duplicatePrompt)
        assertNull(viewModel.state.finished)
        assertEquals(songIds(1), playlists.songsIn(rock.id))
    }

    @Test
    fun duplicateConfirmed_isAddedAgain() = runTest {
        val rock = createPlaylist("Rock")
        playlists.addSong(rock.id, SongId(1))
        val viewModel = viewModel(1)
        viewModel.select(rock.id)
        viewModel.confirm()

        viewModel.confirmDuplicates()

        assertEquals(songIds(1, 1), playlists.songsIn(rock.id))
        assertEquals(Finished(AddToPlaylistOutcome.Added), viewModel.state.finished)
    }

    @Test
    fun duplicateDismissed_finishesWithoutAMessage() = runTest {
        val rock = createPlaylist("Rock")
        playlists.addSong(rock.id, SongId(1))
        val viewModel = viewModel(1)
        viewModel.select(rock.id)
        viewModel.confirm()

        viewModel.dismissDuplicates()

        assertEquals(songIds(1), playlists.songsIn(rock.id))
        assertEquals(Finished(null), viewModel.state.finished)
    }

    @Test
    fun severalSongs_addTheNewOnesAndAskOnlyAboutTheRepeated() = runTest {
        val rock = createPlaylist("Rock")
        playlists.addSong(rock.id, SongId(1))
        val viewModel = viewModel(1, 2)
        viewModel.select(rock.id)

        viewModel.confirm()
        assertEquals(DuplicatePrompt(listOf("Máscara"), "Rock"), viewModel.state.duplicatePrompt)
        viewModel.dismissDuplicates()

        assertEquals(songIds(1, 2), playlists.songsIn(rock.id))
        assertEquals(Finished(AddToPlaylistOutcome.Added), viewModel.state.finished)
    }

    @Test
    fun confirmTwice_addsOnce() = runTest {
        val rock = createPlaylist("Rock")
        val viewModel = viewModel(1)
        viewModel.select(rock.id)

        viewModel.confirm()
        viewModel.confirm()

        assertEquals(songIds(1), playlists.songsIn(rock.id))
    }

    @Test
    fun selectedPlaylistDeleted_clearsTheSelection() = runTest {
        val rock = createPlaylist("Rock")
        val viewModel = viewModel(1)
        viewModel.select(rock.id)

        playlists.deletePlaylist(rock.id)
        viewModel.confirm()

        assertNull(viewModel.state.selectedId)
        assertNull(viewModel.state.finished)
    }

    @Test
    fun severalRepeatedSongs_areListedInThePrompt() = runTest {
        val rock = createPlaylist("Rock")
        playlists.addSong(rock.id, SongId(1))
        playlists.addSong(rock.id, SongId(2))
        val viewModel = viewModel(1, 2)
        viewModel.select(rock.id)

        viewModel.confirm()

        assertEquals(DuplicatePrompt(listOf("Máscara", "Equalize"), "Rock"), viewModel.state.duplicatePrompt)
    }

    @Test
    fun duplicatePrompt_staysUntilTheSongsAreSaved() = runTest {
        val rock = createPlaylist("Rock")
        playlists.addSong(rock.id, SongId(1))
        val viewModel = viewModel(1)
        viewModel.select(rock.id)
        viewModel.confirm()
        playlists.writeGate = CompletableDeferred()

        viewModel.confirmDuplicates()
        viewModel.confirmDuplicates()
        viewModel.dismissDuplicates()

        assertEquals(DuplicatePrompt(listOf("Máscara"), "Rock"), viewModel.state.duplicatePrompt)
        assertNull(viewModel.state.finished)
        playlists.writeGate!!.complete(Unit)
        assertEquals(songIds(1, 1), playlists.songsIn(rock.id))
        assertEquals(Finished(AddToPlaylistOutcome.Added), viewModel.state.finished)
    }

    @Test
    fun newAndDeletedSongsTogether_finishWithAdded() = runTest {
        val rock = createPlaylist("Rock")
        val viewModel = viewModel(3, 1)
        viewModel.select(rock.id)

        viewModel.confirm()

        assertEquals(songIds(1), playlists.songsIn(rock.id))
        assertEquals(Finished(AddToPlaylistOutcome.Added), viewModel.state.finished)
    }

    @Test
    fun playlistDeletedWhileAdding_finishesWithoutAMessage() = runTest {
        val rock = createPlaylist("Rock")
        val viewModel = viewModel(1)
        viewModel.select(rock.id)
        playlists.writeGate = CompletableDeferred()

        viewModel.confirm()
        playlists.deletePlaylist(rock.id)
        playlists.writeGate!!.complete(Unit)

        assertEquals(Finished(null), viewModel.state.finished)
    }

    @Test
    fun songDeletedBySync_finishesWithSongUnavailable() = runTest {
        val rock = createPlaylist("Rock")
        val viewModel = viewModel(3)

        viewModel.select(rock.id)
        viewModel.confirm()

        assertEquals(emptyList<SongId>(), playlists.songsIn(rock.id))
        assertEquals(Finished(AddToPlaylistOutcome.SongUnavailable), viewModel.state.finished)
    }
}
