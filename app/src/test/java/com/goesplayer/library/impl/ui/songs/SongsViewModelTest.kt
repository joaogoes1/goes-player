package com.goesplayer.library.impl.ui.songs

import com.goesplayer.core.testing.MainDispatcherRule
import com.goesplayer.core.testing.collectInBackground
import com.goesplayer.library.FakeLibraryRepository
import com.goesplayer.library.FakeLibrarySynchronizer
import com.goesplayer.library.LibrarySyncResult
import com.goesplayer.library.LibrarySyncStatus
import com.goesplayer.library.SongId
import com.goesplayer.library.song
import com.goesplayer.library.songIds
import com.goesplayer.playback.CurrentSong
import com.goesplayer.playback.FakePlaybackController
import com.goesplayer.playback.FakePlaybackController.PlayCall
import com.goesplayer.playback.NowPlaying
import com.goesplayer.playback.PlayerState
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class SongsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val library = FakeLibraryRepository().apply { songs.value = listOf(song(3), song(1), song(2)) }
    private val synchronizer = FakeLibrarySynchronizer()
    private val controller = FakePlaybackController()
    private fun SongsViewModel.loaded() = uiState.value as SongsUiState.Loaded

    private val viewModel by lazy { SongsViewModel(library, synchronizer, controller) }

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

        library.songs.value = listOf(song(1), song(2))
        assertNull(viewModel.loaded().optionsSong)
    }

    @Test
    fun options_doNotReopenAfterTheLibraryWasEmpty() = runTest {
        collectInBackground(viewModel.uiState)
        viewModel.openOptions(SongId(2))

        library.songs.value = emptyList()
        library.songs.value = listOf(song(2))

        assertNull(viewModel.loaded().optionsSong)
    }

    @Test
    fun playShuffled_playsTheWholeLibrary() = runTest {
        collectInBackground(viewModel.uiState)

        viewModel.playShuffled()

        assertEquals(listOf(songIds(3, 1, 2)), controller.playShuffledCalls)
        assertEquals(emptyList<PlayCall>(), controller.playCalls)
    }

    @Test
    fun playShuffled_beforeTheSongsLoad_doesNothing() = runTest {
        viewModel.playShuffled()

        assertEquals(emptyList<List<SongId>>(), controller.playShuffledCalls)
        assertFalse(controller.state.value.shuffleEnabled)
    }

    @Test
    fun currentSong_followsThePlayback() = runTest {
        collectInBackground(viewModel.uiState)
        assertNull(viewModel.loaded().currentSong)

        controller.setState(playing(SongId(1)))
        assertEquals(CurrentSong(SongId(1), isPlaying = true), viewModel.loaded().currentSong)

        controller.togglePlayPause()
        assertEquals(CurrentSong(SongId(1), isPlaying = false), viewModel.loaded().currentSong)

        controller.setState(playing(SongId(2)))
        assertEquals(CurrentSong(SongId(2), isPlaying = true), viewModel.loaded().currentSong)

        controller.setState(PlayerState())
        assertNull(viewModel.loaded().currentSong)
    }

    @Test
    fun withoutSongs_waitsForTheSyncBeforeSayingItIsEmpty() = runTest {
        library.songs.value = emptyList()
        collectInBackground(viewModel.uiState)
        assertEquals(SongsUiState.Loading, viewModel.uiState.value)

        synchronizer.setStatus(LibrarySyncStatus(isSyncing = true))
        assertEquals(SongsUiState.Loading, viewModel.uiState.value)

        synchronizer.setStatus(LibrarySyncStatus(isSyncing = false, LibrarySyncResult.NoSongs))
        assertEquals(SongsUiState.Empty(isSyncing = false), viewModel.uiState.value)
    }

    @Test
    fun unavailableMediaStore_withoutSongs_isEmpty() = runTest {
        library.songs.value = emptyList()
        synchronizer.setStatus(LibrarySyncStatus(isSyncing = false, LibrarySyncResult.Unavailable))
        collectInBackground(viewModel.uiState)

        assertEquals(SongsUiState.Empty(isSyncing = false), viewModel.uiState.value)
    }

    @Test
    fun firstSyncThatFoundSongs_waitsForThemInsteadOfSayingItIsEmpty() = runTest {
        library.songs.value = emptyList()
        synchronizer.setStatus(LibrarySyncStatus(isSyncing = true))
        collectInBackground(viewModel.uiState)

        synchronizer.setStatus(LibrarySyncStatus(isSyncing = false, LibrarySyncResult.SongsFound))
        assertEquals(SongsUiState.Loading, viewModel.uiState.value)

        library.songs.value = listOf(song(1))
        assertEquals(songIds(1), viewModel.loaded().songs.map { it.id })
    }

    @Test
    fun searchingAgain_staysEmptyUntilTheSongsArrive() = runTest {
        library.songs.value = emptyList()
        synchronizer.setStatus(LibrarySyncStatus(isSyncing = false, LibrarySyncResult.NoSongs))
        collectInBackground(viewModel.uiState)

        viewModel.requestSync()
        assertEquals(SongsUiState.Empty(isSyncing = true), viewModel.uiState.value)

        synchronizer.setStatus(LibrarySyncStatus(isSyncing = false, LibrarySyncResult.SongsFound))
        assertEquals(SongsUiState.Empty(isSyncing = true), viewModel.uiState.value)

        controller.setState(playing(SongId(1)))
        assertEquals(SongsUiState.Empty(isSyncing = true), viewModel.uiState.value)

        library.songs.value = listOf(song(1))
        assertEquals(songIds(1), viewModel.loaded().songs.map { it.id })
    }

    @Test
    fun searchingAgain_withoutFinding_offersToSearchAgain() = runTest {
        library.songs.value = emptyList()
        synchronizer.setStatus(LibrarySyncStatus(isSyncing = false, LibrarySyncResult.NoSongs))
        collectInBackground(viewModel.uiState)

        viewModel.requestSync()
        synchronizer.setStatus(LibrarySyncStatus(isSyncing = false, LibrarySyncResult.Unavailable))

        assertEquals(SongsUiState.Empty(isSyncing = false), viewModel.uiState.value)
    }

    @Test
    fun syncingWithSongs_keepsTheList() = runTest {
        synchronizer.setStatus(LibrarySyncStatus(isSyncing = true, LibrarySyncResult.Unavailable))
        collectInBackground(viewModel.uiState)

        assertEquals(songIds(3, 1, 2), viewModel.loaded().songs.map { it.id })
    }

    private fun playing(id: SongId) = PlayerState(NowPlaying(id, "Song", "Artist", null), isPlaying = true)
}
