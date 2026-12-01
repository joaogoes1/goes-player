package com.goesplayer.playback.impl.ui.miniplayer

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import com.goesplayer.R
import com.goesplayer.core.designsystem.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "mdpi")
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

    @Test
    fun insets_keepTheControlsAwayFromTheBarsAndTheBackgroundOnTheEdge() {
        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 48, 24))
            .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(32, 0, 0, 0))
            .build()
        composeTestRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.WindowInsets(insets)) {
                AppTheme {
                    MiniPlayer(
                        uiState = MiniPlayerUiState.Showing("Test music", "Pitty", null, isPlaying = true),
                        onClick = {},
                        onPreviousClick = {},
                        onPlayPauseClick = {},
                        onNextClick = {},
                    )
                }
            }
        }

        val root = composeTestRule.onAllNodes(isRoot()).onFirst().getUnclippedBoundsInRoot()
        val miniPlayer = composeTestRule.onNodeWithTag("mini_player", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val title = composeTestRule.onNodeWithText("Test music", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val artist = composeTestRule.onNodeWithText("Pitty", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val next = composeTestRule
            .onNodeWithContentDescription(text(R.string.skip_next_button_content_description))
            .getUnclippedBoundsInRoot()
        assertEquals(root.width, miniPlayer.width)
        assertTrue(title.left >= 92.dp)
        assertTrue(next.right <= root.right - 48.dp)
        assertTrue(artist.bottom <= miniPlayer.bottom - 24.dp)
    }
}
