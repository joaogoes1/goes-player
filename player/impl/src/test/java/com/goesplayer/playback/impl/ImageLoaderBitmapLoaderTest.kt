package com.goesplayer.playback.impl

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import androidx.test.core.app.ApplicationProvider
import coil3.EventListener
import coil3.ImageLoader
import coil3.key.Keyer
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Precision
import coil3.size.Size
import coil3.toBitmap
import com.goesplayer.core.designsystem.AudioArtwork
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ImageLoaderBitmapLoaderTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val songUri = "content://media/external/audio/media/1".toUri()
    private val artwork = FakeArtworkFetcherFactory()
    private val scope = TestScope(UnconfinedTestDispatcher())
    private val dispatcher = UnconfinedTestDispatcher(scope.testScheduler)
    private val imageLoader = ImageLoader.Builder(context)
        .components {
            add(Keyer<AudioArtwork> { data, _ -> data.uri.toString() })
            add(artwork)
        }
        .fetcherCoroutineContext(dispatcher)
        .decoderCoroutineContext(dispatcher)
        .diskCache(null)
        .build()
    private val serviceScope = CoroutineScope(dispatcher)
    private val loader = ImageLoaderBitmapLoader(context, imageLoader, serviceScope, dispatcher)

    @After
    fun tearDown() {
        serviceScope.cancel()
    }

    private fun pngBytes(sizePx: Int): ByteArray =
        ByteArrayOutputStream().use { output ->
            createBitmap(sizePx, sizePx).compress(Bitmap.CompressFormat.PNG, 100, output)
            output.toByteArray()
        }

    @Test
    fun loadBitmap_fetchesTheArtworkWithTheSizeLimit() = scope.runTest {
        artwork.colors[songUri] = Color.RED

        val bitmap = loader.loadBitmap(songUri).await()

        assertEquals(Color.RED, bitmap.getPixel(0, 0))
        assertEquals(listOf(FakeArtworkFetcherFactory.Fetch(songUri, Size(1024, 1024))), artwork.fetches)
    }

    @Test
    fun loadBitmap_sharesTheCacheWithTheScreens() = scope.runTest {
        artwork.colors[songUri] = Color.RED
        val onScreen = imageLoader.execute(
            ImageRequest.Builder(context)
                .data(AudioArtwork(songUri))
                .size(936)
                .precision(Precision.INEXACT)
                .build()
        ) as SuccessResult

        assertSame(onScreen.image.toBitmap(), loader.loadBitmap(songUri).await())
        assertEquals(1, artwork.fetches.size)
    }

    @Test
    fun loadBitmap_withoutArtwork_failsTheFuture() = scope.runTest {
        val failure = runCatching { loader.loadBitmap(songUri).await() }.exceptionOrNull()

        assertTrue(failure is IOException)
    }

    @Test
    fun loadBitmap_completesOutsideTheScopeDispatcher() = scope.runTest {
        artwork.colors[songUri] = Color.RED
        val gate = CompletableDeferred<Unit>()
        artwork.gate = gate
        val scopeExecutor = Executors.newSingleThreadExecutor { Thread(it, "scope") }
        val ioExecutor = Executors.newSingleThreadExecutor { Thread(it, "io") }
        val threadScope = CoroutineScope(scopeExecutor.asCoroutineDispatcher())
        val completionThread = CompletableFuture<String>()
        val loader =
            ImageLoaderBitmapLoader(context, imageLoader, threadScope, ioExecutor.asCoroutineDispatcher())

        val future = loader.loadBitmap(songUri)
        future.addListener(
            { completionThread.complete(Thread.currentThread().name) },
            MoreExecutors.directExecutor(),
        )
        artwork.started.await()
        gate.complete(Unit)
        testScheduler.advanceUntilIdle()

        assertTrue(completionThread.get(5, TimeUnit.SECONDS).startsWith("io"))
        threadScope.cancel()
        scopeExecutor.shutdown()
        ioExecutor.shutdown()
    }

    @Test
    fun loadBitmap_cancelledFuture_interruptsTheFetch() = scope.runTest {
        artwork.gate = CompletableDeferred()
        val future = loader.loadBitmap(songUri)
        artwork.started.await()

        future.cancel(true)
        artwork.gate?.complete(Unit)
        testScheduler.advanceUntilIdle()

        assertTrue(artwork.interrupted)
    }

    @Test
    fun loadBitmap_scopeCancelledWhileFetching_cancelsTheFuture() = scope.runTest {
        artwork.gate = CompletableDeferred()
        val future = loader.loadBitmap(songUri)
        artwork.started.await()
        assertFalse(future.isDone)

        serviceScope.cancel()
        testScheduler.advanceUntilIdle()

        assertTrue(future.isCancelled)
        assertTrue(artwork.interrupted)
    }

    @Test
    fun loadBitmap_scopeAlreadyCancelled_cancelsTheFuture() = scope.runTest {
        serviceScope.cancel()

        val future = loader.loadBitmap(songUri)
        testScheduler.advanceUntilIdle()

        assertTrue(future.isCancelled)
        assertEquals(0, artwork.fetches.size)
    }

    @Test
    fun decodeBitmap_limitsTheSize() = scope.runTest {
        val bitmap = loader.decodeBitmap(pngBytes(2048)).await()

        assertEquals(1024, bitmap.width)
        assertEquals(1024, bitmap.height)
    }

    @Test
    fun requests_doNotAllowHardwareBitmaps() = scope.runTest {
        val requests = mutableListOf<ImageRequest>()
        val listener = object : EventListener() {
            override fun onStart(request: ImageRequest) {
                requests += request
            }
        }
        val listenedLoader = imageLoader.newBuilder().eventListener(listener).build()
        val loader = ImageLoaderBitmapLoader(context, listenedLoader, serviceScope, dispatcher)
        artwork.colors[songUri] = Color.RED

        loader.loadBitmap(songUri).await()
        loader.decodeBitmap(pngBytes(64)).await()

        assertEquals(listOf(false, false), requests.map { it.allowHardware })
    }

    @Test
    fun supportsMimeType_followsWhatTheSystemDecodes() {
        assertTrue(loader.supportsMimeType("image/jpeg"))
        assertFalse(loader.supportsMimeType("audio/mpeg"))
    }
}
