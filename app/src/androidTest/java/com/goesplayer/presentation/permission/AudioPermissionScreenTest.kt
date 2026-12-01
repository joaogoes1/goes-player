package com.goesplayer.presentation.permission

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.goesplayer.R
import com.goesplayer.core.designsystem.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AudioPermissionScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private var requestPermissionClicks = 0
    private var openSettingsClicks = 0

    private fun setScreen(state: AudioPermissionState) {
        composeTestRule.setContent {
            AppTheme {
                AudioPermissionScreen(
                    state = state,
                    onRequestPermission = { requestPermissionClicks++ },
                    onOpenSettings = { openSettingsClicks++ },
                )
            }
        }
    }

    private fun string(id: Int) = composeTestRule.activity.getString(id)

    @Test
    fun denied_showsAllowButton_andRequestsPermissionOnClick() {
        setScreen(AudioPermissionState.Denied)

        composeTestRule.onNodeWithTag(AUDIO_PERMISSION_SCREEN_TAG).assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.audio_permission_description)).assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.audio_permission_open_settings_button)).assertDoesNotExist()
        composeTestRule.onNodeWithText(string(R.string.audio_permission_allow_button)).performClick()

        assertEquals(1, requestPermissionClicks)
        assertEquals(0, openSettingsClicks)
    }

    @Test
    fun permanentlyDenied_showsSettingsButton_andOpensSettingsOnClick() {
        setScreen(AudioPermissionState.PermanentlyDenied)

        composeTestRule.onNodeWithText(string(R.string.audio_permission_permanently_denied_description)).assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.audio_permission_allow_button)).assertDoesNotExist()
        composeTestRule.onNodeWithText(string(R.string.audio_permission_open_settings_button)).performClick()

        assertEquals(1, openSettingsClicks)
        assertEquals(0, requestPermissionClicks)
    }
}
