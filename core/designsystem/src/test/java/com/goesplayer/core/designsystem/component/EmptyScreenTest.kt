package com.goesplayer.core.designsystem.component

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.height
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
class EmptyScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun setScreen(text: String) {
        composeTestRule.setContent { AppTheme { EmptyScreen(text = text) } }
    }

    private fun root() = composeTestRule.onNode(isRoot()).getUnclippedBoundsInRoot()

    @Test
    @Config(qualifiers = "w320dp-h640dp-mdpi")
    fun message_isInTheMiddleOfTheScreen() {
        setScreen(MESSAGE)

        val text = composeTestRule.onNodeWithText(MESSAGE).assertIsDisplayed().getUnclippedBoundsInRoot()
        assertEquals((root().height / 2).value, ((text.top + text.bottom) / 2).value, 1f)
    }

    @Test
    @Config(qualifiers = "w320dp-h100dp-mdpi", fontScale = 2f)
    fun message_thatDoesNotFit_scrolls() {
        setScreen(MESSAGE)

        composeTestRule.onNode(hasScrollAction()).assertExists()
        val text = composeTestRule.onNodeWithText(MESSAGE).getUnclippedBoundsInRoot()
        assertTrue("$text", text.height > root().height && text.top >= root().top)
    }

    private companion object {
        const val MESSAGE = "Nenhum gênero musical encontrado"
    }
}
