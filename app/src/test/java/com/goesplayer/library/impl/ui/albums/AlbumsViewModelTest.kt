package com.goesplayer.library.impl.ui.albums

import com.goesplayer.core.testing.MainDispatcherRule
import com.goesplayer.core.testing.collectInBackground
import com.goesplayer.library.Album
import com.goesplayer.library.AlbumId
import com.goesplayer.library.FakeLibraryRepository
import com.goesplayer.library.FakeLibrarySynchronizer
import com.goesplayer.library.LibrarySyncResult
import com.goesplayer.library.LibrarySyncStatus
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AlbumsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val library = FakeLibraryRepository()
    private val synchronizer = FakeLibrarySynchronizer()
    private fun AlbumsViewModel.loaded() = uiState.value as AlbumsUiState.Loaded

    private val viewModel by lazy { AlbumsViewModel(library, synchronizer) }

    private fun album(id: Long, title: String?, artist: String? = "Pitty") =
        Album(AlbumId(id), title, artist, 1, "content://media/external/audio/media/$id")

    @Test
    fun startsLoading_thenFollowsTheLibraryInOrder() = runTest {
        assertEquals(AlbumsUiState.Loading, viewModel.uiState.value)
        collectInBackground(viewModel.uiState)

        library.albums.value = listOf(album(2, "Admirável Chip Novo"), album(1, "Anacrônico"))
        assertEquals(listOf(AlbumId(2), AlbumId(1)), viewModel.loaded().albums.map { it.id })
    }

    @Test
    fun unknownAlbumsAndArtists_areShown() = runTest {
        collectInBackground(viewModel.uiState)

        library.albums.value = listOf(album(1, "Gravação", artist = null), album(2, null, artist = null))

        assertEquals(listOf("Gravação", null), viewModel.loaded().albums.map { it.title })
    }

    @Test
    fun withoutItems_waitsForTheSyncBeforeSayingItIsEmpty() = runTest {
        synchronizer.setStatus(LibrarySyncStatus(isSyncing = true))
        collectInBackground(viewModel.uiState)
        assertEquals(AlbumsUiState.Loading, viewModel.uiState.value)

        synchronizer.setStatus(LibrarySyncStatus(isSyncing = false, LibrarySyncResult.NoSongs))
        assertEquals(AlbumsUiState.Empty, viewModel.uiState.value)

        library.albums.value = listOf(album(1, "Anacrônico"))
        assertEquals(1, viewModel.loaded().albums.size)
    }

    @Test
    fun syncThatFoundSongs_waitsForThemInsteadOfSayingItIsEmpty() = runTest {
        collectInBackground(viewModel.uiState)

        synchronizer.setStatus(LibrarySyncStatus(isSyncing = false, LibrarySyncResult.SongsFound))
        assertEquals(AlbumsUiState.Loading, viewModel.uiState.value)

        library.albums.value = listOf(album(1, "Anacrônico"))
        assertEquals(1, viewModel.loaded().albums.size)
    }
}
