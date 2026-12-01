package com.goesplayer.home.impl.ui.start

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.goesplayer.R
import com.goesplayer.core.designsystem.AppTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class StartTabScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun text(id: Int) = composeTestRule.activity.getString(id)

    private fun setScreen(uiState: StartUiState) {
        composeTestRule.setContent { AppTheme { StartTabScreen(uiState) } }
    }

    @Test
    fun noSong_hidesTheLastSongSection() {
        setScreen(StartUiState.NoSong)

        composeTestRule.onNodeWithText(text(R.string.home_fragment_welcome_text)).assertExists()
        composeTestRule.onNodeWithText(text(R.string.home_fragment_last_music_title)).assertDoesNotExist()
    }

    @Test
    fun lastSong_showsItsTitleAndArtist() {
        setScreen(StartUiState.LastSong("Máscara", "Pitty", null))

        composeTestRule.onNodeWithText("Máscara").assertExists()
        composeTestRule.onNodeWithText("Pitty").assertExists()
        composeTestRule.onNodeWithText(text(R.string.unknown_artist)).assertDoesNotExist()
    }

    @Test
    fun lastSongWithoutArtist_showsTheUnknownArtist() {
        setScreen(StartUiState.LastSong("Máscara", null, null))

        composeTestRule.onNodeWithText(text(R.string.home_fragment_last_music_title)).assertExists()
        composeTestRule.onNodeWithText("Máscara").assertExists()
        composeTestRule.onNodeWithText(text(R.string.unknown_artist)).assertExists()
    }
}
