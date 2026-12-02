package com.goesplayer.core.designsystem

import android.content.Context
import android.graphics.Color
import androidx.core.net.toUri
import androidx.test.core.app.ApplicationProvider
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.ImageResult
import coil3.request.SuccessResult
import coil3.size.Precision
import coil3.size.Size
import coil3.toBitmap
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AudioArtworkImageLoaderTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val songUri = "content://media/external/audio/media/1".toUri()
    private val otherSongUri = "content://media/external/audio/media/2".toUri()
    private val reader = FakeAudioArtworkReader().apply {
        addArtwork(songUri, Color.RED)
        addArtwork(otherSongUri, Color.BLUE)
    }
    private val scope = TestScope(UnconfinedTestDispatcher())
    private val imageLoader =
        audioArtworkImageLoader(context, UnconfinedTestDispatcher(scope.testScheduler), reader)

    private suspend fun load(uri: String, size: Size = Size(100, 100)): ImageResult =
        imageLoader.execute(
            ImageRequest.Builder(context)
                .data(AudioArtwork(uri.toUri()))
                .size(size)
                .precision(Precision.INEXACT)
                .build()
        )

    private suspend fun loadBitmap(uri: String, size: Size = Size(100, 100)) =
        (load(uri, size) as SuccessResult).image.toBitmap()

    @Test
    fun artworkFound_isReturnedWithTheSizeAskedFor() = scope.runTest {
        val bitmap = loadBitmap(songUri.toString())

        assertEquals(Color.RED, bitmap.getPixel(0, 0))
        assertEquals(listOf(FakeAudioArtworkReader.Read(songUri, 128)), reader.reads)
    }

    @Test
    fun artworkMissing_becomesATypedError() = scope.runTest {
        val missing = "content://media/external/audio/media/3"

        val result = load(missing) as ErrorResult

        assertTrue(result.throwable is AudioArtworkUnavailableException)
        assertNull(result.image)
    }

    @Test
    fun readerFailure_becomesAnErrorResult() = scope.runTest {
        listOf(IOException("Deleted"), RuntimeException("setDataSource failed")).forEach { failure ->
            reader.failure = failure

            val result = load(songUri.toString()) as ErrorResult

            assertSame(failure, result.throwable)
        }
    }

    @Test
    fun sameUriAndSize_isReadOnlyOnce() = scope.runTest {
        val first = loadBitmap(songUri.toString())
        val second = loadBitmap(songUri.toString(), Size(126, 120))

        assertSame(first, second)
        assertEquals(1, reader.reads.size)
    }

    @Test
    fun artworkSmallerThanTheSizeAskedFor_isStillCached() = scope.runTest {
        val first = loadBitmap(songUri.toString(), Size(1000, 1000))
        val second = loadBitmap(songUri.toString(), Size(1000, 1000))

        assertSame(first, second)
        assertEquals(1, reader.reads.size)
    }

    @Test
    fun otherUriOrSize_isReadAgain() = scope.runTest {
        loadBitmap(songUri.toString())
        val other = loadBitmap(otherSongUri.toString())
        loadBitmap(songUri.toString(), Size(1000, 1000))

        assertEquals(Color.BLUE, other.getPixel(0, 0))
        assertEquals(
            listOf(
                FakeAudioArtworkReader.Read(songUri, 128),
                FakeAudioArtworkReader.Read(otherSongUri, 128),
                FakeAudioArtworkReader.Read(songUri, 1024),
            ),
            reader.reads,
        )
    }

    @Test
    fun cancelledRequest_cancelsTheReaderAndCachesNothing() = scope.runTest {
        reader.gate = CompletableDeferred()
        var returned = false
        val request = launch {
            load(songUri.toString())
            returned = true
        }
        testScheduler.runCurrent()
        assertEquals(1, reader.reads.size)

        request.cancelAndJoin()

        assertFalse(returned)
        assertTrue(reader.cancelled)
        reader.gate = null
        loadBitmap(songUri.toString())
        assertEquals(2, reader.reads.size)
    }

    @Test
    fun size_isRoundedUpToAPowerOfTwoWithinTheLimits() {
        assertEquals(64, Size(1, 1).toAudioArtworkSizePx())
        assertEquals(128, Size(128, 128).toAudioArtworkSizePx())
        assertEquals(256, Size(129, 90).toAudioArtworkSizePx())
        assertEquals(1024, Size(1248, 1248).toAudioArtworkSizePx())
        assertEquals(1024, Size.ORIGINAL.toAudioArtworkSizePx())
    }
}
