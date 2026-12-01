package com.goesplayer.playlists.impl.ui.playlists

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.goesplayer.R
import com.goesplayer.core.designsystem.AppTheme
import com.goesplayer.playlists.FakePlaylistRepository
import com.goesplayer.playlists.Playlist
import com.goesplayer.playlists.PlaylistId
import com.goesplayer.presentation.components.UserMessageHostState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PlaylistsRouteTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val playlist = Playlist(PlaylistId(3), "Domingo")
    private val viewModel = PlaylistsViewModel(
        FakePlaylistRepository().apply { playlists.value = listOf(playlist) }
    )
    private val hostState = UserMessageHostState()
    private var onScreen by mutableStateOf(true)

    private fun setRoute() {
        composeTestRule.setContent {
            AppTheme {
                if (onScreen) {
                    PlaylistsRoute(
                        userMessageHostState = hostState,
                        onOpenPlaylist = {},
                        viewModel = viewModel,
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
    }

    private fun deletePlaylist() {
        composeTestRule.runOnIdle {
            viewModel.requestDelete(playlist.id)
            viewModel.confirmDelete()
        }
        composeTestRule.waitForIdle()
    }

    private val viewModelMessage get() = (viewModel.uiState.value as PlaylistsUiState.Loaded).userMessage

    @Test
    fun theViewModelMessage_goesToTheHost_andIsCleared() {
        setRoute()

        deletePlaylist()

        val text = composeTestRule.activity.getString(R.string.delete_playlist_success_message)
        assertEquals(text, hostState.message?.type)
        assertNull(viewModelMessage)
    }

    @Test
    fun comingBack_afterTheMessage_doesNotRepeatIt() {
        setRoute()
        deletePlaylist()
        val shown = hostState.message!!
        composeTestRule.runOnIdle { hostState.onMessageShown(shown.id) }

        onScreen = false
        composeTestRule.waitForIdle()
        onScreen = true
        composeTestRule.waitForIdle()

        assertNull(hostState.message)
    }
}
