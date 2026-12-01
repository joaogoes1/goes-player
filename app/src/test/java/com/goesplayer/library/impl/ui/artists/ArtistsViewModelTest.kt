package com.goesplayer.library.impl.ui.artists

import com.goesplayer.core.testing.MainDispatcherRule
import com.goesplayer.core.testing.collectInBackground
import com.goesplayer.library.Artist
import com.goesplayer.library.ArtistId
import com.goesplayer.library.FakeLibraryRepository
import com.goesplayer.library.FakeLibrarySynchronizer
import com.goesplayer.library.LibrarySyncResult
import com.goesplayer.library.LibrarySyncStatus
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ArtistsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val library = FakeLibraryRepository()
    private val synchronizer = FakeLibrarySynchronizer()
    private fun ArtistsViewModel.loaded() = uiState.value as ArtistsUiState.Loaded

    private val viewModel by lazy { ArtistsViewModel(library, synchronizer) }

    @Test
    fun startsLoading_thenFollowsTheLibrary() = runTest {
        assertEquals(ArtistsUiState.Loading, viewModel.uiState.value)
        collectInBackground(viewModel.uiState)

        library.artists.value = listOf(Artist(ArtistId(1), "Pitty", 1, 3))
        assertEquals(listOf(Artist(ArtistId(1), "Pitty", 1, 3)), viewModel.loaded().artists)
    }

    @Test
    fun unknownArtist_isShown() = runTest {
        collectInBackground(viewModel.uiState)

        library.artists.value = listOf(Artist(ArtistId(1), null, 1, 2), Artist(ArtistId(2), "Pitty", 1, 3))

        assertEquals(listOf(null, "Pitty"), viewModel.loaded().artists.map { it.name })
    }

    @Test
    fun keepsTheLibraryOrder() = runTest {
        collectInBackground(viewModel.uiState)

        library.artists.value = listOf(Artist(ArtistId(2), "ana", 1, 1), Artist(ArtistId(1), "Zeca", 1, 1))

        assertEquals(listOf(ArtistId(2), ArtistId(1)), viewModel.loaded().artists.map { it.id })
    }

    @Test
    fun withoutItems_waitsForTheSyncBeforeSayingItIsEmpty() = runTest {
        synchronizer.setStatus(LibrarySyncStatus(isSyncing = true))
        collectInBackground(viewModel.uiState)
        assertEquals(ArtistsUiState.Loading, viewModel.uiState.value)

        synchronizer.setStatus(LibrarySyncStatus(isSyncing = false, LibrarySyncResult.NoSongs))
        assertEquals(ArtistsUiState.Empty, viewModel.uiState.value)

        library.artists.value = listOf(Artist(ArtistId(1), "Pitty", 1, 3))
        assertEquals(1, viewModel.loaded().artists.size)
    }

    @Test
    fun syncThatFoundSongs_waitsForThemInsteadOfSayingItIsEmpty() = runTest {
        collectInBackground(viewModel.uiState)

        synchronizer.setStatus(LibrarySyncStatus(isSyncing = false, LibrarySyncResult.SongsFound))
        assertEquals(ArtistsUiState.Loading, viewModel.uiState.value)

        library.artists.value = listOf(Artist(ArtistId(1), "Pitty", 1, 3))
        assertEquals(1, viewModel.loaded().artists.size)
    }
}
