package com.goesplayer.presentation.components

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class UserMessageEffectTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private enum class Message { Added }

    private var message by mutableStateOf<UserMessage<Message>?>(null)
    private val shownIds = mutableListOf<Long>()

    private fun setContent() {
        composeTestRule.setContent {
            val snackbarHostState = remember { SnackbarHostState() }
            UserMessageEffect(
                message = message,
                text = message?.let { "Música adicionada" },
                snackbarHostState = snackbarHostState,
                onMessageShown = { id ->
                    shownIds += id
                    if (message?.id == id) message = null
                },
            )
            SnackbarHost(snackbarHostState)
        }
    }

    private fun finishSnackbar() {
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(10_000)
        composeTestRule.waitForIdle()
    }

    @Test
    fun theSameMessageAgain_afterTheFirstEnds_isShownAgain() {
        setContent()
        val first = UserMessage(Message.Added)
        val second = UserMessage(Message.Added)

        message = first
        finishSnackbar()
        message = second
        composeTestRule.onNodeWithText("Música adicionada").assertExists()
        finishSnackbar()

        assertEquals(listOf(first.id, second.id), shownIds)
    }

    @Test
    fun theSameMessageAgain_whileTheFirstShows_replacesIt() {
        setContent()
        val first = UserMessage(Message.Added)
        val second = UserMessage(Message.Added)

        message = first
        composeTestRule.waitForIdle()
        message = second
        composeTestRule.onNodeWithText("Música adicionada").assertExists()
        finishSnackbar()

        assertEquals(listOf(second.id), shownIds)
    }

    @Test
    fun aMessage_isMarkedShownAfterTheSnackbar() {
        setContent()
        val first = UserMessage(Message.Added)

        message = first
        composeTestRule.onNodeWithText("Música adicionada").assertExists()
        finishSnackbar()

        assertEquals(listOf(first.id), shownIds)
        composeTestRule.onNodeWithText("Música adicionada").assertDoesNotExist()
    }
}
