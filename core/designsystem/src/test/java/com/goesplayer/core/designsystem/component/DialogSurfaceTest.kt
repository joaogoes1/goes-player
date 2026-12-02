package com.goesplayer.core.designsystem.component

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.goesplayer.core.designsystem.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DialogSurfaceTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private var buttonWidth by mutableStateOf(80.dp)
    private var textHeight by mutableStateOf(20.dp)
    private var layoutDirection by mutableStateOf(LayoutDirection.Ltr)
    private var hasDismissButton by mutableStateOf(true)

    @Before
    fun setUp() {
        composeTestRule.setContent {
            AppTheme {
                CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                    Box(Modifier.size(width = 300.dp, height = 400.dp)) {
                        DialogSurface(
                            title = { Text("title") },
                            text = { Box(Modifier.size(width = 252.dp, height = textHeight)) },
                            confirmButton = { Button("confirm") },
                            dismissButton = if (hasDismissButton) ({ Button("dismiss") }) else null,
                            scrollable = true,
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun Button(tag: String) {
        Box(
            Modifier
                .width(buttonWidth)
                .height(48.dp)
                .testTag(tag)
        )
    }

    private fun bounds(tag: String) = composeTestRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()

    @Test
    fun buttonsThatFit_stayInARow_withTheConfirmationAtTheEnd() {
        val confirm = bounds("confirm")
        val dismiss = bounds("dismiss")

        assertEquals(dismiss.top, confirm.top)
        assertEquals(dismiss.right + 8.dp, confirm.left)
        assertEquals(276.dp, confirm.right)
    }

    @Test
    fun buttonsThatDoNotFit_areStacked_withTheConfirmationFirst() {
        buttonWidth = 140.dp

        val confirm = bounds("confirm")
        val dismiss = bounds("dismiss")
        assertEquals(confirm.bottom + 8.dp, dismiss.top)
        assertEquals(276.dp, confirm.right)
        assertEquals(276.dp, dismiss.right)
    }

    @Test
    fun rightToLeft_mirrorsTheRow() {
        layoutDirection = LayoutDirection.Rtl

        val confirm = bounds("confirm")
        val dismiss = bounds("dismiss")
        assertEquals(dismiss.top, confirm.top)
        assertTrue("$confirm $dismiss", confirm.right < dismiss.left)
        assertEquals(24.dp, confirm.left)
    }

    @Test
    fun onlyTheConfirmation_staysAtTheEnd() {
        hasDismissButton = false

        assertEquals(276.dp, bounds("confirm").right)
    }

    @Test
    fun contentTallerThanTheScreen_scrollsToTheButtons() {
        textHeight = 2000.dp

        composeTestRule.onNodeWithTag("confirm").performScrollTo().assertIsDisplayed()
    }
}
