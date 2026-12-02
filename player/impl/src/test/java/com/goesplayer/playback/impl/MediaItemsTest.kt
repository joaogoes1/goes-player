package com.goesplayer.playback.impl

import android.net.Uri
import androidx.media3.common.MediaMetadata
import com.goesplayer.library.song
import com.goesplayer.library.SongId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MediaItemsTest {

    private val songUri = Uri.parse("content://media/external/audio/media/42")

    private val music = song(42, title = "Title", artist = "Artist", album = "Album")

    @Test
    fun toMediaItem_usesSongIdAsMediaIdAndFileUri() {
        val item = music.toMediaItem("Artista desconhecido")

        assertEquals("42", item.mediaId)
        assertEquals(songUri, item.localConfiguration?.uri)
    }

    @Test
    fun toMediaItem_carriesMetadataWithoutArtworkBytes() {
        val metadata = music.toMediaItem("Artista desconhecido").mediaMetadata

        assertEquals("Title", metadata.title)
        assertEquals("Artist", metadata.artist)
        assertEquals("Album", metadata.albumTitle)
        assertEquals(songUri, metadata.artworkUri)
        assertEquals(MediaMetadata.MEDIA_TYPE_MUSIC, metadata.mediaType)
        assertNull(metadata.artworkData)
    }

    @Test
    fun toMediaItem_withoutArtist_usesTheUnknownLabel() {
        val metadata = music.copy(artist = null).toMediaItem("Artista desconhecido").mediaMetadata

        assertEquals("Artista desconhecido", metadata.artist)
    }

    @Test
    fun mediaId_roundTripsToSongId() {
        assertEquals(SongId(42), SongId(42).toMediaId().toSongIdOrNull())
        assertNull("not-a-number".toSongIdOrNull())
    }
}
