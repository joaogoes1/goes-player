package com.goesplayer.database

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.goesplayer.library.SongId
import com.goesplayer.library.impl.data.LibrarySyncPlan
import com.goesplayer.library.impl.data.RoomLibraryRepository
import com.goesplayer.library.impl.data.planLibrarySync
import com.goesplayer.playlists.AddToPlaylistResult
import com.goesplayer.playlists.CreatePlaylistResult
import com.goesplayer.playlists.PlaylistId
import com.goesplayer.playlists.impl.data.RoomPlaylistRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CrossFeatureDatabaseTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: RoomPlaylistRepository
    private lateinit var songIds: List<SongId>
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Before
    fun setUp() {
        database = Room
            .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = RoomPlaylistRepository(
            database.playlistDao(),
            RoomLibraryRepository(database.songDao()),
            applicationScope,
        )
        runBlocking {
            val songs = listOf(mediaStoreSong(1), mediaStoreSong(2), mediaStoreSong(3))
            database.songDao().applySync(planLibrarySync(emptyList(), songs, mediaStoreRebuilt = false), "1")
            songIds = database.songDao().getAll().sortedBy { it.mediaStoreId }.map { SongId(it.id) }
        }
    }

    @After
    fun tearDown() {
        applicationScope.cancel()
        database.close()
    }

    private suspend fun create(name: String): PlaylistId =
        (repository.createPlaylist(name) as CreatePlaylistResult.Created).id

    private suspend fun entrySongs(id: PlaylistId) = repository.observeEntries(id).first().map { it.song.id }

    @Test
    fun songDeletedBySync_leavesThePlaylists() = runBlocking {
        val id = create("Favoritas")
        songIds.forEach { repository.addSong(id, it) }

        database.songDao().applySync(LibrarySyncPlan(emptyList(), emptyList(), listOf(songIds[1].value)), "1")

        assertEquals(listOf(songIds[0], songIds[2]), entrySongs(id))
    }

    @Test
    fun observeEntries_followsSongChanges() = runBlocking {
        val id = create("Favoritas")
        repository.addSong(id, songIds[0])

        val stored = database.songDao().getAll()
        database.songDao().applySync(
            planLibrarySync(
                stored,
                listOf(mediaStoreSong(1, title = "Novo"), mediaStoreSong(2), mediaStoreSong(3)),
                mediaStoreRebuilt = false,
            ),
            "1",
        )

        assertEquals(listOf("Novo"), repository.observeEntries(id).first().map { it.song.title })
    }

    @Test
    fun addSong_deletedBySync_isSongUnavailable() = runBlocking {
        val id = create("Favoritas")
        database.songDao().applySync(LibrarySyncPlan(emptyList(), emptyList(), listOf(songIds[1].value)), "1")

        assertEquals(AddToPlaylistResult.SongUnavailable, repository.addSong(id, songIds[1]))
        assertEquals(emptyList<SongId>(), entrySongs(id))
        assertEquals(AddToPlaylistResult.Added, repository.addSong(id, songIds[0]))
    }
}
