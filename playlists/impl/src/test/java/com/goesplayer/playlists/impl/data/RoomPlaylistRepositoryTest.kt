package com.goesplayer.playlists.impl.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.goesplayer.library.FakeLibraryRepository
import com.goesplayer.library.SongId
import com.goesplayer.library.song
import com.goesplayer.playlists.AddToPlaylistResult
import com.goesplayer.playlists.CreatePlaylistResult
import com.goesplayer.playlists.Playlist
import com.goesplayer.playlists.PlaylistId
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RoomPlaylistRepositoryTest {

    private lateinit var database: PlaylistsTestDatabase
    private lateinit var repository: RoomPlaylistRepository
    private val library = FakeLibraryRepository()
    private val songIds = (1L..3L).map(::SongId)
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Before
    fun setUp() {
        database = Room
            .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), PlaylistsTestDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = repository(database.playlistDao())
        runBlocking { database.testSongDao().insert((1L..3L).map { songEntity(it) }) }
        library.songs.value = (1L..3L).map { song(it) }
    }

    @After
    fun tearDown() {
        applicationScope.cancel()
        database.close()
    }

    private fun repository(dao: PlaylistDao) =
        RoomPlaylistRepository(dao, library, applicationScope)

    private suspend fun create(name: String): PlaylistId =
        (repository.createPlaylist(name) as CreatePlaylistResult.Created).id

    private suspend fun entrySongs(id: PlaylistId) = repository.observeEntries(id).first().map { it.song.id }

    @Test
    fun createPlaylist_trimsTheName() = runBlocking {
        val id = create("  Favoritas ")

        assertEquals(listOf(Playlist(id, "Favoritas", songCount = 0)), repository.observePlaylists().first())
    }

    @Test
    fun createPlaylist_blankName_isEmptyName() = runBlocking {
        assertEquals(CreatePlaylistResult.EmptyName, repository.createPlaylist("   "))
        assertEquals(emptyList<Playlist>(), repository.observePlaylists().first())
    }

    @Test
    fun createPlaylist_sameNameIgnoringCaseAndAccents_isDuplicateName() = runBlocking {
        create("Música Brasileira")

        assertEquals(CreatePlaylistResult.DuplicateName, repository.createPlaylist("musica BRASILEIRA"))
        assertEquals(1, repository.observePlaylists().first().size)
    }

    @Test
    fun observePlaylists_sortsByName() = runBlocking {
        create("rock")
        create("Axé")
        create("MPB")

        assertEquals(listOf("Axé", "MPB", "rock"), repository.observePlaylists().first().map { it.name })
    }

    @Test
    fun playlists_comeWithTheirSongCount() = runBlocking {
        val id = create("Favoritas")
        create("Vazia")
        repository.addSong(id, songIds[0])
        repository.addSong(id, songIds[1])

        assertEquals(listOf(2, 0), repository.observePlaylists().first().map { it.songCount })
        assertEquals(Playlist(id, "Favoritas", songCount = 2), repository.observePlaylist(id).first())
    }

    @Test
    fun addSong_appendsInOrder() = runBlocking {
        val id = create("Favoritas")

        repository.addSong(id, songIds[2])
        repository.addSong(id, songIds[0])

        assertEquals(listOf(songIds[2], songIds[0]), entrySongs(id))
        assertEquals(listOf(0, 1), repository.observeEntries(id).first().map { it.position })
    }

    @Test
    fun addSong_alreadyInThePlaylist_asksBeforeDuplicating() = runBlocking {
        val id = create("Favoritas")
        repository.addSong(id, songIds[0])

        assertEquals(AddToPlaylistResult.AlreadyInPlaylist, repository.addSong(id, songIds[0]))
        assertEquals(listOf(songIds[0]), entrySongs(id))

        assertEquals(AddToPlaylistResult.Added, repository.addSong(id, songIds[0], allowDuplicate = true))
        assertEquals(listOf(songIds[0], songIds[0]), entrySongs(id))
    }

    @Test
    fun deletePlaylist_removesItsEntries() = runBlocking {
        val id = create("Favoritas")
        repository.addSong(id, songIds[0])

        repository.deletePlaylist(id)

        assertNull(repository.observePlaylist(id).first())
        assertEquals(emptyList<SongId>(), entrySongs(id))
    }

    @Test
    fun addSong_toADeletedPlaylist_isPlaylistUnavailable() = runBlocking {
        val id = create("Favoritas")
        repository.deletePlaylist(id)

        assertEquals(AddToPlaylistResult.PlaylistUnavailable, repository.addSong(id, songIds[0]))
    }

    @Test
    fun removeEntry_removesOnlyThatPosition() = runBlocking {
        val id = create("Favoritas")
        repository.addSong(id, songIds[0])
        repository.addSong(id, songIds[1])
        repository.addSong(id, songIds[0], allowDuplicate = true)

        repository.removeEntry(id, position = 0)

        assertEquals(listOf(songIds[1], songIds[0]), entrySongs(id))
        assertEquals(listOf(1, 2), repository.observeEntries(id).first().map { it.position })
    }

    @Test
    fun addSong_afterARemoval_goesToTheEnd() = runBlocking {
        val id = create("Favoritas")
        repository.addSong(id, songIds[0])
        repository.addSong(id, songIds[1])
        repository.removeEntry(id, position = 1)

        repository.addSong(id, songIds[2])

        assertEquals(listOf(songIds[0], songIds[2]), entrySongs(id))
    }

    @Test
    fun deletePlaylist_finishesEvenIfTheCallerIsCancelled() = runBlocking {
        create("Favoritas")
        val id = create("Domingo")

        cancelWhileWriting { it.deletePlaylist(id) }

        assertEquals(listOf("Favoritas"), repository.observePlaylists().first().map { it.name })
    }

    @Test
    fun removeEntry_finishesEvenIfTheCallerIsCancelled() = runBlocking {
        val id = create("Favoritas")
        repository.addSong(id, songIds[0])
        repository.addSong(id, songIds[1])

        cancelWhileWriting { it.removeEntry(id, position = 0) }

        assertEquals(listOf(songIds[1]), entrySongs(id))
    }

    private suspend fun CoroutineScope.cancelWhileWriting(write: suspend (RoomPlaylistRepository) -> Unit) {
        val dao = GatedPlaylistDao(database.playlistDao())
        val caller = launch(start = CoroutineStart.UNDISPATCHED) { write(repository(dao)) }
        dao.started.await()

        caller.cancelAndJoin()
        dao.gate.complete(Unit)

        applicationScope.coroutineContext.job.children.forEach { it.join() }
    }

    private class GatedPlaylistDao(private val dao: PlaylistDao) : PlaylistDao by dao {
        val started = CompletableDeferred<Unit>()
        val gate = CompletableDeferred<Unit>()

        override suspend fun delete(id: Long) {
            started.complete(Unit)
            gate.await()
            dao.delete(id)
        }

        override suspend fun deleteEntry(playlistId: Long, position: Int) {
            started.complete(Unit)
            gate.await()
            dao.deleteEntry(playlistId, position)
        }
    }
}
