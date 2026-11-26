package com.goesplayer.data.dao

import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.goesplayer.data.AppDatabase
import com.goesplayer.data.entity.PlaylistEntity
import com.goesplayer.data.entity.PlaylistSongCrossRef
import com.goesplayer.data.mapper.toEntity
import com.goesplayer.data.mapper.toModel
import com.goesplayer.data.model.Music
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
