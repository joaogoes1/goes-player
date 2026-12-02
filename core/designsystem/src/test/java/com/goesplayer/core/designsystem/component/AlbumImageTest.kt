package com.goesplayer.core.designsystem.component

import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.test.core.app.ApplicationProvider
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import com.goesplayer.core.designsystem.AppTheme
import com.goesplayer.core.designsystem.FakeAudioArtworkReader
import com.goesplayer.core.designsystem.audioArtworkImageLoader
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(DelicateCoilApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "mdpi")
class AlbumImageTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val songUri = "content://media/external/audio/media/1".toUri()
    private val otherSongUri = "content://media/external/audio/media/2".toUri()
    private val reader = FakeAudioArtworkReader().apply {
        addArtwork(songUri, android.graphics.Color.RED)
        addArtwork(otherSongUri, android.graphics.Color.BLUE)
    }
    private val tag get() = if (recomposed) "recomposed cover" else "cover"
    private var uri by mutableStateOf<Uri?>(null)
    private var recomposed by mutableStateOf(false)
    private var background = Color.Unspecified
    private var disc = Color.Unspecified

    @Before
    fun setUp() {
        SingletonImageLoader.setUnsafe(
            audioArtworkImageLoader(ApplicationProvider.getApplicationContext(), Dispatchers.Unconfined, reader)
        )
    }

    @After
    fun tearDown() {
        SingletonImageLoader.reset()
    }

    private fun setAlbumImage(initialUri: Uri?, placeholderSize: Dp = Dp.Infinity) {
        uri = initialUri
        composeTestRule.setContent {
            AppTheme {
                background = MaterialTheme.colorScheme.surfaceContainerHigh
                disc = MaterialTheme.colorScheme.onSurfaceVariant
                AlbumImage(
                    modifier = Modifier.size(48.dp).testTag(tag),
                    albumUri = uri,
                    placeholderSize = placeholderSize,
                )
            }
        }
    }

    private fun pixels(): PixelMap {
        composeTestRule.waitForIdle()
        return composeTestRule.onNodeWithTag(tag).captureToImage().toPixelMap()
    }

    private fun assertDiscShown() {
        val pixels = pixels()
        assertEquals(background, pixels[1, 1])
        assertEquals(disc, pixels[24, 8])
    }

    private fun assertArtworkShown(color: Color) {
        val pixels = pixels()
        assertEquals(color, pixels[1, 1])
        assertEquals(color, pixels[24, 8])
    }

    @Test
    fun withoutUri_showsTheDisc() {
        setAlbumImage(null)

        assertDiscShown()
        assertEquals(0, reader.reads.size)
    }

    @Test
    fun disc_canBeSmallerAndStaysInTheMiddle() {
        setAlbumImage(null, placeholderSize = 24.dp)

        val pixels = pixels()
        assertEquals(background, pixels[24, 8])
        assertEquals(background, pixels[8, 24])
        assertEquals(disc, pixels[24, 16])
        assertEquals(disc, pixels[16, 24])
        assertEquals(disc, pixels[31, 24])
        assertEquals(disc, pixels[24, 31])
    }

    @Test
    fun aSmallerDisc_doesNotShrinkTheArtwork() {
        setAlbumImage(songUri, placeholderSize = 24.dp)

        assertArtworkShown(Color.Red)
    }

    @Test
    fun artworkFound_replacesTheDiscAndIsReadInTheSizeShown() {
        setAlbumImage(songUri)

        assertArtworkShown(Color.Red)
        assertEquals(listOf(FakeAudioArtworkReader.Read(songUri, 64)), reader.reads)
    }

    @Test
    fun artworkMissing_showsTheDisc() {
        setAlbumImage("content://media/external/audio/media/3".toUri())

        assertDiscShown()
        assertEquals(1, reader.reads.size)
    }

    @Test
    fun whileLoading_showsTheDiscAndThenTheArtwork() {
        val gate = CompletableDeferred<Unit>()
        reader.gate = gate
        setAlbumImage(songUri)
        assertDiscShown()

        gate.complete(Unit)

        assertArtworkShown(Color.Red)
    }

    @Test
    fun recomposition_keepsTheArtworkWithoutReadingAgain() {
        setAlbumImage(songUri)
        assertArtworkShown(Color.Red)

        recomposed = true
        uri = songUri.toString().toUri()

        assertArtworkShown(Color.Red)
        assertEquals(1, reader.reads.size)
    }

    @Test
    fun otherUri_dropsThePreviousArtworkWhileLoading() {
        setAlbumImage(songUri)
        assertArtworkShown(Color.Red)
        val gate = CompletableDeferred<Unit>()
        reader.gate = gate

        uri = otherSongUri
        assertDiscShown()

        gate.complete(Unit)
        assertArtworkShown(Color.Blue)
    }

    @Test
    fun leavingTheScreen_cancelsTheReading() {
        reader.gate = CompletableDeferred()
        setAlbumImage(songUri)
        composeTestRule.waitForIdle()
        assertEquals(1, reader.reads.size)

        uri = null

        composeTestRule.waitForIdle()
        assertTrue(reader.cancelled)
    }
}
