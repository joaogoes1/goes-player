package com.goesplayer.library.impl.ui.artists

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.unit.dp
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

    private fun rowsWith(color: Color, size: Int = 48): List<Int> {
        val pixels = composeTestRule.onNodeWithTag("avatar").captureToImage().toPixelMap()
        assertEquals(size, pixels.width)
        assertEquals(size, pixels.height)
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
    fun initialsAndIcon_growWithTheAvatar() {
        var name: String? by mutableStateOf("Hilda Hilst")
        composeTestRule.setContent {
            AppTheme { Box(Modifier.testTag("avatar")) { ArtistAvatar(name, size = 144.dp) } }
        }

        val initials = rowsWith(AppColorScheme.onSurface, size = 144)
        assertTrue("$initials", initials.size in 24..60)
        assertEquals(72f, (initials.first() + initials.last()) / 2f, 6f)

        name = null

        val icon = rowsWith(AppColorScheme.onSurfaceVariant, size = 144)
        assertTrue("$icon", icon.size in 40..72)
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
