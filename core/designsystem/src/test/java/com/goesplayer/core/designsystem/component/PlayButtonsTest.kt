package com.goesplayer.core.designsystem.component

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.LayoutDirection
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.then
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.goesplayer.core.designsystem.AppTheme
import com.goesplayer.core.testing.isCut
import com.goesplayer.core.testing.text
import com.goesplayer.core.testing.textLayouts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "pt-rBR-w312dp-h640dp-mdpi")
class PlayButtonsTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val events = mutableListOf<String>()

    private fun setButtons(
        fontScale: Float = 1f,
        direction: LayoutDirection = LayoutDirection.Ltr,
        modifier: Modifier = Modifier,
    ) {
        composeTestRule.setContent {
            DeviceConfigurationOverride(
                DeviceConfigurationOverride.FontScale(fontScale) then
                    DeviceConfigurationOverride.LayoutDirection(direction),
            ) {
                AppTheme {
                    PlayButtons(
                        onPlayClick = { events += "play" },
                        onShuffleClick = { events += "shuffle" },
                        modifier = modifier,
                    )
                }
            }
        }
    }

    private fun button(text: String) = composeTestRule.onNode(
        SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button) and hasText(text)
    )

    private fun play() = button("Tocar").getUnclippedBoundsInRoot()

    private fun shuffle() = button("Aleatório").getUnclippedBoundsInRoot()

    private fun assertWhole() {
        val layouts = composeTestRule.textLayouts()
        assertEquals(listOf("Tocar", "Aleatório"), layouts.map { it.text })
        layouts.forEach {
            assertFalse(it.text, it.isCut)
            assertEquals(it.text, 1, it.lineCount)
        }
    }

    @Test
    fun clicks_reachTheRightAction() {
        setButtons()

        button("Aleatório").performClick()
        button("Tocar").performClick()

        assertEquals(listOf("shuffle", "play"), events)
    }

    @Test
    fun buttons_shareTheWidth() {
        setButtons()

        assertEquals(0.dp, play().left)
        assertEquals(312.dp, shuffle().right)
        assertEquals(12.dp, shuffle().left - play().right)
        assertEquals(play().width, shuffle().width)
        listOf(play(), shuffle()).forEach { assertEquals(48.dp, it.height) }
        assertWhole()
    }

    @Test
    fun rightToLeft_startsWithPlayOnTheRight() {
        setButtons(direction = LayoutDirection.Rtl)

        assertEquals(312.dp, play().right)
        assertEquals(0.dp, shuffle().left)
    }

    @Test
    fun largeFont_stacksTheButtonsWithWholeTexts() {
        setButtons(fontScale = 2f)

        assertStacked()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w220dp-h640dp-mdpi")
    fun narrowScreen_stacksTheButtons() {
        setButtons()

        assertStacked()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w640dp-h320dp-mdpi")
    fun largeFont_onAWideScreen_keepsThemSideBySide() {
        setButtons(fontScale = 2f)

        assertEquals(play().top, shuffle().top)
        assertEquals(play().height, shuffle().height)
        assertWhole()
    }

    @Test
    fun unboundedWidth_wrapsTheButtonsSideBySide() {
        setButtons(modifier = Modifier.wrapContentSize(Alignment.TopStart, unbounded = true))

        assertEquals(play().top, shuffle().top)
        assertEquals(12.dp, shuffle().left - play().right)
        assertEquals(play().width, shuffle().width)
        assertTrue("${shuffle()}", shuffle().right < 312.dp)
        assertWhole()
    }

    @Test
    fun maxIntrinsicWidth_isTheButtonsSideBySide() {
        setButtons(modifier = Modifier.width(IntrinsicSize.Max))

        assertEquals(play().top, shuffle().top)
        assertEquals(12.dp, shuffle().left - play().right)
        assertWhole()
    }

    @Test
    fun minIntrinsicWidth_isTheButtonsStacked() {
        setButtons(modifier = Modifier.wrapContentSize(Alignment.TopStart).width(IntrinsicSize.Min))

        assertStacked()
    }

    @Test
    fun intrinsicHeight_isWholeWhenStacked() {
        setButtons(fontScale = 2f, modifier = Modifier.testTag("buttons").height(IntrinsicSize.Min))

        assertStacked()
        assertEquals(shuffle().bottom, composeTestRule.onNodeWithTag("buttons").getUnclippedBoundsInRoot().bottom)
    }

    private fun assertStacked() {
        assertEquals(8.dp, shuffle().top - play().bottom)
        assertEquals(play().width, shuffle().width)
        assertEquals(0.dp, play().left)
        listOf(play(), shuffle()).forEach { assertTrue("$it", it.height >= 48.dp) }
        assertWhole()
    }
}
