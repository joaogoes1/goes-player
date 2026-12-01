package com.goesplayer.playlists.impl.ui.detail

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.goesplayer.core.designsystem.AppColorScheme
import com.goesplayer.core.designsystem.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "mdpi")
class PlaylistCoverTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun setCover(count: Int) = composeTestRule.setContent {
        AppTheme {
            Box(Modifier.testTag("cover")) {
                PlaylistCover(List(count) { "content://media/external/audio/media/$it" }, 120.dp)
            }
        }
    }

    private fun hasIconAt(x: Int, y: Int): Boolean {
        val pixels = composeTestRule.onNodeWithTag("cover").captureToImage().toPixelMap()
        return pixels[x, y] == AppColorScheme.onSurfaceVariant
    }

    private fun artworkAt(vararg points: Int): List<Boolean> =
        points.flatMap { y -> points.map { x -> hasIconAt(x, y) } }

    @Test
    fun oneCover_fillsTheWholeArea() {
        setCover(1)

        assertEquals(listOf(true, true, true, true), artworkAt(45, 75))
        assertEquals(listOf(false, false, false, false), artworkAt(22, 97))
    }

    @Test
    fun fourCovers_fillOneCornerEach() {
        setCover(4)

        assertEquals(listOf(true, true, true, true), artworkAt(22, 97))
        assertEquals(listOf(false, false, false, false), artworkAt(50, 70))
    }

    @Test
    fun noCover_showsThePlaylistIcon() {
        setCover(0)

        assertEquals(listOf(true, false, true), listOf(47, 52, 57).map { hasIconAt(45, it) })
    }
}
