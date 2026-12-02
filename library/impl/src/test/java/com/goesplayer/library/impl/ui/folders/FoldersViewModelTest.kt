package com.goesplayer.library.impl.ui.folders

import com.goesplayer.core.testing.MainDispatcherRule
import com.goesplayer.core.testing.collectInBackground
import com.goesplayer.library.FakeLibraryRepository
import com.goesplayer.library.FakeLibrarySynchronizer
import com.goesplayer.library.Folder
import com.goesplayer.library.LibraryRepository
import com.goesplayer.library.LibrarySyncResult
import com.goesplayer.library.LibrarySyncStatus
import com.goesplayer.library.song
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FoldersViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val library = FakeLibraryRepository()
    private val synchronizer = FakeLibrarySynchronizer()
    private fun FoldersViewModel.loaded() = uiState.value as FoldersUiState.Loaded

    private val viewModel by lazy { FoldersViewModel(library, synchronizer) }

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
                FolderItem("Music/Samsung", "Samsung", 1),
                FolderItem("Download/Teste A", "Download/Teste A", 1),
                FolderItem("Music/Teste A", "Music/Teste A", 2),
                FolderItem("Music/Teste B", "Teste B", 1),
            ),
            viewModel.loaded().folders,
        )
    }

    @Test
    fun withoutItems_waitsForTheSyncBeforeSayingItIsEmpty() = runTest {
        synchronizer.setStatus(LibrarySyncStatus(isSyncing = true))
        collectInBackground(viewModel.uiState)
        assertEquals(FoldersUiState.Loading, viewModel.uiState.value)

        synchronizer.setStatus(LibrarySyncStatus(isSyncing = false, LibrarySyncResult.NoSongs))
        assertEquals(FoldersUiState.Empty, viewModel.uiState.value)

        library.folders.value = listOf(Folder("Music", "Music", 1))
        assertEquals(1, viewModel.loaded().folders.size)
    }

    @Test
    fun syncThatFoundSongs_waitsForThemInsteadOfSayingItIsEmpty() = runTest {
        collectInBackground(viewModel.uiState)

        synchronizer.setStatus(LibrarySyncStatus(isSyncing = false, LibrarySyncResult.SongsFound))
        assertEquals(FoldersUiState.Loading, viewModel.uiState.value)

        library.folders.value = listOf(Folder("Music", "Music", 1))
        assertEquals(1, viewModel.loaded().folders.size)
    }

    @Test
    fun songsWithoutAFolder_areNotWaitedForAsFolders() = runTest {
        library.songs.value = listOf(song(1, folderPath = null))
        collectInBackground(viewModel.uiState)

        assertEquals(FoldersUiState.Empty, viewModel.uiState.value)
    }

    @Test
    fun songsThatLeave_keepTheFoldersEmptyUntilTheSyncEnds() = runTest {
        synchronizer.setStatus(LibrarySyncStatus(isSyncing = true, LibrarySyncResult.SongsFound))
        library.songs.value = listOf(song(1, folderPath = null))
        val states = mutableListOf<FoldersUiState>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.toList(states) }

        library.songs.value = emptyList()
        synchronizer.setStatus(LibrarySyncStatus(isSyncing = false, LibrarySyncResult.NoSongs))

        assertEquals(listOf(FoldersUiState.Loading, FoldersUiState.Empty), states)
    }

    @Test
    fun firstSync_showsTheFoldersWithoutPassingThroughEmpty() = runTest {
        val states = mutableListOf<FoldersUiState>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.toList(states) }

        library.folders.value = listOf(Folder("Music", "Music", 1))
        library.songs.value = listOf(song(1))
        synchronizer.setStatus(LibrarySyncStatus(isSyncing = false, LibrarySyncResult.SongsFound))

        assertEquals(
            listOf(FoldersUiState.Loading, FoldersUiState.Loaded(listOf(FolderItem("Music", "Music", 1)))),
            states,
        )
    }

    @Test
    fun songsThatArriveBeforeTheirFolders_makeTheFoldersBeReadAgain() = runTest {
        val staleFolders = MutableStateFlow(emptyList<Folder>())
        var reads = 0
        val racing = object : LibraryRepository by library {
            override fun observeFolders(): Flow<List<Folder>> = if (reads++ == 0) staleFolders else library.folders
        }
        val states = mutableListOf<FoldersUiState>()
        val viewModel = FoldersViewModel(racing, synchronizer)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.toList(states) }

        library.folders.value = listOf(Folder("Music", "Music", 1))
        library.songs.value = listOf(song(1))

        assertEquals(
            listOf(FoldersUiState.Loading, FoldersUiState.Loaded(listOf(FolderItem("Music", "Music", 1)))),
            states,
        )
    }
}
