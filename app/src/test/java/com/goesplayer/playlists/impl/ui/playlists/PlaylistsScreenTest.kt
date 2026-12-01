package com.goesplayer.playlists.impl.ui.playlists

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.goesplayer.R
import com.goesplayer.core.designsystem.AppTheme
import com.goesplayer.playlists.Playlist
import com.goesplayer.playlists.PlaylistId
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PlaylistsScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val openedPlaylists = mutableListOf<PlaylistId>()
    private var createClicks = 0

    private fun text(id: Int) = composeTestRule.activity.getString(id)

    private fun setScreen(uiState: PlaylistsUiState) {
        composeTestRule.setContent {
            AppTheme {
                PlaylistsScreen(
                    uiState = uiState,
                    onPlaylistClick = { openedPlaylists += it },
                    onPlaylistLongClick = {},
                    onCreateClick = { createClicks++ },
                    onNameChange = {},
                    onCreatePlaylist = {},
                    onConfirmDelete = {},
                    onDismissDialog = {},
                )
            }
        }
    }

    @Test
    fun title_isAHeading() {
        setScreen(PlaylistsUiState.Loading)

        composeTestRule.onNode(hasText(text(R.string.playlists_title)) and isHeading()).assertIsDisplayed()
    }

    @Test
    fun clickOnAPlaylist_opensIt() {
        setScreen(PlaylistsUiState.Loaded(listOf(Playlist(PlaylistId(3), "Domingo"))))

        composeTestRule.onNodeWithText("Domingo").performClick()

        assertEquals(listOf(PlaylistId(3)), openedPlaylists)
    }

    @Test
    fun clickOnTheButton_createsAPlaylist() {
        setScreen(PlaylistsUiState.Loaded(emptyList()))

        composeTestRule
            .onNodeWithContentDescription(text(R.string.home_screen_create_new_playlist_fab_content_description))
            .performClick()

        assertEquals(1, createClicks)
    }
}
