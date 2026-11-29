package com.goesplayer.playback.impl.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.goesplayer.database.AppDatabase
import com.goesplayer.library.songIds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PlaybackQueueStoreTest {

    private lateinit var database: AppDatabase
    private lateinit var scope: CoroutineScope
    private lateinit var store: PlaybackQueueStore

    @Before
    fun setUp() {
        database = Room
            .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .build()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        store = PlaybackQueueStore(database.savedQueueDao(), scope)
    }

    @After
    fun tearDown() {
        scope.cancel()
        database.close()
    }

    @Test
    fun load_seesEverySaveMadeBeforeIt_inOrder() = runBlocking {
        store.saveQueue(songIds(1, 2, 3), currentIndex = 0, positionMs = 0)
        store.savePosition(currentIndex = 1, positionMs = 5_000)
        store.saveQueue(songIds(7, 8), currentIndex = 1, positionMs = 0)
        store.savePosition(currentIndex = 1, positionMs = 9_000)

        assertEquals(SavedQueue(songIds(7, 8), 1, 9_000), store.load())
    }
}
