package com.goesplayer.core.designsystem

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.core.net.toUri
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [28], shadows = [FakeRetriever::class])
class EmbeddedAudioArtworkReaderTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val songUri = "content://media/external/audio/media/1".toUri()
    private val reader = audioArtworkReader(context, Dispatchers.IO)

    @After
    fun tearDown() {
        FakeRetriever.reset()
    }

    @Test
    fun usesTheEmbeddedReader() {
        assertTrue(reader is EmbeddedAudioArtworkReader)
    }

    @Test
    fun artworkFound_isDecodedCloseToTheSizeAskedFor() = runTest {
        FakeRetriever.pictures[songUri] = artworkBytes(512)

        val bitmap = requireNotNull(reader.read(songUri, 128))

        assertEquals(128, bitmap.width)
        assertEquals(1, FakeRetriever.releases)
    }

    @Test
    fun songWithoutArtwork_hasNoBitmap() = runTest {
        assertNull(reader.read(songUri, 128))
        assertEquals(1, FakeRetriever.releases)
    }

    @Test
    fun deletedOrUnreadableFile_failsAndReleasesTheRetriever() = runTest {
        FakeRetriever.failure = RuntimeException("setDataSource failed: status = 0x80000000")

        val failure = runCatching { reader.read(songUri, 128) }.exceptionOrNull()

        assertEquals("setDataSource failed: status = 0x80000000", failure?.message)
        assertEquals(1, FakeRetriever.releases)
    }

    @Test
    fun unreadablePicture_hasNoBitmap() = runTest {
        FakeRetriever.pictures[songUri] = byteArrayOf(1, 2, 3)

        assertNull(reader.read(songUri, 128))
    }

    @Test
    fun cancelledWhileReading_releasesTheRetrieverAndDoesNotReturn() = runTest {
        FakeRetriever.pictures[songUri] = artworkBytes(64)
        val opened = CountDownLatch(1)
        val resume = CountDownLatch(1)
        FakeRetriever.onOpen = {
            opened.countDown()
            resume.await(5, TimeUnit.SECONDS)
        }
        val returned = AtomicBoolean(false)
        val read = launch(Dispatchers.Default) {
            reader.read(songUri, 128)
            returned.set(true)
        }
        assertTrue(opened.await(5, TimeUnit.SECONDS))

        read.cancel()
        resume.countDown()
        read.join()

        assertFalse(returned.get())
        assertEquals(1, FakeRetriever.releases)
    }
}

@Implements(MediaMetadataRetriever::class)
class FakeRetriever {

    private var uri: Uri? = null

    @Implementation
    fun setDataSource(@Suppress("UNUSED_PARAMETER") context: Context, uri: Uri) {
        onOpen()
        failure?.let { throw it }
        this.uri = uri
    }

    @Implementation
    fun getEmbeddedPicture(): ByteArray? = pictures[uri]

    @Implementation
    fun release() {
        releases++
    }

    companion object {
        val pictures = mutableMapOf<Uri, ByteArray>()
        var failure: RuntimeException? = null
        var onOpen: () -> Unit = {}

        @Volatile
        var releases = 0

        fun reset() {
            pictures.clear()
            failure = null
            onOpen = {}
            releases = 0
        }
    }
}
