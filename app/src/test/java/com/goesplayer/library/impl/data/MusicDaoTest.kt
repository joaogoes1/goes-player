package com.goesplayer.library.impl.data

import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.goesplayer.core.database.playlists.PlaylistEntity
import com.goesplayer.core.database.playlists.PlaylistSongCrossRef
import com.goesplayer.data.mapper.toEntity
import com.goesplayer.data.mapper.toModel
import com.goesplayer.data.model.Music
import com.goesplayer.database.AppDatabase
import com.goesplayer.playlists.impl.data.PlaylistDao
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MusicDaoTest {

    private lateinit var database: AppDatabase
    private lateinit var musicDao: MusicDao
    private lateinit var playlistDao: PlaylistDao

    @Before
    fun setUp() {
        database = Room
            .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        musicDao = database.musicDao()
        playlistDao = database.playlistDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun music(
        id: Long,
        title: String = "Song $id",
        folderPath: String? = "Music/Teste A",
        folderName: String? = "Teste A",
    ) = Music(
        id = id,
        fileName = "song_$id.mp3",
        title = title,
        artist = "Artist",
        album = "Album",
        genre = "Rock",
        songUri = Uri.parse("content://media/external/audio/media/$id"),
        folderPath = folderPath,
        folderName = folderName,
        durationInSeconds = 1_000,
    )

    @Test
    fun saveAndLoad_keepsUriAndFolder() = runBlocking {
        val songs = listOf(music(19), music(767, folderPath = null, folderName = null))

        musicDao.insertAll(songs.toEntity())

        assertEquals(songs, musicDao.getAll().toModel().sortedBy { it.id })
    }

    @Test
    fun saveAgain_updatesExistingSong() = runBlocking {
        musicDao.insertAll(listOf(music(1, title = "Old title", folderPath = "Music/Old", folderName = "Old")).toEntity())

        val updated = music(1, title = "New title", folderPath = "Download/New", folderName = "New")
        musicDao.insertAll(listOf(updated).toEntity())

        assertEquals(listOf(updated), musicDao.getAll().toModel())
    }

    @Test
    fun findByIds_ignoresMissingIds() = runBlocking {
        musicDao.insertAll(listOf(music(1), music(2), music(3)).toEntity())

        val found = musicDao.findByIds(listOf(3, 99, 1, 3))

        assertEquals(listOf(1L, 3L), found.map { it.musicId }.sorted())
    }

    @Test
    fun findByIds_moreIdsThanOneQueryAccepts_returnsAll() = runBlocking {
        val ids = (1L..1_200L).toList()
        musicDao.insertAll(ids.map { music(it) }.toEntity())

        val found = musicDao.findByIds(ids)

        assertEquals(ids, found.map { it.musicId }.sorted())
    }

    @Test
    fun findByIds_emptyList_returnsEmpty() = runBlocking {
        musicDao.insertAll(listOf(music(1)).toEntity())

        assertEquals(emptyList<Long>(), musicDao.findByIds(emptyList()).map { it.musicId })
    }

    @Test
    fun saveAgain_keepsSongInPlaylists() = runBlocking {
        musicDao.insertAll(listOf(music(1, title = "Old title")).toEntity())
        playlistDao.insert(PlaylistEntity(name = "Favoritas"))
        val playlistId = playlistDao.getAll().single().playlistId
        playlistDao.insertMusic(PlaylistSongCrossRef(playlistId = playlistId, musicId = 1))

        musicDao.insertAll(listOf(music(1, title = "New title")).toEntity())

        val playlistSongs = playlistDao.getPlaylistWithSongs(playlistId).musics.toModel()
        assertEquals(listOf("New title"), playlistSongs.map { it.title })
    }
}
