package com.goesplayer.playlists.impl.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.goesplayer.core.designsystem.AppTheme
import com.goesplayer.core.designsystem.component.MaxContentWidth
import com.goesplayer.playlists.Playlist
import com.goesplayer.playlists.PlaylistId
import com.goesplayer.playlists.impl.ui.playlists.PlaylistsScreen
import com.goesplayer.playlists.impl.ui.playlists.PlaylistsUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "pt-rBR-w1280dp-h800dp-mdpi")
class ContentWidthTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun setContent(content: @Composable () -> Unit) {
        composeTestRule.setContent { AppTheme(content = content) }
    }

    private fun bounds(text: String): DpRect = composeTestRule.onNodeWithText(text).getUnclippedBoundsInRoot()

    private fun row(description: String): DpRect =
        composeTestRule.onNode(hasClickAction() and hasContentDescription(description, substring = true))
            .getUnclippedBoundsInRoot()

    @Test
    fun playlists_keepTheirHeaderAndRowsInTheMiddle() {
        setContent {
            PlaylistsScreen(
                uiState = PlaylistsUiState.Loaded(listOf(Playlist(PlaylistId(1), "Domingo", songCount = 2))),
                onPlaylistClick = {},
                onDeleteClick = {},
                onCreateClick = {},
                onNameChange = {},
                onCreatePlaylist = {},
                onConfirmDelete = {},
                onDismissDialog = {},
            )
        }

        assertEquals(LEFT + 16.dp, bounds("Playlists").left)
        val row = row("Domingo, ")
        assertEquals(LEFT, row.left)
        assertTrue("$row", row.right <= LEFT + MaxContentWidth && row.right >= LEFT + MaxContentWidth - 64.dp)
    }

    private companion object {
        val LEFT = 220.dp
    }
}
