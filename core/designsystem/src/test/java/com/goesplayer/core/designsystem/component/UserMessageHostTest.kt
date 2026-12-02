package com.goesplayer.core.designsystem.component

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class UserMessageHostTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val restorationTester by lazy { StateRestorationTester(composeTestRule) }
    private lateinit var hostState: UserMessageHostState

    private fun setContent() {
        restorationTester.setContent {
            hostState = rememberUserMessageHostState()
            UserMessageHost(hostState)
        }
    }

    private fun show(text: String) = composeTestRule.runOnIdle { hostState.show(text) }

    private fun finishSnackbar() {
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(10_000)
        composeTestRule.waitForIdle()
    }

    @Test
    fun aMessage_showsOnceInALiveRegion() {
        setContent()

        show(ADDED)

        val liveRegion = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        composeTestRule.onNode(liveRegion and hasAnyDescendant(hasText(ADDED)), useUnmergedTree = true).assertExists()
        finishSnackbar()
        composeTestRule.onNodeWithText(ADDED).assertDoesNotExist()
    }

    @Test
    fun aNewMessage_replacesTheOneShowing() {
        setContent()

        show(ADDED)
        composeTestRule.waitForIdle()
        show(DELETED)

        composeTestRule.onNodeWithText(DELETED).assertExists()
        finishSnackbar()
        composeTestRule.onNodeWithText(ADDED).assertDoesNotExist()
        composeTestRule.onNodeWithText(DELETED).assertDoesNotExist()
    }

    @Test
    fun theSameMessageAgain_showsAgain() {
        setContent()
        show(ADDED)
        finishSnackbar()

        show(ADDED)

        composeTestRule.onAllNodesWithText(ADDED).assertCountEquals(1)
    }

    @Test
    fun recreating_keepsTheMessageShowing_untilItEnds() {
        setContent()
        show(ADDED)
        composeTestRule.waitForIdle()

        restorationTester.emulateSavedInstanceStateRestore()

        composeTestRule.onAllNodesWithText(ADDED).assertCountEquals(1)
        finishSnackbar()
        composeTestRule.onNodeWithText(ADDED).assertDoesNotExist()
    }

    @Test
    fun recreating_afterTheMessageEnded_doesNotRepeatIt() {
        setContent()
        show(ADDED)
        finishSnackbar()

        restorationTester.emulateSavedInstanceStateRestore()

        composeTestRule.onNodeWithText(ADDED).assertDoesNotExist()
    }

    private companion object {
        const val ADDED = "Música adicionada"
        const val DELETED = "Playlist excluída"
    }
}
