package com.goesplayer.playback.impl.ui.miniplayer

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.goesplayer.R
import com.goesplayer.core.designsystem.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MiniPlayerTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val clicks = mutableListOf<String>()

    private fun setMiniPlayer(uiState: MiniPlayerUiState) {
        composeTestRule.setContent {
            AppTheme {
                MiniPlayer(
                    uiState = uiState,
                    onClick = { clicks += "open" },
                    onPreviousClick = { clicks += "previous" },
                    onPlayPauseClick = { clicks += "playPause" },
                    onNextClick = { clicks += "next" },
                )
            }
        }
    }

    private fun text(id: Int) = composeTestRule.activity.getString(id)

    private fun clickOn(descriptionId: Int) {
        composeTestRule.onNodeWithContentDescription(text(descriptionId)).performClick()
    }

    @Test
    fun hidden_showsNothing() {
        setMiniPlayer(MiniPlayerUiState.Hidden)

        composeTestRule.onNodeWithTag("mini_player").assertDoesNotExist()
    }

    @Test
    fun showing_hasTheSongAndControls() {
        setMiniPlayer(MiniPlayerUiState.Showing("Test music", null, null, isPlaying = false))

        composeTestRule.onNodeWithTag("mini_player").assertExists()
        composeTestRule.onNodeWithText("Test music").assertExists()
        composeTestRule.onNodeWithText(text(R.string.unknown_artist)).assertExists()
        composeTestRule.onNodeWithContentDescription(text(R.string.play_button_content_description)).assertExists()
    }

    @Test
    fun clicks_reachTheirActions() {
        setMiniPlayer(MiniPlayerUiState.Showing("Test music", "Pitty", null, isPlaying = true))

        clickOn(R.string.skip_previous_button_content_description)
        clickOn(R.string.pause_button_content_description)
        clickOn(R.string.skip_next_button_content_description)
        composeTestRule.onNodeWithText("Test music").performClick()

        assertEquals(listOf("previous", "playPause", "next", "open"), clicks)
    }
}
