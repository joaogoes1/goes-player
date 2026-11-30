package com.goesplayer.library.impl.ui.artists

import com.goesplayer.core.testing.MainDispatcherRule
import com.goesplayer.core.testing.collectInBackground
import com.goesplayer.library.Artist
import com.goesplayer.library.ArtistId
import com.goesplayer.library.FakeLibraryRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ArtistsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val library = FakeLibraryRepository()
    private fun ArtistsViewModel.loaded() = uiState.value as ArtistsUiState.Loaded

    private val viewModel by lazy { ArtistsViewModel(library) }

    @Test
    fun startsLoading_thenFollowsTheLibrary() = runTest {
        assertEquals(ArtistsUiState.Loading, viewModel.uiState.value)
        collectInBackground(viewModel.uiState)

        library.artists.value = listOf(Artist(ArtistId(1), "Pitty", 3))
        assertEquals(listOf(Artist(ArtistId(1), "Pitty", 3)), viewModel.loaded().artists)
    }

    @Test
    fun unknownArtist_isHidden() = runTest {
        collectInBackground(viewModel.uiState)

        library.artists.value = listOf(Artist(ArtistId(1), "<unknown>", 2), Artist(ArtistId(2), "Pitty", 3))

        assertEquals(listOf("Pitty"), viewModel.loaded().artists.map { it.name })
    }

    @Test
    fun keepsTheLibraryOrder() = runTest {
        collectInBackground(viewModel.uiState)

        library.artists.value = listOf(Artist(ArtistId(2), "ana", 1), Artist(ArtistId(1), "Zeca", 1))

        assertEquals(listOf(ArtistId(2), ArtistId(1)), viewModel.loaded().artists.map { it.id })
    }
}
