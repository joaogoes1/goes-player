package com.goesplayer.core.designsystem.component

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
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
    private val hostState = UserMessageHostState()
    private val shownIds = mutableListOf<Long>()

    private fun setContent() {
        composeTestRule.setContent {
            UserMessageEffect(
                message = message,
                text = message?.let { "Música adicionada" },
                hostState = hostState,
                onMessageShown = { id ->
                    shownIds += id
                    if (message?.id == id) message = null
                },
            )
        }
    }

    @Test
    fun noMessage_leavesTheHostEmpty() {
        setContent()

        composeTestRule.runOnIdle {
            assertNull(hostState.message)
            assertEquals(emptyList<Long>(), shownIds)
        }
    }

    @Test
    fun aMessage_goesToTheHostAndIsMarkedShown() {
        setContent()
        val first = UserMessage(Message.Added)

        message = first

        composeTestRule.runOnIdle {
            assertEquals("Música adicionada", hostState.message?.type)
            assertEquals(listOf(first.id), shownIds)
        }
    }

    @Test
    fun theSameMessageAgain_goesToTheHostAgain() {
        setContent()
        val first = UserMessage(Message.Added)
        val second = UserMessage(Message.Added)

        message = first
        val firstShown = composeTestRule.runOnIdle { hostState.message }
        message = second

        composeTestRule.runOnIdle {
            assertEquals("Música adicionada", hostState.message?.type)
            assertNotEquals(firstShown, hostState.message)
            assertEquals(listOf(first.id, second.id), shownIds)
        }
    }
}
