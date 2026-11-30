package com.goesplayer.library.impl.ui.genres

import com.goesplayer.core.testing.MainDispatcherRule
import com.goesplayer.core.testing.collectInBackground
import com.goesplayer.library.FakeLibraryRepository
import com.goesplayer.library.Genre
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class GenresViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val library = FakeLibraryRepository()
    private fun GenresViewModel.loaded() = uiState.value as GenresUiState.Loaded

    private val viewModel by lazy { GenresViewModel(library) }

    @Test
    fun startsLoading_thenFollowsTheLibraryInOrder() = runTest {
        assertEquals(GenresUiState.Loading, viewModel.uiState.value)
        collectInBackground(viewModel.uiState)

        library.genres.value = listOf(Genre("jazz", 1), Genre("Rock", 2), Genre(null, 3))
        assertEquals(listOf("jazz", "Rock", null), viewModel.loaded().genres.map { it.name })
    }
}
