package com.goesplayer.presentation.permission

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import com.goesplayer.R
import com.goesplayer.core.designsystem.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AudioPermissionGateTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val controller = FakeAudioPermissionController()
    private var permissionGrantedCalls = 0

    private fun setGate(initialState: AudioPermissionState) {
        controller.state = initialState
        composeTestRule.setContent {
            AppTheme {
                AudioPermissionGate(
                    onPermissionGranted = { permissionGrantedCalls++ },
                    controller = controller,
                ) {
                    Text(CONTENT)
                }
            }
        }
        composeTestRule.waitForIdle()
    }

    private fun string(id: Int) = composeTestRule.activity.getString(id)

    /** Simulates leaving the app (system dialog or Settings) and coming back. */
    private fun pauseAndResume() {
        composeTestRule.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        composeTestRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        composeTestRule.waitForIdle()
    }

    @Test
    fun granted_showsContent_andNotifiesWithoutRequesting() {
        setGate(AudioPermissionState.Granted)

        composeTestRule.onNodeWithText(CONTENT).assertIsDisplayed()
        composeTestRule.onNodeWithTag(AUDIO_PERMISSION_SCREEN_TAG).assertDoesNotExist()
        assertEquals(1, permissionGrantedCalls)
        assertEquals(0, controller.requestCalls)
    }

    @Test
    fun notRequested_requestsAutomatically_andShowsNothingWhileWaiting() {
        setGate(AudioPermissionState.NotRequested)

        assertEquals(1, controller.requestCalls)
        composeTestRule.onNodeWithText(CONTENT).assertDoesNotExist()
        composeTestRule.onNodeWithTag(AUDIO_PERMISSION_SCREEN_TAG).assertDoesNotExist()
        assertEquals(0, permissionGrantedCalls)
    }

    @Test
    fun userDeniesDialog_showsPermissionScreen() {
        setGate(AudioPermissionState.NotRequested)

        controller.answer(AudioPermissionState.Denied)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag(AUDIO_PERMISSION_SCREEN_TAG).assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.audio_permission_allow_button)).assertIsDisplayed()
        assertEquals(1, controller.requestCalls)
    }

    @Test
    fun userGrantsDialog_showsContent_andNotifiesOnResume() {
        setGate(AudioPermissionState.NotRequested)

        controller.answer(AudioPermissionState.Granted)
        pauseAndResume()

        composeTestRule.onNodeWithText(CONTENT).assertIsDisplayed()
        assertEquals(1, permissionGrantedCalls)
    }

    @Test
    fun denied_clickingAllow_requestsAgain() {
        setGate(AudioPermissionState.Denied)
        assertEquals(0, controller.requestCalls)

        composeTestRule.onNodeWithText(string(R.string.audio_permission_allow_button)).performClick()

        assertEquals(1, controller.requestCalls)
    }

    @Test
    fun permanentlyDenied_clickingOpenSettings_opensSettings() {
        setGate(AudioPermissionState.PermanentlyDenied)

        composeTestRule.onNodeWithText(string(R.string.audio_permission_open_settings_button)).performClick()

        assertEquals(1, controller.openSettingsCalls)
        assertEquals(0, controller.requestCalls)
    }

    @Test
    fun permanentlyDenied_grantedInSettings_showsContentOnReturn() {
        setGate(AudioPermissionState.PermanentlyDenied)

        controller.state = AudioPermissionState.Granted
        pauseAndResume()

        composeTestRule.onNodeWithText(CONTENT).assertIsDisplayed()
        assertEquals(1, permissionGrantedCalls)
    }

    @Test
    fun granted_revokedWhilePaused_showsPermissionScreenOnResume() {
        setGate(AudioPermissionState.Granted)

        controller.state = AudioPermissionState.PermanentlyDenied
        pauseAndResume()

        composeTestRule.onNodeWithTag(AUDIO_PERMISSION_SCREEN_TAG).assertIsDisplayed()
        composeTestRule.onNodeWithText(CONTENT).assertDoesNotExist()
        assertEquals(1, permissionGrantedCalls)
    }

    private companion object {
        const val CONTENT = "app content"
    }
}

private class FakeAudioPermissionController : AudioPermissionController {
    var state: AudioPermissionState = AudioPermissionState.NotRequested
    var requestCalls = 0
    var openSettingsCalls = 0
    private var pendingResult: (() -> Unit)? = null

    override fun currentState() = state

    override fun requestPermission(onResult: () -> Unit) {
        requestCalls++
        pendingResult = onResult
    }

    override fun openAppSettings() {
        openSettingsCalls++
    }

    fun answer(newState: AudioPermissionState) {
        state = newState
        checkNotNull(pendingResult) { "No permission request is pending" }.invoke()
        pendingResult = null
    }
}
