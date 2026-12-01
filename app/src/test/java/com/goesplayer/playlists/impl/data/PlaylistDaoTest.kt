package com.goesplayer.playlists.impl.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.goesplayer.core.database.playlists.PlaylistEntity
import com.goesplayer.database.AppDatabase
import com.goesplayer.library.impl.data.mediaStoreSong
import com.goesplayer.library.impl.data.songEntity
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PlaylistDaoTest {

    private lateinit var database: AppDatabase
    private lateinit var dao: PlaylistDao

    @Before
    fun setUp() {
        database = Room
            .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.playlistDao()
        runBlocking { database.songDao().insert((1L..3L).map { songEntity(it, mediaStoreSong(it)) }) }
    }

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun insert(name: String): Long =
        dao.insert(PlaylistEntity(name = name, nameKey = playlistNameKey(name)))

    private suspend fun add(playlistId: Long, vararg songIds: Long) =
        songIds.forEach { dao.addSong(playlistId, it, allowDuplicate = true) }

    private fun <T> assertEmits(flow: Flow<T>, expected: T, change: suspend () -> Unit) = runBlocking {
        val values = Channel<T>(Channel.UNLIMITED)
        val collection = launch { flow.collect(values::send) }
        withTimeout(TIMEOUT_MS) {
            values.receive()
            change()
            do {
                val value = values.receive()
            } while (value != expected)
        }
        collection.cancel()
    }

    @Test
    fun playlist_withoutEntries_hasNoSongs() = runBlocking {
        val id = insert("Vazia")

        assertEquals(listOf(PlaylistWithCount(id, "Vazia", songCount = 0)), dao.observeAll().first())
        assertEquals(PlaylistWithCount(id, "Vazia", songCount = 0), dao.observeById(id).first())
    }

    @Test
    fun songCount_isOfEachPlaylist() = runBlocking {
        val rock = insert("Rock")
        val axe = insert("Axé")
        add(rock, 1, 2, 3)
        add(axe, 2)

        assertEquals(
            listOf(PlaylistWithCount(axe, "Axé", songCount = 1), PlaylistWithCount(rock, "Rock", songCount = 3)),
            dao.observeAll().first(),
        )
        assertEquals(PlaylistWithCount(rock, "Rock", songCount = 3), dao.observeById(rock).first())
    }

    @Test
    fun songCount_includesRepeatedSongs() = runBlocking {
        val id = insert("Rock")
        add(id, 1, 1)

        assertEquals(2, dao.observeById(id).first()?.songCount)
    }

    @Test
    fun unknownPlaylist_isNull() = runBlocking {
        assertNull(dao.observeById(99).first())
    }

    @Test
    fun observeAll_followsAddedSongs() = runBlocking {
        val id = insert("Rock")

        assertEmits(dao.observeAll(), listOf(PlaylistWithCount(id, "Rock", songCount = 1))) { add(id, 1) }
    }

    @Test
    fun observeAll_followsRemovedEntries() = runBlocking {
        val id = insert("Rock")
        add(id, 1, 2)

        assertEmits(dao.observeAll(), listOf(PlaylistWithCount(id, "Rock", songCount = 1))) {
            dao.deleteEntry(id, position = 0)
        }
    }

    @Test
    fun songCount_followsSongsDeletedFromTheLibrary() = runBlocking {
        val id = insert("Rock")
        add(id, 1, 2)

        assertEmits(dao.observeAll(), listOf(PlaylistWithCount(id, "Rock", songCount = 1))) {
            database.songDao().deleteByIds(listOf(1))
        }
    }

    private companion object {
        const val TIMEOUT_MS = 10_000L
    }
}
