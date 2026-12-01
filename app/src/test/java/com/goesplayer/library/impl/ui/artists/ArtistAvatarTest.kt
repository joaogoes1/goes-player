package com.goesplayer.library.impl.ui.artists

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.goesplayer.core.designsystem.AppColorScheme
import com.goesplayer.core.designsystem.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w320dp-h640dp-mdpi")
class ArtistAvatarTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun setAvatar(name: String?, fontScale: Float = 1f) {
        composeTestRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
                AppTheme {
                    Box(Modifier.testTag("avatar")) { ArtistAvatar(name) }
                }
            }
        }
    }

    private fun rowsWith(color: Color): List<Int> {
        val pixels = composeTestRule.onNodeWithTag("avatar").captureToImage().toPixelMap()
        assertEquals(48, pixels.width)
        assertEquals(48, pixels.height)
        return (0 until pixels.height).filter { y -> (0 until pixels.width).any { x -> pixels[x, y] == color } }
    }

    private fun assertInitialsFit() {
        val rows = rowsWith(AppColorScheme.onSurface)
        assertTrue("$rows", rows.size in 8..20)
        assertEquals(24f, (rows.first() + rows.last()) / 2f, 2f)
    }

    @Test
    fun initials_areInTheMiddle() {
        setAvatar("Hilda Hilst")

        assertInitialsFit()
    }

    @Test
    fun largeFont_keepsTheInitialsInsideTheAvatar() {
        setAvatar("Hilda Hilst", fontScale = 2f)

        assertInitialsFit()
    }

    @Test
    fun withoutInitials_showsAnIcon() {
        setAvatar(null)

        assertEquals(emptyList<Int>(), rowsWith(AppColorScheme.onSurface))
        assertTrue(rowsWith(AppColorScheme.onSurfaceVariant).isNotEmpty())
    }

    @Test
    fun nameWithoutLetters_showsAnIcon() {
        setAvatar("???")

        assertTrue(rowsWith(AppColorScheme.onSurfaceVariant).isNotEmpty())
    }

    @Test
    fun initials_areNotRead() {
        setAvatar("Hilda Hilst")

        composeTestRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)).assertCountEquals(0)
    }
}
