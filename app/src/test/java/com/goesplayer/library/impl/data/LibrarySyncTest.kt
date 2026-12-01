package com.goesplayer.library.impl.data

import android.app.Application
import android.provider.MediaStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.goesplayer.database.AppDatabase
import com.goesplayer.library.LibrarySyncResult
import com.goesplayer.library.LibrarySyncStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.util.concurrent.CopyOnWriteArrayList

@RunWith(RobolectricTestRunner::class)
class LibrarySyncTest {

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private lateinit var provider: FakeMediaStoreProvider
    private lateinit var database: AppDatabase
    private lateinit var scope: CoroutineScope
    private lateinit var sync: LibrarySync

    @Before
    fun setUp() {
        provider = Robolectric.setupContentProvider(FakeMediaStoreProvider::class.java, MediaStore.AUTHORITY)
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        sync = LibrarySync(context, MediaStoreSongSource(context), database.songDao(), scope, Dispatchers.IO)
        shadowOf(context).grantPermissions(audioPermission)
    }

    @After
    fun tearDown() {
        scope.cancel()
        database.close()
    }

    private fun fakeSong(id: Long, displayName: String = "song_$id.mp3", relativePath: String = "Music/") = FakeSong(
        id = id,
        title = "Song $id",
        displayName = displayName,
        artist = "Artist",
        artistId = 1,
        album = "Album",
        albumId = 1,
        durationMs = 180_000,
        relativePath = relativePath,
        data = null,
        genre = null,
    )

    private suspend fun storedSongs() = database.songDao().getAll().sortedBy { it.mediaStoreId }

    private fun songQueries() = provider.queriedUris.count { it == MediaStore.Audio.Media.EXTERNAL_CONTENT_URI }

    @Test
    fun sync_copiesTheMediaStoreSongs() = runBlocking {
        provider.songs += listOf(fakeSong(10), fakeSong(11))

        sync.sync()

        assertEquals(listOf(10L, 11L), storedSongs().map { it.mediaStoreId })
    }

    @Test
    fun songDeletedFromTheDevice_leavesTheLibrary() = runBlocking {
        provider.songs += listOf(fakeSong(10), fakeSong(11))
        sync.sync()
        val keptId = storedSongs().last().id

        provider.songs.removeAt(0)
        sync.sync()

        assertEquals(listOf(keptId), storedSongs().map { it.id })
    }

    @Test
    fun rebuiltMediaStore_relinksTheSongsByPath() = runBlocking {
        provider.songs += listOf(fakeSong(10, "a.mp3"), fakeSong(11, "b.mp3"))
        sync.sync()
        val idsByFile = storedSongs().associate { it.fileName to it.id }

        provider.version = "2"
        provider.songs.clear()
        provider.songs += listOf(fakeSong(500, "b.mp3"), fakeSong(501, "a.mp3"))
        sync.sync()

        val songs = storedSongs().associate { it.fileName to (it.id to it.mediaStoreId) }
        assertEquals(idsByFile.getValue("a.mp3") to 501L, songs.getValue("a.mp3"))
        assertEquals(idsByFile.getValue("b.mp3") to 500L, songs.getValue("b.mp3"))
    }

    @Test
    fun unavailableMediaStore_keepsTheLibrary() = runBlocking {
        provider.songs += fakeSong(10)
        sync.sync()

        provider.unavailable = true
        sync.sync()

        assertEquals(listOf(10L), storedSongs().map { it.mediaStoreId })
    }

    @Test
    fun withoutPermission_doesNotReadTheMediaStore() = runBlocking {
        shadowOf(context).denyPermissions(audioPermission)
        provider.songs += fakeSong(10)

        sync.sync()

        assertEquals(0, songQueries())
        assertEquals(emptyList<Long>(), storedSongs().map { it.mediaStoreId })
    }

    @Test
    fun status_beforeTheFirstSync_hasNoResult() {
        assertEquals(LibrarySyncStatus(isSyncing = false, lastResult = null), sync.status.value)
    }

    @Test
    fun status_requestedSync_isSyncingUntilItEnds() = runBlocking {
        provider.songs += fakeSong(10)
        sync.start()

        sync.requestSync()

        assertEquals(LibrarySyncStatus(isSyncing = true, lastResult = null), sync.status.value)
        withTimeout(5_000) { sync.status.first { !it.isSyncing } }
        assertEquals(LibrarySyncStatus(isSyncing = false, LibrarySyncResult.SongsFound), sync.status.value)
        assertEquals(listOf(10L), storedSongs().map { it.mediaStoreId })
    }

    @Test
    fun status_requestDuringASync_keepsSyncingUntilThatRequestIsDone() = runBlocking {
        sync.start()
        provider.onSongsQuery = {
            provider.onSongsQuery = {}
            sync.requestSync()
        }
        val statuses = CopyOnWriteArrayList<LibrarySyncStatus>()
        val collector = launch(Dispatchers.Unconfined) { sync.status.collect { statuses += it } }

        sync.requestSync()
        withTimeout(5_000) { sync.status.first { !it.isSyncing && it.lastResult != null } }
        collector.cancel()

        assertEquals(2, songQueries())
        assertEquals(
            listOf(
                LibrarySyncStatus(isSyncing = false),
                LibrarySyncStatus(isSyncing = true),
                LibrarySyncStatus(isSyncing = true, LibrarySyncResult.NoSongs),
                LibrarySyncStatus(isSyncing = false, LibrarySyncResult.NoSongs),
            ),
            statuses.toList(),
        )
    }

    @Test
    fun status_withoutSongs_saysSo_untilOneAppears() = runBlocking {
        sync.sync()
        assertEquals(LibrarySyncStatus(isSyncing = false, LibrarySyncResult.NoSongs), sync.status.value)

        sync.requestSync()
        assertEquals(LibrarySyncStatus(isSyncing = true, LibrarySyncResult.NoSongs), sync.status.value)

        provider.songs += fakeSong(10)
        sync.sync()
        assertEquals(LibrarySyncStatus(isSyncing = false, LibrarySyncResult.SongsFound), sync.status.value)
    }

    @Test
    fun status_unavailableMediaStore_isNotTheSameAsNoSongs() = runBlocking {
        provider.unavailable = true

        sync.sync()

        assertEquals(LibrarySyncStatus(isSyncing = false, LibrarySyncResult.Unavailable), sync.status.value)
    }

    @Test
    fun status_withoutPermission_keepsTheLastResult() = runBlocking {
        shadowOf(context).denyPermissions(audioPermission)
        sync.sync()
        assertEquals(LibrarySyncStatus(isSyncing = false, lastResult = null), sync.status.value)

        shadowOf(context).grantPermissions(audioPermission)
        sync.sync()
        shadowOf(context).denyPermissions(audioPermission)
        sync.sync()

        assertEquals(LibrarySyncStatus(isSyncing = false, LibrarySyncResult.NoSongs), sync.status.value)
    }

    @Test
    fun requestsCloseTogether_runOneSync() = runBlocking {
        provider.songs += fakeSong(10)
        sync.start()

        repeat(5) { sync.requestSync() }
        withTimeout(5_000) { database.songDao().observeAll().first { it.isNotEmpty() } }
        delay(700)

        assertEquals(1, songQueries())
    }

    @Test
    fun mediaStoreChange_triggersASync() = runBlocking {
        sync.start()
        provider.songs += fakeSong(10)

        context.contentResolver.notifyChange(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, null)

        val songs = withTimeout(5_000) { database.songDao().observeAll().first { it.isNotEmpty() } }
        assertEquals(listOf(10L), songs.map { it.mediaStoreId })
    }
}
