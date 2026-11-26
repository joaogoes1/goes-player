package com.goesplayer.data.datasource

import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Runs on the 3 ways the scan reads the MediaStore:
 * - API 28: folder from `DATA`, genre from one query per song;
 * - API 29: folder from `RELATIVE_PATH`, genre from one query per song;
 * - API 30+: folder from `RELATIVE_PATH`, genre from the `GENRE` column.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28, 29, 30, 31])
class MediaDataSourceTest {

    private lateinit var provider: FakeMediaStoreProvider
    private lateinit var dataSource: MediaDataSource

    @Before
    fun setUp() {
        provider = Robolectric.setupContentProvider(FakeMediaStoreProvider::class.java, MediaStore.AUTHORITY)
        dataSource = MediaDataSource(ApplicationProvider.getApplicationContext())
    }

    private fun song(
        id: Long,
        relativePath: String?,
        genre: String? = "Rock",
    ) = FakeSong(
        id = id,
        title = "Song $id",
        displayName = "song_$id.mp3",
        artist = "Artist $id",
        durationMs = 1_000,
        relativePath = relativePath,
        data = relativePath?.let { "/storage/emulated/0/$it" + "song_$id.mp3" },
        genre = genre,
    )

    @Test
    fun eachSong_hasItsOwnUri() {
        provider.songs += listOf(song(19, "Music/Samsung/"), song(767, "Music/Teste A/"))

        val songs = dataSource.loadSongs()

        assertEquals(
            listOf(
                Uri.parse("content://media/external/audio/media/19"),
                Uri.parse("content://media/external/audio/media/767"),
            ),
            songs.map { it.songUri },
        )
    }

    @Test
    fun readsFolder() {
        provider.songs += listOf(
            song(1, "Music/Teste A/"),
            song(2, "Download/Teste A/"),
        )

        val songs = dataSource.loadSongs()

        val prefix = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) "" else "/storage/emulated/0/"
        assertEquals(
            listOf("${prefix}Music/Teste A", "${prefix}Download/Teste A"),
            songs.map { it.folderPath },
        )
        assertEquals(listOf("Teste A", "Teste A"), songs.map { it.folderName })
    }

    @Test
    fun songWithoutFolderInfo_hasNoFolder() {
        provider.songs += song(1, relativePath = null)

        val music = dataSource.loadSongs().single()

        assertEquals(null, music.folderPath)
        assertEquals(null, music.folderName)
    }

    @Test
    fun readsTitleArtistAndFileName() {
        provider.songs += song(7, "Music/")

        val music = dataSource.loadSongs().single()

        assertEquals(7L, music.id)
        assertEquals("Song 7", music.title)
        assertEquals("Artist 7", music.artist)
        assertEquals("song_7.mp3", music.fileName)
    }

    @Test
    fun readsGenre() {
        provider.songs += listOf(song(1, "Music/", genre = "Rock"), song(2, "Music/", genre = "Jazz"))

        assertEquals(listOf("Rock", "Jazz"), dataSource.loadSongs().map { it.genre })
    }

    @Test
    fun songWithoutGenre_isUnknown() {
        provider.songs += song(1, "Music/", genre = null)

        assertEquals("<unknown>", dataSource.loadSongs().single().genre)
    }

    @Test
    fun genreQueries_onlyBeforeAndroid11() {
        provider.songs += listOf(song(1, "Music/"), song(2, "Music/"), song(3, "Music/"))

        dataSource.loadSongs()

        val genreQueries = provider.queriedUris.count { it.lastPathSegment == "genres" }
        val expected = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) 0 else 3
        assertEquals(expected, genreQueries)
    }

    @Test
    fun emptyMediaStore_returnsNoSongs() {
        assertTrue(dataSource.loadSongs().isEmpty())
    }
}
