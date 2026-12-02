package com.goesplayer.playlists.impl.ui

import androidx.activity.ComponentActivity
import androidx.activity.ComponentDialog
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.goesplayer.core.designsystem.AppColorScheme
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
import org.robolectric.shadows.ShadowDialog

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "pt-rBR-w360dp-h640dp-mdpi")
class DeletePlaylistDialogTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val calls = mutableListOf<String>()

    private fun setDialog(name: String = "Domingo") {
        composeTestRule.setContent {
            AppTheme {
                DeletePlaylistDialog(
                    name = name,
                    onConfirm = { calls += "confirm" },
                    onDismiss = { calls += "dismiss" },
                )
            }
        }
    }

    private fun button(text: String) = composeTestRule.onNode(hasText(text) and hasClickAction())

    @Test
    fun title_isAHeadingWithTheName() {
        setDialog()

        composeTestRule.onNode(hasText("Excluir “Domingo”?") and isHeading()).assertIsDisplayed()
        composeTestRule
            .onNodeWithText("A playlist será apagada. As músicas continuam no dispositivo e na sua biblioteca.")
            .assertIsDisplayed()
    }

    @Test
    fun nameWithFormatCharacters_isShownAsItIs() {
        setDialog(name = "100% \$s")

        composeTestRule.onNodeWithText("Excluir “100% \$s”?").assertIsDisplayed()
    }

    @Test
    fun delete_confirms() {
        setDialog()

        button("Excluir playlist").performClick()

        assertEquals(listOf("confirm"), calls)
    }

    @Test
    fun cancel_dismisses() {
        setDialog()

        button("Cancelar").performClick()

        assertEquals(listOf("dismiss"), calls)
    }

    @Test
    fun back_dismisses() {
        setDialog()

        composeTestRule.runOnIdle {
            (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed()
        }

        composeTestRule.runOnIdle { assertEquals(listOf("dismiss"), calls) }
    }

    @Test
    fun onlyDelete_hasTheDangerColor() {
        setDialog()

        assertTrue(hasColor("Excluir playlist"))
        assertFalse(hasColor("Cancelar"))
    }

    private fun hasColor(button: String): Boolean {
        val pixels = button(button).captureToImage().toPixelMap()
        return (0 until pixels.width).any { pixels[it, pixels.height / 2] == AppColorScheme.error }
    }

    @Test
    fun touchTargets_haveAtLeast48Dp() {
        setDialog()

        button("Excluir playlist").assertHeightIsAtLeast(48.dp)
        button("Cancelar").assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun buttons_areStacked_withDeleteFirst() {
        setDialog()

        val delete = button("Excluir playlist").getUnclippedBoundsInRoot()
        val cancel = button("Cancelar").getUnclippedBoundsInRoot()
        assertTrue(delete.bottom <= cancel.top)
        assertEquals(delete.left, cancel.left)
        assertEquals(delete.right, cancel.right)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w320dp-h640dp-mdpi", fontScale = 2f)
    fun largeFont_cutsNoText_andReachesTheButtons() {
        setDialog(name = "Nome de playlist com quarenta caracteres")

        composeTestRule.textLayouts().forEach { assertFalse(it.text, it.isCut) }
        button("Cancelar").performScrollTo().assertIsDisplayed()
        button("Excluir playlist").performScrollTo().assertIsDisplayed()
    }
}
