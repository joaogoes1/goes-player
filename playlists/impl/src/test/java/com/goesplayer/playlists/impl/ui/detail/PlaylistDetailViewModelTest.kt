package com.goesplayer.playlists.impl.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.navigation.testing.invoke
import com.goesplayer.core.testing.MainDispatcherRule
import com.goesplayer.core.testing.collectInBackground
import com.goesplayer.library.AlbumId
import com.goesplayer.library.FakeLibraryRepository
import com.goesplayer.library.SongId
import com.goesplayer.library.song
import com.goesplayer.library.songIds
import com.goesplayer.playback.CurrentSong
import com.goesplayer.playback.FakePlaybackController
import com.goesplayer.playback.FakePlaybackController.PlayCall
import com.goesplayer.playback.NowPlaying
import com.goesplayer.playback.PlayerState
import com.goesplayer.playlists.CreatePlaylistResult
import com.goesplayer.playlists.FakePlaylistRepository
import com.goesplayer.playlists.FakePlaylistRepository.Entry
import com.goesplayer.playlists.PlaylistDetailRoute
import com.goesplayer.playlists.PlaylistId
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
class PlaylistDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val library = FakeLibraryRepository().apply { songs.value = listOf(song(1), song(2), song(3)) }
    private val playlists = FakePlaylistRepository(library)
    private val controller = FakePlaybackController()
    private var playlistId = PlaylistId(0)

    private suspend fun TestScope.viewModel(songs: List<SongId> = songIds(2, 1, 2)): PlaylistDetailViewModel {
        playlistId = (playlists.createPlaylist("Rock") as CreatePlaylistResult.Created).id
        songs.forEach { playlists.addSong(playlistId, it, allowDuplicate = true) }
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

        assertEquals(PlaylistDetailUiState.Gone(deletedHere = false), viewModel.uiState.value)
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
        viewModel.dismiss()

        assertNull(viewModel.loaded().entryToRemove)
        assertEquals(songIds(2, 1, 2), viewModel.loaded().entries.map { it.song.id })
    }

    @Test
    fun totalDuration_addsEveryEntry_andIgnoresInvalidOnes() = runTest {
        library.songs.value = listOf(
            song(1, durationMs = 60_000),
            song(2, durationMs = 90_000),
            song(3, durationMs = -5),
        )

        val viewModel = viewModel(songIds(2, 1, 2, 3))

        assertEquals(240_000L, viewModel.loaded().totalDurationMs)
    }

    @Test
    fun cover_withFewAlbums_isTheOneOfTheFirstEntry() = runTest {
        library.songs.value = listOf(songOf(album = 1), songOf(album = 2), songOf(album = 3))

        val viewModel = viewModel(songIds(3, 1, 2, 1, 3))

        assertEquals(listOf(uri(3)), viewModel.loaded().coverUris)
    }

    @Test
    fun cover_withFourAlbums_isAMosaicWithoutRepeats() = runTest {
        library.songs.value = (1L..5L).map { songOf(album = it) } + songOf(album = 4).copy(id = SongId(9), uri = "x")

        val viewModel = viewModel(songIds(4, 9, 2, 4, 1, 5, 3))

        assertEquals(listOf(uri(4), uri(2), uri(1), uri(5)), viewModel.loaded().coverUris)
    }

    @Test
    fun emptyPlaylist_hasNoCoverAndPlaysNothing() = runTest {
        val viewModel = viewModel(emptyList())

        viewModel.playAll()
        viewModel.playShuffled()
        viewModel.play(position = 0)

        assertEquals(emptyList<String>(), viewModel.loaded().coverUris)
        assertEquals(emptyList<PlayCall>(), controller.playCalls)
        assertEquals(emptyList<Any>(), controller.playShuffledCalls)
    }

    @Test
    fun playAll_startsAtTheFirstEntry() = runTest {
        viewModel().playAll()

        assertEquals(listOf(PlayCall(songIds(2, 1, 2), 0)), controller.playCalls)
    }

    @Test
    fun playShuffled_sendsTheWholePlaylist() = runTest {
        viewModel().playShuffled()

        assertEquals(listOf(songIds(2, 1, 2)), controller.playShuffledCalls)
    }

    @Test
    fun play_afterARemovedEntry_usesTheIndexAndNotThePosition() = runTest {
        val viewModel = viewModel()
        playlists.removeEntry(playlistId, 1)

        viewModel.play(position = 2)

        assertEquals(listOf(PlayCall(songIds(2, 2), 1)), controller.playCalls)
    }

    @Test
    fun currentSong_followsThePlayer() = runTest {
        val viewModel = viewModel()
        assertNull(viewModel.loaded().currentSong)

        controller.setState(PlayerState(NowPlaying(SongId(2), "Song 2", null, null), isPlaying = true))

        assertEquals(CurrentSong(SongId(2), isPlaying = true), viewModel.loaded().currentSong)
    }

    @Test
    fun options_ofTheChosenCopy_allowTheAlbumAndTheArtist() = runTest {
        val viewModel = viewModel()

        viewModel.openOptions(position = 2)

        assertEquals(
            PlaylistEntryOptions(viewModel.loaded().entries[2], canOpenAlbum = true, canOpenArtist = true),
            viewModel.loaded().options,
        )
    }

    @Test
    fun options_withoutAlbumOrArtist_offerNeither() = runTest {
        library.songs.value = listOf(song(1, artist = null), song(2, album = null))
        val viewModel = viewModel()

        viewModel.openOptions(position = 0)
        assertEquals(false to true, viewModel.loaded().options?.let { it.canOpenAlbum to it.canOpenArtist })

        viewModel.openOptions(position = 1)
        assertEquals(true to false, viewModel.loaded().options?.let { it.canOpenAlbum to it.canOpenArtist })
    }

    @Test
    fun options_dismissed_areClosed() = runTest {
        val viewModel = viewModel()
        viewModel.openOptions(position = 0)

        viewModel.dismissOptions()

        assertNull(viewModel.loaded().options)
    }

    @Test
    fun dismissOptions_arrivingLate_keepsTheNextRequest() = runTest {
        val viewModel = viewModel()
        viewModel.openOptions(position = 2)

        viewModel.requestRemove(position = 2)
        viewModel.dismissOptions()
        assertEquals(2, viewModel.loaded().entryToRemove?.position)

        viewModel.requestDelete()
        viewModel.dismissOptions()
        assertTrue(viewModel.loaded().confirmingDelete)
    }

    @Test
    fun confirmRemove_closesTheDialogBeforeTheRemovalEnds() = runTest {
        val viewModel = viewModel()
        val gate = CompletableDeferred<Unit>().also { playlists.removeGate = it }
        viewModel.requestRemove(position = 2)

        viewModel.confirmRemove()
        assertNull(viewModel.loaded().entryToRemove)
        assertEquals(songIds(2, 1, 2), viewModel.loaded().entries.map { it.song.id })

        gate.complete(Unit)
        assertEquals(songIds(2, 1), viewModel.loaded().entries.map { it.song.id })
    }

    @Test
    fun entriesErasedBeforeThePlaylist_areNotShownAsEmpty_whileDeleting() = runTest {
        val viewModel = viewModel()
        val gate = CompletableDeferred<Unit>().also { playlists.deleteGate = it }
        viewModel.requestDelete()
        viewModel.confirmDelete()

        playlists.entries.value = emptyMap()
        assertEquals(songIds(2, 1, 2), viewModel.loaded().entries.map { it.song.id })

        gate.complete(Unit)
        assertEquals(PlaylistDetailUiState.Gone(deletedHere = true), viewModel.uiState.value)
    }

    @Test
    fun entriesErasedWhileOnlyAsking_areShownAsEmpty() = runTest {
        val viewModel = viewModel()
        viewModel.requestDelete()

        playlists.entries.value = emptyMap()

        assertEquals(emptyList<Any>(), viewModel.loaded().entries)
        assertTrue(viewModel.loaded().confirmingDelete)
    }

    @Test
    fun requestRemove_takesThePlaceOfTheOptions() = runTest {
        val viewModel = viewModel()
        viewModel.openOptions(position = 2)

        viewModel.requestRemove(position = 2)

        assertNull(viewModel.loaded().options)
        assertEquals(2, viewModel.loaded().entryToRemove?.position)
    }

    @Test
    fun requestRemove_removesNothingYet() = runTest {
        val viewModel = viewModel()

        viewModel.requestRemove(position = 0)

        assertEquals(songIds(2, 1, 2), playlists.songsIn(playlistId))
    }

    @Test
    fun requests_ofAnEntryThatLeaves_doNotComeBackWithIt() = runTest {
        val viewModel = viewModel()
        listOf(viewModel::openOptions, viewModel::requestRemove).forEach { request ->
            request(2)
            playlists.removeEntry(playlistId, 2)

            playlists.addSong(playlistId, SongId(2), allowDuplicate = true)

            assertEquals(songIds(2, 1, 2), viewModel.loaded().entries.map { it.song.id })
            assertNull(viewModel.loaded().options)
            assertNull(viewModel.loaded().entryToRemove)
        }
    }

    @Test
    fun requests_ofAPositionThatChangesItsSong_areForgotten() = runTest {
        val viewModel = viewModel()
        listOf(viewModel::openOptions, viewModel::requestRemove).forEachIndexed { index, request ->
            request(2)

            playlists.entries.value = mapOf(playlistId to listOf(Entry(2, SongId(3L - index))))

            assertNull(viewModel.loaded().options)
            assertNull(viewModel.loaded().entryToRemove)
        }
    }

    @Test
    fun requests_ofAPositionThatDoesNotExist_areIgnored() = runTest {
        val viewModel = viewModel()

        viewModel.openOptions(position = 7)
        viewModel.requestRemove(position = 7)

        assertNull(viewModel.loaded().options)
        assertNull(viewModel.loaded().entryToRemove)
    }

    @Test
    fun delete_asksFirst() = runTest {
        val viewModel = viewModel()
        assertFalse(viewModel.loaded().confirmingDelete)

        viewModel.requestDelete()

        assertTrue(viewModel.loaded().confirmingDelete)
        assertEquals(emptyList<PlaylistId>(), playlists.deleted)
    }

    @Test
    fun delete_survivesAChangeInTheEntries() = runTest {
        val viewModel = viewModel()
        viewModel.requestDelete()

        playlists.removeEntry(playlistId, 2)

        assertTrue(viewModel.loaded().confirmingDelete)
    }

    @Test
    fun delete_dismissed_keepsThePlaylist() = runTest {
        val viewModel = viewModel()
        viewModel.requestDelete()

        viewModel.dismiss()
        viewModel.confirmDelete()

        assertFalse(viewModel.loaded().confirmingDelete)
        assertEquals(emptyList<PlaylistId>(), playlists.deleted)
    }

    @Test
    fun delete_confirmed_closesTheDialogAtOnce_andLeavesWhenItIsDone() = runTest {
        val viewModel = viewModel()
        val gate = CompletableDeferred<Unit>().also { playlists.deleteGate = it }
        viewModel.requestDelete()

        viewModel.confirmDelete()
        viewModel.confirmDelete()
        assertFalse(viewModel.loaded().confirmingDelete)

        gate.complete(Unit)
        assertEquals(PlaylistDetailUiState.Gone(deletedHere = true), viewModel.uiState.value)
        assertEquals(listOf(playlistId), playlists.deleted)
    }

    @Test
    fun deletedSomewhereElse_whileAsking_isNotDeletedHere() = runTest {
        val viewModel = viewModel()
        viewModel.requestDelete()

        playlists.deletePlaylist(playlistId)

        assertEquals(PlaylistDetailUiState.Gone(deletedHere = false), viewModel.uiState.value)
    }

    private fun songOf(album: Long) = song(album).copy(albumId = AlbumId(album))

    private fun uri(id: Long) = "content://media/external/audio/media/$id"
}
