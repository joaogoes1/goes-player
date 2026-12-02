package com.goesplayer.core.designsystem

import android.content.ContentProvider
import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.content.res.AssetFileDescriptor
import android.database.Cursor
import android.graphics.Point
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.OperationCanceledException
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import androidx.core.net.toUri
import androidx.core.os.BundleCompat
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [29, 31, 37])
class ThumbnailAudioArtworkReaderTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val songUri = "content://media/external/audio/media/1".toUri()
    private lateinit var provider: FakeThumbnailProvider
    private lateinit var reader: AudioArtworkReader

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        provider = Robolectric.setupContentProvider(FakeThumbnailProvider::class.java, MediaStore.AUTHORITY)
        reader = audioArtworkReader(context, Dispatchers.IO)
    }

    private fun thumbnail(bytes: ByteArray): File = folder.newFile().apply { writeBytes(bytes) }

    @Test
    fun usesTheThumbnailReader() {
        assertTrue(reader is ThumbnailAudioArtworkReader)
    }

    @Test
    fun artworkFound_asksForTheSizeAndScalesDownWhatCameTooBig() = runTest {
        provider.thumbnail = thumbnail(artworkBytes(512))

        val bitmap = requireNotNull(reader.read(songUri, 128))

        assertEquals(Point(128, 128), provider.requestedSize)
        assertEquals(128, bitmap.width)
        assertEquals(128, bitmap.height)
    }

    @Test
    fun songWithoutArtworkOrDeletedFile_failsWithIOException() = runTest {
        provider.failure = FileNotFoundException("No thumbnail")

        assertReadFails()
    }

    @Test
    fun accessDenied_failsWithIOException() = runTest {
        provider.failure = SecurityException("No access")

        assertReadFails()
    }

    @Test
    fun unreadableThumbnail_failsWithIOException() = runTest {
        provider.thumbnail = thumbnail(byteArrayOf(1, 2, 3))

        assertReadFails()
    }

    @Test
    fun cancelledWhileTheProviderWorks_cancelsTheSignalAndKeepsTheCancellation() = runTest {
        assertCancelled()
    }

    @Test
    fun cancelledAfterTheProviderAnswered_keepsTheCancellation() = runTest {
        provider.thumbnail = thumbnail(artworkBytes(512))

        assertCancelled()
    }

    @Test
    fun parallelReads_areLimited() = runTest {
        provider.thumbnail = thumbnail(artworkBytes(64))
        provider.holdFor = 50

        (1..12).map { async { reader.read(songUri, 128) } }.awaitAll()

        assertEquals(4, provider.maxParallelOpens)
    }

    private suspend fun assertReadFails() {
        assertTrue(runCatching { reader.read(songUri, 128) }.exceptionOrNull() is IOException)
    }

    private suspend fun assertCancelled() = coroutineScope {
        provider.waitForCancellation = true
        val returned = AtomicBoolean(false)
        val failure = AtomicReference<Throwable>()
        val read = launch(Dispatchers.Default) {
            runCatching { reader.read(songUri, 128) }
                .onSuccess { returned.set(true) }
                .onFailure(failure::set)
        }
        assertTrue(provider.opened.await(5, TimeUnit.SECONDS))

        read.cancelAndJoin()

        assertFalse(returned.get())
        assertTrue(failure.get() is CancellationException)
        assertTrue(provider.signalCancelled)
    }
}

class FakeThumbnailProvider : ContentProvider() {

    var thumbnail: File? = null

    var failure: Exception? = null

    var waitForCancellation = false

    var requestedSize: Point? = null
        private set

    var holdFor = 0L

    private val parallelOpens = AtomicInteger()

    private val mostParallelOpens = AtomicInteger()

    val maxParallelOpens get() = mostParallelOpens.get()

    val opened = CountDownLatch(1)

    @Volatile
    var signalCancelled = false
        private set

    override fun openTypedAssetFile(
        uri: Uri,
        mimeTypeFilter: String,
        opts: Bundle?,
        signal: CancellationSignal?,
    ): AssetFileDescriptor {
        requestedSize = opts?.let {
            BundleCompat.getParcelable(it, ContentResolver.EXTRA_SIZE, Point::class.java)
        }
        failure?.let { throw it }
        if (waitForCancellation) {
            val cancelled = CountDownLatch(1)
            requireNotNull(signal).setOnCancelListener { cancelled.countDown() }
            opened.countDown()
            signalCancelled = cancelled.await(5, TimeUnit.SECONDS)
            if (thumbnail == null) throw OperationCanceledException()
        }
        if (holdFor > 0) {
            val parallel = parallelOpens.incrementAndGet()
            mostParallelOpens.accumulateAndGet(parallel, ::maxOf)
            Thread.sleep(holdFor)
            parallelOpens.decrementAndGet()
        }
        val file = ParcelFileDescriptor.open(requireNotNull(thumbnail), ParcelFileDescriptor.MODE_READ_ONLY)
        return AssetFileDescriptor(file, 0, AssetFileDescriptor.UNKNOWN_LENGTH)
    }

    override fun onCreate() = true
    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? = null

    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ) = 0
}
