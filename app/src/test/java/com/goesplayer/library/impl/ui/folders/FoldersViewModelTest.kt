package com.goesplayer.library.impl.ui.folders

import com.goesplayer.core.testing.MainDispatcherRule
import com.goesplayer.core.testing.collectInBackground
import com.goesplayer.library.FakeLibraryRepository
import com.goesplayer.library.Folder
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class FoldersViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val library = FakeLibraryRepository()
    private fun FoldersViewModel.loaded() = uiState.value as FoldersUiState.Loaded

    private val viewModel by lazy { FoldersViewModel(library) }

    @Test
    fun startsLoading_thenLabelsRepeatedNamesWithTheirPath() = runTest {
        assertEquals(FoldersUiState.Loading, viewModel.uiState.value)
        collectInBackground(viewModel.uiState)

        library.folders.value = listOf(
            Folder("Music/Samsung", "Samsung", 1),
            Folder("Download/Teste A", "Teste A", 1),
            Folder("Music/Teste A", "Teste A", 2),
            Folder("Music/Teste B", "Teste B", 1),
        )
        assertEquals(
            listOf(
                FolderItem("Music/Samsung", "Samsung"),
                FolderItem("Download/Teste A", "Download/Teste A"),
                FolderItem("Music/Teste A", "Music/Teste A"),
                FolderItem("Music/Teste B", "Teste B"),
            ),
            viewModel.loaded().folders,
        )
    }
}
