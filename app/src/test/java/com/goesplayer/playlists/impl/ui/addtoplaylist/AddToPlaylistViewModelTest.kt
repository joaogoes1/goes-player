package com.goesplayer.playlists.impl.ui.addtoplaylist

import android.os.Parcel
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.testing.invoke
import com.goesplayer.core.testing.MainDispatcherRule
import com.goesplayer.core.testing.collectInBackground
import com.goesplayer.library.FakeLibraryRepository
import com.goesplayer.library.SongId
import com.goesplayer.library.song
import com.goesplayer.library.songIds
import com.goesplayer.playlists.AddToPlaylistRoute
import com.goesplayer.playlists.CreatePlaylistResult
import com.goesplayer.playlists.FakePlaylistRepository
import com.goesplayer.playlists.Playlist
import com.goesplayer.playlists.impl.ui.PlaylistNameError
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
    private lateinit var savedStateHandle: SavedStateHandle

    private suspend fun createPlaylist(name: String, vararg songIds: Long): Playlist {
        val id = (playlists.createPlaylist(name) as CreatePlaylistResult.Created).id
        songIds.forEach { playlists.addSong(id, SongId(it)) }
        return Playlist(id, name, songCount = songIds.size)
    }

    private fun TestScope.viewModel(vararg songIds: Long): AddToPlaylistViewModel {
        savedStateHandle = SavedStateHandle(route = AddToPlaylistRoute(songIds.toList()))
        return restoredViewModel()
    }

    private fun TestScope.restoredViewModel(): AddToPlaylistViewModel {
        val viewModel = AddToPlaylistViewModel(savedStateHandle, playlists, library)
        collectInBackground(viewModel.uiState)
        return viewModel
    }

    private val AddToPlaylistViewModel.state get() = uiState.value as AddToPlaylistUiState.Loaded

    private fun confirm(vararg titles: String) = AddToPlaylistDialog.ConfirmDuplicates(titles.toList(), "Rock")

    private fun songsInPlaylistNamed(name: String) =
        playlists.songsIn(playlists.playlists.value.single { it.name == name }.id)

    @Test
    fun startsLoading() = runTest {
        val viewModel = AddToPlaylistViewModel(
            SavedStateHandle(route = AddToPlaylistRoute(listOf(1))),
            playlists,
            library,
        )

        assertEquals(AddToPlaylistUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun listsTheSongsAndThePlaylists() = runTest {
        val rock = createPlaylist("Rock", 2)
        val viewModel = viewModel(1)

        assertEquals(
            AddToPlaylistUiState.Loaded(songs = listOf(song(1, title = "Máscara")), playlists = listOf(rock)),
            viewModel.state,
        )
    }

    @Test
    fun aSongThatIsGone_leavesTheState() = runTest {
        val viewModel = viewModel(1)

        library.songs.value = emptyList()

        assertEquals(AddToPlaylistUiState.Loaded(emptyList(), emptyList()), viewModel.state)
    }

    @Test
    fun newSong_isAddedAndFinishesWithAdded() = runTest {
        val rock = createPlaylist("Rock")
        val viewModel = viewModel(1)

        viewModel.add(rock.id)

        assertEquals(songIds(1), playlists.songsIn(rock.id))
        assertEquals(Finished(AddToPlaylistOutcome.Added), viewModel.state.finished)
        assertEquals(AddToPlaylistDialog.None, viewModel.state.dialog)
    }

    @Test
    fun secondTap_whileAdding_isIgnored() = runTest {
        val rock = createPlaylist("Rock")
        val viewModel = viewModel(1)
        playlists.writeGate = CompletableDeferred()

        viewModel.add(rock.id)
        viewModel.add(rock.id)
        playlists.writeGate!!.complete(Unit)

        assertEquals(songIds(1), playlists.songsIn(rock.id))
        assertEquals(AddToPlaylistDialog.None, viewModel.state.dialog)
        assertEquals(Finished(AddToPlaylistOutcome.Added), viewModel.state.finished)
    }

    @Test
    fun tapOnAnotherPlaylist_whileAdding_isIgnored() = runTest {
        val rock = createPlaylist("Rock")
        val mpb = createPlaylist("MPB")
        val viewModel = viewModel(1)
        playlists.writeGate = CompletableDeferred()

        viewModel.add(rock.id)
        viewModel.add(mpb.id)
        playlists.writeGate!!.complete(Unit)

        assertEquals(songIds(1), playlists.songsIn(rock.id))
        assertEquals(songIds(), playlists.songsIn(mpb.id))
    }

    @Test
    fun secondTap_afterAdding_isIgnored() = runTest {
        val rock = createPlaylist("Rock")
        val viewModel = viewModel(1)
        viewModel.add(rock.id)

        viewModel.add(rock.id)

        assertEquals(songIds(1), playlists.songsIn(rock.id))
        assertEquals(AddToPlaylistDialog.None, viewModel.state.dialog)
    }

    @Test
    fun secondTap_onARepeatedSong_doesNotConfirmIt() = runTest {
        val rock = createPlaylist("Rock", 1)
        val viewModel = viewModel(1)

        viewModel.add(rock.id)
        viewModel.add(rock.id)

        assertEquals(songIds(1), playlists.songsIn(rock.id))
        assertEquals(confirm("Máscara"), viewModel.state.dialog)
        assertNull(viewModel.state.finished)
    }

    @Test
    fun songAlreadyInThePlaylist_asksWithItsTitle() = runTest {
        val rock = createPlaylist("Rock", 1)
        val viewModel = viewModel(1)

        viewModel.add(rock.id)

        assertEquals(confirm("Máscara"), viewModel.state.dialog)
        assertNull(viewModel.state.finished)
        assertEquals(songIds(1), playlists.songsIn(rock.id))
    }

    @Test
    fun duplicateConfirmed_isAddedAgain() = runTest {
        val rock = createPlaylist("Rock", 1)
        val viewModel = viewModel(1)
        viewModel.add(rock.id)

        viewModel.confirmDuplicates()

        assertEquals(songIds(1, 1), playlists.songsIn(rock.id))
        assertEquals(Finished(AddToPlaylistOutcome.Added), viewModel.state.finished)
    }

    @Test
    fun duplicateDismissed_finishesWithoutAMessage() = runTest {
        val rock = createPlaylist("Rock", 1)
        val viewModel = viewModel(1)
        viewModel.add(rock.id)

        viewModel.dismissDuplicates()

        assertEquals(songIds(1), playlists.songsIn(rock.id))
        assertEquals(Finished(null), viewModel.state.finished)
    }

    @Test
    fun severalSongs_addTheNewOnesAndAskOnlyAboutTheRepeated() = runTest {
        val rock = createPlaylist("Rock", 1)
        val viewModel = viewModel(1, 2)

        viewModel.add(rock.id)
        assertEquals(confirm("Máscara"), viewModel.state.dialog)
        viewModel.dismissDuplicates()

        assertEquals(songIds(1, 2), playlists.songsIn(rock.id))
        assertEquals(Finished(AddToPlaylistOutcome.Added), viewModel.state.finished)
    }

    @Test
    fun severalRepeatedSongs_areListedInTheDialog() = runTest {
        val rock = createPlaylist("Rock", 1, 2)
        val viewModel = viewModel(1, 2)

        viewModel.add(rock.id)

        assertEquals(confirm("Máscara", "Equalize"), viewModel.state.dialog)
    }

    @Test
    fun duplicatesDialog_staysUntilTheSongsAreSaved() = runTest {
        val rock = createPlaylist("Rock", 1)
        val viewModel = viewModel(1)
        viewModel.add(rock.id)
        playlists.writeGate = CompletableDeferred()

        viewModel.confirmDuplicates()
        viewModel.confirmDuplicates()
        viewModel.dismissDuplicates()

        assertEquals(confirm("Máscara"), viewModel.state.dialog)
        assertNull(viewModel.state.finished)
        playlists.writeGate!!.complete(Unit)
        assertEquals(songIds(1, 1), playlists.songsIn(rock.id))
        assertEquals(Finished(AddToPlaylistOutcome.Added), viewModel.state.finished)
    }

    @Test
    fun newAndDeletedSongsTogether_finishWithAdded() = runTest {
        val rock = createPlaylist("Rock")

        listOf(longArrayOf(1, 3), longArrayOf(3, 2)).forEach {
            val viewModel = viewModel(*it)
            viewModel.add(rock.id)
            assertEquals(Finished(AddToPlaylistOutcome.Added), viewModel.state.finished)
        }

        assertEquals(songIds(1, 2), playlists.songsIn(rock.id))
    }

    @Test
    fun playlistDeletedWhileAdding_finishesWithoutAMessage() = runTest {
        val rock = createPlaylist("Rock")
        val viewModel = viewModel(1)
        playlists.writeGate = CompletableDeferred()

        viewModel.add(rock.id)
        playlists.deletePlaylist(rock.id)
        playlists.writeGate!!.complete(Unit)

        assertEquals(Finished(null), viewModel.state.finished)
    }

    @Test
    fun playlistDeletedBeforeTheDuplicatesDialog_finishesWithoutAMessage() = runTest {
        val rock = createPlaylist("Rock", 1)
        val viewModel = viewModel(1)
        playlists.afterAddSong = { playlists.deletePlaylist(rock.id) }

        viewModel.add(rock.id)

        assertEquals(AddToPlaylistDialog.None, viewModel.state.dialog)
        assertEquals(Finished(null), viewModel.state.finished)
    }

    @Test
    fun songDeletedBySync_finishesWithSongUnavailable() = runTest {
        val rock = createPlaylist("Rock")
        val viewModel = viewModel(3)

        viewModel.add(rock.id)

        assertEquals(emptyList<SongId>(), playlists.songsIn(rock.id))
        assertEquals(Finished(AddToPlaylistOutcome.SongUnavailable), viewModel.state.finished)
    }

    @Test
    fun repeatedSongDeleted_beforeTheDuplicatesDialog_finishesWithSongUnavailable() = runTest {
        val rock = createPlaylist("Rock", 1)
        val viewModel = viewModel(1)
        library.getSongsGate = CompletableDeferred()

        viewModel.add(rock.id)
        library.songs.value = emptyList()
        library.getSongsGate!!.complete(Unit)

        assertEquals(AddToPlaylistDialog.None, viewModel.state.dialog)
        assertEquals(Finished(AddToPlaylistOutcome.SongUnavailable), viewModel.state.finished)
    }

    @Test
    fun oneOfTheRepeatedSongsDeleted_asksOnlyAboutTheOther() = runTest {
        val rock = createPlaylist("Rock", 1, 2)
        val viewModel = viewModel(1, 2)
        library.getSongsGate = CompletableDeferred()

        viewModel.add(rock.id)
        library.songs.value = listOf(song(2, title = "Equalize"))
        library.getSongsGate!!.complete(Unit)

        assertEquals(confirm("Equalize"), viewModel.state.dialog)
        viewModel.confirmDuplicates()
        assertEquals(songIds(1, 2, 2), playlists.songsIn(rock.id))
        assertEquals(Finished(AddToPlaylistOutcome.Added), viewModel.state.finished)
    }

    @Test
    fun repeatedSongDeleted_withTheDuplicatesDialogOpen_finishesWithSongUnavailable() = runTest {
        val rock = createPlaylist("Rock", 1)
        val viewModel = viewModel(1)
        viewModel.add(rock.id)
        library.songs.value = emptyList()

        viewModel.confirmDuplicates()

        assertEquals(Finished(AddToPlaylistOutcome.SongUnavailable), viewModel.state.finished)
    }

    @Test
    fun newPlaylist_opensTheDialog_andDismissesIt() = runTest {
        val viewModel = viewModel(1)

        viewModel.openCreateDialog()
        assertEquals(AddToPlaylistDialog.Create(), viewModel.state.dialog)
        viewModel.dismissCreateDialog()

        assertEquals(AddToPlaylistDialog.None, viewModel.state.dialog)
        assertNull(viewModel.state.finished)
    }

    @Test
    fun newPlaylist_isCreatedWithTheSong() = runTest {
        val viewModel = viewModel(1)
        viewModel.openCreateDialog()

        viewModel.createPlaylist("Rock")

        assertEquals(songIds(1), songsInPlaylistNamed("Rock"))
        assertEquals(Finished(AddToPlaylistOutcome.Added), viewModel.state.finished)
    }

    @Test
    fun newPlaylist_confirmedTwice_isCreatedOnceWithTheSongOnce() = runTest {
        val viewModel = viewModel(1)
        viewModel.openCreateDialog()
        playlists.writeGate = CompletableDeferred()

        viewModel.createPlaylist("Rock")
        viewModel.createPlaylist("Rock")
        playlists.writeGate!!.complete(Unit)
        viewModel.createPlaylist("Rock")

        assertEquals(songIds(1), songsInPlaylistNamed("Rock"))
        assertEquals(1, playlists.playlists.value.size)
        assertEquals(AddToPlaylistDialog.Create(), viewModel.state.dialog)
        assertEquals(Finished(AddToPlaylistOutcome.Added), viewModel.state.finished)
    }

    @Test
    fun newPlaylist_ofASongThatIsGone_finishesWithSongUnavailable() = runTest {
        val viewModel = viewModel(3)
        viewModel.openCreateDialog()

        viewModel.createPlaylist("Rock")

        assertEquals(songIds(), songsInPlaylistNamed("Rock"))
        assertEquals(Finished(AddToPlaylistOutcome.SongUnavailable), viewModel.state.finished)
    }

    @Test
    fun newPlaylist_withoutAName_showsTheError() = runTest {
        val viewModel = viewModel(1)
        viewModel.openCreateDialog()

        viewModel.createPlaylist(" ")

        assertEquals(AddToPlaylistDialog.Create(PlaylistNameError.Empty, failedAttempts = 1), viewModel.state.dialog)
        assertNull(viewModel.state.finished)
    }

    @Test
    fun newPlaylist_withARepeatedName_showsTheError_andTypingClearsIt() = runTest {
        val rock = createPlaylist("Rock")
        val viewModel = viewModel(1)
        viewModel.openCreateDialog()

        viewModel.createPlaylist("Rock")
        viewModel.onNameChange("Rock")
        assertEquals(
            AddToPlaylistDialog.Create(PlaylistNameError.Duplicate, failedAttempts = 1),
            viewModel.state.dialog,
        )
        viewModel.onNameChange("Rock 2")

        assertEquals(AddToPlaylistDialog.Create(failedAttempts = 1), viewModel.state.dialog)
        assertEquals(songIds(), playlists.songsIn(rock.id))
    }

    @Test
    fun dismissingOrTyping_whileThePlaylistIsCreated_isIgnored() = runTest {
        val viewModel = viewModel(1)
        viewModel.openCreateDialog()
        playlists.writeGate = CompletableDeferred()

        viewModel.createPlaylist("Rock")
        viewModel.onNameChange("Rock 2")
        viewModel.dismissCreateDialog()
        assertEquals(AddToPlaylistDialog.Create(), viewModel.state.dialog)
        playlists.writeGate!!.complete(Unit)

        assertEquals(songIds(1), songsInPlaylistNamed("Rock"))
        assertEquals(Finished(AddToPlaylistOutcome.Added), viewModel.state.finished)
    }

    @Test
    fun theErrorOfTheName_releasesTheDialog() = runTest {
        createPlaylist("Rock")

        listOf(" ", "Rock").forEach { name ->
            val viewModel = viewModel(1)
            viewModel.openCreateDialog()
            viewModel.createPlaylist(name)

            assertTrue(viewModel.canClose)
            viewModel.createPlaylist("MPB $name.")
            assertEquals(Finished(AddToPlaylistOutcome.Added), viewModel.state.finished)
        }
    }

    @Test
    fun theDialogWithAnError_canBeDismissed() = runTest {
        val viewModel = viewModel(1)
        viewModel.openCreateDialog()
        viewModel.createPlaylist(" ")

        viewModel.dismissCreateDialog()

        assertEquals(AddToPlaylistDialog.None, viewModel.state.dialog)
    }

    @Test
    fun itCanBeClosed_onlyWhileNothingIsWritten() = runTest {
        val rock = createPlaylist("Rock")
        val viewModel = viewModel(1)
        assertTrue(viewModel.canClose)
        playlists.writeGate = CompletableDeferred()

        viewModel.add(rock.id)
        assertFalse(viewModel.canClose)
        playlists.writeGate!!.complete(Unit)

        assertEquals(Finished(AddToPlaylistOutcome.Added), viewModel.state.finished)
        assertFalse(viewModel.canClose)
    }

    @Test
    fun itCanBeClosed_beforeThePlaylistsLoad() {
        val viewModel = AddToPlaylistViewModel(
            SavedStateHandle(route = AddToPlaylistRoute(listOf(1))),
            playlists,
            library,
        )

        assertTrue(viewModel.canClose)
    }

    @Test
    fun aWriteThatFails_releasesTheList() = runTest {
        val rock = createPlaylist("Rock")
        val viewModel = viewModel(1)
        playlists.writeGate = CompletableDeferred()
        viewModel.add(rock.id)

        playlists.writeGate!!.cancel()
        playlists.writeGate = null

        assertTrue(viewModel.canClose)
        viewModel.add(rock.id)
        assertEquals(Finished(AddToPlaylistOutcome.Added), viewModel.state.finished)
    }

    @Test
    fun aCreationThatFails_releasesTheDialog() = runTest {
        val viewModel = viewModel(1)
        viewModel.openCreateDialog()
        playlists.writeGate = CompletableDeferred()
        viewModel.createPlaylist("Rock")

        playlists.writeGate!!.cancel()

        assertTrue(viewModel.canClose)
        viewModel.dismissCreateDialog()
        assertEquals(AddToPlaylistDialog.None, viewModel.state.dialog)
    }

    @Test
    fun aConfirmationThatFails_canBeRepeatedOrDismissed() = runTest {
        val rock = createPlaylist("Rock", 1)
        val viewModel = viewModel(1)
        viewModel.add(rock.id)
        playlists.writeGate = CompletableDeferred()
        viewModel.confirmDuplicates()

        playlists.writeGate!!.cancel()

        assertTrue(viewModel.canClose)
        viewModel.confirmDuplicates()
        viewModel.dismissDuplicates()
        assertEquals(songIds(1), playlists.songsIn(rock.id))
        assertEquals(Finished(null), viewModel.state.finished)
    }

    @Test
    fun playlistUnavailable_stopsAdding() = runTest {
        val rock = createPlaylist("Rock")
        val viewModel = viewModel(1, 2)
        playlists.added.clear()
        playlists.deletePlaylist(rock.id)

        viewModel.add(rock.id)

        assertEquals(songIds(1), playlists.added)
        assertEquals(Finished(null), viewModel.state.finished)
    }

    @Test
    fun playlistDeletedBetweenTwoSongs_finishesWithTheFirstAdded() = runTest {
        val rock = createPlaylist("Rock")
        val viewModel = viewModel(1, 2)
        playlists.afterAddSong = { playlists.deletePlaylist(rock.id) }

        viewModel.add(rock.id)

        assertEquals(Finished(AddToPlaylistOutcome.Added), viewModel.state.finished)
    }

    @Test
    fun playlistDeletedAfterARepeatedSong_doesNotAskAboutIt() = runTest {
        val rock = createPlaylist("Rock", 1)
        val viewModel = viewModel(1, 2)
        playlists.afterAddSong = { playlists.deletePlaylist(rock.id) }

        viewModel.add(rock.id)

        assertEquals(AddToPlaylistDialog.None, viewModel.state.dialog)
        assertEquals(Finished(null), viewModel.state.finished)
    }

    @Test
    fun playlistDeleted_withTheDuplicatesDialogOpen_stopsAndFinishesWithoutAMessage() = runTest {
        val rock = createPlaylist("Rock", 1, 2)
        val viewModel = viewModel(1, 2)
        viewModel.add(rock.id)
        playlists.added.clear()
        playlists.deletePlaylist(rock.id)

        viewModel.confirmDuplicates()

        assertEquals(songIds(1), playlists.added)
        assertEquals(Finished(null), viewModel.state.finished)
    }

    @Test
    fun dismissingOrTyping_whileTheSongIsAddedToTheNewPlaylist_doesNotCancelIt() = runTest {
        val viewModel = viewModel(1)
        viewModel.openCreateDialog()
        playlists.addGate = CompletableDeferred()

        viewModel.createPlaylist("Rock")
        viewModel.onNameChange("Rock 2")
        viewModel.dismissCreateDialog()
        playlists.addGate!!.complete(Unit)

        assertEquals(songIds(1), songsInPlaylistNamed("Rock"))
        assertEquals(Finished(AddToPlaylistOutcome.Added), viewModel.state.finished)
    }

    @Test
    fun tapOnAPlaylist_withTheDialogOpen_isIgnored() = runTest {
        val rock = createPlaylist("Rock")
        val viewModel = viewModel(1)
        viewModel.openCreateDialog()

        viewModel.add(rock.id)

        assertEquals(songIds(), playlists.songsIn(rock.id))
        assertEquals(AddToPlaylistDialog.Create(), viewModel.state.dialog)
    }

    @Test
    fun newPlaylist_whileAdding_isIgnored() = runTest {
        val rock = createPlaylist("Rock")
        val viewModel = viewModel(1)
        playlists.writeGate = CompletableDeferred()
        viewModel.add(rock.id)

        viewModel.openCreateDialog()

        assertEquals(AddToPlaylistDialog.None, viewModel.state.dialog)
    }

    @Test
    fun theCreateDialog_survivesTheProcess() = runTest {
        viewModel(1).openCreateDialog()

        val restored = restoredViewModel()

        assertEquals(AddToPlaylistDialog.Create(), restored.state.dialog)
        restored.createPlaylist("Rock")
        assertEquals(songIds(1), songsInPlaylistNamed("Rock"))
    }

    @Test
    fun theDismissedCreateDialog_doesNotComeBack() = runTest {
        val viewModel = viewModel(1)
        viewModel.openCreateDialog()
        viewModel.dismissCreateDialog()

        assertEquals(AddToPlaylistDialog.None, restoredViewModel().state.dialog)
    }

    @Test
    fun theCreateDialog_doesNotComeBack_afterThePlaylistIsCreated() = runTest {
        val viewModel = viewModel(1)
        viewModel.openCreateDialog()
        playlists.addGate = CompletableDeferred()
        viewModel.createPlaylist("Rock")

        assertEquals(AddToPlaylistDialog.None, restoredViewModel().state.dialog)
    }

    @Test
    fun theDuplicatesDialog_survivesTheProcess() = runTest {
        val rock = createPlaylist("Rock", 1)
        viewModel(1).add(rock.id)

        val restored = restoredViewModel()

        assertEquals(confirm("Máscara"), restored.state.dialog)
        restored.confirmDuplicates()
        assertEquals(songIds(1, 1), playlists.songsIn(rock.id))
        assertEquals(Finished(AddToPlaylistOutcome.Added), restored.state.finished)
    }

    @Test
    fun theSongsAlreadyAdded_areRememberedAfterTheProcessDies() = runTest {
        val rock = createPlaylist("Rock", 1)
        viewModel(1, 2).add(rock.id)

        val restored = restoredViewModel()
        restored.dismissDuplicates()

        assertEquals(songIds(1, 2), playlists.songsIn(rock.id))
        assertEquals(Finished(AddToPlaylistOutcome.Added), restored.state.finished)
    }

    @Test
    fun theSongDeletedWhileTheProcessWasDead_finishesWithSongUnavailable() = runTest {
        val rock = createPlaylist("Rock", 1)
        viewModel(1).add(rock.id)
        library.songs.value = emptyList()

        val restored = restoredViewModel()

        assertEquals(Finished(AddToPlaylistOutcome.SongUnavailable), restored.state.finished)
    }

    @Test
    fun thePlaylistDeletedWhileTheProcessWasDead_finishesWithoutAMessage() = runTest {
        val rock = createPlaylist("Rock", 1)
        viewModel(1).add(rock.id)
        playlists.deletePlaylist(rock.id)

        val restored = restoredViewModel()

        assertEquals(Finished(null), restored.state.finished)
    }

    @Test
    fun tapOnAPlaylist_whileTheDuplicatesDialogIsRestored_isIgnored() = runTest {
        val rock = createPlaylist("Rock", 1)
        val mpb = createPlaylist("MPB")
        viewModel(1).add(rock.id)
        library.getSongsGate = CompletableDeferred()

        val restored = restoredViewModel()
        restored.add(mpb.id)
        library.getSongsGate!!.complete(Unit)

        assertEquals(confirm("Máscara"), restored.state.dialog)
        assertEquals(songIds(), playlists.songsIn(mpb.id))
    }

    @Test
    fun theAnsweredDuplicatesDialog_doesNotComeBack() = runTest {
        val rock = createPlaylist("Rock", 1)
        val viewModel = viewModel(1, 2)
        viewModel.add(rock.id)
        playlists.writeGate = CompletableDeferred()
        viewModel.confirmDuplicates()

        val restored = restoredViewModel()
        playlists.writeGate = null
        playlists.deletePlaylist(rock.id)
        restored.add(rock.id)

        assertEquals(AddToPlaylistDialog.None, restored.state.dialog)
        assertEquals(Finished(null), restored.state.finished)
    }

    private fun SavedStateHandle.throughABundle(): SavedStateHandle {
        val parcel = Parcel.obtain()
        parcel.writeBundle(savedStateProvider().saveState())
        parcel.setDataPosition(0)
        val restored = parcel.readBundle(AddToPlaylistOutcome::class.java.classLoader)
        parcel.recycle()
        return SavedStateHandle.createHandle(restored, null)
    }

    @Test
    fun theDuplicatesDialog_survivesTheBundle() = runTest {
        val rock = createPlaylist("Rock", 1)
        viewModel(1, 2).add(rock.id)
        savedStateHandle = savedStateHandle.throughABundle()

        val restored = restoredViewModel()

        assertEquals(confirm("Máscara"), restored.state.dialog)
        restored.dismissDuplicates()
        assertEquals(Finished(AddToPlaylistOutcome.Added), restored.state.finished)
    }

    @Test
    fun theCreateDialog_survivesTheBundle() = runTest {
        viewModel(1).openCreateDialog()
        savedStateHandle = savedStateHandle.throughABundle()

        assertEquals(AddToPlaylistDialog.Create(), restoredViewModel().state.dialog)
    }

    @Test
    fun theAnsweredDuplicatesDialog_leavesNothingSaved() = runTest {
        val rock = createPlaylist("Rock", 1)
        val viewModel = viewModel(1, 2)
        val before = savedStateHandle.keys()
        viewModel.add(rock.id)

        viewModel.dismissDuplicates()

        assertEquals(before + "creating", savedStateHandle.keys())
    }
}
