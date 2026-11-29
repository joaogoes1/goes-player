package com.goesplayer.library.impl.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.goesplayer.core.database.playlists.PlaylistEntity
import com.goesplayer.core.database.playlists.PlaylistSongCrossRef
import com.goesplayer.database.AppDatabase
import com.goesplayer.playlists.impl.data.PlaylistDao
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
    private lateinit var playlistDao: PlaylistDao

    @Before
    fun setUp() {
        database = Room
            .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        songDao = database.songDao()
        playlistDao = database.playlistDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun insert(vararg songs: MediaStoreSong) =
        songDao.applySync(planLibrarySync(songDao.getAll(), songs.toList(), mediaStoreRebuilt = false), "1")

    @Test
    fun observeAll_sortsByTitleIgnoringCase() = runBlocking {
        insert(mediaStoreSong(1, title = "banana"), mediaStoreSong(2, title = "Abacaxi"), mediaStoreSong(3, title = "cereja"))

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
    fun applySync_updateKeepsTheSongInPlaylists() = runBlocking {
        insert(mediaStoreSong(1, title = "Old title"))
        val songId = songDao.getAll().single().id
        playlistDao.insert(PlaylistEntity(name = "Favoritas"))
        val playlistId = playlistDao.getAll().single().playlistId
        playlistDao.insertMusic(PlaylistSongCrossRef(playlistId = playlistId, musicId = songId))

        insert(mediaStoreSong(1, title = "New title"))

        assertEquals(listOf("New title"), playlistDao.getPlaylistWithSongs(playlistId).musics.map { it.title })
    }

    @Test
    fun observeArtists_groupsByArtistId() = runBlocking {
        insert(
            mediaStoreSong(1, artist = "Zeca", artistId = 7),
            mediaStoreSong(2, artist = "Zeca", artistId = 7),
            mediaStoreSong(3, artist = "ana", artistId = 8),
        )

        assertEquals(listOf(ArtistRow(8, "ana", 1), ArtistRow(7, "Zeca", 2)), songDao.observeArtists().first())
    }

    @Test
    fun observeAlbums_groupsByAlbumId() = runBlocking {
        insert(
            mediaStoreSong(1, album = "B", albumId = 20, artist = "Zeca"),
            mediaStoreSong(2, album = "B", albumId = 20, artist = "Zeca"),
            mediaStoreSong(3, album = "A", albumId = 21, artist = "Ana"),
        )

        assertEquals(listOf(AlbumRow(21, "A", "Ana", 1), AlbumRow(20, "B", "Zeca", 2)), songDao.observeAlbums().first())
    }

    @Test
    fun observeGenres_groupsByNameAndSkipsSongsWithoutGenre() = runBlocking {
        insert(mediaStoreSong(1, genre = "Rock"), mediaStoreSong(2, genre = "jazz"), mediaStoreSong(3, genre = "Rock"), mediaStoreSong(4, genre = null))

        assertEquals(listOf(GenreRow("jazz", 1), GenreRow("Rock", 2)), songDao.observeGenres().first())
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
