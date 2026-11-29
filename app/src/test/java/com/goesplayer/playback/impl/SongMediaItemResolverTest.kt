package com.goesplayer.playback.impl

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.goesplayer.data.mapper.toEntity
import com.goesplayer.data.model.Music
import com.goesplayer.database.AppDatabase
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SongMediaItemResolverTest {

    private lateinit var database: AppDatabase
    private lateinit var resolver: SongMediaItemResolver

    @Before
    fun setUp() {
        database = Room
            .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        resolver = SongMediaItemResolver(database.musicDao())
        runBlocking { database.musicDao().insertAll(listOf(music(1), music(2), music(3)).toEntity()) }
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun music(id: Long) = Music(
        id = id,
        fileName = "song_$id.mp3",
        title = "Song $id",
        artist = "Artist",
        album = "Album",
        genre = "Rock",
        songUri = Uri.parse("content://media/external/audio/media/$id"),
        folderPath = "Music",
        folderName = "Music",
        durationInSeconds = 100,
    )

    private fun request(vararg ids: String) = ids.map { MediaItem.Builder().setMediaId(it).build() }

    private fun List<MediaItem>.ids() = map { it.mediaId }

    @Test
    fun resolve_keepsOrderAndDuplicatesAndDropsUnknownIds() = runBlocking {
        val items = resolver.resolve(request("3", "99", "1", "not-an-id", "3"))

        assertEquals(listOf("3", "1", "3"), items.ids())
        assertEquals("Song 3", items.first().mediaMetadata.title)
        assertEquals(Uri.parse("content://media/external/audio/media/3"), items.first().localConfiguration?.uri)
    }

    @Test
    fun resolveQueue_allIdsExist_keepsStartIndexAndPosition() = runBlocking {
        val queue = resolver.resolve(request("1", "2", "3"), startIndex = 1, startPositionMs = 5_000)

        assertEquals(listOf("1", "2", "3"), queue.mediaItems.ids())
        assertEquals(1, queue.startIndex)
        assertEquals(5_000L, queue.startPositionMs)
    }

    @Test
    fun resolveQueue_missingSongBeforeStart_shiftsStartIndex() = runBlocking {
        val queue = resolver.resolve(request("99", "1", "2"), startIndex = 2, startPositionMs = 5_000)

        assertEquals(listOf("1", "2"), queue.mediaItems.ids())
        assertEquals(1, queue.startIndex)
        assertEquals(5_000L, queue.startPositionMs)
    }

    @Test
    fun resolveQueue_missingStartSong_startsAtNextSongFromTheBeginning() = runBlocking {
        val queue = resolver.resolve(request("1", "99", "3"), startIndex = 1, startPositionMs = 5_000)

        assertEquals(listOf("1", "3"), queue.mediaItems.ids())
        assertEquals(1, queue.startIndex)
        assertEquals(C.TIME_UNSET, queue.startPositionMs)
    }

    @Test
    fun resolveQueue_missingLastStartSong_startsAtLastSong() = runBlocking {
        val queue = resolver.resolve(request("1", "2", "99"), startIndex = 2, startPositionMs = 5_000)

        assertEquals(listOf("1", "2"), queue.mediaItems.ids())
        assertEquals(1, queue.startIndex)
        assertEquals(C.TIME_UNSET, queue.startPositionMs)
    }

    @Test
    fun resolveQueue_noSongExists_returnsEmptyQueue() = runBlocking {
        val queue = resolver.resolve(request("98", "99"), startIndex = 1, startPositionMs = 5_000)

        assertEquals(emptyList<String>(), queue.mediaItems.ids())
        assertEquals(0, queue.startIndex)
        assertEquals(C.TIME_UNSET, queue.startPositionMs)
    }

    @Test
    fun resolveQueue_unsetStartIndex_staysUnset() = runBlocking {
        val queue = resolver.resolve(request("1", "99"), startIndex = C.INDEX_UNSET, startPositionMs = C.TIME_UNSET)

        assertEquals(listOf("1"), queue.mediaItems.ids())
        assertEquals(C.INDEX_UNSET, queue.startIndex)
    }
}
