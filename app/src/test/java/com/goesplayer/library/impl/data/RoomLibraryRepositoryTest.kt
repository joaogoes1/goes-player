package com.goesplayer.library.impl.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.goesplayer.database.AppDatabase
import com.goesplayer.library.Album
import com.goesplayer.library.AlbumId
import com.goesplayer.library.Artist
import com.goesplayer.library.ArtistId
import com.goesplayer.library.SongCollection
import com.goesplayer.library.SongId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RoomLibraryRepositoryTest {

    private lateinit var database: AppDatabase
    private lateinit var songDao: SongDao
    private lateinit var repository: RoomLibraryRepository

    @Before
    fun setUp() {
        database = Room
            .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        songDao = database.songDao()
        repository = RoomLibraryRepository(songDao)
    }

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun insert(songs: List<MediaStoreSong>): List<SongId> {
        songDao.applySync(planLibrarySync(emptyList(), songs, mediaStoreRebuilt = false), "1")
        val ids = songDao.getAll().associate { it.mediaStoreId to it.id }
        return songs.map { SongId(ids.getValue(it.mediaStoreId)) }
    }

    @Test
    fun songsByIds_keepOrderAndDuplicatesAndDropUnknownIds() = runBlocking {
        val (first, second, third) = insert(listOf(mediaStoreSong(1), mediaStoreSong(2), mediaStoreSong(3)))
        val request = listOf(third, SongId(999), first, third)

        assertEquals(listOf(third, first, third), repository.getSongs(request).map { it.id })
        assertEquals(listOf(third, first, third), repository.observeSongs(request).first().map { it.id })
        assertEquals(second, repository.getSongs(listOf(second)).single().id)
    }

    @Test
    fun songsByIds_moreIdsThanOneQueryAccepts_returnsAll() = runBlocking {
        val ids = insert((1L..1_200L).map { mediaStoreSong(it) })

        assertEquals(ids, repository.getSongs(ids).map { it.id })
        assertEquals(ids, repository.observeSongs(ids).first().map { it.id })
    }

    @Test
    fun songsByIds_emptyList_returnsEmpty() = runBlocking {
        insert(listOf(mediaStoreSong(1)))

        assertEquals(emptyList<SongId>(), repository.getSongs(emptyList()).map { it.id })
        assertEquals(emptyList<SongId>(), repository.observeSongs(emptyList()).first().map { it.id })
    }

    @Test
    fun song_hasTheMediaStoreUriAndIds() = runBlocking {
        insert(listOf(mediaStoreSong(19, artistId = 5, albumId = 6, folderPath = "Music/Samsung")))

        val song = repository.observeSongs().first().single()

        assertEquals("content://media/external/audio/media/19", song.uri)
        assertEquals(ArtistId(5), song.artistId)
        assertEquals(AlbumId(6), song.albumId)
        assertEquals("Samsung", song.folderName)
        assertEquals(180_000L, song.durationMs)
    }

    @Test
    fun song_withoutArtistAlbumOrGenre_hasNoNames() = runBlocking {
        insert(listOf(mediaStoreSong(19, artist = "<unknown>", album = "<unknown>", genre = "<unknown>")))

        val song = repository.observeSongs().first().single()

        assertEquals(null, song.artist)
        assertEquals(null, song.album)
        assertEquals(null, song.genre)
    }

    @Test
    fun songsOfACollection() = runBlocking {
        insert(
            listOf(
                mediaStoreSong(1, artistId = 5, albumId = 6, genre = "Rock", folderPath = "Music/A"),
                mediaStoreSong(2, artistId = 5, albumId = 7, genre = "Jazz", folderPath = "Music/B"),
                mediaStoreSong(3, artistId = 8, albumId = 6, genre = "Rock", folderPath = "Music/B"),
            )
        )

        suspend fun titles(collection: SongCollection) = repository.observeSongs(collection).first().map { it.title }

        assertEquals(listOf("Song 1", "Song 2"), titles(SongCollection.ByArtist(ArtistId(5))))
        assertEquals(listOf("Song 1", "Song 3"), titles(SongCollection.ByAlbum(AlbumId(6))))
        assertEquals(listOf("Song 2"), titles(SongCollection.ByGenre("Jazz")))
        assertEquals(listOf("Song 2", "Song 3"), titles(SongCollection.ByFolder("Music/B")))
    }

    @Test
    fun artists_comeFromTheSongs() = runBlocking {
        insert(listOf(mediaStoreSong(1, artist = "Ana", artistId = 5), mediaStoreSong(2, artist = "Ana", artistId = 5)))

        assertEquals(listOf(Artist(ArtistId(5), "Ana", 1, 2)), repository.observeArtists().first())
    }

    @Test
    fun hasSongs_followsTheSongs() = runBlocking {
        assertEquals(false, repository.observeHasSongs().first())

        insert(listOf(mediaStoreSong(1)))

        assertEquals(true, repository.observeHasSongs().first())
    }

    @Test
    fun hasSongs_onlyEmitsChanges() = runBlocking {
        val emissions = flowOf(false, false, true, true, false)
        val noisyDao = object : SongDao by songDao {
            override fun observeHasSongs(): Flow<Boolean> = emissions
        }

        assertEquals(listOf(false, true, false), RoomLibraryRepository(noisyDao).observeHasSongs().toList())
    }

    @Test
    fun albums_useTheArtworkOfTheirFirstSong() = runBlocking {
        insert(
            listOf(
                mediaStoreSong(31, title = "A", album = "Admirável", albumId = 6),
                mediaStoreSong(19, title = "B", album = "Admirável", albumId = 6),
            )
        )

        assertEquals(
            listOf(Album(AlbumId(6), "Admirável", "Artist", 2, "content://media/external/audio/media/31")),
            repository.observeAlbums().first(),
        )
    }
}
