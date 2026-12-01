package com.goesplayer.presentation.home

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.goesplayer.R
import com.goesplayer.core.designsystem.AppTheme
import com.goesplayer.playlists.AddToPlaylistOutcome
import com.goesplayer.presentation.components.UserMessage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HomeScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val shownMessages = mutableListOf<Long>()

    private fun setHome(userMessage: UserMessage<AddToPlaylistOutcome>? = null) {
        composeTestRule.setContent {
            AppTheme {
                HomeScreen(
                    snackbarHostState = remember { SnackbarHostState() },
                    userMessage = userMessage,
                    onMessageShown = { shownMessages += it },
                    tabContent = { tab -> Text("content of ${tab.name}") },
                )
            }
        }
    }

    @Test
    fun startsOnTheStartTab() {
        setHome()

        composeTestRule.onNodeWithText(composeTestRule.activity.getString(R.string.app_name)).assertExists()
        composeTestRule.onNodeWithText("content of Start").assertExists()
    }

    @Test
    fun clickingATab_showsThatTab() {
        setHome()

        composeTestRule.onAllNodes(isSelectable())[HomeTab.Songs.ordinal].performClick()

        composeTestRule.onNodeWithText("content of Songs").assertExists()
    }

    @Test
    fun addToPlaylistMessage_isShownInTheSnackbar() {
        val message = UserMessage(AddToPlaylistOutcome.Added)

        setHome(userMessage = message)

        composeTestRule
            .onAllNodesWithText(composeTestRule.activity.getString(R.string.add_music_to_playlist_success_message))
            .assertCountEquals(1)
        composeTestRule.mainClock.advanceTimeBy(10_000)
        composeTestRule.waitForIdle()
        assertEquals(listOf(message.id), shownMessages)
    }
}
