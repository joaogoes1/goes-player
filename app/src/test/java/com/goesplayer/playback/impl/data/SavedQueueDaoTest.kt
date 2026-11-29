package com.goesplayer.playback.impl.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.goesplayer.database.AppDatabase
import com.goesplayer.library.songIds
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SavedQueueDaoTest {

    private lateinit var database: AppDatabase
    private lateinit var dao: SavedQueueDao

    @Before
    fun setUp() {
        database = Room
            .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.savedQueueDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun nothingSaved_returnsNull() = runBlocking {
        assertNull(dao.getSavedQueue())
    }

    @Test
    fun replaceQueue_keepsOrderIndexAndPosition() = runBlocking {
        dao.replaceQueue(listOf(30, 10, 20, 10), currentIndex = 2, positionMs = 1_500)

        assertEquals(SavedQueue(songIds(30, 10, 20, 10), 2, 1_500), dao.getSavedQueue())
    }

    @Test
    fun replaceQueue_withShorterQueue_dropsOldSongs() = runBlocking {
        dao.replaceQueue(listOf(1, 2, 3), currentIndex = 2, positionMs = 100)

        dao.replaceQueue(listOf(9), currentIndex = 0, positionMs = 0)

        assertEquals(SavedQueue(songIds(9), 0, 0), dao.getSavedQueue())
    }

    @Test
    fun replaceQueue_withEmptyQueue_returnsNull() = runBlocking {
        dao.replaceQueue(listOf(1, 2), currentIndex = 1, positionMs = 100)

        dao.replaceQueue(emptyList(), currentIndex = 0, positionMs = 0)

        assertNull(dao.getSavedQueue())
    }

    @Test
    fun updatePosition_keepsQueue() = runBlocking {
        dao.replaceQueue(listOf(1, 2, 3), currentIndex = 0, positionMs = 0)

        dao.updatePosition(currentIndex = 1, positionMs = 42_000)

        assertEquals(SavedQueue(songIds(1, 2, 3), 1, 42_000), dao.getSavedQueue())
    }
}
