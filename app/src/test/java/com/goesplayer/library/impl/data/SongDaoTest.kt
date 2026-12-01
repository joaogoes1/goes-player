package com.goesplayer.library.impl.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.goesplayer.database.AppDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SongDaoTest {

    private lateinit var database: AppDatabase
    private lateinit var songDao: SongDao

    @Before
    fun setUp() {
        database = Room
            .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        songDao = database.songDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun insert(vararg songs: MediaStoreSong) =
        songDao.applySync(planLibrarySync(songDao.getAll(), songs.toList(), mediaStoreRebuilt = false), "1")

    @Test
    fun observeAll_sortsByTitleIgnoringCase() = runBlocking {
        insert(
            mediaStoreSong(1, title = "banana"),
            mediaStoreSong(2, title = "Abacaxi"),
            mediaStoreSong(3, title = "cereja"),
        )

        assertEquals(listOf("Abacaxi", "banana", "cereja"), songDao.observeAll().first().map { it.title })
    }

    @Test
    fun applySync_storesTheMediaStoreVersion() = runBlocking {
        assertNull(songDao.getMediaStoreVersion())

        songDao.applySync(LibrarySyncPlan(emptyList(), emptyList(), emptyList()), "v2")

        assertEquals("v2", songDao.getMediaStoreVersion())
    }

    @Test
    fun applySync_insertsUpdatesAndDeletes() = runBlocking {
        insert(mediaStoreSong(10), mediaStoreSong(11, title = "Old"))
        val ids = songDao.getAll().associate { it.mediaStoreId to it.id }

        insert(mediaStoreSong(11, title = "New"), mediaStoreSong(12))

        val songs = songDao.getAll().sortedBy { it.mediaStoreId }
        assertEquals(listOf(11L, 12L), songs.map { it.mediaStoreId })
        assertEquals(ids.getValue(11), songs.first().id)
        assertEquals("New", songs.first().title)
    }

    @Test
    fun applySync_swappingMediaStoreIds_keepsThemUnique() = runBlocking {
        insert(mediaStoreSong(10, fileName = "a.mp3"), mediaStoreSong(11, fileName = "b.mp3"))
        val idsByFile = songDao.getAll().associate { it.fileName to it.id }

        val plan = planLibrarySync(
            songDao.getAll(),
            listOf(mediaStoreSong(11, fileName = "a.mp3"), mediaStoreSong(10, fileName = "b.mp3")),
            mediaStoreRebuilt = true,
        )
        songDao.applySync(plan, "2")

        val songs = songDao.getAll().associate { it.fileName to (it.id to it.mediaStoreId) }
        assertEquals(idsByFile.getValue("a.mp3") to 11L, songs.getValue("a.mp3"))
        assertEquals(idsByFile.getValue("b.mp3") to 10L, songs.getValue("b.mp3"))
    }

    @Test
    fun observeArtists_groupsByArtistId() = runBlocking {
        insert(
            mediaStoreSong(1, artist = "Zeca", artistId = 7),
            mediaStoreSong(2, artist = "Zeca", artistId = 7),
            mediaStoreSong(3, artist = "ana", artistId = 8),
        )

        assertEquals(listOf(ArtistRow(8, "ana", 1, 1), ArtistRow(7, "Zeca", 1, 2)), songDao.observeArtists().first())
    }

    @Test
    fun observeArtists_countsTheKnownAlbumsOnce() = runBlocking {
        insert(
            mediaStoreSong(1, artist = "Ana", artistId = 7, album = "A", albumId = 20),
            mediaStoreSong(2, artist = "Ana", artistId = 7, album = "A", albumId = 20),
            mediaStoreSong(3, artist = "Ana", artistId = 7, album = "A", albumId = 21),
            mediaStoreSong(4, artist = "Ana", artistId = 7, album = "<unknown>", albumId = 22),
            mediaStoreSong(5, artist = "Bia", artistId = 8, album = "A", albumId = 20),
            mediaStoreSong(6, artist = "Caê", artistId = 9, album = "<unknown>", albumId = 22),
        )

        assertEquals(
            listOf(ArtistRow(7, "Ana", 2, 4), ArtistRow(8, "Bia", 1, 1), ArtistRow(9, "Caê", 0, 1)),
            songDao.observeArtists().first(),
        )
    }

    @Test
    fun observeHasSongs_saysWhetherThereIsAnySong() = runBlocking {
        assertEquals(false, songDao.observeHasSongs().first())

        insert(mediaStoreSong(1, folderPath = null))

        assertEquals(true, songDao.observeHasSongs().first())
    }

    @Test
    fun observeAlbums_groupsByAlbumId() = runBlocking {
        insert(
            mediaStoreSong(11, album = "B", albumId = 20, artist = "Zeca"),
            mediaStoreSong(12, album = "B", albumId = 20, artist = "Zeca"),
            mediaStoreSong(13, album = "A", albumId = 21, artist = "Ana"),
        )

        assertEquals(
            listOf(AlbumRow(21, "A", "Ana", 1, 13), AlbumRow(20, "B", "Zeca", 2, 11)),
            songDao.observeAlbums().first(),
        )
    }

    @Test
    fun unknownNames_onlyWhenNoSongHasOne() = runBlocking {
        insert(
            mediaStoreSong(11, artist = "<unknown>", artistId = 3, album = "Mix", albumId = 20),
            mediaStoreSong(12, artist = "Pitty", artistId = 3, album = "Mix", albumId = 20),
            mediaStoreSong(13, artist = "<unknown>", artistId = 4, album = "<unknown>", albumId = 21),
        )

        assertEquals(listOf(ArtistRow(3, "Pitty", 1, 2), ArtistRow(4, null, 0, 1)), songDao.observeArtists().first())
        val albums = songDao.observeAlbums().first()
        assertEquals(listOf("Mix" to "Pitty", null to null), albums.map { it.title to it.artist })
    }

    @Test
    fun unknownNames_comeLast() = runBlocking {
        insert(
            mediaStoreSong(11, artist = "<unknown>", artistId = 1, album = "<unknown>", albumId = 1),
            mediaStoreSong(12, artist = "Zeca", artistId = 2, album = "Zumbi", albumId = 2),
            mediaStoreSong(13, artist = "ana", artistId = 3, album = "abertura", albumId = 3),
        )

        assertEquals(listOf("ana", "Zeca", null), songDao.observeArtists().first().map { it.name })
        assertEquals(listOf("abertura", "Zumbi", null), songDao.observeAlbums().first().map { it.title })
    }

    @Test
    fun observeAlbums_artworkComesFromTheFirstSongByTitle() = runBlocking {
        insert(
            mediaStoreSong(5, title = "Zumbi", albumId = 20),
            mediaStoreSong(9, title = "abertura", albumId = 20),
        )

        assertEquals(9L, songDao.observeAlbums().first().single().artworkMediaStoreId)
    }

    @Test
    fun observeGenres_groupsByNameWithSongsWithoutGenreLast() = runBlocking {
        insert(
            mediaStoreSong(1, genre = "Rock"),
            mediaStoreSong(2, genre = "jazz"),
            mediaStoreSong(3, genre = "Rock"),
            mediaStoreSong(4, genre = null),
            mediaStoreSong(5, genre = "<unknown>"),
        )

        assertEquals(
            listOf(GenreRow("jazz", 1), GenreRow("Rock", 2), GenreRow(null, 2)),
            songDao.observeGenres().first(),
        )
        assertEquals(listOf(4L, 5L), songDao.observeByGenre(null).first().map { it.mediaStoreId })
    }

    @Test
    fun observeGenres_keepsCaseVariantsApart() = runBlocking {
        insert(mediaStoreSong(1, genre = "rock"), mediaStoreSong(2, genre = "Rock"))

        assertEquals(listOf(GenreRow("Rock", 1), GenreRow("rock", 1)), songDao.observeGenres().first())
        assertEquals(listOf(1L), songDao.observeByGenre("rock").first().map { it.mediaStoreId })
    }

    @Test
    fun observeFolders_ignoreCaseWhenOrdering() = runBlocking {
        insert(mediaStoreSong(1, folderPath = "Music/beta"), mediaStoreSong(2, folderPath = "Music/Alpha"))

        assertEquals(listOf("Alpha", "beta"), songDao.observeFolders().first().map { it.name })
    }

    @Test
    fun observeFolders_groupsByPathAndSkipsSongsWithoutFolder() = runBlocking {
        insert(
            mediaStoreSong(1, folderPath = "Music/Teste A"),
            mediaStoreSong(2, folderPath = "Download/Teste A"),
            mediaStoreSong(3, folderPath = "Music/Teste A"),
            mediaStoreSong(4, folderPath = "Music/Samsung"),
            mediaStoreSong(5, folderPath = null),
        )

        assertEquals(
            listOf(
                FolderRow("Music/Samsung", "Samsung", 1),
                FolderRow("Download/Teste A", "Teste A", 1),
                FolderRow("Music/Teste A", "Teste A", 2),
            ),
            songDao.observeFolders().first(),
        )
    }

    @Test
    fun observeAll_emitsAgainAfterASync() = runBlocking {
        insert(mediaStoreSong(1))
        assertEquals(1, songDao.observeAll().first().size)

        insert(mediaStoreSong(1), mediaStoreSong(2))

        assertEquals(2, songDao.observeAll().first().size)
    }
}
