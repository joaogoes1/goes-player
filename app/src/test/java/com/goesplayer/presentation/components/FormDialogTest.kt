package com.goesplayer.presentation.components

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.goesplayer.core.designsystem.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FormDialogTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private var dismissed = 0
    private var extraHeight by mutableStateOf(0.dp)

    @Before
    fun setUp() {
        composeTestRule.setContent {
            AppTheme {
                FormDialog(
                    onDismissRequest = { dismissed++ },
                    title = { Text("title") },
                    text = { Text("text", modifier = Modifier.padding(bottom = extraHeight)) },
                    confirmButton = { Text("confirm") },
                    dismissButton = { Text("dismiss") },
                )
            }
        }
    }

    @Test
    fun clickOutside_dismisses() {
        composeTestRule.onNode(isDialog()).performTouchInput { click(Offset(1f, 1f)) }

        composeTestRule.runOnIdle { assertEquals(1, dismissed) }
    }

    @Test
    fun contentTallerThanTheScreen_scrollsToTheButtons() {
        extraHeight = 2000.dp

        composeTestRule.onNodeWithText("confirm").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun clickInside_keepsTheDialog() {
        composeTestRule.onNodeWithText("text").performTouchInput { click() }

        composeTestRule.runOnIdle { assertEquals(0, dismissed) }
    }
}
