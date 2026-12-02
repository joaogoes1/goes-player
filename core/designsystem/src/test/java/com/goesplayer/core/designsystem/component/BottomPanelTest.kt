package com.goesplayer.core.designsystem.component

import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.ComponentDialog
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertTopPositionInRootIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.goesplayer.core.designsystem.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h800dp-mdpi")
class BottomPanelTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private var dismissed = 0
    private var contentHeight by mutableStateOf(200.dp)

    @Before
    fun setUp() {
        composeTestRule.setContent {
            AppTheme {
                Dialog(onDismissRequest = { dismissed += 10 }, properties = BottomPanelDialogProperties) {
                    BottomPanel(title = "title", onDismissRequest = { dismissed++ }) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(contentHeight)
                                .testTag("content")
                        )
                    }
                }
            }
        }
    }

    private fun dialog() = composeTestRule.onNode(isDialog())

    private fun content() = composeTestRule.onNodeWithTag("content")

    private fun assertDismissed(times: Int) = composeTestRule.runOnIdle { assertEquals(times, dismissed) }

    @Test
    fun content_isAtTheBottom_andAsWideAsTheWindow() {
        content().assertWidthIsEqualTo(411.dp)
        assertEquals(dialog().getUnclippedBoundsInRoot().bottom, content().getUnclippedBoundsInRoot().bottom)
    }

    @Test
    @Config(qualifiers = "w900dp-h800dp-mdpi")
    fun content_isCentered_inWideWindows() {
        content().assertWidthIsEqualTo(640.dp)
        assertEquals(130.dp, content().getUnclippedBoundsInRoot().left)
    }

    @Test
    fun tallContent_leavesRoomToTapOutside() {
        contentHeight = 2_000.dp

        content().assertTopPositionInRootIsEqualTo(48.dp)
        dialog().performTouchInput { click(Offset(20f, 20f)) }
        assertDismissed(1)
    }

    private fun applyBottomInset(type: Int, bottom: Int) {
        val insets = WindowInsetsCompat.Builder()
            .setInsets(type, Insets.of(0, 0, 0, bottom))
            .setVisible(type, true)
            .build()
        composeTestRule.runOnIdle {
            ViewCompat.dispatchApplyWindowInsets(ShadowDialog.getLatestDialog().window!!.decorView, insets)
        }
        composeTestRule.waitForIdle()
    }

    @Test
    fun keyboard_doesNotMoveTheContent() {
        val bottom = content().getUnclippedBoundsInRoot().bottom

        applyBottomInset(WindowInsetsCompat.Type.ime(), 300)

        assertEquals(bottom, content().getUnclippedBoundsInRoot().bottom)
    }

    @Test
    fun navigationBar_pushesTheContentUp() {
        applyBottomInset(WindowInsetsCompat.Type.navigationBars(), 48)

        assertEquals(dialog().getUnclippedBoundsInRoot().bottom - 48.dp, content().getUnclippedBoundsInRoot().bottom)
    }

    @Test
    fun back_dismisses() {
        composeTestRule.runOnIdle {
            (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed()
        }

        assertDismissed(1)
    }

    @Test
    fun escape_dismissesOnce() {
        composeTestRule.runOnIdle {
            listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP).forEach { action ->
                ShadowDialog.getLatestDialog().dispatchKeyEvent(KeyEvent(action, KeyEvent.KEYCODE_ESCAPE))
            }
        }

        assertDismissed(1)
    }

    @Test
    fun tapOutside_dismisses() {
        dialog().performTouchInput { click(OUTSIDE) }

        assertDismissed(1)
    }

    @Test
    fun tapInside_keepsThePanel() {
        content().performTouchInput { click() }

        assertDismissed(0)
    }

    @Test
    fun dragFromOutsideToTheContent_keepsThePanel() {
        dialog().performTouchInput {
            down(OUTSIDE)
            moveTo(Offset(200f, 700f))
            up()
        }

        assertDismissed(0)
    }

    @Test
    fun dragFromTheContentToOutside_keepsThePanel() {
        dialog().performTouchInput {
            down(Offset(200f, 700f))
            moveTo(OUTSIDE)
            up()
        }

        assertDismissed(0)
    }

    private companion object {
        val OUTSIDE = Offset(20f, 40f)
    }
}
