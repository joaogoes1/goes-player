package com.goesplayer.playlists.impl.ui.playlists

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.SavedStateHandle
import com.goesplayer.playlists.impl.R
import com.goesplayer.core.designsystem.AppTheme
import com.goesplayer.playlists.FakePlaylistRepository
import com.goesplayer.playlists.Playlist
import com.goesplayer.playlists.PlaylistId
import com.goesplayer.playlists.impl.ui.PlaylistNameError
import com.goesplayer.core.designsystem.component.UserMessageHostState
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

    private val playlist = Playlist(PlaylistId(3), "Domingo", songCount = 0)
    private val playlists = FakePlaylistRepository().apply { playlists.value = listOf(playlist) }
    private val savedStateHandle = SavedStateHandle()
    private var viewModel = PlaylistsViewModel(savedStateHandle, playlists)
    private val hostState = UserMessageHostState()
    private var onScreen by mutableStateOf(true)

    private val restorationTester = StateRestorationTester(composeTestRule)

    private fun setRoute() {
        restorationTester.setContent {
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

    private fun field() = composeTestRule.onNode(hasSetTextAction())

    private fun click(id: Int) {
        val text = composeTestRule.activity.getString(id)
        composeTestRule.onNode(hasText(text) and hasClickAction()).performClick()
    }

    private val dialog get() = (viewModel.uiState.value as PlaylistsUiState.Loaded).dialog

    @Test
    fun creating_closesTheDialog_andListsThePlaylist() {
        setRoute()
        click(R.string.create_playlist_title)
        field().performTextInput("Estrada")

        field().performImeAction()

        field().assertDoesNotExist()
        composeTestRule.onNode(hasContentDescription("Estrada, ", substring = true)).assertExists()
    }

    @Test
    fun theDialog_staysClosed_afterCreatingAndRecreating() {
        setRoute()
        click(R.string.create_playlist_title)
        field().performTextInput("Estrada")
        click(R.string.create_playlist_button)

        restorationTester.emulateSavedInstanceStateRestore()

        field().assertDoesNotExist()
    }

    @Test
    fun theTextAndTheError_surviveRecreating() {
        setRoute()
        click(R.string.create_playlist_title)
        field().performTextInput("domingo")
        click(R.string.create_playlist_button)

        restorationTester.emulateSavedInstanceStateRestore()

        field().assert(hasText("domingo"))
        assertEquals(PlaylistsDialog.Create(PlaylistNameError.Duplicate, failedAttempts = 1), dialog)
    }

    @Test
    fun theSameError_again_leavesAndComesBack() {
        setRoute()
        click(R.string.create_playlist_title)
        click(R.string.create_playlist_button)
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(1_000)
        field().assert(hasError)
        composeTestRule.mainClock.autoAdvance = false

        click(R.string.create_playlist_button)
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(150)
        field().assert(!hasError)

        composeTestRule.mainClock.advanceTimeBy(1_000)
        field().assert(hasError)
    }

    private val hasError = SemanticsMatcher.keyIsDefined(SemanticsProperties.Error)

    private fun recreateWithANewProcess() {
        viewModel = PlaylistsViewModel(savedStateHandle, playlists)
        restorationTester.emulateSavedInstanceStateRestore()
    }

    @Test
    fun theDialogAndItsText_surviveTheProcess() {
        setRoute()
        click(R.string.create_playlist_title)
        field().performTextInput("Estrada")

        recreateWithANewProcess()

        field().assert(hasText("Estrada"))
    }

    @Test
    fun theTextOfACancelledDialog_doesNotComeBackAfterTheProcessDies() {
        setRoute()
        click(R.string.create_playlist_title)
        field().performTextInput("Estrada")
        click(R.string.cancel)

        recreateWithANewProcess()
        field().assertDoesNotExist()
        click(R.string.create_playlist_title)

        field().assert(!hasText("Estrada"))
    }

    @Test
    fun theNextDialog_startsEmpty() {
        setRoute()
        click(R.string.create_playlist_title)
        field().performTextInput("Estrada")
        click(R.string.cancel)

        click(R.string.create_playlist_title)

        field().assert(hasText(composeTestRule.activity.getString(R.string.playlist_name_label)))
        field().assert(!hasText("Estrada"))
    }

    @Test
    fun typing_afterTheError_clearsIt() {
        setRoute()
        click(R.string.create_playlist_title)
        field().performTextInput("domingo")
        click(R.string.create_playlist_button)

        field().performTextInput(" 2")

        composeTestRule.runOnIdle { assertEquals(PlaylistsDialog.Create(failedAttempts = 1), dialog) }
    }
}
