package com.goesplayer.core.designsystem.component

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.goesplayer.core.designsystem.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h800dp-mdpi")
class AppDialogTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private var dismissed = 0

    @Before
    fun setUp() {
        composeTestRule.setContent {
            AppTheme {
                AppDialog(onDismissRequest = { dismissed++ }) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .testTag("content")
                    )
                }
            }
        }
    }

    private fun dialog() = composeTestRule.onNode(isDialog())

    private fun assertDismissed(times: Int) = composeTestRule.runOnIdle { assertEquals(times, dismissed) }

    @Test
    fun tapOutside_dismisses() {
        dialog().performTouchInput { click(OUTSIDE) }

        assertDismissed(1)
    }

    @Test
    fun secondTapOutside_afterADrag_dismisses() {
        dialog().performTouchInput {
            down(OUTSIDE)
            moveBy(Offset(80f, 0f))
            up()
        }
        dialog().performTouchInput { click(OUTSIDE) }

        assertDismissed(1)
    }

    @Test
    fun aFewPixelsOfMovement_areStillATap() {
        dialog().performTouchInput {
            down(OUTSIDE)
            moveBy(Offset(viewConfiguration.touchSlop / 2, 0f))
            up()
        }

        assertDismissed(1)
    }

    @Test
    fun dragOutside_keepsTheDialog() {
        dialog().performTouchInput {
            down(OUTSIDE)
            repeat(4) { moveBy(Offset(0f, 20f)) }
            up()
        }

        assertDismissed(0)
    }

    @Test
    fun dragOutside_backToTheStart_keepsTheDialog() {
        dialog().performTouchInput {
            down(OUTSIDE)
            moveBy(Offset(80f, 0f))
            moveBy(Offset(-80f, 0f))
            up()
        }

        assertDismissed(0)
    }

    @Test
    fun dragFromTheContentToOutside_keepsTheDialog() {
        dialog().performTouchInput {
            down(center)
            moveTo(OUTSIDE)
            up()
        }

        assertDismissed(0)
    }

    @Test
    fun dragFromOutsideToTheContent_keepsTheDialog() {
        dialog().performTouchInput {
            down(OUTSIDE)
            moveTo(center)
            up()
        }

        assertDismissed(0)
    }

    @Test
    fun twoFingersOutside_keepTheDialog() {
        dialog().performTouchInput {
            down(0, OUTSIDE)
            down(1, OUTSIDE + Offset(4f, 0f))
            up(1)
            up(0)
        }

        assertDismissed(0)
    }

    @Test
    fun oneFingerOutsideAndThenOneInside_keepTheDialog() {
        dialog().performTouchInput {
            down(0, OUTSIDE)
            down(1, center)
            up(1)
            up(0)
        }

        assertDismissed(0)
    }

    @Test
    fun oneFingerInsideAndThenOneOutside_keepTheDialog() {
        dialog().performTouchInput {
            down(0, center)
            down(1, OUTSIDE)
            up(0)
            up(1)
        }

        assertDismissed(0)
    }

    @Test
    fun cancelledTouch_keepsTheDialog() {
        dialog().performTouchInput {
            down(OUTSIDE)
            cancel()
        }

        assertDismissed(0)
    }

    @Test
    fun tapInside_keepsTheDialog() {
        composeTestRule.onNodeWithTag("content").performTouchInput { click() }

        assertDismissed(0)
    }

    @Test
    fun content_isAtMostAsWideAsTheLayout() {
        composeTestRule.onNodeWithTag("content").assertWidthIsEqualTo(342.dp)
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-mdpi")
    fun content_keepsAMarginInNarrowScreens() {
        composeTestRule.onNodeWithTag("content").assertWidthIsEqualTo(272.dp)
    }

    private companion object {
        val OUTSIDE = Offset(20f, 40f)
    }
}
