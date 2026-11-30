package com.goesplayer.library.impl.ui.collection

import androidx.lifecycle.SavedStateHandle
import androidx.navigation.testing.invoke
import com.goesplayer.core.testing.MainDispatcherRule
import com.goesplayer.core.testing.collectInBackground
import com.goesplayer.library.AlbumId
import com.goesplayer.library.ArtistId
import com.goesplayer.library.FakeLibraryRepository
import com.goesplayer.library.Folder
import com.goesplayer.library.SongCollection
import com.goesplayer.library.SongId
import com.goesplayer.library.song
import com.goesplayer.library.songIds
import com.goesplayer.library.toRoute
import com.goesplayer.playback.FakePlaybackController
import com.goesplayer.playback.FakePlaybackController.PlayCall
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CollectionViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val library = FakeLibraryRepository().apply {
        songs.value = listOf(
            song(1, artist = "Pitty", album = "Admirável Chip Novo", folderPath = "Music/Teste A"),
            song(2, artist = "Pitty", album = "Admirável Chip Novo", folderPath = "Music/Teste A"),
            song(3, artist = "Outro", album = "Outro Álbum", genre = "Pop", folderPath = "Download/Teste A")
                .copy(artistId = ArtistId(2), albumId = AlbumId(2)),
        )
        folders.value = listOf(
            Folder("Download/Teste A", "Teste A", 1),
            Folder("Music/Teste A", "Teste A", 2),
        )
    }
    private val controller = FakePlaybackController()

    private fun TestScope.viewModel(collection: SongCollection): CollectionViewModel {
        val viewModel = CollectionViewModel(SavedStateHandle(route = collection.toRoute()), library, controller)
        collectInBackground(viewModel.uiState)
        return viewModel
    }

    private fun CollectionViewModel.loaded() = uiState.value as CollectionUiState.Loaded

    @Test
    fun artist_showsItsNameAndSongs() = runTest {
        val viewModel = viewModel(SongCollection.ByArtist(ArtistId(1)))

        assertEquals("Pitty", viewModel.loaded().title)
        assertEquals(songIds(1, 2), viewModel.loaded().songs.map { it.id })
    }

    @Test
    fun album_showsItsTitle() = runTest {
        assertEquals("Outro Álbum", viewModel(SongCollection.ByAlbum(AlbumId(2))).loaded().title)
    }

    @Test
    fun genre_showsItsName() = runTest {
        val viewModel = viewModel(SongCollection.ByGenre("Pop"))

        assertEquals("Pop", viewModel.loaded().title)
        assertEquals(songIds(3), viewModel.loaded().songs.map { it.id })
    }

    @Test
    fun folderWithARepeatedName_showsTheNameThatTellsItApart() = runTest {
        val viewModel = viewModel(SongCollection.ByFolder("Music/Teste A"))

        assertEquals("Music/Teste A", viewModel.loaded().title)
        assertEquals(songIds(1, 2), viewModel.loaded().songs.map { it.id })
    }

    @Test
    fun folderWithAUniqueName_showsItsName() = runTest {
        library.folders.value = listOf(Folder("Music/Samsung", "Samsung", 1))
        library.songs.value = listOf(song(4, folderPath = "Music/Samsung"))

        assertEquals("Samsung", viewModel(SongCollection.ByFolder("Music/Samsung")).loaded().title)
    }

    @Test
    fun folderNotYetGrouped_usesTheSongFolderName() = runTest {
        library.folders.value = emptyList()

        assertEquals("Teste A", viewModel(SongCollection.ByFolder("Download/Teste A")).loaded().title)
    }

    @Test
    fun collectionWithoutSongs_isGone() = runTest {
        val viewModel = viewModel(SongCollection.ByArtist(ArtistId(1)))

        library.songs.value = library.songs.value.filter { it.artistId != ArtistId(1) }

        assertEquals(CollectionUiState.Gone, viewModel.uiState.value)
    }

    @Test
    fun play_startsTheCollectionAtTheClickedSong() = runTest {
        val viewModel = viewModel(SongCollection.ByArtist(ArtistId(1)))

        viewModel.play(SongId(2))

        assertEquals(listOf(PlayCall(songIds(1, 2), 1)), controller.playCalls)
    }
}
