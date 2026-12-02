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
import com.goesplayer.playback.CurrentSong
import com.goesplayer.playback.FakePlaybackController
import com.goesplayer.playback.FakePlaybackController.PlayCall
import com.goesplayer.playback.NowPlaying
import com.goesplayer.playback.PlayerState
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

        assertEquals(CollectionHeader.Artist("Pitty"), viewModel.loaded().header)
        assertEquals(songIds(1, 2), viewModel.loaded().songs.map { it.id })
    }

    @Test
    fun album_showsItsTitleItsArtistAndTheCoverOfTheFirstSong() = runTest {
        val viewModel = viewModel(SongCollection.ByAlbum(AlbumId(2)))

        assertEquals(
            CollectionHeader.Album(
                title = "Outro Álbum",
                artist = AlbumArtist(ArtistId(2), "Outro"),
                artworkUri = library.songs.value.last().uri,
            ),
            viewModel.loaded().header,
        )
    }

    @Test
    fun albumArtist_isTheSmallestNameWithItsOwnId() = runTest {
        library.songs.value = listOf(
            song(5, artist = null).copy(albumId = AlbumId(9), artistId = ArtistId(5)),
            song(6, artist = "Pitty").copy(albumId = AlbumId(9), artistId = ArtistId(6)),
            song(7, artist = "Marina").copy(albumId = AlbumId(9), artistId = ArtistId(7)),
        )

        val header = viewModel(SongCollection.ByAlbum(AlbumId(9))).loaded().header as CollectionHeader.Album

        assertEquals(AlbumArtist(ArtistId(7), "Marina"), header.artist)
        assertEquals(library.songs.value.first().uri, header.artworkUri)
    }

    @Test
    fun albumWithoutArtists_hasNone() = runTest {
        library.songs.value = listOf(song(5, artist = null).copy(albumId = AlbumId(9)))

        val header = viewModel(SongCollection.ByAlbum(AlbumId(9))).loaded().header as CollectionHeader.Album

        assertNull(header.artist)
    }

    @Test
    fun genre_showsItsName() = runTest {
        val viewModel = viewModel(SongCollection.ByGenre("Pop"))

        assertEquals(CollectionHeader.Genre("Pop"), viewModel.loaded().header)
        assertEquals(songIds(3), viewModel.loaded().songs.map { it.id })
    }

    @Test
    fun folderWithARepeatedName_showsTheNameThatTellsItApart() = runTest {
        val viewModel = viewModel(SongCollection.ByFolder("Music/Teste A"))

        assertEquals(CollectionHeader.Folder("Music/Teste A"), viewModel.loaded().header)
        assertEquals(songIds(1, 2), viewModel.loaded().songs.map { it.id })
    }

    @Test
    fun folderWithAUniqueName_showsItsName() = runTest {
        library.folders.value = listOf(Folder("Music/Samsung", "Samsung", 1))
        library.songs.value = listOf(song(4, folderPath = "Music/Samsung"))

        val header = viewModel(SongCollection.ByFolder("Music/Samsung")).loaded().header

        assertEquals(CollectionHeader.Folder("Samsung"), header)
    }

    @Test
    fun folderNotYetGrouped_usesTheSongFolderName() = runTest {
        library.folders.value = emptyList()

        val header = viewModel(SongCollection.ByFolder("Download/Teste A")).loaded().header

        assertEquals(CollectionHeader.Folder("Teste A"), header)
    }

    @Test
    fun folderWithoutAName_usesThePath() = runTest {
        library.folders.value = emptyList()
        library.songs.value = listOf(song(5, folderPath = "Music").copy(folderName = null))

        val header = viewModel(SongCollection.ByFolder("Music")).loaded().header

        assertEquals(CollectionHeader.Folder("Music"), header)
    }

    @Test
    fun artistWithoutAName_isUnknown() = runTest {
        library.songs.value = listOf(song(5, artist = null).copy(artistId = ArtistId(9)))

        assertEquals(CollectionHeader.Artist(null), viewModel(SongCollection.ByArtist(ArtistId(9))).loaded().header)
    }

    @Test
    fun artistTitle_usesTheSmallestNameEvenIfTheFirstSongHasNone() = runTest {
        library.songs.value = listOf(
            song(5, title = "A", artist = null).copy(artistId = ArtistId(9)),
            song(6, title = "B", artist = "Pitty").copy(artistId = ArtistId(9)),
            song(7, title = "C", artist = "PITTY").copy(artistId = ArtistId(9)),
        )

        val header = viewModel(SongCollection.ByArtist(ArtistId(9))).loaded().header

        assertEquals(CollectionHeader.Artist("PITTY"), header)
    }

    @Test
    fun songsWithoutGenre_areTheUnknownGenre() = runTest {
        library.songs.value = listOf(song(5, genre = null), song(6, genre = "Rock"))

        val viewModel = viewModel(SongCollection.ByGenre(null))

        assertEquals(CollectionHeader.Genre(null), viewModel.loaded().header)
        assertEquals(songIds(5), viewModel.loaded().songs.map { it.id })
    }

    @Test
    fun genreAndFolderNamedNull_openThemselves() = runTest {
        library.songs.value = listOf(song(5, genre = "null", folderPath = "null"), song(6, genre = null))
        library.folders.value = listOf(Folder("null", "null", 1))

        val genre = viewModel(SongCollection.ByGenre("null"))
        val folder = viewModel(SongCollection.ByFolder("null"))

        assertEquals(CollectionHeader.Genre("null"), genre.loaded().header)
        assertEquals(songIds(5), genre.loaded().songs.map { it.id })
        assertEquals(songIds(5), folder.loaded().songs.map { it.id })
    }

    @Test
    fun emptyGenreName_isNotTheUnknownGenre() = runTest {
        library.songs.value = listOf(song(5, genre = ""), song(6, genre = null))

        val viewModel = viewModel(SongCollection.ByGenre(""))

        assertEquals(songIds(5), viewModel.loaded().songs.map { it.id })
    }

    @Test
    fun albumWithoutATitle_isUnknown() = runTest {
        library.songs.value = listOf(song(5, album = null).copy(albumId = AlbumId(9)))

        val header = viewModel(SongCollection.ByAlbum(AlbumId(9))).loaded().header as CollectionHeader.Album

        assertNull(header.title)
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

    @Test
    fun playingAnUnknownSong_doesNothing() = runTest {
        val viewModel = viewModel(SongCollection.ByArtist(ArtistId(1)))

        viewModel.play(SongId(3))

        assertEquals(emptyList<PlayCall>(), controller.playCalls)
    }

    @Test
    fun playAll_startsTheCollectionAtTheFirstSong() = runTest {
        val viewModel = viewModel(SongCollection.ByArtist(ArtistId(1)))

        viewModel.playAll()

        assertEquals(listOf(PlayCall(songIds(1, 2), 0)), controller.playCalls)
    }

    @Test
    fun playShuffled_passesOnlyTheCollection() = runTest {
        val viewModel = viewModel(SongCollection.ByArtist(ArtistId(1)))

        viewModel.playShuffled()

        assertEquals(listOf(songIds(1, 2)), controller.playShuffledCalls)
    }

    @Test
    fun playAll_withoutSongs_doesNothing() = runTest {
        val viewModel = viewModel(SongCollection.ByArtist(ArtistId(99)))

        viewModel.playAll()

        assertEquals(emptyList<PlayCall>(), controller.playCalls)
    }

    @Test
    fun totalDuration_addsTheKnownOnes() = runTest {
        library.songs.value = listOf(
            song(5, durationMs = 222_000),
            song(6, durationMs = -1),
            song(7, durationMs = 197_000),
        )

        assertEquals(419_000L, viewModel(SongCollection.ByArtist(ArtistId(1))).loaded().totalDurationMs)
    }

    @Test
    fun currentSong_followsThePlayer() = runTest {
        val viewModel = viewModel(SongCollection.ByArtist(ArtistId(1)))
        assertNull(viewModel.loaded().currentSong)

        controller.setState(
            PlayerState(isPlaying = true, nowPlaying = NowPlaying(SongId(2), "Song 2", "Pitty", null)),
        )

        assertEquals(CurrentSong(SongId(2), isPlaying = true), viewModel.loaded().currentSong)
    }

    @Test
    fun options_followTheSongUntilDismissed() = runTest {
        val viewModel = viewModel(SongCollection.ByGenre("Rock"))
        assertNull(viewModel.loaded().options)

        viewModel.openOptions(SongId(2))
        assertEquals(SongId(2), viewModel.loaded().options?.song?.id)

        library.songs.value = library.songs.value.map { it.copy(title = "${it.title} renamed") }
        assertEquals("Song 2 renamed", viewModel.loaded().options?.song?.title)

        viewModel.dismissOptions()
        assertNull(viewModel.loaded().options)
    }

    @Test
    fun options_ofASongThatLeftTheCollection_close() = runTest {
        val viewModel = viewModel(SongCollection.ByArtist(ArtistId(1)))
        viewModel.openOptions(SongId(2))

        val songs = library.songs.value
        library.songs.value = songs.filter { it.id != SongId(2) }
        assertNull(viewModel.loaded().options)

        library.songs.value = songs
        assertNull(viewModel.loaded().options)
    }

    @Test
    fun options_ofACollectionThatBecameEmpty_doNotReopen() = runTest {
        val viewModel = viewModel(SongCollection.ByArtist(ArtistId(1)))
        viewModel.openOptions(SongId(2))

        val songs = library.songs.value
        library.songs.value = emptyList()
        library.songs.value = songs

        assertNull(viewModel.loaded().options)
    }

    @Test
    fun options_doNotOpenTheCollectionAlreadyOpen() = runTest {
        val expected = mapOf(
            SongCollection.ByArtist(ArtistId(1)) to (true to false),
            SongCollection.ByAlbum(AlbumId(1)) to (false to true),
            SongCollection.ByGenre("Rock") to (true to true),
            SongCollection.ByFolder("Music/Teste A") to (true to true),
        )

        assertEquals(expected, expected.keys.associateWith { optionsOf(SongId(1), it) })
    }

    @Test
    fun options_doNotOpenAnUnknownAlbumOrArtist() = runTest {
        library.songs.value = listOf(song(5, artist = null), song(6, album = null))

        assertEquals(true to false, optionsOf(SongId(5), SongCollection.ByGenre("Rock")))
        assertEquals(false to true, optionsOf(SongId(6), SongCollection.ByGenre("Rock")))
    }

    private fun TestScope.optionsOf(songId: SongId, collection: SongCollection): Pair<Boolean, Boolean>? {
        val viewModel = viewModel(collection)
        viewModel.openOptions(songId)
        return viewModel.loaded().options?.let { it.canOpenAlbum to it.canOpenArtist }
    }
}
