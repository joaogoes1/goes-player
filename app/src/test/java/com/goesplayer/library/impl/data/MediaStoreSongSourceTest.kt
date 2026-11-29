package com.goesplayer.library.impl.data

import android.os.Build
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28, 29, 30, 31])
class MediaStoreSongSourceTest {

    private lateinit var provider: FakeMediaStoreProvider
    private lateinit var source: MediaStoreSongSource

    @Before
    fun setUp() {
        provider = Robolectric.setupContentProvider(FakeMediaStoreProvider::class.java, MediaStore.AUTHORITY)
        source = MediaStoreSongSource(ApplicationProvider.getApplicationContext())
    }

    private fun song(
        id: Long,
        relativePath: String? = "Music/",
        genre: String? = "Rock",
        isMusic: Boolean = true,
    ) = FakeSong(
        id = id,
        title = "Song $id",
        displayName = "song_$id.mp3",
        artist = "Artist $id",
        artistId = 100 + id,
        album = "Album $id",
        albumId = 200 + id,
        durationMs = 183_000,
        relativePath = relativePath,
        data = relativePath?.let { "/storage/emulated/0/$it" + "song_$id.mp3" },
        genre = genre,
        isMusic = isMusic,
    )

    private fun loadSongs() = requireNotNull(source.loadSongs())

    @Test
    fun readsEveryColumn() {
        provider.songs += song(7)

        val song = loadSongs().single()

        assertEquals(7L, song.mediaStoreId)
        assertEquals("Song 7", song.title)
        assertEquals("Artist 7", song.artist)
        assertEquals(107L, song.artistId)
        assertEquals("Album 7", song.album)
        assertEquals(207L, song.albumId)
        assertEquals("song_7.mp3", song.fileName)
    }

    @Test
    fun durationIsInMilliseconds() {
        provider.songs += song(1)

        assertEquals(183_000L, loadSongs().single().durationMs)
    }

    @Test
    fun onlyMusicIsRead() {
        provider.songs += listOf(song(1), song(2, isMusic = false), song(3))

        assertEquals(listOf(1L, 3L), loadSongs().map { it.mediaStoreId })
    }

    @Test
    fun neverOpensTheFiles() {
        provider.songs += listOf(song(1), song(2))

        loadSongs()

        assertEquals(0, provider.openedFiles)
    }

    @Test
    fun missingTagsFallBackToFileNameAndUnknown() {
        provider.songs += song(1).copy(title = null, artist = null, album = null)

        val song = loadSongs().single()

        assertEquals("song_1.mp3", song.title)
        assertEquals(MediaStore.UNKNOWN_STRING, song.artist)
        assertEquals(MediaStore.UNKNOWN_STRING, song.album)
    }

    @Test
    fun readsFolder() {
        provider.songs += listOf(song(1, "Music/Teste A/"), song(2, "Download/Teste A/"))

        val songs = loadSongs()

        val prefix = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) "" else "/storage/emulated/0/"
        assertEquals(listOf("${prefix}Music/Teste A", "${prefix}Download/Teste A"), songs.map { it.folderPath })
        assertEquals(listOf("Teste A", "Teste A"), songs.map { it.folderName })
    }

    @Test
    fun songWithoutFolderInfo_hasNoFolder() {
        provider.songs += song(1, relativePath = null)

        val song = loadSongs().single()

        assertNull(song.folderPath)
        assertNull(song.folderName)
    }

    @Test
    fun readsGenre() {
        provider.songs += listOf(song(1, genre = "Rock"), song(2, genre = "Jazz"), song(3, genre = null))

        assertEquals(listOf("Rock", "Jazz", null), loadSongs().map { it.genre })
    }

    @Test
    fun genreQueries_onePerGenreOnlyBeforeAndroid11() {
        provider.songs += listOf(song(1, genre = "Rock"), song(2, genre = "Rock"), song(3, genre = "Jazz"))

        loadSongs()

        val genreQueries = provider.queriedUris.count { it.pathSegments.contains("genres") }
        val expected = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) 0 else 3
        assertEquals(expected, genreQueries)
    }

    @Test
    fun emptyMediaStore_returnsNoSongs() {
        assertTrue(loadSongs().isEmpty())
    }

    @Test
    fun unavailableMediaStore_returnsNull() {
        provider.unavailable = true

        assertNull(source.loadSongs())
    }

    @Test
    fun readsTheMediaStoreVersion() {
        provider.version = "abc"

        assertEquals("abc", source.version())
    }
}
