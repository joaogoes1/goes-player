package com.goesplayer.library.impl.ui.genres

import com.goesplayer.core.testing.MainDispatcherRule
import com.goesplayer.core.testing.collectInBackground
import com.goesplayer.library.FakeLibraryRepository
import com.goesplayer.library.FakeLibrarySynchronizer
import com.goesplayer.library.Genre
import com.goesplayer.library.LibrarySyncResult
import com.goesplayer.library.LibrarySyncStatus
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class GenresViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val library = FakeLibraryRepository()
    private val synchronizer = FakeLibrarySynchronizer()
    private fun GenresViewModel.loaded() = uiState.value as GenresUiState.Loaded

    private val viewModel by lazy { GenresViewModel(library, synchronizer) }

    @Test
    fun startsLoading_thenFollowsTheLibraryInOrder() = runTest {
        assertEquals(GenresUiState.Loading, viewModel.uiState.value)
        collectInBackground(viewModel.uiState)

        library.genres.value = listOf(Genre("jazz", 1), Genre("Rock", 2), Genre(null, 3))
        assertEquals(listOf("jazz", "Rock", null), viewModel.loaded().genres.map { it.name })
    }

    @Test
    fun withoutItems_waitsForTheSyncBeforeSayingItIsEmpty() = runTest {
        synchronizer.setStatus(LibrarySyncStatus(isSyncing = true))
        collectInBackground(viewModel.uiState)
        assertEquals(GenresUiState.Loading, viewModel.uiState.value)

        synchronizer.setStatus(LibrarySyncStatus(isSyncing = false, LibrarySyncResult.NoSongs))
        assertEquals(GenresUiState.Empty, viewModel.uiState.value)

        library.genres.value = listOf(Genre("jazz", 1))
        assertEquals(1, viewModel.loaded().genres.size)
    }

    @Test
    fun syncThatFoundSongs_waitsForThemInsteadOfSayingItIsEmpty() = runTest {
        collectInBackground(viewModel.uiState)

        synchronizer.setStatus(LibrarySyncStatus(isSyncing = false, LibrarySyncResult.SongsFound))
        assertEquals(GenresUiState.Loading, viewModel.uiState.value)

        library.genres.value = listOf(Genre("jazz", 1))
        assertEquals(1, viewModel.loaded().genres.size)
    }
}
